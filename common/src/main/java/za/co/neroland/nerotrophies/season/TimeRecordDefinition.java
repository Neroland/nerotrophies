package za.co.neroland.nerotrophies.season;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;

/**
 * A fastest time the hall keeps, from {@code data/<namespace>/neroland_seasons/times/<path>.json}: the shortest time
 * reported with one deed.
 */
public record TimeRecordDefinition(Identifier id, String title, Identifier icon, List<String> requiresMods, Identifier deed) {

    public record Data(Optional<String> title, Identifier icon, List<String> requiresMods, Identifier deed) {
    }

    public static final Codec<Data> DATA_CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("title").forGetter(Data::title),
            Identifier.CODEC.fieldOf("icon").forGetter(Data::icon),
            Codec.STRING.listOf().optionalFieldOf("requires_mods", List.of()).forGetter(Data::requiresMods),
            Identifier.CODEC.fieldOf("deed").forGetter(Data::deed)).apply(i, Data::new));

    public static TimeRecordDefinition of(Identifier id, Data d) {
        return new TimeRecordDefinition(id,
                d.title().orElseGet(() -> "season." + id.getNamespace() + ".time." + id.getPath().replace('/', '.')),
                d.icon(), List.copyOf(d.requiresMods()), d.deed());
    }
}
