package za.co.neroland.nerotrees.wild;

import net.minecraft.world.level.levelgen.structure.BoundingBox;

import za.co.neroland.nerotrees.grow.Stage;

/** How often living trees stand in a new part of the world, and how old they are. Plain sums. */
public final class WildRules {

    /** So many places in a chunk are tried before it goes without its tree. */
    public static final int TRIES = 6;
    /** So much of a tree's wood has to find room, or it does not grow there. */
    public static final float ROOM = 0.85F;

    private static final float SAPLINGS = 0.35F;
    private static final float ELDERS = 0.1F;

    /** @param age in days, inside its stage */
    public record Age(Stage stage, float age) {
    }

    private WildRules() {
    }

    /** Whether a chunk gets a tree at all. @param oneIn chunks for each tree; 0 is none, ever */
    public static boolean here(int oneIn, float roll) {
        return oneIn > 0 && roll * oneIn < 1;
    }

    /**
     * Which of the kinds that grow in a place it is.
     *
     * @param chances how likely each kind is there; together below 1 leaves some chunks without a tree
     * @return its number, or -1 for none
     */
    public static int pick(float[] chances, float roll) {
        float all = 0;
        for (float chance : chances) {
            all += chance;
        }
        float at = roll * Math.max(1, all);
        for (int i = 0; i < chances.length; i++) {
            at -= chances[i];
            if (at < 0) {
                return i;
            }
        }
        return -1;
    }

    /** Mostly grown trees, many young ones, and now and then an elder. */
    public static Age age(float roll, float part) {
        Stage stage = roll < ELDERS ? Stage.ELDER : roll < ELDERS + SAPLINGS ? Stage.SAPLING : Stage.MATURE;
        // The last days of a mature tree are left out: it would be an elder almost at once, everywhere at the same time.
        float to = switch (stage) {
            case SAPLING -> Stage.MATURE.day() - 0.5F;
            case MATURE -> 20;
            default -> 80;
        };
        return new Age(stage, stage.day() + (to - stage.day()) * part);
    }

    /** Whether two boxes along the ground come closer than {@code apart}. */
    public static boolean meets(int[] a, int[] b, int apart) {
        return a[0] - apart <= b[2] && a[2] + apart >= b[0] && a[1] - apart <= b[3] && a[3] + apart >= b[1];
    }

    /** Whether a part of a structure and a tree would meet. What lies deep below, such as a mineshaft, is in nobody's way. */
    static boolean inTheWay(BoundingBox box, int x, int y, int z, int reach) {
        return box.maxY() >= y - 6 && meets(new int[] {x - reach, z - reach, x + reach, z + reach},
                new int[] {box.minX(), box.minZ(), box.maxX(), box.maxZ()}, 0);
    }
}
