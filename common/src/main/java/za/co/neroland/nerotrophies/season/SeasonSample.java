package za.co.neroland.nerotrophies.season;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrophies.network.SeasonBoardPayload;
import za.co.neroland.nerotrophies.network.SeasonPayload;
import za.co.neroland.nerotrophies.registry.TrophyIds;

/** A made-up season for the demo world's board and wall. No player in it: every line is anonymous or a crew. */
public final class SeasonSample {

    private static final String[][] CHALLENGES = {
        {"mobs", "minecraft:iron_sword", "25", "100", "300", "340"},
        {"ores", "minecraft:iron_pickaxe", "50", "200", "600", "410"},
        {"fish", "minecraft:fishing_rod", "5", "20", "60", "23"},
        {"crops", "minecraft:wheat", "50", "250", "800", "260"},
        {"trades", "minecraft:emerald", "5", "25", "80", "9"},
        {"enchanting", "minecraft:enchanting_table", "3", "10", "25", "2"}};

    private SeasonSample() {
    }

    private static Identifier id(String id) {
        return Identifier.tryParse(id);
    }

    public static SeasonPayload everybody() {
        long now = System.currentTimeMillis();
        long started = now - 16 * SeasonRules.DAY_MILLIS;
        List<SeasonPayload.Hall> hall = new ArrayList<>();
        hall.add(new SeasonPayload.Hall("record.nerotrophies.points", TrophyIds.id(TrophyIds.SEASON_BOARD), 31, 2, false, "", "", ""));
        hall.add(new SeasonPayload.Hall("record.nerotrophies.crew_points", TrophyIds.id(TrophyIds.CREW_CUP + "_" + CrewLook.COLOURS.get(0).id()), 74, 2, false, "",
                CrewLook.NAMES.get(0), CrewLook.COLOURS.get(0).id()));
        hall.add(new SeasonPayload.Hall("record.nerotrophies.gold_medals", TrophyIds.id(TrophyIds.GOLD_MEDAL), 2, 2, false, "", "", ""));
        for (String[] c : CHALLENGES) {
            hall.add(new SeasonPayload.Hall("season.nerotrophies." + c[0], id(c[1]), Long.parseLong(c[4]), 1, false, "", "", ""));
        }
        return new SeasonPayload(3, started, started + 28 * SeasonRules.DAY_MILLIS, 0L, now, 8, standings(), hall);
    }

    private static List<SeasonPayload.Standing> standings() {
        return List.of(new SeasonPayload.Standing(1, "", 27, false), new SeasonPayload.Standing(2, "", 22, false),
                new SeasonPayload.Standing(3, "", 19, false));
    }

    public static SeasonBoardPayload own(boolean open) {
        long now = System.currentTimeMillis();
        List<SeasonBoardPayload.Row> rows = new ArrayList<>();
        int points = 0;
        for (String[] c : CHALLENGES) {
            List<Integer> steps = List.of(Integer.parseInt(c[2]), Integer.parseInt(c[3]), Integer.parseInt(c[4]));
            long done = Long.parseLong(c[5]);
            points += SeasonRules.steps(steps.stream().mapToInt(Integer::intValue).toArray(), done);
            rows.add(new SeasonBoardPayload.Row("season.nerotrophies." + c[0], id(c[1]), now - SeasonRules.DAY_MILLIS, steps,
                    done, 0));
        }
        return new SeasonBoardPayload(open, "", true, false, false, points, rows, CrewLook.NAMES.get(1),
                CrewLook.COLOURS.get(2).id(), "", false, 41, List.of(new SeasonPayload.Standing(1, "", 22, false),
                        new SeasonPayload.Standing(2, "", points, true)),
                List.of(new SeasonBoardPayload.CrewLine(CrewLook.NAMES.get(0), CrewLook.COLOURS.get(0).id(), 4, 58, false),
                        new SeasonBoardPayload.CrewLine(CrewLook.NAMES.get(1), CrewLook.COLOURS.get(2).id(), 2, 41, true)),
                standings());
    }
}
