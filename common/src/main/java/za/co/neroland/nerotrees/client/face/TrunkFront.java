package za.co.neroland.nerotrees.client.face;

import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;

/** How far the wood of a tree reaches out where its face is, worked out once from the plan. */
public final class TrunkFront implements FaceModel.Front {

    private static final int WIDE = 9;
    private static final int ROW = 2 * WIDE + 1;

    private final float[] reach = new float[ROW * ROW];
    private final float shift;
    private final float rise;
    private final float least;
    private final float side;
    private final float size;

    public TrunkFront(Plan plan) {
        Plan.Face face = plan.face();
        double turn = Math.toRadians(-90 * face.way());
        int cos = (int) Math.round(Math.cos(turn));
        int sin = (int) Math.round(Math.sin(turn));
        float across = face.x() * cos - face.z() * sin;
        float out = -face.x() * sin - face.z() * cos;
        int middle = Math.round(across);
        int high = Math.round(face.y());
        float most = face.radius() * 1.6F + 1;
        for (int row = -WIDE; row <= WIDE; row++) {
            for (int column = -WIDE; column <= WIDE; column++) {
                // From the middle outwards as far as the wood goes: a branch before the face is not its skin.
                int deep = Math.round(out);
                int gap = 0;
                while (deep - out < most && gap < 2) {
                    int lx = middle + column;
                    int cell = Cells.at(lx * cos - deep * sin, high + row, -lx * sin - deep * cos);
                    if (plan.has(cell) && Voxel.part(plan.voxel(cell)).wooden()) {
                        reach[at(row, column)] = deep + 0.5F - out;
                        gap = 0;
                    } else {
                        gap++;
                    }
                    deep++;
                }
            }
        }
        int left = 0;
        int right = 0;
        for (int row = -1; row <= 1; row++) {
            left += wide(row, -1);
            right += wide(row, 1);
        }
        float half = (left + right) / 6F + 0.5F;
        size = Math.max(face.radius() * 0.7F, Math.min(face.radius() * 1.15F, half));
        float to = middle + (right - left) / 6F;
        side = Math.max(-0.8F, Math.min(0.8F, to - across));
        shift = across + side - middle;
        rise = face.y() - high;
        least = face.radius() * 0.6F;
    }

    private static int at(int row, int column) {
        return (row + WIDE) * ROW + column + WIDE;
    }

    /** How many columns to one side somebody in front of it sees. */
    private int wide(int row, int way) {
        int count = 0;
        while (count < WIDE && reach[at(row, way * (count + 1))] > 0.6F) {
            count++;
        }
        return count;
    }

    /** From the middle of the trunk to the middle of what is seen of it, in blocks. */
    public float side() {
        return side;
    }

    /** Half of how wide the trunk is there, in blocks. */
    public float size() {
        return size;
    }

    @Override
    public float at(float x0, float x1, float y0, float y1) {
        float most = least;
        float edge = 0.05F;
        for (int row = Math.round(y0 + rise + edge); row <= Math.round(y1 + rise - edge); row++) {
            for (int column = Math.round(x0 + shift + edge); column <= Math.round(x1 + shift - edge); column++) {
                if (Math.abs(row) <= WIDE && Math.abs(column) <= WIDE) {
                    most = Math.max(most, reach[at(row, column)]);
                }
            }
        }
        return most;
    }
}
