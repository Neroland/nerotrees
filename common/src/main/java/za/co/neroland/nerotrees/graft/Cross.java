package za.co.neroland.nerotrees.graft;

import org.jetbrains.annotations.Nullable;

/** What two trees leave each other. Everything follows from their seeds and the bloom, so the same two always agree. */
public final class Cross {

    /** One bloom in this many leaves a crossed seed, when there is somebody to cross with. */
    public static final int ONE_IN = 3;
    /** And of those of two kinds that can bring a rare one, one in this many does. */
    public static final int RARE_ONE_IN = 3;

    /** The kinds of the four planets, and the two that bring them here. */
    private static final String[][] RARE = {
        {"heartoak", "lantern_willow", "airbloom"},
        {"thornguard", "larder_tree", "emberpalm"},
        {"airbloom", "lantern_willow", "frostspire"},
        {"hollowheart", "veinroot", "voidbloom"},
        {"strider_elm", "airbloom", "chimewood"}};

    private Cross() {
    }

    /** Both species by name: whose shape and bark it has, whose leaves and whose gift. All the same for a rare one. */
    public record Child(String shape, String leaves, String gift) {
    }

    /** Whether the bloom number {@code bloom} of {@code mother} leaves a seed. */
    public static boolean seeds(long mother, long father, int bloom) {
        return Math.floorMod(mix(mother, father, bloom), ONE_IN) == 0;
    }

    /** The species two kinds bring besides their own mixtures, or null. The order does not matter. */
    public static @Nullable String rare(String one, String other) {
        for (String[] row : RARE) {
            if (row[0].equals(one) && row[1].equals(other) || row[1].equals(one) && row[0].equals(other)) {
                return row[2];
            }
        }
        return null;
    }

    /** The seed of a bloom that leaves one. Each part comes from either tree, and never all from the same. */
    public static Child child(String mother, long motherSeed, String father, long fatherSeed, int bloom) {
        int luck = mix(motherSeed, fatherSeed, bloom) >>> 8;
        String rare = rare(mother, father);
        if (rare != null && luck % RARE_ONE_IN == 0) {
            return new Child(rare, rare, rare);
        }
        // Six ways to take three parts from two trees without taking all from one.
        int way = 1 + luck / RARE_ONE_IN % 6;
        return new Child((way & 1) == 0 ? mother : father, (way & 2) == 0 ? mother : father, (way & 4) == 0 ? mother : father);
    }

    /** Spread evenly; the lower and the upper bits are used apart. */
    static int mix(long mother, long father, int bloom) {
        long h = mother * 0x9E3779B97F4A7C15L ^ Long.rotateLeft(father, 31) * 0xC2B2AE3D27D4EB4FL ^ bloom * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return (int) (h ^ h >>> 31);
    }
}
