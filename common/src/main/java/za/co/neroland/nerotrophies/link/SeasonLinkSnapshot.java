package za.co.neroland.nerotrophies.link;

import java.util.List;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import za.co.neroland.nerotrophies.data.TrophyState;
import za.co.neroland.nerotrophies.season.ChallengeDefinition;
import za.co.neroland.nerotrophies.season.Crew;
import za.co.neroland.nerotrophies.season.CrewLook;
import za.co.neroland.nerotrophies.season.HallRecord;
import za.co.neroland.nerotrophies.season.Medal;
import za.co.neroland.nerotrophies.season.Season;
import za.co.neroland.nerotrophies.season.SeasonBook;
import za.co.neroland.nerotrophies.season.SeasonProgress;
import za.co.neroland.nerotrophies.season.SeasonRules;
import za.co.neroland.nerotrophies.season.SeasonService;

/**
 * Section {@code season}: the running Trophy Season, the requester's own counts and crew, and the hall of records.
 * No other player is in it: crew mates are a number, and a record says only whether it is the requester's own.
 */
final class SeasonLinkSnapshot {

    static final int MAX_HALL = 128;

    private SeasonLinkSnapshot() {
    }

    static JsonObject season(TrophyState state, UUID player, LinkText text, long now) {
        SeasonBook book = state.seasons();
        Season s = book.season().orElse(null);
        SeasonProgress p = SeasonService.progress(state, player).orElse(null);
        JsonObject out = new JsonObject();
        out.addProperty("asOf", now);
        out.addProperty("running", s != null);
        if (s == null) {
            if (book.nextAt() > 0L) {
                out.addProperty("nextAt", book.nextAt());
            }
        } else {
            out.addProperty("number", s.number());
            out.addProperty("startedAt", s.startedAt());
            out.addProperty("endsAt", s.endsAt());
            out.addProperty("joined", p != null);
            out.add("challenges", challenges(s, p, text, now));
            if (p != null) {
                own(out, state, s, p, text);
            }
        }
        JsonArray hall = new JsonArray();
        for (HallRecord r : book.hall()) {
            if (hall.size() >= MAX_HALL) {
                break;
            }
            JsonObject o = new JsonObject();
            o.addProperty("titleKey", r.title());
            o.addProperty("title", text.resolve(r.title(), LinkText.humanise(r.key())));
            o.addProperty("icon", r.icon().toString());
            o.addProperty("value", r.value());
            o.addProperty("time", r.kind() == HallRecord.Kind.TIME);
            o.addProperty("season", r.season());
            o.addProperty("yours", r.holder().filter(player::equals).isPresent());
            hall.add(o);
        }
        out.add("records", hall);
        return out;
    }

    private static JsonArray challenges(Season s, SeasonProgress p, LinkText text, long now) {
        JsonArray list = new JsonArray();
        List<ChallengeDefinition> all = s.challenges();
        for (int i = 0; i < all.size(); i++) {
            ChallengeDefinition c = all.get(i);
            JsonObject o = new JsonObject();
            o.addProperty("open", s.open(i, now));
            o.addProperty("opensAt", s.opensAt(i));
            o.addProperty("titleKey", c.title());
            o.addProperty("title", text.resolve(c.title(), LinkText.humanise(c.id())));
            o.addProperty("icon", c.icon().toString());
            JsonArray steps = new JsonArray();
            c.steps().forEach(steps::add);
            o.add("steps", steps);
            o.addProperty("done", p == null ? 0L : p.done(s, i));
            o.addProperty("daily", c.daily());
            list.add(o);
        }
        return list;
    }

    private static void own(JsonObject out, TrophyState state, Season s, SeasonProgress p, LinkText text) {
        int points = p.points(s);
        out.addProperty("points", points);
        Medal medal = SeasonRules.medal(points, s.challenges().size());
        if (medal != null) {
            out.addProperty("medal", medal.id());
        }
        JsonObject medals = new JsonObject();
        for (Medal m : Medal.values()) {
            medals.addProperty(m.id(), SeasonRules.needed(m, s.challenges().size()));
        }
        out.add("medals", medals);
        Crew crew = p.crew() == 0 ? null : state.seasons().crew(p.crew()).orElse(null);
        if (crew != null) {
            JsonObject o = new JsonObject();
            o.addProperty("title", text.resolve(CrewLook.nameKey(crew.name()), crew.name()));
            o.addProperty("colour", crew.colour());
            o.addProperty("members", SeasonService.members(state, crew.id()).size());
            o.addProperty("score", SeasonService.crewScore(state, crew.id()));
            out.add("crew", o);
        }
    }
}
