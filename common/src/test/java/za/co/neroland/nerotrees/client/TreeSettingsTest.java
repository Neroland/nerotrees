package za.co.neroland.nerotrees.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TreeSettingsTest {

    @TempDir
    Path dir;

    private static String text(Path file) throws IOException {
        return String.join("\n", Files.readAllLines(file).stream().filter(line -> !line.startsWith("#")).sorted().toList());
    }

    @Test
    void theyAreTheSameAfterASave() throws IOException {
        TreeSettings settings = new TreeSettings();
        settings.setReducedMotion(true);
        settings.setFaces(false);
        settings.setDistance(9_000);
        Path one = dir.resolve("one.properties");
        settings.write(one);
        assertEquals("distance_percent=200\nfaces=false\nreduced_motion=true", text(one));
        Path two = dir.resolve("two.properties");
        TreeSettings.read(one).write(two);
        assertEquals(text(one), text(two));
    }

    @Test
    void nonsenseMeansTheUsual() throws IOException {
        Path file = dir.resolve("odd.properties");
        Files.writeString(file, "distance_percent=far\nfaces=maybe\n");
        Path out = dir.resolve("out.properties");
        TreeSettings.read(file).write(out);
        assertEquals("distance_percent=100\nfaces=true\nreduced_motion=false", text(out));
    }
}
