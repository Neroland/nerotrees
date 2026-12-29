package za.co.neroland.nerotrees.move;

/** How a tree falls: which way, how far down, how fast. Plain numbers, the same on the server and on every client. */
public final class FallRules {

    /** From north clockwise. */
    public static final int WAYS = 8;
    /** A tree that can come down this far lies well enough. */
    static final double GOOD = 72;
    /** Below this it would only lean on something. */
    static final double POOR = 30;
    private static final double FURTHEST = 104;
    private static final double SLANT = Math.sqrt(0.5);
    /** After it has come down it lies there this long, in ticks. */
    public static final int LIES = 12;

    private FallRules() {
    }

    public static double x(int way) {
        return switch (way) {
            case 1, 3 -> SLANT;
            case 2 -> 1;
            case 5, 7 -> -SLANT;
            case 6 -> -1;
            default -> 0;
        };
    }

    public static double z(int way) {
        return switch (way) {
            case 0 -> -1;
            case 1, 7 -> -SLANT;
            case 3, 5 -> SLANT;
            case 4 -> 1;
            default -> 0;
        };
    }

    /** The way that comes closest to {@code dx}, {@code dz}. */
    public static int way(double dx, double dz) {
        if (dx == 0 && dz == 0) {
            return 0;
        }
        return Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4)), WAYS);
    }

    /**
     * The way a tree falls that is pushed towards {@code wanted}: the one that turns it least of those where it comes down
     * all the way, else the one where it comes down furthest.
     *
     * @param degrees for every way, how far it can tip
     * @return -1 when it cannot fall at all
     */
    public static int pick(int wanted, double[] degrees) {
        int best = -1;
        for (int turn = 0; turn <= WAYS / 2; turn++) {
            for (int side = 1; side >= -1; side -= 2) {
                int way = Math.floorMod(wanted + turn * side, WAYS);
                if (degrees[way] >= GOOD) {
                    return way;
                }
                if (degrees[way] >= POOR && (best < 0 || degrees[way] > degrees[best])) {
                    best = way;
                }
            }
        }
        return best;
    }

    /**
     * How far a trunk tips before it lies on something, in degrees from upright.
     *
     * @param floors the height of the ground above its foot, one, two, three... blocks away
     */
    public static double lands(double[] floors, int height) {
        double out = FURTHEST;
        for (int i = 1; i < floors.length; i++) {
            double far = i + 1;
            if (far * far + floors[i] * floors[i] <= (double) height * height) {
                out = Math.min(out, Math.toDegrees(Math.atan2(far, floors[i])));
            }
        }
        return out;
    }

    /** How many ticks it takes to come down. */
    public static int ticks(int height) {
        return Math.max(22, Math.min(44, 20 + height));
    }

    /** How far it has tipped after {@code tick} ticks, in degrees: slowly at first, then faster, and it bounces once. */
    public static double angle(double tick, int ticks, double lands) {
        if (tick <= 0) {
            return 0;
        }
        double part = tick / ticks;
        if (part < 1) {
            // A little shiver before it gives way.
            return lands * (0.06 * part + 0.94 * Math.pow(part, 3));
        }
        double after = (tick - ticks) / 7;
        return after >= 1 ? lands : lands - 3.5 * Math.sin(after * Math.PI) * (1 - after);
    }

    /** How fast the cut goes that brings down {@code wood} blocks of wood; 1 is as fast as a single log. */
    public static float cut(int wood) {
        return 1 / (1 + Math.min(wood, 200) / 40F);
    }

    /** How high above the Heart a cut still brings it down. */
    public static int foot(int height) {
        return Math.max(3, height / 3);
    }
}
