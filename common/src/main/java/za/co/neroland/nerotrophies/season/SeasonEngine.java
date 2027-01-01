package za.co.neroland.nerotrophies.season;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerolandcore.deed.Deed;
import za.co.neroland.nerolandcore.deed.Deeds;
import za.co.neroland.nerolandcore.trophy.AwardSource;
import za.co.neroland.nerotrophies.config.NeroTrophiesConfig;
import za.co.neroland.nerotrophies.data.TrophyState;
import za.co.neroland.nerotrophies.engine.CurrencyRewards;
import za.co.neroland.nerotrophies.engine.EngineHooks;
import za.co.neroland.nerotrophies.engine.TrophyEngine;
import za.co.neroland.nerotrophies.engine.TrophyTokens;
import za.co.neroland.nerotrophies.network.SeasonActionPayload;
import za.co.neroland.nerotrophies.network.SeasonNoticePayload;
import za.co.neroland.nerotrophies.network.SeasonPayload;
import za.co.neroland.nerotrophies.platform.Services;
import za.co.neroland.nerotrophies.registry.ModBlocks;
import za.co.neroland.nerotrophies.registry.TrophyIds;
import za.co.neroland.nerotrophies.trigger.VanillaPlayerFacts;

/**
 * Runs Trophy Seasons on the server: the clock, what counts, the boards players stand at and what clients are told.
 * All rules are in {@link SeasonService}. Nothing is looked at for a player who has not joined. Server thread only.
 */
public final class SeasonEngine {

    private static final int CLOCK_TICKS = 20;
    private static final double REACH = 8.0D;
    /** The board each player has open. Memory only. */
    private static final Map<UUID, GlobalPos> AT_BOARD = new HashMap<>();
    private static boolean changed;

    private SeasonEngine() {
    }

    public static void init() {
        Deeds.listen(SeasonEngine::onDeed);
    }

    /** Something boards and walls show has changed: everybody is told within a second. */
    public static void changed() {
        changed = true;
    }

    public static void tick(MinecraftServer server, long ticks) {
        if (ticks % CLOCK_TICKS == 0) {
            clock(server, System.currentTimeMillis());
            if (changed) {
                changed = false;
                SeasonPayload all = view(server);
                server.getPlayerList().getPlayers().forEach(p -> Services.NETWORK.sendToPlayer(p, all));
                AT_BOARD.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
                for (UUID id : List.copyOf(AT_BOARD.keySet())) {
                    sendBoard(server.getPlayerList().getPlayer(id), false, "");
                }
            }
        }
        if (ticks % NeroTrophiesConfig.pollIntervalTicks() == 0) {
            server.getPlayerList().getPlayers().forEach(SeasonEngine::poll);
        }
    }

    public static void stopped() {
        AT_BOARD.clear();
        changed = false;
        SeasonContent.clear();
    }

    public static void playerJoined(ServerPlayer player) {
        Services.NETWORK.sendToPlayer(player, view(player.level().getServer()));
        poll(player);
    }

    public static void playerLeft(UUID player) {
        AT_BOARD.remove(player);
    }

    private static SeasonPayload view(MinecraftServer server) {
        return isDemo(server) ? SeasonSample.everybody() : SeasonViews.everybody(TrophyState.get(server), System.currentTimeMillis());
    }

    // ---- the clock ---------------------------------------------------------------------------------------------

    private static void clock(MinecraftServer server, long now) {
        TrophyState state = TrophyState.get(server);
        SeasonBook book = state.seasons();
        Season s = book.season().orElse(null);
        if (s != null && s.over(now)) {
            end(server, true);
        } else if (s == null && book.nextAt() > 0L && now >= book.nextAt()) {
            if (!start(server)) {
                SeasonService.cancelNext(state);
            }
        }
    }

    /** Starts a season now. False when one is running, or no challenge is left to draw. */
    public static boolean start(MinecraftServer server) {
        if (isDemo(server)) {
            return false;
        }
        List<ChallengeDefinition> pool = SeasonContent.forServer(server).pool(NeroTrophiesConfig::seasonExcludes);
        Optional<Season> s = SeasonService.start(TrophyState.get(server), pool, NeroTrophiesConfig.seasonDays(),
                System.currentTimeMillis(), TrophyTokens.secureRandom());
        s.ifPresent(x -> {
            SeasonNoticePayload notice = new SeasonNoticePayload(SeasonNoticePayload.STARTED, "",
                    TrophyIds.id(TrophyIds.SEASON_BOARD), x.number());
            server.getPlayerList().getPlayers().forEach(p -> Services.NETWORK.sendToPlayer(p, notice));
            changed();
        });
        return s.isPresent();
    }

    /** Ends the running season and hands out medals and cups. {@code repeat}: let the next one follow, if so configured. */
    public static boolean end(MinecraftServer server, boolean repeat) {
        TrophyState state = TrophyState.get(server);
        Season s = state.seasons().season().orElse(null);
        if (s == null) {
            return false;
        }
        long now = System.currentTimeMillis();
        long next = repeat && NeroTrophiesConfig.seasonRepeat() ? now + SeasonRules.PAUSE_MILLIS : 0L;
        List<SeasonService.Result> results = SeasonService.end(state, now, next, () -> TrophyTokens.mint(state));
        for (SeasonService.Result r : results) {
            reward(server, state, s, r);
        }
        changed();
        return true;
    }

    private static void reward(MinecraftServer server, TrophyState state, Season s, SeasonService.Result r) {
        ServerPlayer online = server.getPlayerList().getPlayer(r.player());
        if (r.medal() != null) {
            long coins = (long) NeroTrophiesConfig.seasonMedalCoins() * (r.medal().ordinal() + 1);
            if (coins > 0L) {
                SeasonAwards.definition(SeasonAwards.medalId(s.number(), r.medal())).ifPresent(d ->
                        CurrencyRewards.pay(state, r.player(), d, AwardSource.LIVE, NeroTrophiesConfig.rewardsEnabled(), coins));
            }
        }
        if (online == null) {
            return;
        }
        state.refreshName(r.player(), TrophyEngine.nameOf(online), System.currentTimeMillis());
        if (r.medal() == null) {
            notice(online, SeasonNoticePayload.ENDED, "", TrophyIds.id(TrophyIds.SEASON_BOARD), r.points());
        } else {
            notice(online, SeasonNoticePayload.MEDAL, "", TrophyIds.id(r.medal().id() + "_medal"), r.points());
        }
        if (r.cup()) {
            notice(online, SeasonNoticePayload.CUP, "", TrophyIds.id(TrophyIds.CREW_CUP + "_" + CrewLook.COLOURS.get(0).id()), s.number());
        }
        EngineHooks.client().sendRecord(online);
    }

    // ---- what counts -------------------------------------------------------------------------------------------

    private static boolean plays(ServerPlayer player) {
        return !player.isCreative() && !player.isSpectator();
    }

    private static void onDeed(MinecraftServer server, Deed deed) {
        TrophyState state = TrophyState.get(server);
        if (SeasonService.progress(state, deed.player()).isEmpty() || isDemo(server)) {
            return;
        }
        ServerPlayer online = server.getPlayerList().getPlayer(deed.player());
        if (online != null && !plays(online)) {
            return;
        }
        List<SeasonService.Step> steps = SeasonService.deed(state, deed.player(), deed.id(), deed.amount(),
                System.currentTimeMillis());
        steps.forEach(step -> reached(state, online, step));
        if (deed.timed()) {
            for (TimeRecordDefinition t : SeasonContent.forServer(server).times()) {
                if (t.deed().equals(deed.id()) && SeasonService.time(state, deed.player(), t, deed.durationTicks())) {
                    changed();
                    if (online != null) {
                        notice(online, SeasonNoticePayload.RECORD, t.title(), t.icon(), (int) Math.min(Integer.MAX_VALUE,
                                deed.durationTicks()));
                    }
                }
            }
        }
    }

    /** Looks at the statistics the running season's challenges count, for a player who joined. */
    private static void poll(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        TrophyState state = TrophyState.get(server);
        if (SeasonService.progress(state, player.getUUID()).isEmpty()) {
            return;
        }
        Season s = state.seasons().season().orElse(null);
        long now = System.currentTimeMillis();
        VanillaPlayerFacts facts = new VanillaPlayerFacts(server, player);
        for (int i = 0; i < s.challenges().size() && s.open(i, now); i++) {
            ChallengeDefinition c = s.challenges().get(i);
            if (c.statType().isEmpty()) {
                continue;
            }
            long value = 0L;
            for (Identifier stat : c.stats()) {
                value += Math.max(0L, facts.stat(c.statType().get(), stat));
            }
            SeasonService.statistic(state, player.getUUID(), i, value, plays(player), now)
                    .ifPresent(step -> reached(state, player, step));
        }
    }

    private static void reached(TrophyState state, ServerPlayer online, SeasonService.Step step) {
        changed();
        if (online != null) {
            ChallengeDefinition c = state.seasons().season().orElseThrow().challenges().get(step.challenge());
            notice(online, SeasonNoticePayload.STEP, c.title(), c.icon(), step.step());
        }
    }

    private static void notice(ServerPlayer player, String kind, String title, Identifier icon, int number) {
        Services.NETWORK.sendToPlayer(player, new SeasonNoticePayload(kind, title, icon, number));
    }

    // ---- the board ---------------------------------------------------------------------------------------------

    /** The player used a Season Board. */
    public static void open(ServerPlayer player, BlockPos board) {
        AT_BOARD.put(player.getUUID(), GlobalPos.of(player.level().dimension(), board.immutable()));
        Services.NETWORK.sendToPlayer(player, view(player.level().getServer()));
        sendBoard(player, true, "");
    }

    private static void sendBoard(ServerPlayer player, boolean open, String answer) {
        MinecraftServer server = player.level().getServer();
        Services.NETWORK.sendToPlayer(player, isDemo(server) ? SeasonSample.own(open)
                : SeasonViews.own(TrophyState.get(server), player.getUUID(), open, answer, mayManage(player)));
    }

    /** Whether the player may start a season from a board: a server operator, or whose world it is. */
    public static boolean mayManage(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        //? if >=1.21.9 {
        return server.isSingleplayerOwner(player.nameAndId()) || server.getPlayerList().isOp(player.nameAndId());
        //?} else {
        /*return server.isSingleplayerOwner(player.getGameProfile()) || server.getPlayerList().isOp(player.getGameProfile());
        *///?}
    }

    private static boolean standsAtBoard(ServerPlayer player) {
        GlobalPos at = AT_BOARD.get(player.getUUID());
        return at != null && at.dimension().equals(player.level().dimension())
                && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(at.pos())) <= REACH * REACH
                && player.level().getBlockState(at.pos()).is(ModBlocks.SEASON_BOARD.get());
    }

    /** A button on the board's screen, already inside the sender's packet budget. */
    public static void act(ServerPlayer player, SeasonActionPayload p) {
        UUID id = player.getUUID();
        MinecraftServer server = player.level().getServer();
        if (p.action() == SeasonActionPayload.Action.CLOSE || server == null) {
            AT_BOARD.remove(id);
            return;
        }
        if (!standsAtBoard(player) || isDemo(server)) {
            return;
        }
        TrophyState state = TrophyState.get(server);
        long now = System.currentTimeMillis();
        String answer = switch (p.action()) {
            case JOIN -> join(state, player) ? "joined" : "no_season";
            case LEAVE -> SeasonService.leave(state, id) ? "left" : "not_joined";
            case HALL_ON, HALL_OFF -> {
                boolean on = p.action() == SeasonActionPayload.Action.HALL_ON;
                TrophyEngine.INSTANCE.setHall(server, player, on);
                yield on ? "hall_on" : "hall_off";
            }
            case CREATE_CREW -> crew(SeasonService.createCrew(state, id, p.first(), p.second(), now,
                    TrophyTokens.secureRandom()), "crew_created");
            case JOIN_CREW -> crew(SeasonService.joinCrew(state, id, p.first().strip().toUpperCase(Locale.ROOT), now),
                    "crew_joined");
            case LEAVE_CREW -> crew(SeasonService.leaveCrew(state, id), "crew_left");
            case REMOVE_MEMBER -> crew(SeasonService.removeMember(state, id, p.index()), "member_removed");
            case START -> mayManage(player) && start(server) ? "started" : "not_started";
            default -> "";
        };
        if (p.action() != SeasonActionPayload.Action.REFRESH) {
            changed();
        }
        sendBoard(player, false, answer.isEmpty() ? "" : "season.nerotrophies.answer." + answer);
    }

    private static boolean join(TrophyState state, ServerPlayer player) {
        if (!SeasonService.join(state, player.getUUID())) {
            return false;
        }
        state.refreshName(player.getUUID(), TrophyEngine.nameOf(player), System.currentTimeMillis());
        poll(player);
        return true;
    }

    private static String crew(SeasonService.CrewAnswer answer, String ok) {
        return answer == SeasonService.CrewAnswer.OK ? ok : answer.name().toLowerCase(Locale.ROOT);
    }

    /** Core's demo world: nothing counts there, and its board and wall show made-up lines. */
    static boolean isDemo(MinecraftServer server) {
        //? if >=26.3 {
        return server.isSingleplayer()
                && server.getWorldData().getLevelName().startsWith(za.co.neroland.nerolandcore.demo.DemoWorlds.LEVEL_NAME)
                && za.co.neroland.nerolandcore.demo.DemoWorldState.get(server).isDemo();
        //?} else {
        /*return false;
        *///?}
    }
}
