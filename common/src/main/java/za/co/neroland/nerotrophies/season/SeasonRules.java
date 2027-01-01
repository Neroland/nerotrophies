package za.co.neroland.nerotrophies.season;

import java.util.List;

/** The sums of a Trophy Season: points, medals, when challenges open. Pure. */
public final class SeasonRules {

    public static final long DAY_MILLIS = 86_400_000L;

    /** Challenges in a season; fewer when a server has fewer to draw from. */
    public static final int CHALLENGES = 12;
    /** A season opens its challenges in this many groups, evenly over its length. */
    public static final int OPENINGS = 4;
    public static final int PER_OPENING = CHALLENGES / OPENINGS;
    /** Points a finished challenge is worth in total (one a step). */
    public static final int STEPS = 3;

    public static final int DEFAULT_DAYS = 28;
    public static final int MIN_DAYS = 7;
    public static final int MAX_DAYS = 90;
    /** Between the end of a season and the start of the next. */
    public static final long PAUSE_MILLIS = 7 * DAY_MILLIS;

    public static final int CREW_MIN = 2;
    public static final int CREW_MAX = 6;
    /** How many members' points make up a crew's score. */
    public static final int CREW_COUNTED = 3;

    private SeasonRules() {
    }

    /** Steps reached (0 to 3) with {@code count}. */
    public static int steps(int[] thresholds, long count) {
        int reached = 0;
        for (int t : thresholds) {
            if (count >= t) {
                reached++;
            }
        }
        return reached;
    }

    /**
     * The medal {@code points} are worth, or null. The limits are for a full season of twelve challenges; a season
     * with fewer needs the same share of what can be earned.
     */
    public static Medal medal(int points, int challenges) {
        Medal best = null;
        for (Medal m : Medal.values()) {
            if (points >= needed(m, challenges)) {
                best = m;
            }
        }
        return best;
    }

    /** The points {@code medal} needs in a season of {@code challenges}. */
    public static int needed(Medal medal, int challenges) {
        int n = Math.max(1, Math.min(CHALLENGES, challenges));
        return Math.max(1, (medal.points() * n + CHALLENGES - 1) / CHALLENGES);
    }

    /** When the challenge at {@code index} opens. */
    public static long opensAt(long startedAt, int days, int index) {
        int group = Math.max(0, Math.min(OPENINGS - 1, index / PER_OPENING));
        return startedAt + group * (days * DAY_MILLIS / OPENINGS);
    }

    public static long endsAt(long startedAt, int days) {
        return startedAt + days * DAY_MILLIS;
    }

    /** The day (UTC) a daily limit belongs to. */
    public static int day(long now) {
        return (int) Math.floorDiv(now, DAY_MILLIS);
    }

    /** A crew's score: the sum of its best members' points. */
    public static int crewScore(List<Integer> memberPoints) {
        return memberPoints.stream().sorted((a, b) -> b - a).limit(CREW_COUNTED).mapToInt(Integer::intValue).sum();
    }
}
