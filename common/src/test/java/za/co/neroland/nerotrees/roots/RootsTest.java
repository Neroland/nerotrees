package za.co.neroland.nerotrees.roots;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import za.co.neroland.nerotrees.grow.Cells;

/** Every Ancestor can be walked from its door to its Heart and into every room, and its hollows are closed. */
class RootsTest {

    private static final Hall[] LIFE = {Hall.GEODE, Hall.LARDER, Hall.POOL, Hall.SCAR, Hall.DRY, Hall.MOSS, Hall.AMBER};

    static RootPlan plan(int i) {
        List<Hall> rooms = new ArrayList<>();
        for (int k = 0; k < LIFE.length; k++) {
            if (Cells.chance(i, k, 9, 9) < (i % 4 + 1) * 0.3F) {
                rooms.add(LIFE[(k + i) % LIFE.length]);
            }
        }
        boolean wild = i % 5 == 4;
        int depth = i % 7 == 3 ? 40 + i % 24 : 64;
        return new RootPlan(i * 7919L + 13, i, wild ? 100 : 64, depth, 1.5F + i % 8 * 0.45F, rooms);
    }

    static Int2IntOpenHashMap all(Roots roots, int x0, int z0) {
        Int2IntOpenHashMap out = new Int2IntOpenHashMap();
        out.defaultReturnValue(-1);
        for (int[] piece : roots.pieces(x0, z0)) {
            Roots.Slice slice = roots.slice(piece[0], piece[1]);
            for (int i = 0; i < slice.shell().length; i++) {
                assertEquals(-1, out.put(slice.shell()[i], slice.shellBits()[i]));
            }
            for (int i = 0; i < slice.hollow().length; i++) {
                assertEquals(-1, out.put(slice.hollow()[i], slice.hollowBits()[i]));
            }
        }
        return out;
    }

    private static boolean free(Int2IntOpenHashMap all, int cell, boolean gifts) {
        int bit = all.get(cell);
        // Over the grass there is nothing but air.
        return bit == -1 ? Cells.y(cell) >= 0 : !Bit.bit(bit).solid() || gifts && Bit.bit(bit) == Bit.GIFT_DOOR;
    }

    /** How high somebody stands in a place, in half blocks from its bottom; -1 when nobody can stand there. */
    private static int stands(Int2IntOpenHashMap all, int cell, boolean gifts) {
        if (!free(all, cell, gifts) || !free(all, Cells.move(cell, 0, 1, 0), gifts)) {
            return -1;
        }
        int bit = all.get(cell);
        if (bit != -1 && Bit.bit(bit) == Bit.SLAB) {
            return free(all, Cells.move(cell, 0, 2, 0), gifts) ? 1 : -1;
        }
        int under = all.get(Cells.move(cell, 0, -1, 0));
        boolean water = bit != -1 && Bit.bit(bit) == Bit.WATER || under != -1 && Bit.bit(under) == Bit.WATER;
        boolean ground = under == -1 ? Cells.y(cell) == 0 : Bit.bit(under).solid();
        return ground || water ? 0 : -1;
    }

    /** Everywhere somebody gets by walking, without ever jumping. */
    static IntOpenHashSet walk(Int2IntOpenHashMap all, int from, boolean gifts) {
        IntOpenHashSet seen = new IntOpenHashSet();
        ArrayDeque<Integer> todo = new ArrayDeque<>();
        seen.add(from);
        todo.add(from);
        while (!todo.isEmpty()) {
            int at = todo.poll();
            int here = Cells.y(at) * 2 + stands(all, at, gifts);
            for (int side = 0; side < 4; side++) {
                int next = Cells.move(at, side == 0 ? 1 : side == 1 ? -1 : 0, 0, side == 2 ? 1 : side == 3 ? -1 : 0);
                if (Math.abs(Cells.x(next)) > 110 || Math.abs(Cells.z(next)) > 110) {
                    continue;
                }
                for (int up = 1; up >= -1; up--) {
                    int cell = Cells.move(next, 0, up, 0);
                    int stand = stands(all, cell, gifts);
                    if (stand >= 0 && Math.abs(Cells.y(cell) * 2 + stand - here) <= 1 && seen.add(cell)) {
                        todo.add(cell);
                    }
                }
            }
        }
        return seen;
    }

    private static boolean near(IntOpenHashSet walked, int cell, int reach) {
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                for (int y = -1; y <= 1; y++) {
                    if (walked.contains(Cells.move(cell, x, y, z))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Test
    void everyRoomCanBeWalkedTo() {
        int relaxed = 0;
        int most = 0;
        int count = Integer.getInteger("roots", 40);
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Roots roots = new Roots(plan(i));
            relaxed += roots.attempts() >= 48 ? 1 : 0;
            most = Math.max(most, roots.attempts());
            Int2IntOpenHashMap all = all(roots, i % 16, -i % 16);
            IntOpenHashSet walked = walk(all, roots.doorstep(), false);
            IntOpenHashSet gifted = walk(all, roots.doorstep(), true);
            for (Layout.Room room : roots.layout().rooms) {
                int cell = Cells.at(Math.round(room.x), room.floor, Math.round(room.z));
                boolean gift = roots.layout().tunnels.stream().anyMatch(t -> t.to == room && t.gift);
                if (!near(gift ? gifted : walked, cell, room.kind == Hall.POOL ? 7 : 4)) {
                    bad.add(i + " " + room.kind + " " + room.number + " " + roots.plan() + " after " + roots.attempts());
                }
                if (gift && near(walked, cell, 2)) {
                    bad.add(i + " a closed door that does not close " + room.number);
                }
            }
        }
        assertEquals(List.of(), bad.subList(0, Math.min(8, bad.size())), bad.size() + " rooms, " + relaxed + " of " + count + " relaxed");
        assertTrue(relaxed == 0 || count > 500 && relaxed * 200 < count, relaxed + " did not fit; most tries " + most);
    }

    @Test
    void theHollowIsClosed() {
        for (int i = 0; i < 12; i++) {
            Int2IntOpenHashMap all = all(new Roots(plan(i)), 0, 0);
            all.int2IntEntrySet().forEach(e -> {
                int cell = e.getIntKey();
                if (!Bit.bit(e.getIntValue()).shell() && Cells.y(cell) < -1) {
                    for (int[] side : new int[][] {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}) {
                        assertTrue(all.containsKey(Cells.move(cell, side[0], side[1], side[2])),
                                () -> "open at " + Cells.x(cell) + " " + Cells.y(cell) + " " + Cells.z(cell));
                    }
                }
            });
        }
    }

    @Test
    void itStaysInItsBoundsAndNearBedrock() {
        for (int i = 0; i < 20; i++) {
            RootPlan plan = plan(i);
            all(new Roots(plan), 0, 0).keySet().forEach(cell -> {
                assertTrue(Cells.y(cell) >= -plan.depth(), "too deep");
                assertTrue(Math.abs(Cells.x(cell)) <= plan.radius() + 2 && Math.abs(Cells.z(cell)) <= plan.radius() + 2, "too wide");
            });
        }
    }

    @Test
    void piecesDoNotDependOnTheGrid() {
        Roots roots = new Roots(plan(6));
        assertEquals(all(roots, 0, 0), all(new Roots(plan(6)), 5, 11));
        Roots.Slice a = roots.slice(0, 0);
        assertArrayEquals(a.hollowBits(), new Roots(plan(6)).slice(0, 0).hollowBits());
    }

    @Test
    void theRoomsAreTheLifeOfTheTree() {
        RootPlan plan = new RootPlan(5, 1, 64, 64, 2, List.of(Hall.GEODE, Hall.SCAR, Hall.AMBER));
        Roots roots = new Roots(plan);
        Set<Bit> seen = new HashSet<>();
        all(roots, 0, 0).values().forEach(bit -> seen.add(Bit.bit(bit)));
        assertTrue(seen.containsAll(List.of(Bit.GEODE, Bit.CRYSTAL, Bit.SCAR, Bit.CHARRED, Bit.AMBER, Bit.SCENE, Bit.HEART, Bit.KNOT,
                Bit.PULSE_DOOR, Bit.VEIN)), seen.toString());
        assertTrue(!seen.contains(Bit.WATER) && !seen.contains(Bit.FRUIT) && !seen.contains(Bit.CRACKED), seen.toString());
        assertTrue(roots.vein().size() > 40);
    }
}
