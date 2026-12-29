package za.co.neroland.nerotrees.client.mesh;

import java.util.function.IntUnaryOperator;

import za.co.neroland.nerotrees.grow.Cells;

/**
 * What a crown hides behind itself. For a block it is worked out once from which sides thick leaves cover it, one bit a side;
 * a frame then only asks whether every side near the eye is covered, and draws nothing there. Pure.
 */
public final class Veil {

    /** So many layers of leaves let nothing through. */
    public static final int THICK = 3;
    /** Nearer to the crown than this part of its radius the sides differ too much from leaf to leaf. */
    private static final double NEAR = 0.6;
    /** How far a side may be from the eye and still be asked, as a cosine: about 45 degrees. */
    private static final double ROUND = 0.7;
    private static final int FAR = 24;
    private static final float[][] SIDES = sides();

    private Veil() {
    }

    private static float[][] sides() {
        float[][] out = new float[26][];
        int count = 0;
        for (int i = 0; i < 27; i++) {
            int x = i % 3 - 1;
            int y = i / 3 % 3 - 1;
            int z = i / 9 - 1;
            if (i != 13) {
                float far = (float) Math.sqrt(x * x + y * y + z * z);
                out[count++] = new float[] {x / far, y / far, z / far};
            }
        }
        return out;
    }

    /**
     * @param thick how many layers of leaves the block at a cell is worth, 0 for one that can be seen through
     * @return the sides from which nobody sees what is at {@code cell}
     */
    public static int of(int cell, IntUnaryOperator thick) {
        int out = 0;
        for (int side = 0; side < SIDES.length; side++) {
            float[] way = SIDES[side];
            int last = cell;
            int layers = 0;
            for (float far = 0.7F; far < FAR && layers < THICK; far += 0.7F) {
                int next = Cells.move(cell, Math.round(way[0] * far), Math.round(way[1] * far), Math.round(way[2] * far));
                if (next != last) {
                    last = next;
                    layers += thick.applyAsInt(next);
                }
            }
            if (layers >= THICK) {
                out |= 1 << side;
            }
        }
        return out;
    }

    /** The sides near an eye that is that far from the middle of a crown. 0, which hides nothing, when it is too near. */
    public static int near(double x, double y, double z, double radius) {
        double far = Math.sqrt(x * x + y * y + z * z);
        if (far < radius * (1 + NEAR)) {
            return 0;
        }
        int out = 0;
        for (int side = 0; side < SIDES.length; side++) {
            float[] way = SIDES[side];
            if (way[0] * x + way[1] * y + way[2] * z >= ROUND * far) {
                out |= 1 << side;
            }
        }
        return out;
    }

    /** Whether something covered from the sides {@code veil} is hidden from an eye {@link #near} those. */
    public static boolean hides(int veil, int near) {
        return near != 0 && (veil & near) == near;
    }
}
