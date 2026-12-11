package za.co.neroland.nerotrophies.command;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Source scan of every command tree. Minecraft 26.4 (and Fabric API's check on it) accepts only a plain permission
 * check in {@code requires(...)}: a lambda, a method reference or a composed predicate crashes world creation. So
 * every {@code .requires(...)} argument must be {@code Commands.hasPermission(...)} or a helper that returns it; any
 * other condition belongs in the command's execution. Disabled Stonecutter blocks (other Minecraft lines) are block
 * comments and are skipped.
 */
class CommandRequirementsScanTest {

    private static final Pattern REQUIRES = Pattern.compile("\\.requires\\(");
    private static final Pattern BLOCK_COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Set<String> ALLOWED = Set.of("operators()");

    @Test
    void everyRequirementIsAPlainPermissionCheck() throws IOException {
        Path root = repoRoot();
        Assumptions.assumeTrue(root != null, "source tree not found from the test working directory");
        List<String> offenders = new ArrayList<>();
        int checked = 0;
        for (String loader : List.of("common", "fabric", "neoforge", "forge")) {
            Path src = root.resolve(loader).resolve("src").resolve("main").resolve("java");
            if (!Files.isDirectory(src)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(src)) {
                for (Path f : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    String text = BLOCK_COMMENT.matcher(Files.readString(f, StandardCharsets.UTF_8)).replaceAll("");
                    Matcher m = REQUIRES.matcher(text);
                    while (m.find()) {
                        String argument = argumentAt(text, m.end()).strip();
                        if (argument.isEmpty()) {
                            continue; // an accessor such as definition.requires(), not a command node
                        }
                        checked++;
                        boolean allowed = ALLOWED.contains(argument)
                                || (argument.startsWith("Commands.hasPermission(") && !argument.contains("->")
                                        && !argument.contains("::"));
                        if (!allowed) {
                            offenders.add(root.relativize(f) + ": .requires(" + argument.replaceAll("\\s+", " ") + ")");
                        }
                    }
                }
            }
        }
        assertTrue(checked > 0, "found the command requirements");
        assertTrue(offenders.isEmpty(), "requirements Minecraft 26.4 rejects: " + offenders);
    }

    /** The text between the opening parenthesis just before {@code from} and its matching close. */
    private static String argumentAt(String text, int from) {
        int depth = 1;
        for (int i = from; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')' && --depth == 0) {
                return text.substring(from, i);
            }
        }
        return text.substring(from);
    }

    private static Path repoRoot() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null) {
            if (Files.isDirectory(p.resolve("common").resolve("src").resolve("main").resolve("java"))
                    && Files.exists(p.resolve("settings.gradle.kts"))) {
                return p;
            }
            p = p.getParent();
        }
        return null;
    }
}
