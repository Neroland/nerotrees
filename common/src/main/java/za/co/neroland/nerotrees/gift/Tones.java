package za.co.neroland.nerotrees.gift;

/** The colours a tinted block can have. A block remembers the number, so new colours only go at the end of a list. */
public final class Tones {

    public static final int COUNT = 16;

    /** The metals in a pod and in a root. */
    private static final int[] METALS = {0xE8B08A, 0xFFD84A, 0xF08A5A, 0x5E6478, 0xF2453A, 0x4A78F0, 0x5CE8E0, 0x4CDB7C,
            0xF4EEE8, 0xB9C2D6, 0xC58BF2, 0xF48BC4, 0x9BE05A, 0x8A6AF0, 0xB8925A, 0x7CC7F5};
    /** The chimes, one for each shade of a Chimewood's leaves. */
    private static final int[] CHIMES = {0xF4565C, 0xFA9340, 0xF8D347, 0x75D658, 0x44D6C6, 0x4E97F4, 0x8D6CF2, 0xEC62C8};

    private Tones() {
    }

    public static int metal(int tone) {
        return METALS[tone & COUNT - 1];
    }

    public static int chime(int tone) {
        return CHIMES[tone & CHIMES.length - 1];
    }

    /** The number of the metal colour that looks most like {@code colour}, {@code 0xRRGGBB}. */
    public static int nearest(int colour) {
        int best = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < METALS.length; i++) {
            int r = (METALS[i] >> 16 & 255) - (colour >> 16 & 255);
            int g = (METALS[i] >> 8 & 255) - (colour >> 8 & 255);
            int b = (METALS[i] & 255) - (colour & 255);
            // The eye sees green best and blue least.
            double off = 0.3 * r * r + 0.59 * g * g + 0.11 * b * b;
            if (off < least) {
                least = off;
                best = i;
            }
        }
        return best;
    }
}
