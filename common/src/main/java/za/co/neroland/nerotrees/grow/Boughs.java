package za.co.neroland.nerotrees.grow;

import it.unimi.dsi.fastutil.ints.IntArrayList;

/** Where a bird could nest on a tree: wood out on a limb, high up, with nothing of the tree above it. Pure. */
public final class Boughs {

    /** Lower down it is no safe place. */
    private static final int LOWEST = 4;
    /** Out of the middle of the trunk. */
    private static final int LEAST_OUT = 2;

    private Boughs() {
    }

    /** The free places on top of such wood, those furthest out first. */
    public static int[] of(Plan plan) {
        IntArrayList out = new IntArrayList();
        for (int cell : plan.order()) {
            Part part = Voxel.part(plan.voxel(cell));
            int above = Cells.move(cell, 0, 1, 0);
            if ((part == Part.LOG || part == Part.WOOD) && Cells.y(cell) >= LOWEST && far(cell) >= LEAST_OUT * LEAST_OUT
                    && !plan.has(above)) {
                out.add(above);
            }
        }
        out.sort((a, b) -> far(a) == far(b) ? Integer.compare(a, b) : Integer.compare(far(b), far(a)));
        return out.toIntArray();
    }

    private static int far(int cell) {
        return Cells.x(cell) * Cells.x(cell) + Cells.z(cell) * Cells.z(cell);
    }
}
