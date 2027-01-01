package za.co.neroland.nerotrophies.client.render;

import java.util.Locale;

import net.minecraft.network.chat.Component;

import za.co.neroland.nerotrophies.network.SeasonPayload;
import za.co.neroland.nerotrophies.season.CrewLook;

/** The words of a Trophy Season that the blocks and the screen share. Client only. */
public final class SeasonText {

    private static final long MINUTE = 60_000L;
    private static final long HOUR = 60L * MINUTE;
    private static final long DAY = 24L * HOUR;

    private SeasonText() {
    }

    /** "12 days", "5 hours" or "3 minutes"; never less than one minute. */
    public static String left(long millis) {
        if (millis >= 2 * DAY) {
            return count("days", millis / DAY);
        }
        if (millis >= 2 * HOUR) {
            return count("hours", millis / HOUR);
        }
        return count("minutes", Math.max(1L, millis / MINUTE));
    }

    private static String count(String unit, long n) {
        return Component.translatable("screen.nerotrophies.season." + unit + (n == 1 ? ".one" : ""), n).getString();
    }

    /** A player's name, or "Anonymous" for one who has the hall switch off. */
    public static String name(String name) {
        return name.isEmpty() ? Component.translatable("screen.nerotrophies.season.anonymous").getString() : name;
    }

    public static String value(SeasonPayload.Hall r) {
        return r.time() ? time(r.value()) : String.format(Locale.ROOT, "%,d", r.value());
    }

    /** Ticks as minutes, seconds and hundredths: {@code 2:07.35}. */
    public static String time(long ticks) {
        long hundredths = ticks * 5L;
        return String.format(Locale.ROOT, "%d:%02d.%02d", hundredths / 6000L, hundredths / 100L % 60L, hundredths % 100L);
    }

    public static String holder(SeasonPayload.Hall r) {
        return r.crew().isEmpty() ? name(r.name())
                : Component.translatable(CrewLook.nameKey(r.crew())).getString();
    }

    public static int holderColour(SeasonPayload.Hall r) {
        return r.crew().isEmpty() ? TrophyColours.TEXT_2 : crewColour(r.colour());
    }

    public static int crewColour(String colour) {
        return 0xFF000000 | CrewLook.rgb(colour);
    }
}
