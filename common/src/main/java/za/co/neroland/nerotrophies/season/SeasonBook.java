package za.co.neroland.nerotrophies.season;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;

/**
 * The part of NeroTrophies' one store that belongs to the server: the running season, its crews, when the next one
 * starts, and the hall of records. Only a hall record can name a player, and {@link #forget} takes those out.
 */
public final class SeasonBook {

    public static final int MAX_HALL = 512;

    record HallKey(HallRecord.Kind kind, Identifier key) {
    }

    Season season;
    /** The number of the last season that was started. */
    int lastNumber;
    /** When the next season starts by itself; 0 for never. */
    long nextAt;
    /** Challenge ids of the season before, so that they are not drawn again at once. */
    List<Identifier> previous = List.of();
    final Map<Integer, Crew> crews = new LinkedHashMap<>();
    int lastCrew;
    final Map<HallKey, HallRecord> hall = new LinkedHashMap<>();

    public Optional<Season> season() {
        return Optional.ofNullable(season);
    }

    public int lastNumber() {
        return lastNumber;
    }

    public long nextAt() {
        return nextAt;
    }

    public Optional<Crew> crew(int id) {
        return Optional.ofNullable(crews.get(id));
    }

    /** Every crew of the running season, in the order they were founded. */
    public List<Crew> crews() {
        return List.copyOf(crews.values());
    }

    /** Every record, in the order the hall shows them. */
    public List<HallRecord> hall() {
        List<HallRecord> out = new ArrayList<>(hall.values());
        out.sort((a, b) -> a.kind() != b.kind() ? a.kind().compareTo(b.kind()) : a.key().toString().compareTo(b.key().toString()));
        return Collections.unmodifiableList(out);
    }

    public Optional<HallRecord> record(HallRecord.Kind kind, Identifier key) {
        return Optional.ofNullable(hall.get(new HallKey(kind, key)));
    }

    /** Enters {@code r} if it beats what stands. */
    boolean enter(HallRecord r) {
        HallKey key = new HallKey(r.kind(), r.key());
        HallRecord old = hall.get(key);
        if (r.value() <= 0 || old != null && !old.beatenBy(r.value()) || old == null && hall.size() >= MAX_HALL) {
            return false;
        }
        hall.put(key, r);
        return true;
    }

    /** Takes a player's records out of the hall. They stay empty until somebody sets new ones. */
    public boolean forget(UUID player) {
        return hall.values().removeIf(r -> r.holder().filter(player::equals).isPresent());
    }

    public boolean mentions(UUID player) {
        return hall.values().stream().anyMatch(r -> r.holder().filter(player::equals).isPresent());
    }

    boolean remove(HallRecord.Kind kind, Identifier key) {
        return hall.remove(new HallKey(kind, key)) != null;
    }

    private record Dto(Optional<Season> season, int lastNumber, long nextAt, List<Identifier> previous, List<Crew> crews,
            int lastCrew, List<HallRecord> hall) {
    }

    public static final Codec<SeasonBook> CODEC = RecordCodecBuilder.<Dto>create(i -> i.group(
            Season.CODEC.optionalFieldOf("season").forGetter(Dto::season),
            Codec.INT.optionalFieldOf("last_number", 0).forGetter(Dto::lastNumber),
            Codec.LONG.optionalFieldOf("next_at", 0L).forGetter(Dto::nextAt),
            Identifier.CODEC.listOf().optionalFieldOf("previous", List.of()).forGetter(Dto::previous),
            Crew.CODEC.listOf().optionalFieldOf("crews", List.of()).forGetter(Dto::crews),
            Codec.INT.optionalFieldOf("last_crew", 0).forGetter(Dto::lastCrew),
            HallRecord.CODEC.listOf().optionalFieldOf("hall", List.of()).forGetter(Dto::hall)).apply(i, Dto::new))
            .xmap(SeasonBook::fromDto, SeasonBook::toDto);

    private static SeasonBook fromDto(Dto d) {
        SeasonBook b = new SeasonBook();
        b.season = d.season().orElse(null);
        b.lastNumber = d.lastNumber();
        b.nextAt = d.nextAt();
        b.previous = List.copyOf(d.previous());
        d.crews().forEach(c -> b.crews.putIfAbsent(c.id(), c));
        b.lastCrew = d.lastCrew();
        d.hall().stream().limit(MAX_HALL).forEach(r -> b.hall.putIfAbsent(new HallKey(r.kind(), r.key()), r));
        return b;
    }

    private Dto toDto() {
        return new Dto(season(), lastNumber, nextAt, previous, new ArrayList<>(crews.values()), lastCrew,
                new ArrayList<>(hall.values()));
    }
}
