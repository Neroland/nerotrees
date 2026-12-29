package za.co.neroland.nerotrees.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.platform.Services;

/**
 * How this player likes to see trees: only for their own screen, kept in {@code config/nerotrees-client.properties} and
 * never sent anywhere. Changed with {@code /nerotrees-client}.
 */
public final class TreeSettings {

    public static final String FILE_NAME = "nerotrees-client.properties";
    private static final String MOTION = "reduced_motion";
    private static final String FACES = "faces";
    private static final String DISTANCE = "distance_percent";

    private static TreeSettings mine = new TreeSettings();

    private boolean reducedMotion;
    private boolean faces = true;
    private int distance = 100;

    TreeSettings() {
    }

    /** Leaves and strands hang still, and faces do not move. */
    public static boolean reducedMotion() {
        return mine.reducedMotion;
    }

    public static boolean faces() {
        return mine.faces;
    }

    /** How far away trees still have moving leaves, in percent of the usual; 0 for none at all. */
    public static int distance() {
        return mine.distance;
    }

    static void change(java.util.function.Consumer<TreeSettings> change) {
        change.accept(mine);
        try {
            mine.write(file());
        } catch (IOException | RuntimeException e) {
            NeroTreesCommon.LOGGER.warn("[NeroTrees] The client settings could not be saved");
        }
    }

    static void load() {
        try {
            mine = read(file());
        } catch (IOException | RuntimeException e) {
            NeroTreesCommon.LOGGER.warn("[NeroTrees] The client settings could not be read; using the defaults");
        }
    }

    private static Path file() {
        return Services.PLATFORM.getConfigDir().resolve(FILE_NAME);
    }

    void setReducedMotion(boolean now) {
        reducedMotion = now;
    }

    void setFaces(boolean now) {
        faces = now;
    }

    void setDistance(int percent) {
        distance = Math.max(0, Math.min(200, percent));
    }

    /** What the file says; whatever is missing or not understood stays as it is at first. */
    static TreeSettings read(Path file) throws IOException {
        TreeSettings out = new TreeSettings();
        if (!Files.isRegularFile(file)) {
            return out;
        }
        Properties lines = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            lines.load(in);
        }
        out.reducedMotion = "true".equalsIgnoreCase(lines.getProperty(MOTION, "").trim());
        out.faces = !"false".equalsIgnoreCase(lines.getProperty(FACES, "").trim());
        try {
            out.setDistance(Integer.parseInt(lines.getProperty(DISTANCE, "").trim()));
        } catch (NumberFormatException e) {
            // Missing or not a number: the usual distance.
        }
        return out;
    }

    void write(Path file) throws IOException {
        Properties lines = new Properties();
        lines.setProperty(MOTION, Boolean.toString(reducedMotion));
        lines.setProperty(FACES, Boolean.toString(faces));
        lines.setProperty(DISTANCE, Integer.toString(distance));
        Files.createDirectories(file.toAbsolutePath().getParent());
        try (OutputStream out = Files.newOutputStream(file)) {
            lines.store(out, "NeroTrees: how you like to see trees");
        }
    }
}
