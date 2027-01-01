package za.co.neroland.nerotrophies.season;

import java.util.List;

/**
 * The fixed lists a crew picks its name and colour from, so that nobody can write anything on a public board. Both are
 * saved by id: append only.
 */
public final class CrewLook {

    /** One crew colour: its id and RGB. */
    public record Colour(String id, int rgb) {
    }

    public static final List<String> NAMES = List.of("comets", "pioneers", "foxes", "ironclads", "lanterns", "ravens",
            "drifters", "wardens", "meteors", "anvils", "sparks", "nomads", "otters", "harbour", "summit", "orbit",
            "thunder", "embers", "glaciers", "beacons", "voyagers", "badgers", "monsoon", "satellites");

    public static final List<Colour> COLOURS = List.of(
            new Colour("red", 0xD6424A), new Colour("orange", 0xE8833A), new Colour("yellow", 0xF2C744),
            new Colour("green", 0x5FB85A), new Colour("teal", 0x3FB8AF), new Colour("blue", 0x4A7FE0),
            new Colour("purple", 0x9460D8), new Colour("pink", 0xE86FA8));

    private CrewLook() {
    }

    public static boolean valid(String name, String colour) {
        return NAMES.contains(name) && COLOURS.stream().anyMatch(c -> c.id().equals(colour));
    }

    public static int rgb(String colour) {
        for (Colour c : COLOURS) {
            if (c.id().equals(colour)) {
                return c.rgb();
            }
        }
        return 0xC8CCD0;
    }

    public static String nameKey(String name) {
        return "crew.nerotrophies." + name;
    }
}
