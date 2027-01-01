package za.co.neroland.nerotrophies.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.trophy.TrophyDefinitions;

import za.co.neroland.nerotrophies.TestDefs;
import za.co.neroland.nerotrophies.data.TrophyExport;
import za.co.neroland.nerotrophies.data.TrophyState;
import za.co.neroland.nerotrophies.season.SeasonService.CrewAnswer;

/** Seasons, crews and the hall of records, from the first deed to the medals. */
class SeasonServiceTest {

    private static final long T0 = 20_000L * SeasonRules.DAY_MILLIS;
    private static final UUID A = new UUID(0L, 0xaL);
    private static final UUID B = new UUID(0L, 0xbL);
    private static final UUID C = new UUID(0L, 0xcL);

    private final TrophyState state = new TrophyState();
    private final Random random = new Random(7L);
    private long token = 1_000L;

    private static Identifier deed(int i) {
        return TestDefs.id("deed_" + i);
    }

    /** Fourteen challenges: done 1, 3 or 10 times, no more than four times a day. */
    private static List<ChallengeDefinition> pool() {
        List<ChallengeDefinition> out = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            out.add(new ChallengeDefinition(TestDefs.id("c" + i), "season.test", TestDefs.id("icon"), List.of(),
                    Optional.of(deed(i)), Optional.empty(), List.of(), 1, List.of(1, 3, 10), 4));
        }
        return out;
    }

    private Season start() {
        return SeasonService.start(state, pool(), 28, T0, random).orElseThrow();
    }

    private List<SeasonService.Result> end() {
        return SeasonService.end(state, T0 + 28 * SeasonRules.DAY_MILLIS, 0L, () -> token++);
    }

    private static Identifier deedOf(Season s, int index) {
        return s.challenges().get(index).deed().orElseThrow();
    }

    /** Does the first {@code challenges} challenges to the gold step, over enough days. */
    private void gold(Season s, UUID player, int challenges) {
        long late = T0 + 22 * SeasonRules.DAY_MILLIS;
        for (int day = 0; day < 3; day++) {
            for (int i = 0; i < challenges; i++) {
                SeasonService.deed(state, player, deedOf(s, i), 4, late + day * SeasonRules.DAY_MILLIS);
            }
        }
    }

    @Test
    void aSeasonHasTwelveChallengesAndTheNextOneBringsOthersFirst() {
        Season first = start();
        assertEquals(SeasonRules.CHALLENGES, first.challenges().size());
        assertTrue(SeasonService.start(state, pool(), 28, T0, random).isEmpty(), "one at a time");
        end();
        Season second = start();
        assertEquals(2, second.number());
        List<ChallengeDefinition> fresh = new ArrayList<>(pool());
        fresh.removeAll(first.challenges());
        assertTrue(second.challenges().containsAll(fresh));
    }

    @Test
    void nothingCountsBeforeJoiningOrBeforeAChallengeOpens() {
        Season s = start();
        assertTrue(SeasonService.deed(state, A, deedOf(s, 0), 1, T0).isEmpty());
        assertFalse(state.hasRecord(A), "nothing is stored about somebody who never joined");
        assertTrue(SeasonService.join(state, A));
        assertFalse(SeasonService.join(state, A));
        assertEquals(List.of(new SeasonService.Step(0, 1)), SeasonService.deed(state, A, deedOf(s, 0), 1, T0));
        assertTrue(SeasonService.deed(state, A, deedOf(s, 3), 1, T0).isEmpty(), "opens in the second week");
        assertFalse(SeasonService.deed(state, A, deedOf(s, 3), 1, T0 + 7 * SeasonRules.DAY_MILLIS).isEmpty());
    }

    @Test
    void theDailyLimitHoldsAndLiftsTheNextDay() {
        Season s = start();
        SeasonService.join(state, A);
        SeasonService.deed(state, A, deedOf(s, 0), 1_000_000, T0);
        SeasonProgress p = SeasonService.progress(state, A).orElseThrow();
        assertEquals(4, p.done(s, 0));
        SeasonService.deed(state, A, deedOf(s, 0), 50, T0 + SeasonRules.DAY_MILLIS);
        assertEquals(8, p.done(s, 0));
    }

    @Test
    void aStatisticCountsOnlyWhatItGrowsByAndNotInCreative() {
        Season s = start();
        SeasonService.join(state, A);
        SeasonProgress p = SeasonService.progress(state, A).orElseThrow();
        SeasonService.statistic(state, A, 0, 500, true, T0);
        assertEquals(0, p.done(s, 0), "what happened before is not counted");
        SeasonService.statistic(state, A, 0, 502, true, T0);
        assertEquals(2, p.done(s, 0));
        SeasonService.statistic(state, A, 0, 600, false, T0);
        SeasonService.statistic(state, A, 0, 601, true, T0);
        assertEquals(3, p.done(s, 0));
        SeasonService.statistic(state, A, 0, 10, true, T0);
        assertEquals(3, p.done(s, 0), "a reset statistic takes nothing away");
    }

    @Test
    void theEndGivesMedalsAndDeletesEveryCount() {
        Season s = start();
        SeasonService.join(state, A);
        SeasonService.join(state, B);
        gold(s, A, 10);
        gold(s, B, 3);
        end();
        assertTrue(state.record(A).orElseThrow().has(SeasonAwards.medalId(1, Medal.GOLD)));
        assertTrue(state.record(B).orElseThrow().has(SeasonAwards.medalId(1, Medal.BRONZE)));
        assertEquals(2, state.record(A).orElseThrow().earnedEntries().size(), "medal and trim");
        assertEquals(1, state.record(B).orElseThrow().earnedEntries().size(), "no trim for bronze");
        assertTrue(state.record(A).orElseThrow().season().isEmpty());
        assertTrue(state.seasons().season().isEmpty());
        assertTrue(state.seasons().crews().isEmpty());
        assertTrue(state.seasons().hall().isEmpty(), "nobody turned the hall on");
    }

    @Test
    void aCrewCountsOnlyWhatIsEarnedInItAndTheBestCrewWinsTheCup() {
        Season s = start();
        for (UUID u : List.of(A, B, C)) {
            SeasonService.join(state, u);
        }
        gold(s, A, 2);
        assertEquals(CrewAnswer.OK, SeasonService.createCrew(state, A, CrewLook.NAMES.get(0), "red", T0, random));
        assertEquals(CrewAnswer.TAKEN, SeasonService.createCrew(state, B, CrewLook.NAMES.get(0), "red", T0, random));
        Crew crew = state.seasons().crews().get(0);
        assertEquals(CrewAnswer.UNKNOWN_CODE, SeasonService.joinCrew(state, B, "??", T0));
        assertEquals(CrewAnswer.OK, SeasonService.joinCrew(state, B, crew.code(), T0));
        assertEquals(CrewAnswer.OK, SeasonService.joinCrew(state, C, crew.code(), T0));
        assertEquals(0, SeasonService.crewScore(state, crew.id()));
        assertEquals(CrewAnswer.NOT_CAPTAIN, SeasonService.removeMember(state, B, 2));
        gold(s, B, 2);
        SeasonService.deed(state, A, deedOf(s, 5), 1, T0 + 22 * SeasonRules.DAY_MILLIS);
        assertEquals(7, SeasonService.crewScore(state, crew.id()));
        end();
        Identifier cup = SeasonAwards.cupId(1, "red", CrewLook.NAMES.get(0));
        assertTrue(state.record(A).orElseThrow().has(cup));
        assertTrue(state.record(B).orElseThrow().has(cup));
        assertFalse(state.hasRecord(C), "scored nothing, so nothing is kept");
    }

    @Test
    void theHallNamesOnlyWhoWantsItAndForgetsAtOnce() {
        Season s = start();
        SeasonService.join(state, A);
        SeasonService.join(state, B);
        TimeRecordDefinition time = new TimeRecordDefinition(TestDefs.id("run"), "x", TestDefs.id("icon"), List.of(), deed(0));
        assertFalse(SeasonService.time(state, A, time, 100));
        state.setHall(B, true);
        assertTrue(SeasonService.time(state, B, time, 200));
        assertFalse(SeasonService.time(state, B, time, 200), "a tie is no record");
        assertTrue(SeasonService.time(state, B, time, 150));
        gold(s, A, 10);
        gold(s, B, 4);
        end();
        assertFalse(state.seasons().mentions(A));
        HallRecord points = state.seasons().record(HallRecord.Kind.POINTS, SeasonService.RECORD_POINTS).orElseThrow();
        assertEquals(12, points.value());
        assertEquals(Optional.of(B), points.holder());
        assertTrue(state.seasons().record(HallRecord.Kind.GOLD, SeasonService.RECORD_GOLD).isEmpty(), "none is no record");
        state.setHall(B, false);
        assertFalse(state.seasons().mentions(B));
    }

    @Test
    void erasureLeavesNoSeasonCrewOrRecordBehind() {
        Season s = start();
        SeasonService.join(state, A);
        SeasonService.join(state, B);
        SeasonService.createCrew(state, A, CrewLook.NAMES.get(1), "blue", T0, random);
        state.setHall(A, true);
        SeasonService.time(state, A, new TimeRecordDefinition(TestDefs.id("run"), "x", TestDefs.id("icon"), List.of(), deed(0)), 50);
        gold(s, A, 1);
        state.erase(A);
        assertFalse(state.hasRecord(A));
        assertFalse(state.seasons().mentions(A));
        assertTrue(state.seasons().crews().isEmpty());
        assertTrue(SeasonService.progress(state, B).isPresent());
    }

    @Test
    void savingKeepsEverythingAndTheExportShowsOnlyTheAskersPart() {
        Season s = start();
        SeasonService.join(state, A);
        SeasonService.join(state, B);
        SeasonService.createCrew(state, A, CrewLook.NAMES.get(1), "blue", T0, random);
        SeasonService.joinCrew(state, B, state.seasons().crews().get(0).code(), T0);
        state.setHall(A, true);
        SeasonService.time(state, A, new TimeRecordDefinition(TestDefs.id("run"), "x", TestDefs.id("icon"), List.of(), deed(0)), 50);
        SeasonService.deed(state, A, deedOf(s, 0), 3, T0);
        var saved = TrophyState.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        TrophyState back = TrophyState.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(s, back.seasons().season().orElseThrow());
        assertEquals(3, SeasonService.progress(back, A).orElseThrow().done(s, 0));
        assertEquals(2, SeasonService.members(back, 1).size());

        TrophyDefinitions.Snapshot defs = TestDefs.snapshot(List.of(), List.of(), 1L);
        JsonObject mine = TrophyExport.toJson(back, A, defs);
        assertTrue(mine.get("hall_of_records").getAsBoolean());
        assertEquals(1, mine.getAsJsonArray("records_held").size());
        JsonObject season = mine.getAsJsonObject("trophy_season");
        assertEquals(2, season.get("points").getAsInt());
        assertEquals("blue", season.getAsJsonObject("crew").get("colour").getAsString());
        assertFalse(mine.toString().contains(B.toString()));
        assertEquals(0, TrophyExport.toJson(back, B, defs).getAsJsonArray("records_held").size());
    }
}
