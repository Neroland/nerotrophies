package za.co.neroland.nerotrophies.season;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiFunction;
import java.util.function.Predicate;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import za.co.neroland.nerotrophies.NeroTrophiesCommon;
import za.co.neroland.nerotrophies.platform.Services;

/**
 * The challenges and timed records data packs bring, read again when the server's resources change. A file that cannot
 * be used is left out and counted; files for a mod that is not installed are left out quietly.
 */
public final class SeasonContent {

    public static final String CHALLENGES = "neroland_seasons/challenges";
    public static final String TIMES = "neroland_seasons/times";
    public static final int MAX_FILES = 1024;
    public static final int MAX_BYTES = 16 * 1024;

    /** What is loaded, in id order. */
    public record Loaded(List<ChallengeDefinition> challenges, List<TimeRecordDefinition> times, int broken) {

        static final Loaded EMPTY = new Loaded(List.of(), List.of(), 0);

        /** The challenges a season may draw: without the mods and challenges the server owner leaves out. */
        public List<ChallengeDefinition> pool(Predicate<String> excluded) {
            return challenges.stream().filter(c -> !excluded.test(c.mod()) && !excluded.test(c.id().toString())).toList();
        }
    }

    private static WeakReference<MinecraftServer> loadedFor = new WeakReference<>(null);
    private static WeakReference<ResourceManager> loadedFrom = new WeakReference<>(null);
    private static Loaded current = Loaded.EMPTY;

    private SeasonContent() {
    }

    public static synchronized Loaded forServer(MinecraftServer server) {
        ResourceManager resources = server.getResourceManager();
        if (loadedFor.get() == server && loadedFrom.get() == resources) {
            return current;
        }
        loadedFor = new WeakReference<>(server);
        loadedFrom = new WeakReference<>(resources);
        Map<Identifier, String> challenges = read(resources, CHALLENGES);
        Map<Identifier, String> times = read(resources, TIMES);
        current = parse(challenges, times, Services.PLATFORM::isModLoaded, BuiltInRegistries.ITEM::containsKey);
        if (current.broken() > 0) {
            NeroTrophiesCommon.LOGGER.warn("[NeroTrophies] {} Trophy Season file(s) could not be used.", current.broken());
        }
        return current;
    }

    public static synchronized void clear() {
        loadedFor = new WeakReference<>(null);
        loadedFrom = new WeakReference<>(null);
        current = Loaded.EMPTY;
    }

    /** File texts by definition id; {@code null} for one that could not be read. */
    private static Map<Identifier, String> read(ResourceManager resources, String directory) {
        Map<Identifier, String> out = new TreeMap<>(java.util.Comparator.comparing(Identifier::toString));
        resources.listResources(directory, file -> file.getPath().endsWith(".json")).forEach((file, resource) -> {
            String path = file.getPath();
            Identifier id = Identifier.tryParse(file.getNamespace() + ":"
                    + path.substring(directory.length() + 1, path.length() - ".json".length()));
            if (id != null) {
                out.put(id, text(resource));
            }
        });
        return out;
    }

    private static String text(Resource resource) {
        try (InputStream in = resource.open()) {
            byte[] bytes = in.readNBytes(MAX_BYTES + 1);
            return bytes.length > MAX_BYTES ? null : new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    /** Pure half: texts to definitions. */
    static Loaded parse(Map<Identifier, String> challenges, Map<Identifier, String> times, Predicate<String> modLoaded,
            Predicate<Identifier> itemExists) {
        int[] broken = new int[1];
        List<ChallengeDefinition> c = parse(challenges, ChallengeDefinition.DATA_CODEC, ChallengeDefinition::of, broken);
        List<TimeRecordDefinition> t = parse(times, TimeRecordDefinition.DATA_CODEC, TimeRecordDefinition::of, broken);
        c.removeIf(d -> !d.requiresMods().stream().allMatch(modLoaded) || !itemExists.test(d.icon()));
        t.removeIf(d -> !d.requiresMods().stream().allMatch(modLoaded) || !itemExists.test(d.icon()));
        return new Loaded(List.copyOf(c), List.copyOf(t), broken[0]);
    }

    private static <D, T> List<T> parse(Map<Identifier, String> files, Codec<D> codec, BiFunction<Identifier, D, T> make,
            int[] broken) {
        List<T> out = new ArrayList<>();
        for (Map.Entry<Identifier, String> e : files.entrySet()) {
            if (out.size() >= MAX_FILES) {
                break;
            }
            try {
                JsonElement json = JsonParser.parseReader(new StringReader(e.getValue()));
                out.add(make.apply(e.getKey(), codec.parse(JsonOps.INSTANCE, json).result().orElseThrow()));
            } catch (RuntimeException | StackOverflowError bad) {
                broken[0]++;
            }
        }
        return out;
    }
}
