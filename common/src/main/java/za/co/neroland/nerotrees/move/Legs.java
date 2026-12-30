package za.co.neroland.nerotrees.move;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayDeque;

import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;

/** Which blocks of a tree that walks go with which of its legs. Pure: the picture and what is solid ask the same. */
public final class Legs {

    /** A root starts to bend this far outside the trunk. */
    private static final double STIFF = 1.2;
    /** How thick the stem between the legs of a tree on legs is. */
    private static final double STEM = 1.5;
    /** So high wood still goes with the roots. */
    private static final int FOOT = 2;

    public static final Legs NONE = new Legs(1, 0);

    private final Int2IntOpenHashMap legs = new Int2IntOpenHashMap();
    private final double[] ends = new double[Gait.LEGS];
    private final double trunk;
    private final float hip;

    private Legs(double trunk, float hip) {
        this.trunk = trunk;
        this.hip = hip;
        legs.defaultReturnValue(-1);
    }

    /** @param hip how high it stands on legs; 0 when it goes on its roots */
    public static Legs of(Plan plan, int[] own, float hip) {
        Legs out = new Legs(hip > 0 ? STEM : trunk(plan, own) + STIFF, hip);
        legs(plan, own, out.trunk, hip, out.legs, out.ends);
        return out;
    }

    /** Its trunk, limbs and roots. */
    public static IntOpenHashSet wood(Plan plan, int[] own) {
        IntOpenHashSet out = new IntOpenHashSet();
        for (int cell : own) {
            int voxel = plan.voxel(cell);
            if (voxel >= 0 && Voxel.part(voxel).wooden()) {
                out.add(cell);
            }
        }
        return out;
    }

    /** The number of the leg a block belongs to, or below 0. */
    public int leg(int cell) {
        return legs.get(cell);
    }

    /** Whether it stands on legs, and not on its roots. */
    public boolean high() {
        return hip > 0;
    }

    /** How far a place on a leg goes with its foot, from 0 to 1. */
    public double follows(int leg, double x, double y, double z) {
        return hip > 0 ? Gait.strides(y, hip) : Gait.follows(Math.hypot(x, z), trunk, ends[leg]);
    }

    private static double trunk(Plan plan, int[] own) {
        double out = 1;
        for (int cell : own) {
            int voxel = plan.voxel(cell);
            if (Cells.y(cell) >= 3 && Cells.y(cell) <= 5 && voxel >= 0 && Voxel.part(voxel) == Part.LOG) {
                out = Math.max(out, Math.min(4, Math.hypot(Cells.x(cell), Cells.z(cell))));
            }
        }
        return out;
    }

    /** Every root outside the trunk is a leg, or a part of one; of a tree on legs, all wood under its hip but the stem. */
    private static void legs(Plan plan, int[] own, double trunk, float hip, Int2IntOpenHashMap legs, double[] ends) {
        IntArrayList roots = new IntArrayList();
        for (int cell : own) {
            int voxel = plan.voxel(cell);
            if (voxel >= 0 && (hip > 0 ? Voxel.part(voxel).wooden() && Cells.y(cell) < hip * 0.6
                    : Voxel.part(voxel) == Part.ROOT) && Math.hypot(Cells.x(cell), Cells.z(cell)) > trunk) {
                roots.add(cell);
                legs.put(cell, Gait.LEGS);
            }
        }
        for (int start : roots) {
            if (legs.get(start) != Gait.LEGS) {
                continue;
            }
            IntArrayList all = new IntArrayList();
            ArrayDeque<Integer> open = new ArrayDeque<>();
            open.add(start);
            legs.put(start, -2);
            double x = 0;
            double z = 0;
            double end = 0;
            while (!open.isEmpty()) {
                int cell = open.poll();
                all.add(cell);
                x += Cells.x(cell);
                z += Cells.z(cell);
                end = Math.max(end, Math.hypot(Cells.x(cell), Cells.z(cell)));
                for (int side = 0; side < 27; side++) {
                    int next = Cells.move(cell, side % 3 - 1, side / 3 % 3 - 1, side / 9 - 1);
                    if (legs.get(next) == Gait.LEGS) {
                        legs.put(next, -2);
                        open.add(next);
                    }
                }
            }
            int leg = Gait.leg(x, z);
            ends[leg] = Math.max(ends[leg], end);
            for (int cell : all) {
                legs.put(cell, leg);
            }
        }
        foot(plan, own, hip > 0 ? trunk : trunk - 1.5, hip > 0 ? hip : FOOT, legs, ends);
    }

    /** The wood at the foot of the trunk goes with the root it is nearest to, or they would come apart. */
    private static void foot(Plan plan, int[] own, double trunk, double top, Int2IntOpenHashMap legs,
            double[] ends) {
        IntOpenHashSet left = new IntOpenHashSet();
        ArrayDeque<Integer> open = new ArrayDeque<>();
        for (int cell : own) {
            int voxel = plan.voxel(cell);
            if (legs.get(cell) >= 0) {
                open.add(cell);
            } else if (voxel >= 0 && Voxel.part(voxel).wooden() && Cells.y(cell) <= top
                    && Math.hypot(Cells.x(cell), Cells.z(cell)) > trunk) {
                left.add(cell);
            }
        }
        while (!open.isEmpty()) {
            int cell = open.poll();
            for (int side = 0; side < 27; side++) {
                int next = Cells.move(cell, side % 3 - 1, side / 3 % 3 - 1, side / 9 - 1);
                if (left.remove(next)) {
                    int leg = legs.get(cell);
                    legs.put(next, leg);
                    ends[leg] = Math.max(ends[leg], Math.hypot(Cells.x(next), Cells.z(next)));
                    open.add(next);
                }
            }
        }
    }
}
