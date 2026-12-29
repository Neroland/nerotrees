package za.co.neroland.nerotrees.job;

/** What one Airbloom does for the air and the ground around it. Pure. */
public final class BreathRules {

    private static final int REACH = 8;
    private static final int ELDER_REACH = 16;

    private BreathRules() {
    }

    /** How far its air and its ground go, in blocks. */
    public static int reach(boolean elder) {
        return elder ? ELDER_REACH : REACH;
    }

    /** @param setting how much pollution a grown tree takes away each time it thinks; 0 turns it off */
    public static int scrubs(int setting, boolean elder) {
        return Math.max(0, elder ? 3 * setting : setting);
    }

    /** How friendly the ground gets: 0 is not at all. A world with air needs no help. */
    public static int terraforms(boolean airless, boolean allowed, boolean elder) {
        return !airless || !allowed ? 0 : elder ? 2 : 1;
    }
}
