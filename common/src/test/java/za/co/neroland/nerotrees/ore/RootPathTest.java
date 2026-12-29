package za.co.neroland.nerotrees.ore;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.ints.IntArrayList;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Cells;

class RootPathTest {

    private static final IntArrayList HEART = IntArrayList.of(Cells.at(0, 0, 0));

    private static void joined(int[] way, int ore) {
        for (int i = 1; i <= way.length; i++) {
            int next = i == way.length ? ore : way[i];
            assertEquals(1, Math.abs(Cells.x(next) - Cells.x(way[i - 1])) + Math.abs(Cells.y(next) - Cells.y(way[i - 1]))
                    + Math.abs(Cells.z(next) - Cells.z(way[i - 1])), "a gap in the root");
        }
    }

    @Test
    void theShortestWayThroughPlainGround() {
        int ore = Cells.at(6, -10, 3);
        int[] way = RootPath.find(HEART, ore, cell -> RootPath.CHEAPEST, 8_000);
        assertNotNull(way);
        joined(way, ore);
        assertEquals(HEART.getInt(0), way[0]);
        assertEquals(19, way.length);
        assertArrayEquals(way, RootPath.find(HEART, ore, cell -> RootPath.CHEAPEST, 8_000));
    }

    @Test
    void aroundWhatItMayNotTouch() {
        int ore = Cells.at(0, -10, 0);
        // A floor somebody built, with one hole.
        int[] way = RootPath.find(HEART, ore,
                cell -> Cells.y(cell) == -5 && (Cells.x(cell) != 4 || Cells.z(cell) != 0) ? 0 : RootPath.CHEAPEST, 8_000);
        assertNotNull(way);
        joined(way, ore);
        for (int cell : way) {
            assertFalse(Cells.y(cell) == -5 && Cells.x(cell) != 4, "through the floor");
        }
    }

    @Test
    void itGivesUp() {
        assertNull(RootPath.find(HEART, Cells.at(0, -10, 0), cell -> Cells.y(cell) == -5 ? 0 : 2, 8_000));
        assertNull(RootPath.find(HEART, Cells.at(40, -40, 40), cell -> 2, 10));
    }

    @Test
    void itStartsFromTheNearestRoot() {
        int near = Cells.at(20, -8, 0);
        int[] way = RootPath.find(IntArrayList.of(HEART.getInt(0), near), Cells.at(23, -8, 0), cell -> 2, 8_000);
        assertNotNull(way);
        assertEquals(near, way[0]);
        assertTrue(way.length == 3);
    }
}
