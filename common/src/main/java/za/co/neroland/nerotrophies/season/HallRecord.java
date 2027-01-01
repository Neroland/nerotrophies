package za.co.neroland.nerotrophies.season;

import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;

/**
 * One record of the hall. {@code holder} is a player who has the hall switch on (their name comes from their own
 * record); a crew's record has the crew's look and no player.
 *
 * @param key   {@code nerotrophies:points}, {@code nerotrophies:crew_points}, {@code nerotrophies:gold_medals}, or
 *              the id of a challenge ({@link Kind#BEST}) or time ({@link Kind#TIME})
 * @param value points, medals, times done, or ticks
 */
public record HallRecord(Kind kind, Identifier key, String title, Identifier icon, long value, int season,
        Optional<UUID> holder, String crew, String colour) {

    /** What is recorded, in the order the hall shows it. Saved by name: append only. */
    public enum Kind {
        POINTS, CREW, GOLD, BEST, TIME;

        static final Codec<Kind> CODEC = Codec.STRING.comapFlatMap(s -> {
            for (Kind k : values()) {
                if (k.name().equalsIgnoreCase(s)) {
                    return com.mojang.serialization.DataResult.success(k);
                }
            }
            return com.mojang.serialization.DataResult.error(() -> "unknown record kind");
        }, k -> k.name().toLowerCase(java.util.Locale.ROOT));
    }

    public static final Codec<HallRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            Kind.CODEC.fieldOf("kind").forGetter(HallRecord::kind),
            Identifier.CODEC.fieldOf("key").forGetter(HallRecord::key),
            Codec.STRING.fieldOf("title").forGetter(HallRecord::title),
            Identifier.CODEC.fieldOf("icon").forGetter(HallRecord::icon),
            Codec.LONG.fieldOf("value").forGetter(HallRecord::value),
            Codec.INT.optionalFieldOf("season", 0).forGetter(HallRecord::season),
            UUIDUtil.STRING_CODEC.optionalFieldOf("holder").forGetter(HallRecord::holder),
            Codec.STRING.optionalFieldOf("crew", "").forGetter(HallRecord::crew),
            Codec.STRING.optionalFieldOf("colour", "").forGetter(HallRecord::colour)).apply(i, HallRecord::new));

    /** Whether {@code value} beats this record (a time is better when shorter; a tie never beats). */
    public boolean beatenBy(long other) {
        return kind == Kind.TIME ? other < value : other > value;
    }
}
