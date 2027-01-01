package za.co.neroland.nerotrophies.season;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import za.co.neroland.nerotrophies.data.TrophyRecord;
import za.co.neroland.nerotrophies.data.TrophyState;
import za.co.neroland.nerotrophies.network.SeasonBoardPayload;
import za.co.neroland.nerotrophies.network.SeasonPayload;

/** What clients are told about a season. Pure: the state in, payloads out. The one place a name may leave the store. */
public final class SeasonViews {

    /** Lines of the public standings on every board, and of the private list on the screen. */
    public static final int BEST = 3;
    public static final int LISTED = 20;

    private record Scored(UUID player, int points) {
    }

    private SeasonViews() {
    }

    public static SeasonPayload everybody(TrophyState state, long now) {
        SeasonBook book = state.seasons();
        Season s = book.season().orElse(null);
        List<Scored> scored = scored(state, s);
        List<SeasonPayload.Hall> hall = new ArrayList<>();
        for (HallRecord r : book.hall()) {
            if (hall.size() < SeasonPayload.MAX_HALL) {
                hall.add(new SeasonPayload.Hall(r.title(), r.icon(), r.value(), r.season(), r.kind() == HallRecord.Kind.TIME,
                        r.holder().map(h -> hallName(state, h)).orElse(""), r.crew(), r.colour()));
            }
        }
        return new SeasonPayload(s == null ? 0 : s.number(), s == null ? 0L : s.startedAt(), s == null ? 0L : s.endsAt(),
                book.nextAt(), now, scored.size(), standings(state, scored, null, BEST), hall);
    }

    /** One player's own view. */
    public static SeasonBoardPayload own(TrophyState state, UUID player, boolean open, String answer, boolean manage) {
        Season s = state.seasons().season().orElse(null);
        SeasonProgress p = SeasonService.progress(state, player).orElse(null);
        List<SeasonBoardPayload.Row> rows = new ArrayList<>();
        if (s != null) {
            for (int i = 0; i < s.challenges().size(); i++) {
                ChallengeDefinition c = s.challenges().get(i);
                rows.add(new SeasonBoardPayload.Row(c.title(), c.icon(), s.opensAt(i), c.steps(), p == null ? 0L : p.done(s, i),
                        c.daily()));
            }
        }
        Crew crew = p == null || p.crew() == 0 ? null : state.seasons().crew(p.crew()).orElse(null);
        List<SeasonPayload.Standing> members = new ArrayList<>();
        boolean captain = false;
        if (crew != null) {
            List<SeasonService.Member> list = SeasonService.members(state, crew.id());
            captain = !list.isEmpty() && list.get(0).player().equals(player);
            for (SeasonService.Member m : list) {
                boolean you = m.player().equals(player);
                members.add(new SeasonPayload.Standing(members.size() + 1, mateName(state, m.player()), m.points(), you));
            }
        }
        return new SeasonBoardPayload(open, answer, p != null, state.record(player).map(TrophyRecord::hall).orElse(false),
                manage, p == null ? 0 : p.points(s), rows, crew == null ? "" : crew.name(), crew == null ? "" : crew.colour(),
                crew == null ? "" : crew.code(), captain, crew == null ? 0 : SeasonService.crewScore(state, crew.id()), members,
                crews(state, crew), standings(state, scored(state, s), player, LISTED));
    }

    private static List<SeasonBoardPayload.CrewLine> crews(TrophyState state, Crew own) {
        List<SeasonBoardPayload.CrewLine> out = new ArrayList<>();
        for (Crew c : state.seasons().crews()) {
            out.add(new SeasonBoardPayload.CrewLine(c.name(), c.colour(), SeasonService.members(state, c.id()).size(),
                    SeasonService.crewScore(state, c.id()), own != null && own.id() == c.id()));
        }
        out.sort(Comparator.comparingInt(SeasonBoardPayload.CrewLine::score).reversed());
        return out.size() > LISTED ? out.subList(0, LISTED) : out;
    }

    /** Everybody in the season, best first. */
    private static List<Scored> scored(TrophyState state, Season s) {
        List<Scored> out = new ArrayList<>();
        if (s != null) {
            for (TrophyRecord r : state.records()) {
                r.season().filter(p -> p.season() == s.number()).ifPresent(p -> out.add(new Scored(r.id(), p.points(s))));
            }
            out.sort(Comparator.comparingInt(Scored::points).reversed());
        }
        return out;
    }

    /** The first lines, and {@code you} at the end when further down. Equal points share a place. */
    private static List<SeasonPayload.Standing> standings(TrophyState state, List<Scored> scored, UUID you, int lines) {
        List<SeasonPayload.Standing> out = new ArrayList<>();
        int place = 0;
        for (int i = 0; i < scored.size(); i++) {
            Scored e = scored.get(i);
            if (i == 0 || e.points() != scored.get(i - 1).points()) {
                place = i + 1;
            }
            boolean own = e.player().equals(you);
            if (i < lines || own) {
                out.add(new SeasonPayload.Standing(place, hallName(state, e.player()), e.points(), own));
            }
        }
        return out;
    }

    /** The name of a player who wants to be in the hall, else empty. */
    static String hallName(TrophyState state, UUID player) {
        return state.record(player).filter(TrophyRecord::hall).flatMap(TrophyRecord::name).orElse("");
    }

    /** What crew mates see: also the name of somebody who shows it on their trophies. */
    private static String mateName(TrophyState state, UUID player) {
        Optional<TrophyRecord> r = state.record(player).filter(x -> x.hall() || x.showName());
        return r.flatMap(TrophyRecord::name).orElse("");
    }
}
