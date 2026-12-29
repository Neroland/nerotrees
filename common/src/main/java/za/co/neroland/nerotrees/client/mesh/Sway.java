package za.co.neroland.nerotrees.client.mesh;

/** How the pivots of a tree swing. Pure: the same time always gives the same place. */
public final class Sway {

    /** @param wide how far, @param fast how quickly, @param droop how far everything hangs down, in blocks */
    public record Manner(float wide, float fast, float droop) {
        public static final Manner STILL = new Manner(0, 0, 0);
    }

    private static final double QUARTER = Math.PI / 2;

    private Sway() {
    }

    /** Good to a five hundredth, which is far less than anybody sees on a leaf, and several times as fast. */
    static double sin(double x) {
        double turn = x / (2 * Math.PI);
        double part = 2 * (turn - Math.floor(turn)) - 1;
        double wave = -4 * part * (1 - Math.abs(part));
        return wave * (0.775 + 0.225 * Math.abs(wave));
    }

    /**
     * @param pivots x, y, z of each pivot
     * @param ticks  the time; the wind runs through all trees with it, so give the same for all of them
     * @param out    gets x, y, z of how far each has moved
     */
    public static void at(float[] pivots, double wx, double wz, double ticks, Manner manner, float[] out) {
        for (int i = 0; i < pivots.length; i += 3) {
            double x = wx + pivots[i];
            double z = wz + pivots[i + 2];
            // A gust comes and goes, and rolls over the land from the north-west.
            double run = ticks * 0.055 * manner.fast - (x + z) * 0.09;
            double gust = 0.6 + 0.4 * sin(run * 0.31);
            double swing = sin(run) * 0.6 + sin(run * 2.3 + i) * 0.25;
            double twist = sin(run * 0.8 + i * 1.7 + QUARTER) * 0.5;
            float wide = manner.wide * 0.16F;
            out[i] = (float) ((0.35 + swing) * gust * wide);
            out[i + 1] = (float) (sin(run * 1.6 + i) * 0.25 * wide) - manner.droop;
            out[i + 2] = (float) ((0.25 + twist) * gust * wide);
        }
    }
}
