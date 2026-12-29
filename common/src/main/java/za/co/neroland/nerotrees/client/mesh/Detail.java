package za.co.neroland.nerotrees.client.mesh;

/**
 * How much of a tree is drawn from how far. It thins out little by little, so that nobody sees a step, and what is left
 * grows a bit to fill the same crown. Pure.
 */
public final class Detail {

    /** Blocks from the crown, and which share of its quads is drawn there; straight lines in between. */
    private static final float[] AWAY = {16, 26, 46, 64};
    private static final float[] SHARE = {1, 0.5F, 0.3F, 0};
    /** The last ones of those that are drawn fade in and out by their size. */
    private static final float EDGE = 0.15F;

    private Detail() {
    }

    /** @param reach how much further than usual a player wants to see, 1 for as usual */
    public static float share(double away, float reach) {
        if (reach <= 0) {
            return 0;
        }
        double at = away / reach;
        if (at <= AWAY[0]) {
            return 1;
        }
        for (int i = 1; i < AWAY.length; i++) {
            if (at < AWAY[i]) {
                double part = (at - AWAY[i - 1]) / (AWAY[i] - AWAY[i - 1]);
                return (float) (SHARE[i - 1] + (SHARE[i] - SHARE[i - 1]) * part);
            }
        }
        return 0;
    }

    /** What all trees in sight together may draw in a frame, in quads. A lone tree stays far below it. */
    public static final int BUDGET = 3_600;
    /** The nearest trees keep more: this many blocks away the crowd counts in full. */
    private static final float APART = 12;

    /**
     * Where many trees stand close together they hide each other, so each of them draws less.
     *
     * @param wanted how many quads all trees in sight would draw by {@link #share} alone
     */
    public static float crowded(float share, double away, int wanted) {
        if (wanted <= BUDGET) {
            return share;
        }
        float less = (float) BUDGET / wanted;
        return share * (1 + (less - 1) * (float) Math.min(1, 0.1 + 0.9 * away / APART));
    }

    /** How large all quads are when only a share of them is drawn. */
    public static float grown(float share) {
        return 1 + 0.35F * (1 - share);
    }

    /** How many quads of {@code all} are drawn at all. */
    public static int count(float share, int all) {
        return Math.min(all, (int) Math.ceil(share * all));
    }

    /** From which quad on they get smaller. */
    public static int whole(float share, int all) {
        return share >= 1 ? all : (int) (count(share, all) * (1 - EDGE));
    }
}
