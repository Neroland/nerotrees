package za.co.neroland.nerotrees.move;

/** How a walking tree sets its roots, how fast it goes, and when it gets up and sits down. Plain numbers. */
public final class Gait {

    public static final int LEGS = 6;
    /** Getting up and sitting down, in ticks. */
    public static final int RISES = 50;
    /** Blocks a tick, at its fastest, and the ticks it takes to get there. */
    static final double FAST = 0.07;
    private static final double GATHERS = 40;
    /** How high it carries itself over the ground. */
    public static final double HIGH = 2.4;
    /** How far a foot swings, and how high. */
    static final double STRIDE = 2.6;
    private static final double STEP = 1.1;
    /** The part of its round a foot stays on the ground. */
    private static final double STANDS = 0.66;

    private Gait() {
    }

    /** How many ticks a way of {@code length} blocks takes, from standing to standing. */
    public static int total(double length) {
        return 2 * RISES + (int) Math.ceil(walks(length));
    }

    private static double walks(double length) {
        double gathers = FAST * GATHERS;
        return length < gathers ? 2 * Math.sqrt(length * GATHERS / FAST) : length / FAST + GATHERS;
    }

    /** How far it has come. */
    public static double gone(double tick, double length) {
        double t = tick - RISES;
        double all = walks(length);
        if (t <= 0 || length <= 0) {
            return 0;
        }
        if (t >= all) {
            return length;
        }
        double speeds = Math.min(GATHERS, all / 2);
        double a = FAST / GATHERS;
        if (t < speeds) {
            return a * t * t / 2;
        }
        if (t > all - speeds) {
            return length - a * (all - t) * (all - t) / 2;
        }
        return a * speeds * speeds / 2 + FAST * (t - speeds);
    }

    /** How high it has got up, from 0 to {@link #HIGH}. */
    public static double high(double tick, double length) {
        double up = Math.min(tick, total(length) - tick) / RISES;
        double part = Math.max(0, Math.min(1, up));
        return HIGH * part * part * (3 - 2 * part);
    }

    /** Where a leg is in its round, from 0 to 1. Three feet are on the ground while the other three move. */
    static double round(int leg, double gone) {
        double all = gone / (STRIDE / STANDS) + (leg % 2 == 0 ? 0 : 0.5) + (leg / 2) * 0.08;
        return all - Math.floor(all);
    }

    /** How far a foot is in front of where it grew. On the ground it stays where it is while the tree goes on. */
    public static double ahead(int leg, double gone, double high) {
        double round = round(leg, gone);
        double part = round < STANDS ? 0.5 - round / STANDS : (round - STANDS) / (1 - STANDS) - 0.5;
        return part * STRIDE * Math.min(1, high / HIGH);
    }

    /** How high a foot is lifted. */
    public static double lifted(int leg, double gone, double high) {
        double round = round(leg, gone);
        return round < STANDS ? 0 : Math.sin((round - STANDS) / (1 - STANDS) * Math.PI) * STEP * Math.min(1, high / HIGH);
    }

    /** The sway of its body, in degrees: forwards and back, and to the sides. */
    public static double nods(double gone) {
        return 1.1 * Math.sin(gone / (STRIDE / STANDS) * 4 * Math.PI);
    }

    public static double rolls(double gone) {
        return 1.7 * Math.sin(gone / (STRIDE / STANDS) * 2 * Math.PI);
    }

    /** Which leg a root is that goes this way from the trunk. */
    public static int leg(double x, double z) {
        return Math.floorMod((int) Math.floor(Math.atan2(z, x) / (2 * Math.PI / LEGS)), LEGS);
    }

    /**
     * How far a place on a root goes with its foot: not at all at the trunk, wholly at its end.
     *
     * @param far   how far it is from the middle of the trunk
     * @param trunk how thick that is
     * @param end   how far the root reaches
     */
    public static double follows(double far, double trunk, double end) {
        double part = Math.max(0, Math.min(1, (far - trunk) / Math.max(1, (end - trunk) * 0.85)));
        return part * part * (3 - 2 * part);
    }

    /** The same for a tree that stands on legs: not at all where they leave the trunk, wholly on the ground. */
    public static double strides(double y, double hip) {
        double part = Math.max(0, Math.min(1, (hip - y) / hip));
        return part * part * (3 - 2 * part);
    }
}
