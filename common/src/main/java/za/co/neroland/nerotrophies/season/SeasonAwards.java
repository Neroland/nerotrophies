package za.co.neroland.nerotrophies.season;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerolandcore.trophy.TrophyDefinition;
import za.co.neroland.nerolandcore.trophy.TrophyDefinitions;
import za.co.neroland.nerolandcore.trophy.TrophyTier;

import za.co.neroland.nerotrophies.NeroTrophiesCommon;

/**
 * Season medals and Crew Cups. They are earned entries like any trophy, so claiming, replicas, display, export and
 * erasure treat them alike, but they come from no file: the id itself says everything
 * ({@code nerotrophies:season_medal/<season>/<medal>}, {@code nerotrophies:crew_cup/<season>/<colour>/<name>}).
 * Whoever asks for a trophy's definition asks {@link #find}.
 */
public final class SeasonAwards {

    public static final String MEDAL_PREFIX = "season_medal/";
    public static final String CUP_PREFIX = "crew_cup/";
    /** The Trophy Book tab of both. */
    public static final String CATEGORY = "seasons";

    private static final Pattern MEDAL = Pattern.compile("season_medal/([1-9][0-9]{0,5})/(bronze|silver|gold)");
    private static final Pattern CUP = Pattern.compile("crew_cup/([1-9][0-9]{0,5})/([a-z]{1,16})/([a-z]{1,16})");

    /** What an id says: a medal has a {@code medal}, a cup a {@code colour} and a {@code crew}. */
    public record Award(int season, Medal medal, String colour, String crew) {

        public boolean isCup() {
            return medal == null;
        }
    }

    private SeasonAwards() {
    }

    public static Identifier medalId(int season, Medal medal) {
        return Identifier.fromNamespaceAndPath(NeroTrophiesCommon.MOD_ID, MEDAL_PREFIX + season + "/" + medal.id());
    }

    public static Identifier cupId(int season, String colour, String crew) {
        return Identifier.fromNamespaceAndPath(NeroTrophiesCommon.MOD_ID, CUP_PREFIX + season + "/" + colour + "/" + crew);
    }

    public static Optional<Award> parse(Identifier id) {
        if (id == null || !NeroTrophiesCommon.MOD_ID.equals(id.getNamespace())) {
            return Optional.empty();
        }
        Matcher m = MEDAL.matcher(id.getPath());
        if (m.matches()) {
            return Optional.of(new Award(Integer.parseInt(m.group(1)), Medal.byId(m.group(2)), null, null));
        }
        m = CUP.matcher(id.getPath());
        if (m.matches() && CrewLook.valid(m.group(3), m.group(2))) {
            return Optional.of(new Award(Integer.parseInt(m.group(1)), null, m.group(2), m.group(3)));
        }
        return Optional.empty();
    }

    public static boolean isAward(Identifier id) {
        return parse(id).isPresent();
    }

    /** The trophy with this id: from the files, or worked out from a season id. */
    public static Optional<TrophyDefinition> find(TrophyDefinitions.Snapshot defs, Identifier id) {
        TrophyDefinition loaded = defs.trophies().get(id);
        return loaded != null ? Optional.of(loaded) : definition(id);
    }

    public static Optional<TrophyDefinition> find(net.minecraft.server.MinecraftServer server, Identifier id) {
        return find(za.co.neroland.nerolandcore.trophy.TrophyApi.definitions(server), id);
    }

    /** The made-up definition of a medal or cup. */
    public static Optional<TrophyDefinition> definition(Identifier id) {
        return parse(id).map(a -> TrophyDefinition.of(id, new TrophyDefinition.Data(
                Identifier.fromNamespaceAndPath(NeroTrophiesCommon.MOD_ID, a.isCup() ? "crew_cup_" + a.colour() : a.medal().id() + "_medal"),
                a.isCup() ? TrophyTier.NERO : a.medal().tier(), Optional.empty(), false,
                Optional.of(titleKey(a)), Optional.of(titleKey(a) + ".desc"), List.of(), Optional.of(CATEGORY),
                Optional.empty(), a.season(), TrophyDefinition.SCHEMA)));
    }

    private static String titleKey(Award a) {
        return a.isCup() ? "trophy.nerotrophies.crew_cup" : "trophy.nerotrophies.season_medal." + a.medal().id();
    }

    /** The medals and cups in a record (which may be null). */
    public static List<TrophyDefinition> earnedBy(za.co.neroland.nerotrophies.data.TrophyRecord record) {
        List<TrophyDefinition> out = new java.util.ArrayList<>();
        if (record != null) {
            record.earnedEntries().forEach(e -> definition(e.trophy()).ifPresent(out::add));
        }
        return out;
    }

    /** The full title ("Gold Medal, Trophy Season 3"), or empty for an ordinary trophy. */
    public static Optional<MutableComponent> title(Identifier id) {
        return parse(id).map(a -> text(titleKey(a), a));
    }

    /** How it was won, or empty for an ordinary trophy. */
    public static Optional<MutableComponent> description(Identifier id) {
        return parse(id).map(a -> text(titleKey(a) + ".desc", a));
    }

    private static MutableComponent text(String key, Award a) {
        return a.isCup() ? Component.translatable(key, a.season(), Component.translatable(CrewLook.nameKey(a.crew())))
                : Component.translatable(key, a.season());
    }
}
