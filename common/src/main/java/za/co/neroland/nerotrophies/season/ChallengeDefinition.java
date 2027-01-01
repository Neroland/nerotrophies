package za.co.neroland.nerotrophies.season;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;

/**
 * One kind of challenge, from {@code data/<namespace>/neroland_seasons/challenges/<path>.json}. It counts a deed mods
 * report through Neroland Core ({@code deed}) or statistics ({@code stat_type} and {@code stats}).
 *
 * @param title a lang key; default {@code season.<namespace>.<path>}
 * @param per   how much of what is counted makes one (100 for a distance in metres)
 * @param daily the most that counts in one day, 0 for no limit
 */
public record ChallengeDefinition(Identifier id, String title, Identifier icon, List<String> requiresMods,
        Optional<Identifier> deed, Optional<Identifier> statType, List<Identifier> stats, int per, List<Integer> steps,
        int daily) {

    public static final int MAX_STATS = 64;
    private static final int MAX_KEY = 192;

    private static final Codec<Identifier> ID = checked(Identifier.CODEC, i ->
            i.toString().length() <= 128 ? DataResult.success(i) : DataResult.error(() -> "id too long"));
    private static final Codec<String> KEY = checked(Codec.STRING, s ->
            s.length() <= MAX_KEY && s.matches("[a-z0-9_.-]+") ? DataResult.success(s)
                    : DataResult.error(() -> "not a lang key"));
    private static final Codec<List<Integer>> STEPS = checked(Codec.intRange(1, 1_000_000_000).listOf(), l ->
            l.size() == SeasonRules.STEPS && l.get(0) < l.get(1) && l.get(1) < l.get(2) ? DataResult.success(l)
                    : DataResult.error(() -> "steps must be three rising numbers"));

    /** The file body. */
    public record Data(Optional<String> title, Identifier icon, List<String> requiresMods, Optional<Identifier> deed,
            Optional<Identifier> statType, List<Identifier> stats, int per, List<Integer> steps, int daily) {
    }

    public static final Codec<Data> DATA_CODEC = checked(RecordCodecBuilder.<Data>create(i -> i.group(
            KEY.optionalFieldOf("title").forGetter(Data::title),
            ID.fieldOf("icon").forGetter(Data::icon),
            Codec.STRING.listOf().optionalFieldOf("requires_mods", List.of()).forGetter(Data::requiresMods),
            ID.optionalFieldOf("deed").forGetter(Data::deed),
            ID.optionalFieldOf("stat_type").forGetter(Data::statType),
            ID.listOf().optionalFieldOf("stats", List.of()).forGetter(Data::stats),
            Codec.intRange(1, 1_000_000).optionalFieldOf("per", 1).forGetter(Data::per),
            STEPS.fieldOf("steps").forGetter(Data::steps),
            Codec.intRange(0, 1_000_000_000).optionalFieldOf("daily", 0).forGetter(Data::daily))
            .apply(i, Data::new)), ChallengeDefinition::check);

    /** As saved with a running season, so that a changed data pack cannot change what players are working on. */
    public static final Codec<ChallengeDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            ID.fieldOf("id").forGetter(ChallengeDefinition::id),
            DATA_CODEC.fieldOf("challenge").forGetter(ChallengeDefinition::data))
            .apply(i, ChallengeDefinition::of));

    /** {@code Codec.validate}, which Minecraft versions before 1.20.5 do not have. */
    private static <T> Codec<T> checked(Codec<T> codec, Function<T, DataResult<T>> rule) {
        return codec.flatXmap(rule, rule);
    }

    public ChallengeDefinition {
        requiresMods = List.copyOf(requiresMods);
        stats = List.copyOf(stats);
        steps = List.copyOf(steps);
    }

    private static DataResult<Data> check(Data d) {
        boolean stat = d.statType().isPresent() && !d.stats().isEmpty() && d.stats().size() <= MAX_STATS;
        return d.deed().isPresent() != stat ? DataResult.success(d)
                : DataResult.error(() -> "a challenge counts either a deed or statistics");
    }

    public static ChallengeDefinition of(Identifier id, Data d) {
        return new ChallengeDefinition(id,
                d.title().orElseGet(() -> "season." + id.getNamespace() + "." + id.getPath().replace('/', '.')),
                d.icon(), d.requiresMods(), d.deed(), d.statType(), d.stats(), d.per(), d.steps(), d.daily());
    }

    private Data data() {
        return new Data(Optional.of(title), icon, requiresMods, deed, statType, stats, per, steps, daily);
    }

    /** The mod a challenge belongs to; {@code minecraft} for one that needs none. */
    public String mod() {
        if (!requiresMods.isEmpty()) {
            return requiresMods.get(0);
        }
        return deed.map(Identifier::getNamespace).orElse("minecraft");
    }

    public int stepsReached(long count) {
        int n = 0;
        for (int s : steps) {
            n += count >= s ? 1 : 0;
        }
        return n;
    }
}
