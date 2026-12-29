package za.co.neroland.nerotrees.ore;

/** How fast roots grow and drink, and how much comes of it. No Minecraft in here. */
public final class OreRules {

    /** So many ticks a root takes for one block of ground, and for one block of ore. */
    public static final int ROOT_TICKS = 200;
    public static final int DRINK_TICKS = 12_000;
    /** So many spent stones fill again at a time. They do so in turn, one after the other. */
    public static final int REFILLS = 8;
    /** Time a tree may save up while it still looks for ore: a week, like everything that catches up. */
    public static final float MOST_TIME = 168_000;
    private static final int SENSES = 24;
    private static final int ELDER_SENSES = 48;

    private OreRules() {
    }

    public static int reach(boolean elder) {
        return elder ? ELDER_SENSES : SENSES;
    }

    /** What one ore gives, and what is left over for the next one, in hundredths. */
    public record Yield(int count, int rest) {
    }

    /**
     * @param count   what one ore gives by the metal's file
     * @param percent the server's setting
     * @param rest    what was left over the last time
     */
    public static Yield yield(int count, int percent, int rest) {
        int all = Math.max(0, count) * Math.max(0, percent) + Math.max(0, rest);
        return new Yield(all / 100, all % 100);
    }

    /** What happened to the refill clock: how many stones are full again, and what the clock says now. */
    public record Refill(int stones, float clock) {
    }

    /**
     * @param every ticks for one stone; 0 when nothing refills
     * @param spent how many stones wait
     */
    public static Refill refill(float clock, float ticks, long every, int spent) {
        if (every <= 0 || spent <= 0) {
            return new Refill(0, 0);
        }
        float now = clock + ticks;
        int stones = Math.min(Math.min(REFILLS, spent), (int) (now / every));
        return new Refill(stones, stones == spent ? 0 : now - (float) stones * every);
    }
}
