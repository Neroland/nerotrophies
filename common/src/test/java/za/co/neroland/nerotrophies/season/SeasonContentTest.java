package za.co.neroland.nerotrophies.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrophies.TestDefs;

/** The challenges this mod ships all load, have a name, and there are enough of them with Minecraft alone. */
class SeasonContentTest {

    private static Path resources() {
        for (Path p = Path.of("").toAbsolutePath(); p != null; p = p.getParent()) {
            Path r = p.resolve("common/src/main/resources");
            if (Files.isDirectory(r)) {
                return r;
            }
        }
        throw new IllegalStateException("no resources");
    }

    private static Map<Identifier, String> shipped() throws IOException {
        Path dir = resources().resolve("data/nerotrophies/neroland_seasons/challenges");
        Map<Identifier, String> out = new HashMap<>();
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.toList()) {
                out.put(Identifier.fromNamespaceAndPath("nerotrophies", f.getFileName().toString().replace(".json", "")),
                        Files.readString(f));
            }
        }
        return out;
    }

    @Test
    void everyShippedChallengeLoadsAndHasAName() throws IOException {
        Map<Identifier, String> files = shipped();
        SeasonContent.Loaded all = SeasonContent.parse(files, Map.of(), m -> true, i -> true);
        assertEquals(files.size(), all.pool(x -> false).size());
        JsonObject lang = JsonParser.parseString(Files.readString(
                resources().resolve("assets/nerotrophies/lang/en_us.json"))).getAsJsonObject();
        for (ChallengeDefinition c : all.pool(x -> false)) {
            assertTrue(lang.has(c.title()), c.title());
            assertTrue(c.daily() > 0 && c.daily() < c.steps().get(2), c.id() + " can be finished in one day");
        }
    }

    @Test
    void minecraftAloneFillsTwoSeasonsInARow() throws IOException {
        SeasonContent.Loaded alone = SeasonContent.parse(shipped(), Map.of(), m -> false, i -> true);
        assertTrue(alone.pool(x -> false).size() >= 2 * SeasonRules.CHALLENGES);
    }

    @Test
    void aBrokenFileIsLeftOutAndTheRestStay() throws IOException {
        Map<Identifier, String> files = shipped();
        int good = files.size();
        files.put(TestDefs.id("bad"), "{\"icon\":\"minecraft:stone\",\"steps\":[3,2,1]}");
        files.put(TestDefs.id("worse"), "not json");
        assertEquals(good, SeasonContent.parse(files, Map.of(), m -> true, i -> true).pool(x -> false).size());
    }
}
