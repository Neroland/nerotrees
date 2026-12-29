package za.co.neroland.nerotrees.menu;

/** Menu data travels as 16-bit numbers: bigger ones go in two halves, and the rest are cut to fit. */
public final class Halves {

    private Halves() {
    }

    public static int low(long value) {
        return (int) (cut(value) & 0xFFFF);
    }

    public static int high(long value) {
        return (int) (cut(value) >>> 16);
    }

    private static long cut(long value) {
        return Math.max(0, Math.min(Integer.MAX_VALUE, value));
    }

    /** The number from its halves as they were received; a half past 32,767 arrives negative. */
    public static int join(int low, int high) {
        return (high & 0xFFFF) << 16 | low & 0xFFFF;
    }

    /** {@code value} times {@code scale} as one whole number that fits a data slot. */
    static int one(double value, int scale) {
        return (int) Math.round(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value * scale)));
    }
}
