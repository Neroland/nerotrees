package za.co.neroland.nerotrees.grow;

import java.util.Arrays;

import org.jetbrains.annotations.Nullable;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

/**
 * The rooms inside a thick trunk. The plan of a Hollowheart is solid; what this says is left open. A storey is three
 * blocks high with one of wood under it, and the walls are as thick as they have to be to hold: every place of a room has
 * wood, or more room, on all eight sides.
 *
 * @param floors   storeys, from the ground up; 0 for none
 * @param openings doors and windows, three numbers each: the place, and the way out along x and along z. An opening
 *                 stays open when the trunk grows thicker around it. {@link #CLOSED} instead of a way is the opposite:
 *                 that place stays wood, for a ladder to lean on
 */
public record Room(int floors, int[] openings) {

    public static final Room NONE = new Room(0, new int[0]);
    /** From one floor to the next. */
    public static final int STOREY = 4;
    /** So many storeys fit in one tree. */
    public static final int MOST_FLOORS = 3;
    /** A storey with fewer places than this is no room. */
    public static final int SMALLEST = 4;
    private static final int CLOSED = 2;
    /** Closed as well, but only for as long as the door beside it stays there. */
    private static final int FRAME = 3;
    /** A trunk is never thicker than this around a room. */
    public static final int THICKEST = 7;

    /** The lowest open layer of the storey that {@code y} belongs to, counted from 0; negative below the first. */
    public static int storey(int y) {
        return Math.floorDiv(y - 1, STOREY);
    }

    public static int floor(int storey) {
        return 1 + storey * STOREY;
    }

    /** Every place of the plan that stays open. */
    public IntOpenHashSet open(Plan plan) {
        IntOpenHashSet out = new IntOpenHashSet();
        for (int storey = 0; storey < floors; storey++) {
            out.addAll(storey(plan, storey));
        }
        for (int i = 0; i + 2 < openings.length; i += 3) {
            int cell = openings[i];
            if (openings[i + 1] >= CLOSED) {
                out.remove(cell);
                continue;
            }
            for (int step = 0; step < THICKEST && wood(plan, cell); step++) {
                out.add(cell);
                cell = Cells.move(cell, openings[i + 1], 0, openings[i + 2]);
            }
        }
        return out;
    }

    /** The places of one storey, whether the tree has it already or not. Empty when the trunk is too thin there. */
    public static IntOpenHashSet storey(Plan plan, int storey) {
        IntOpenHashSet out = new IntOpenHashSet();
        int floor = floor(storey);
        int most = 0;
        for (int y = floor; y < floor + STOREY - 1; y++) {
            int layer = 0;
            for (int x = -THICKEST; x <= THICKEST; x++) {
                for (int z = -THICKEST; z <= THICKEST; z++) {
                    int cell = Cells.at(x, y, z);
                    if (inside(plan, cell)) {
                        out.add(cell);
                        layer++;
                    }
                }
            }
            most = y == floor ? layer : Math.min(most, layer);
        }
        if (most < SMALLEST) {
            out.clear();
        }
        return out;
    }

    private static boolean inside(Plan plan, int cell) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!wood(plan, Cells.move(cell, dx, 0, dz))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean wood(Plan plan, int cell) {
        int voxel = plan.voxel(cell);
        return voxel >= 0 && Voxel.part(voxel).wooden() && Voxel.part(voxel) != Part.HEART;
    }

    /**
     * The way through the wall from {@code cell}, the first one inside included in nothing: only wood, from the outside
     * in. Null when it does not lead into a room within a few blocks.
     */
    public int @Nullable [] through(Plan plan, int cell, int dx, int dz) {
        IntOpenHashSet rooms = new Room(floors, new int[0]).open(plan);
        int[] out = new int[THICKEST];
        int count = 0;
        while (count < THICKEST && wood(plan, cell)) {
            if (rooms.contains(cell)) {
                return count == 0 ? null : Arrays.copyOf(out, count);
            }
            out[count++] = cell;
            cell = Cells.move(cell, dx, 0, dz);
        }
        return null;
    }

    /** The same with one more opening, seen from outside: {@code dx} and {@code dz} lead in. */
    public Room with(int[] cells, int dx, int dz) {
        int[] all = Arrays.copyOf(openings, openings.length + 3);
        // Kept from its inner end, so that all of it stays open and new wood outside opens as well.
        all[openings.length] = cells[cells.length - 1];
        all[openings.length + 1] = -dx;
        all[openings.length + 2] = -dz;
        return new Room(floors, all);
    }

    /**
     * The same after the trunk grew around the door whose lower half stands in {@code door} and that goes {@code step}
     * blocks outwards with its wall: wood closes in beside and above it, and the way through the wall begins there.
     */
    public Room follow(Plan plan, int door, int step) {
        int low = covering(door);
        int high = covering(Cells.move(door, 0, 1, 0));
        if (low < 0 || high < 0) {
            return this;
        }
        IntOpenHashSet rooms = new Room(floors, new int[0]).open(plan);
        int dx = openings[low + 1];
        int dz = openings[low + 2];
        int there = Cells.move(door, dx * step, 0, dz * step);
        int[] all = openings.clone();
        for (int up = 0; up < 2 && step > 0; up++) {
            int at = up == 0 ? low : high;
            // Where the trunk did not get wider, the way keeps its inner end.
            if (rooms.contains(all[at])) {
                all[at] = Cells.move(there, 0, up, 0);
            }
        }
        IntOpenHashSet before = frame(door, dx, dz);
        IntOpenHashSet frame = frame(there, dx, dz);
        frame.removeIf(cell -> !rooms.contains(cell));
        IntArrayList out = new IntArrayList(all.length);
        for (int i = 0; i + 2 < all.length; i += 3) {
            if (all[i + 1] != FRAME || !before.contains(all[i])) {
                out.addElements(out.size(), all, i, 3);
            }
        }
        for (int cell : frame.toIntArray()) {
            out.add(cell);
            out.add(FRAME);
            out.add(0);
        }
        return new Room(floors, out.toIntArray());
    }

    /** So many blocks further out a door stands in the wall again: the first place that is not room from top to bottom. */
    public int moved(Plan plan, int door) {
        int low = covering(door);
        if (low < 0) {
            return 0;
        }
        IntOpenHashSet rooms = new Room(floors, new int[0]).open(plan);
        for (int step = 0; step < THICKEST; step++) {
            int down = Cells.move(door, openings[low + 1] * step, 0, openings[low + 2] * step);
            int up = Cells.move(down, 0, 1, 0);
            if (!wood(plan, down) || !wood(plan, up)) {
                return 0;
            }
            if (!rooms.contains(down) || !rooms.contains(up)) {
                return step;
            }
        }
        return 0;
    }

    /** Where the way that {@code cell} is part of begins in {@link #openings}; negative for none. */
    public int covering(int cell) {
        for (int i = 0; i + 2 < openings.length; i += 3) {
            int at = openings[i];
            for (int step = 0; step < THICKEST && openings[i + 1] < CLOSED; step++) {
                if (at == cell) {
                    return i;
                }
                at = Cells.move(at, openings[i + 1], 0, openings[i + 2]);
            }
        }
        return -1;
    }

    /** The place {@code step} blocks further out on the way that begins at {@code way}. */
    public int along(int way, int step) {
        return Cells.move(openings[way], openings[way + 1] * step, 0, openings[way + 2] * step);
    }

    /** Where a door stands in two ways above each other: at the inner end, but where both halves have the wall beside them. */
    public static int door(int[] low, int[] high) {
        int under = Cells.move(high[high.length - 1], 0, -1, 0);
        for (int cell : low) {
            if (cell == under) {
                return cell;
            }
        }
        return low[low.length - 1];
    }

    /** What is wood again only because a door has moved there. */
    public IntOpenHashSet frames() {
        IntOpenHashSet out = new IntOpenHashSet();
        for (int i = 0; i + 2 < openings.length; i += 3) {
            if (openings[i + 1] == FRAME) {
                out.add(openings[i]);
            }
        }
        return out;
    }

    /** The places beside and above a door that faces along {@code dx} and {@code dz}. */
    private static IntOpenHashSet frame(int door, int dx, int dz) {
        IntOpenHashSet out = new IntOpenHashSet();
        for (int up = 0; up < 2; up++) {
            for (int side = -1; side <= 1; side += 2) {
                out.add(Cells.move(door, dz * side, up, dx * side));
            }
        }
        out.add(Cells.move(door, 0, 2, 0));
        return out;
    }

    /** The same with a post at {@code post}, from the floor of its storey up to the ceiling. */
    public Room withPost(int post) {
        int[] all = Arrays.copyOf(openings, openings.length + 3 * (STOREY - 1));
        for (int up = 0; up < STOREY - 1; up++) {
            all[openings.length + 3 * up] = Cells.move(post, 0, up, 0);
            all[openings.length + 3 * up + 1] = CLOSED;
        }
        return new Room(floors, all);
    }

    public Room withFloor() {
        return new Room(floors + 1, openings);
    }

    /** A place that is open in this storey and the next one, beside a wall, nearest to {@code near}: for a ladder. */
    public static int shaft(Plan plan, int storey, int near) {
        IntOpenHashSet low = storey(plan, storey);
        IntOpenHashSet high = storey(plan, storey + 1);
        int best = Integer.MIN_VALUE;
        int nearest = Integer.MAX_VALUE;
        int floor = floor(storey);
        for (int cell : low.toIntArray()) {
            if (Cells.y(cell) != floor || !high.contains(Cells.move(cell, 0, STOREY, 0)) || wall(low, high, cell) == null) {
                continue;
            }
            int x = Cells.x(cell) - Cells.x(near);
            int z = Cells.z(cell) - Cells.z(near);
            int far = (x * x + z * z) * 1024 + (Cells.x(cell) + 16) * 32 + Cells.z(cell) + 16;
            if (far < nearest) {
                nearest = far;
                best = cell;
            }
        }
        return best;
    }

    /**
     * The way from {@code cell} to where a ladder can lean, as x and z; null for none. The storey above has its wall there.
     * Best is a wall all the way up; the lower room is often wider, and then a post has to stand there.
     */
    public static int @Nullable [] wall(IntOpenHashSet low, IntOpenHashSet high, int cell) {
        int[] best = null;
        for (int[] way : new int[][] {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}) {
            if (high.contains(Cells.move(cell, way[0], STOREY, way[1]))) {
                continue;
            }
            boolean all = true;
            for (int up = 0; up < STOREY - 1 && all; up++) {
                all = !low.contains(Cells.move(cell, way[0], up, way[1]));
            }
            if (all) {
                return way;
            }
            best = best == null ? way : best;
        }
        return best;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Room room && floors == room.floors && Arrays.equals(openings, room.openings);
    }

    @Override
    public int hashCode() {
        return floors * 31 + Arrays.hashCode(openings);
    }

    @Override
    public String toString() {
        return "Room[" + floors + " floors, " + openings.length / 3 + " openings]";
    }
}
