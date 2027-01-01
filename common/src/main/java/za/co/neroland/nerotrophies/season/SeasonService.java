package za.co.neroland.nerotrophies.season;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.LongSupplier;
import java.util.random.RandomGenerator;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrophies.data.TrophyRecord;
import za.co.neroland.nerotrophies.data.TrophyState;
import za.co.neroland.nerotrophies.registry.TrophyIds;

/**
 * Everything that changes a season, on the store alone: no level, no player object, no clock of its own. The server side
 * around it is {@link SeasonEngine}. Server thread only.
 */
public final class SeasonService {

    public static final Identifier RECORD_POINTS = TrophyIds.id("points");
    public static final Identifier RECORD_CREW = TrophyIds.id("crew_points");
    public static final Identifier RECORD_GOLD = TrophyIds.id("gold_medals");

    /** A step a player just reached. */
    public record Step(int challenge, int step) {
    }

    /** What a season's end gave one player; {@code medal} and {@code trim} may be null. */
    public record Result(UUID player, int points, Medal medal, String trim, boolean cup) {
    }

    /** A member of a crew, longest-serving first; the first one is the captain. */
    public record Member(UUID player, int points) {
    }

    /** Why a crew request was refused; {@code OK} for done. */
    public enum CrewAnswer {
        OK, NO_SEASON, NOT_JOINED, IN_A_CREW, NO_CREW, TAKEN, UNKNOWN_CODE, FULL, NOT_CAPTAIN
    }

    private SeasonService() {
    }

    // ---- start -------------------------------------------------------------------------------------------------

    /**
     * Picks a season's challenges: one from each mod in turn, so that no mod fills the season, and those of the season
     * before only when there is nothing else.
     */
    static List<ChallengeDefinition> draw(List<ChallengeDefinition> pool, List<Identifier> previous, RandomGenerator random) {
        List<ChallengeDefinition> out = new ArrayList<>();
        Set<Identifier> last = new HashSet<>(previous);
        for (boolean repeats : new boolean[] {false, true}) {
            Map<String, List<ChallengeDefinition>> byMod = new LinkedHashMap<>();
            List<ChallengeDefinition> shuffled = new ArrayList<>(pool);
            shuffled.sort(Comparator.comparing(c -> c.id().toString()));
            for (int i = shuffled.size() - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                ChallengeDefinition c = shuffled.get(i);
                shuffled.set(i, shuffled.get(j));
                shuffled.set(j, c);
            }
            for (ChallengeDefinition c : shuffled) {
                if (last.contains(c.id()) == repeats) {
                    byMod.computeIfAbsent(c.mod(), m -> new ArrayList<>()).add(c);
                }
            }
            for (int round = 0; out.size() < SeasonRules.CHALLENGES && !byMod.isEmpty(); round++) {
                int r = round;
                byMod.values().removeIf(l -> l.size() <= r);
                for (List<ChallengeDefinition> l : byMod.values()) {
                    if (out.size() < SeasonRules.CHALLENGES) {
                        out.add(l.get(r));
                    }
                }
            }
        }
        return out;
    }

    /** Starts the next season. Empty when one is running or there is nothing to do in it. */
    public static Optional<Season> start(TrophyState state, List<ChallengeDefinition> pool, int days, long now,
            RandomGenerator random) {
        SeasonBook book = state.seasons();
        List<ChallengeDefinition> drawn = book.season == null ? draw(pool, book.previous, random) : List.of();
        if (drawn.isEmpty()) {
            return Optional.empty();
        }
        book.season = new Season(book.lastNumber + 1, now,
                Math.max(SeasonRules.MIN_DAYS, Math.min(SeasonRules.MAX_DAYS, days)), drawn);
        book.lastNumber++;
        book.nextAt = 0L;
        book.previous = drawn.stream().map(ChallengeDefinition::id).toList();
        book.crews.clear();
        state.setDirty();
        return book.season();
    }

    // ---- taking part -------------------------------------------------------------------------------------------

    /** The player's progress in the running season, if they joined it. */
    public static Optional<SeasonProgress> progress(TrophyState state, UUID player) {
        Season s = state.seasons().season;
        return s == null ? Optional.empty()
                : state.record(player).flatMap(TrophyRecord::season).filter(p -> p.season() == s.number());
    }

    /** Joins the running season; only what happens from now on counts. */
    public static boolean join(TrophyState state, UUID player) {
        Season s = state.seasons().season;
        if (s == null || progress(state, player).isPresent()) {
            return false;
        }
        state.setSeason(player, SeasonProgress.start(s));
        return true;
    }

    /** Leaves the season: everything counted so far is deleted. */
    public static boolean leave(TrophyState state, UUID player) {
        if (progress(state, player).isEmpty()) {
            return false;
        }
        state.setSeason(player, null);
        dropEmptyCrews(state);
        return true;
    }

    /** Counts a reported deed. Returns the steps it reached. */
    public static List<Step> deed(TrophyState state, UUID player, Identifier deed, long amount, long now) {
        Optional<SeasonProgress> p = progress(state, player);
        if (p.isEmpty() || amount <= 0) {
            return List.of();
        }
        Season s = state.seasons().season;
        List<Step> steps = new ArrayList<>();
        for (int i = 0; i < s.challenges().size() && s.open(i, now); i++) {
            if (s.challenges().get(i).deed().filter(deed::equals).isPresent()) {
                add(state, s, p.get(), i, amount, now).ifPresent(steps::add);
            }
        }
        return steps;
    }

    /**
     * Looks at a statistic's value. The first look only remembers it. With {@code counting} false (creative mode) the
     * value is remembered and nothing counts.
     */
    public static Optional<Step> statistic(TrophyState state, UUID player, int index, long value, boolean counting, long now) {
        Season s = state.seasons().season;
        SeasonProgress p = progress(state, player).orElse(null);
        if (p == null || index >= s.challenges().size() || !s.open(index, now) || value < 0) {
            return Optional.empty();
        }
        SeasonProgress.Count c = p.count(index);
        long before = c.seen;
        if (before == value) {
            return Optional.empty();
        }
        c.seen = value;
        state.setDirty();
        return counting && before != SeasonProgress.Count.UNSEEN && value > before
                ? add(state, s, p, index, value - before, now) : Optional.empty();
    }

    private static Optional<Step> add(TrophyState state, Season s, SeasonProgress p, int index, long amount, long now) {
        ChallengeDefinition def = s.challenges().get(index);
        SeasonProgress.Count c = p.count(index);
        int day = SeasonRules.day(now);
        if (c.day != day) {
            c.day = day;
            c.today = 0L;
        }
        long units = amount;
        if (def.daily() > 0) {
            units = Math.min(units, (long) def.daily() * def.per() - c.today);
        }
        if (units <= 0) {
            return Optional.empty();
        }
        int before = def.stepsReached(c.units / def.per());
        c.today += units;
        c.units = Math.min(Long.MAX_VALUE / 4, c.units + units);
        state.setDirty();
        int after = def.stepsReached(c.units / def.per());
        return after > before ? Optional.of(new Step(index, after)) : Optional.empty();
    }

    /** Enters a timed deed into the hall, if the player joined the season, wants to be in the hall and was faster. */
    public static boolean time(TrophyState state, UUID player, TimeRecordDefinition def, long ticks) {
        Season s = state.seasons().season;
        if (ticks <= 0 || progress(state, player).isEmpty() || !inHall(state, player)) {
            return false;
        }
        boolean entered = state.seasons().enter(new HallRecord(HallRecord.Kind.TIME, def.id(), def.title(), def.icon(),
                ticks, s.number(), Optional.of(player), "", ""));
        if (entered) {
            state.setDirty();
        }
        return entered;
    }

    private static boolean inHall(TrophyState state, UUID player) {
        return state.record(player).map(TrophyRecord::hall).orElse(false);
    }

    // ---- crews -------------------------------------------------------------------------------------------------

    /** The crew's members, longest-serving first. */
    public static List<Member> members(TrophyState state, int crew) {
        Season s = state.seasons().season;
        if (s == null || crew == 0) {
            return List.of();
        }
        record Row(UUID id, SeasonProgress p) {
        }
        List<Row> rows = new ArrayList<>();
        for (TrophyRecord r : state.records()) {
            r.season().filter(p -> p.season() == s.number() && p.crew == crew).ifPresent(p -> rows.add(new Row(r.id(), p)));
        }
        rows.sort(Comparator.<Row>comparingLong(r -> r.p().crewSince).thenComparing(Row::id));
        return rows.stream().map(r -> new Member(r.id(), r.p().crewPoints(s))).toList();
    }

    public static int crewScore(TrophyState state, int crew) {
        return SeasonRules.crewScore(members(state, crew).stream().map(Member::points).toList());
    }

    public static CrewAnswer createCrew(TrophyState state, UUID player, String name, String colour, long now,
            RandomGenerator random) {
        CrewAnswer free = free(state, player);
        if (free != CrewAnswer.OK) {
            return free;
        }
        SeasonBook book = state.seasons();
        if (!CrewLook.valid(name, colour)
                || book.crews.values().stream().anyMatch(c -> c.name().equals(name) && c.colour().equals(colour))) {
            return CrewAnswer.TAKEN;
        }
        String code;
        do {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < Crew.CODE_LENGTH; i++) {
                b.append(Crew.CODE_ALPHABET.charAt(random.nextInt(Crew.CODE_ALPHABET.length())));
            }
            code = b.toString();
        } while (byCode(book, code).isPresent());
        Crew crew = new Crew(++book.lastCrew, name, colour, code);
        book.crews.put(crew.id(), crew);
        enter(state, player, crew, now);
        return CrewAnswer.OK;
    }

    public static CrewAnswer joinCrew(TrophyState state, UUID player, String code, long now) {
        CrewAnswer free = free(state, player);
        if (free != CrewAnswer.OK) {
            return free;
        }
        Optional<Crew> crew = byCode(state.seasons(), code);
        if (crew.isEmpty()) {
            return CrewAnswer.UNKNOWN_CODE;
        }
        if (members(state, crew.get().id()).size() >= SeasonRules.CREW_MAX) {
            return CrewAnswer.FULL;
        }
        enter(state, player, crew.get(), now);
        return CrewAnswer.OK;
    }

    public static CrewAnswer leaveCrew(TrophyState state, UUID player) {
        SeasonProgress p = progress(state, player).orElse(null);
        if (p == null || p.crew == 0) {
            return CrewAnswer.NO_CREW;
        }
        p.crew = 0;
        p.crewBase = 0;
        p.crewSince = 0L;
        state.setDirty();
        dropEmptyCrews(state);
        return CrewAnswer.OK;
    }

    /** The captain takes the member at {@code index} of {@link #members} out of the crew. */
    public static CrewAnswer removeMember(TrophyState state, UUID captain, int index) {
        int crew = progress(state, captain).map(SeasonProgress::crew).orElse(0);
        List<Member> members = members(state, crew);
        if (members.isEmpty()) {
            return CrewAnswer.NO_CREW;
        }
        if (!members.get(0).player().equals(captain) || index < 1 || index >= members.size()) {
            return CrewAnswer.NOT_CAPTAIN;
        }
        return leaveCrew(state, members.get(index).player());
    }

    private static CrewAnswer free(TrophyState state, UUID player) {
        if (state.seasons().season == null) {
            return CrewAnswer.NO_SEASON;
        }
        return progress(state, player).map(p -> p.crew == 0 ? CrewAnswer.OK : CrewAnswer.IN_A_CREW)
                .orElse(CrewAnswer.NOT_JOINED);
    }

    private static void enter(TrophyState state, UUID player, Crew crew, long now) {
        SeasonProgress p = progress(state, player).orElseThrow();
        p.crew = crew.id();
        p.crewBase = p.points(state.seasons().season);
        p.crewSince = now;
        state.setDirty();
    }

    private static Optional<Crew> byCode(SeasonBook book, String code) {
        return book.crews.values().stream().filter(c -> c.code().equalsIgnoreCase(code)).findFirst();
    }

    /** Forgets crews nobody is in any more. */
    public static void dropEmptyCrews(TrophyState state) {
        SeasonBook book = state.seasons();
        if (book.crews.isEmpty()) {
            return;
        }
        Set<Integer> used = new HashSet<>();
        state.records().forEach(r -> r.season().ifPresent(p -> used.add(p.crew)));
        if (book.crews.keySet().retainAll(used)) {
            state.setDirty();
        }
    }

    // ---- end ---------------------------------------------------------------------------------------------------

    /**
     * Ends the running season: medals, trims, Crew Cups and records are given, then every count and every crew is
     * deleted.
     *
     * @param token mints a claim token
     * @param next  when the next season starts by itself, 0 for never
     */
    public static List<Result> end(TrophyState state, long now, long next, LongSupplier token) {
        SeasonBook book = state.seasons();
        Season s = book.season;
        if (s == null) {
            return List.of();
        }
        Map<UUID, Crew> cups = winners(state, s);
        List<Result> results = new ArrayList<>();
        for (TrophyRecord r : List.copyOf(state.records())) {
            SeasonProgress p = r.season().filter(x -> x.season() == s.number()).orElse(null);
            if (p == null) {
                continue;
            }
            int points = p.points(s);
            Medal medal = SeasonRules.medal(points, s.challenges().size());
            if (medal != null) {
                state.award(r.id(), SeasonAwards.medalId(s.number(), medal), now, token.getAsLong());
            }
            String trim = medal != null && medal != Medal.BRONZE ? nextTrim(r, s.number()) : null;
            if (trim != null) {
                state.award(r.id(), TrophyIds.trimId(trim), now, 0L);
            }
            Crew crew = cups.get(r.id());
            if (crew != null) {
                state.award(r.id(), SeasonAwards.cupId(s.number(), crew.colour(), crew.name()), now, token.getAsLong());
            }
            if (r.hall()) {
                records(book, r, p, s, points);
            }
            results.add(new Result(r.id(), points, medal, trim, crew != null));
        }
        for (Crew c : book.crews.values()) {
            if (members(state, c.id()).size() >= SeasonRules.CREW_MIN) {
                book.enter(new HallRecord(HallRecord.Kind.CREW, RECORD_CREW, "record.nerotrophies.crew_points",
                        TrophyIds.id(TrophyIds.CREW_CUP + "_" + c.colour()), crewScore(state, c.id()), s.number(), Optional.empty(), c.name(),
                        c.colour()));
            }
        }
        book.season = null;
        book.nextAt = next;
        book.crews.clear();
        state.clearSeasons();
        state.setDirty();
        return results;
    }

    /** Everybody who scored in a crew with the best score, with their crew. A crew needs two who scored. */
    private static Map<UUID, Crew> winners(TrophyState state, Season s) {
        int best = 0;
        Map<UUID, Crew> out = new LinkedHashMap<>();
        for (Crew c : state.seasons().crews.values()) {
            List<Member> scored = members(state, c.id()).stream().filter(m -> m.points() > 0).toList();
            int score = SeasonRules.crewScore(scored.stream().map(Member::points).toList());
            if (scored.size() < SeasonRules.CREW_MIN || score < best) {
                continue;
            }
            if (score > best) {
                out.clear();
                best = score;
            }
            scored.forEach(m -> out.put(m.player(), c));
        }
        return out;
    }

    /** The season trim to give: this season's, or the next one the player has not got yet. */
    private static String nextTrim(TrophyRecord r, int number) {
        List<String> trims = TrophyIds.SEASON_TRIMS;
        for (int i = 0; i < trims.size(); i++) {
            String trim = trims.get(Math.floorMod(number - 1 + i, trims.size()));
            if (!r.has(TrophyIds.trimId(trim))) {
                return trim;
            }
        }
        return null;
    }

    private static void records(SeasonBook book, TrophyRecord r, SeasonProgress p, Season s, int points) {
        Optional<UUID> who = Optional.of(r.id());
        book.enter(new HallRecord(HallRecord.Kind.POINTS, RECORD_POINTS, "record.nerotrophies.points",
                TrophyIds.id(TrophyIds.SEASON_BOARD), points, s.number(), who, "", ""));
        long gold = r.earnedEntries().stream().filter(e -> SeasonAwards.parse(e.trophy())
                .filter(a -> a.medal() == Medal.GOLD).isPresent()).count();
        book.enter(new HallRecord(HallRecord.Kind.GOLD, RECORD_GOLD, "record.nerotrophies.gold_medals",
                TrophyIds.id(TrophyIds.GOLD_MEDAL), gold, s.number(), who, "", ""));
        for (int i = 0; i < s.challenges().size(); i++) {
            ChallengeDefinition c = s.challenges().get(i);
            book.enter(new HallRecord(HallRecord.Kind.BEST, c.id(), c.title(), c.icon(), p.done(s, i), s.number(), who, "", ""));
        }
    }

    /** Takes a record out of the hall (a server owner's correction). */
    public static boolean removeRecord(TrophyState state, HallRecord.Kind kind, Identifier key) {
        boolean removed = state.seasons().remove(kind, key);
        if (removed) {
            state.setDirty();
        }
        return removed;
    }

    /** Stops the next season from starting by itself. */
    public static void cancelNext(TrophyState state) {
        state.seasons().nextAt = 0L;
        state.setDirty();
    }
}
