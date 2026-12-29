package za.co.neroland.nerotrees.grow;

/** Places around a tree's Heart packed into one int: up to 511 blocks away on every axis. */
public final class Cells {

    private static final int HALF = 512;
    private static final int MASK = 1023;
    public static final int REACH = HALF - 1;

    private Cells() {
    }

    public static int at(int x, int y, int z) {
        return (x + HALF & MASK) << 20 | (y + HALF & MASK) << 10 | z + HALF & MASK;
    }

    public static int x(int cell) {
        return (cell >>> 20 & MASK) - HALF;
    }

    public static int y(int cell) {
        return (cell >>> 10 & MASK) - HALF;
    }

    public static int z(int cell) {
        return (cell & MASK) - HALF;
    }

    public static int move(int cell, int dx, int dy, int dz) {
        return at(x(cell) + dx, y(cell) + dy, z(cell) + dz);
    }

    /** A number that always is the same for the same tree and place, spread evenly over all ints. */
    public static int hash(long seed, int x, int y, int z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ z * 0x165667B19E3779F9L;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return (int) (h ^ h >>> 31);
    }

    /** The same as a fraction from 0 up to 1. */
    public static float chance(long seed, int x, int y, int z) {
        return (hash(seed, x, y, z) >>> 8) / (float) (1 << 24);
    }
}
