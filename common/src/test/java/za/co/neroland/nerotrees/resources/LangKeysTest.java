package za.co.neroland.nerotrees.resources;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.heart.Why;
import za.co.neroland.nerotrees.knot.Whisper;

/** Every complete lang key written in the sources is in {@code en_us.json}. */
class LangKeysTest {

    private static final Pattern LITERAL = Pattern.compile(
            "\"((?:screen|tooltip|block|item|itemGroup)\\.nerotrees[a-z0-9_.]*[a-z0-9_]|nerotrees\\.[a-z0-9_.]*[a-z0-9_])\"");
    private static final Pattern JSON_KEY = Pattern.compile("^\\s*\"([^\"]+)\"\\s*:", Pattern.MULTILINE);

    private static Path root() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("common/src/main/resources"))) {
            dir = dir.getParent();
        }
        if (dir == null) {
            throw new IllegalStateException("repository root not found");
        }
        return dir;
    }

    private static Set<String> langKeys(Path root) throws IOException {
        String json = Files.readString(root.resolve("common/src/main/resources/assets/nerotrees/lang/en_us.json"),
                StandardCharsets.UTF_8);
        Set<String> keys = new HashSet<>();
        Matcher m = JSON_KEY.matcher(json);
        while (m.find()) {
            keys.add(m.group(1));
        }
        return keys;
    }

    @Test
    void everyKeyInTheSourcesIsTranslated() throws IOException {
        Path root = root();
        Set<String> keys = langKeys(root);
        Set<String> missing = new TreeSet<>();
        try (Stream<Path> files = Files.walk(root.resolve("common/src/main/java"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher m = LITERAL.matcher(Files.readString(file, StandardCharsets.UTF_8));
                while (m.find()) {
                    if (!keys.contains(m.group(1))) {
                        missing.add(m.group(1));
                    }
                }
            }
        }
        assertTrue(missing.isEmpty(), "missing lang keys: " + missing);
    }

    /** Keys that are put together from a name. */
    @Test
    void everyNameHasItsWords() throws IOException {
        Set<String> wanted = new TreeSet<>();
        for (Why why : Why.values()) {
            wanted.add(why.key());
            if (why.good() < 0) {
                wanted.add(why.need());
            }
        }
        for (Diary.Event event : Diary.Event.values()) {
            wanted.add("nerotrees.event." + event.id());
        }
        for (Whisper whisper : Whisper.values()) {
            wanted.add("nerotrees.whisper." + whisper.getSerializedName());
        }
        for (Mood mood : Mood.values()) {
            wanted.add("nerotrees.mood." + mood.id());
        }
        for (Stage stage : Stage.values()) {
            wanted.add("nerotrees.stage." + stage.id());
        }
        wanted.removeAll(langKeys(root()));
        assertTrue(wanted.isEmpty(), "missing lang keys: " + wanted);
    }
}
