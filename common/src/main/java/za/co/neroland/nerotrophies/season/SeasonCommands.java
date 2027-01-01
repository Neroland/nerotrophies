package za.co.neroland.nerotrophies.season;

import java.util.List;
import java.util.Locale;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
//? if >=26.4 {
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
//?}

import za.co.neroland.nerolandcore.command.CommandArguments;
import za.co.neroland.nerotrophies.command.TrophyCommands;
import za.co.neroland.nerotrophies.data.TrophyState;
import za.co.neroland.nerotrophies.engine.TrophyEngine;

/** {@code /nerotrophies season …} for server operators and {@code /nerotrophies hall on|off} for everybody. */
public final class SeasonCommands {

    private SeasonCommands() {
    }

    public static void init() {
        TrophyCommands.extend(SeasonCommands::add);
    }

    private static void add(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("hall")
                .then(Commands.literal("on").executes(c -> hall(c, true)))
                .then(Commands.literal("off").executes(c -> hall(c, false))));
        root.then(Commands.literal("season")
                //? if >=26.4 {
                .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                //?} else {
                /*.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                *///?}
                .then(Commands.literal("start").executes(SeasonCommands::start))
                .then(Commands.literal("end").executes(c -> end(c, true)))
                .then(Commands.literal("stop").executes(c -> end(c, false)))
                .then(Commands.literal("status").executes(SeasonCommands::status))
                .then(Commands.literal("removerecord").then(Commands.argument("record", CommandArguments.greedyString())
                        .suggests(CommandArguments.suggest((c, b) -> {
                            names(c.getSource().getServer()).forEach(b::suggest);
                            return b.buildFuture();
                        }))
                        .executes(c -> removeRecord(c, StringArgumentType.getString(c, "record"))))));
    }

    private static int say(CommandContext<CommandSourceStack> c, boolean ok, String key, Object... args) {
        Component text = Component.translatable("nerotrophies.command.season." + key, args);
        if (ok) {
            c.getSource().sendSuccess(() -> text, false);
            return 1;
        }
        c.getSource().sendFailure(text);
        return 0;
    }

    private static int hall(CommandContext<CommandSourceStack> c, boolean on) throws CommandSyntaxException {
        TrophyEngine.INSTANCE.setHall(c.getSource().getServer(), c.getSource().getPlayerOrException(), on);
        return say(c, true, on ? "hall_on" : "hall_off");
    }

    private static int start(CommandContext<CommandSourceStack> c) {
        MinecraftServer server = c.getSource().getServer();
        boolean running = book(server).season().isPresent();
        boolean ok = SeasonEngine.start(server);
        return ok ? say(c, true, "started", book(server).season().get().number()) : say(c, false, running ? "running" : "nothing");
    }

    private static int end(CommandContext<CommandSourceStack> c, boolean repeat) {
        MinecraftServer server = c.getSource().getServer();
        boolean ended = SeasonEngine.end(server, repeat);
        boolean planned = book(server).nextAt() > 0L;
        if (!repeat) {
            SeasonService.cancelNext(TrophyState.get(server));
            SeasonEngine.changed();
        }
        return ended || !repeat && planned ? say(c, true, repeat ? "ended" : "stopped") : say(c, false, "none");
    }

    private static int status(CommandContext<CommandSourceStack> c) {
        SeasonBook book = book(c.getSource().getServer());
        long now = System.currentTimeMillis();
        if (book.season().isEmpty()) {
            return book.nextAt() > now ? say(c, true, "next", days(book.nextAt() - now)) : say(c, true, "none");
        }
        Season s = book.season().get();
        return say(c, true, "status", s.number(), days(s.endsAt() - now), s.openCount(now), s.challenges().size());
    }

    private static long days(long millis) {
        return Math.max(0L, (millis + SeasonRules.DAY_MILLIS - 1) / SeasonRules.DAY_MILLIS);
    }

    private static SeasonBook book(MinecraftServer server) {
        return TrophyState.get(server).seasons();
    }

    private static String name(HallRecord r) {
        return r.kind().name().toLowerCase(Locale.ROOT) + " " + r.key();
    }

    private static List<String> names(MinecraftServer server) {
        return book(server).hall().stream().map(SeasonCommands::name).toList();
    }

    private static int removeRecord(CommandContext<CommandSourceStack> c, String name) {
        MinecraftServer server = c.getSource().getServer();
        for (HallRecord r : book(server).hall()) {
            if (name(r).equals(name) && SeasonService.removeRecord(TrophyState.get(server), r.kind(), r.key())) {
                SeasonEngine.changed();
                return say(c, true, "record_removed");
            }
        }
        return say(c, false, "no_record");
    }
}
