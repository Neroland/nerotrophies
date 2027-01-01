package za.co.neroland.nerotrophies.season;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A crew of the running season: its look and the code that lets somebody join. Who is in it stands only in the members'
 * own {@link SeasonProgress}, so an erased player leaves nothing here.
 */
public record Crew(int id, String name, String colour, String code) {

    public static final int CODE_LENGTH = 6;
    /** No letters or digits that look alike. */
    public static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    public static final Codec<Crew> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("id").forGetter(Crew::id),
            Codec.STRING.fieldOf("name").forGetter(Crew::name),
            Codec.STRING.fieldOf("colour").forGetter(Crew::colour),
            Codec.STRING.fieldOf("code").forGetter(Crew::code)).apply(i, Crew::new));
}
