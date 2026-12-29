package za.co.neroland.nerotrees.menu;

/** Refuses menu buttons pressed faster than a hand can. */
public final class ClickLimit {

    /** How many presses a second one open menu takes. */
    static final int A_SECOND = 12;
    private static final long SECOND = 1_000_000_000L;

    private long since;
    private int pressed;

    /** Whether a press at {@code nanos} still counts. */
    public boolean allows(long nanos) {
        if (pressed == 0 || nanos - since >= SECOND) {
            since = nanos;
            pressed = 0;
        }
        return ++pressed <= A_SECOND;
    }
}
