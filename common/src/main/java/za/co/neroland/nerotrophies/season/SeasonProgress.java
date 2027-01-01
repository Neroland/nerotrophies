package za.co.neroland.nerotrophies.season;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What one player who joined has done in the running season. Deleted when the season ends. Mutable; changed only through
 * {@link SeasonService}, on the server thread.
 */
public final class SeasonProgress {

    /** One challenge's count: the total, the part of today's limit used, and the last statistic seen. */
    static final class Count {
        /** Nothing seen yet: the next look at the statistic only sets the starting point. */
        static final long UNSEEN = -1L;

        long units;
        int day;
        long today;
        long seen;

        Count(long units, int day, long today, long seen) {
            this.units = units;
            this.day = day;
            this.today = today;
            this.seen = seen;
        }

        static final Codec<Count> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("units").forGetter(c -> c.units),
                Codec.INT.optionalFieldOf("day", 0).forGetter(c -> c.day),
                Codec.LONG.optionalFieldOf("today", 0L).forGetter(c -> c.today),
                Codec.LONG.optionalFieldOf("seen", UNSEEN).forGetter(c -> c.seen)).apply(i, Count::new));
    }

    private final int season;
    private final List<Count> counts;
    int crew;
    /** Points already earned on joining the crew: they do not count for it. */
    int crewBase;
    long crewSince;

    private SeasonProgress(int season, List<Count> counts, int crew, int crewBase, long crewSince) {
        this.season = season;
        this.counts = new ArrayList<>(counts);
        this.crew = crew;
        this.crewBase = crewBase;
        this.crewSince = crewSince;
    }

    static SeasonProgress start(Season season) {
        return new SeasonProgress(season.number(), List.of(), 0, 0, 0L);
    }

    public static final Codec<SeasonProgress> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("season").forGetter(p -> p.season),
            Count.CODEC.listOf().optionalFieldOf("counts", List.of()).forGetter(p -> p.counts),
            Codec.INT.optionalFieldOf("crew", 0).forGetter(p -> p.crew),
            Codec.INT.optionalFieldOf("crew_base", 0).forGetter(p -> p.crewBase),
            Codec.LONG.optionalFieldOf("crew_since", 0L).forGetter(p -> p.crewSince))
            .apply(i, SeasonProgress::new));

    public int season() {
        return season;
    }

    /** The crew's id, 0 for none. */
    public int crew() {
        return crew;
    }

    Count count(int index) {
        while (counts.size() <= index && counts.size() < SeasonRules.CHALLENGES) {
            counts.add(new Count(0L, 0, 0L, Count.UNSEEN));
        }
        return counts.get(index);
    }

    /** How often the challenge at {@code index} has been done, in the units of its steps. */
    public long done(Season s, int index) {
        return index < counts.size() ? counts.get(index).units / s.challenges().get(index).per() : 0L;
    }

    public int points(Season s) {
        int points = 0;
        for (int i = 0; i < s.challenges().size(); i++) {
            points += s.challenges().get(i).stepsReached(done(s, i));
        }
        return points;
    }

    /** Points earned for the crew the player is in. */
    public int crewPoints(Season s) {
        return crew == 0 ? 0 : Math.max(0, points(s) - crewBase);
    }

    /** Everything held here, for the player's own export. Names nobody: the crew by its name and colour only. */
    public JsonObject export(SeasonBook book) {
        JsonObject out = new JsonObject();
        out.addProperty("number", season);
        Season s = book.season().filter(x -> x.number() == season).orElse(null);
        if (s != null) {
            out.addProperty("points", points(s));
        }
        JsonArray rows = new JsonArray();
        for (int i = 0; i < counts.size(); i++) {
            Count c = counts.get(i);
            JsonObject row = new JsonObject();
            if (s != null && i < s.challenges().size()) {
                row.addProperty("challenge", s.challenges().get(i).id().toString());
                row.addProperty("done", done(s, i));
            }
            row.addProperty("counted", c.units);
            row.addProperty("counted_on_last_day", c.today);
            row.addProperty("last_day", c.day);
            if (c.seen != Count.UNSEEN) {
                row.addProperty("statistic_when_last_looked", c.seen);
            }
            rows.add(row);
        }
        out.add("challenges", rows);
        book.crew(crew).ifPresent(c -> {
            JsonObject row = new JsonObject();
            row.addProperty("name", c.name());
            row.addProperty("colour", c.colour());
            row.addProperty("joined_at", crewSince);
            row.addProperty("points_before_joining", crewBase);
            out.add("crew", row);
        });
        return out;
    }
}
