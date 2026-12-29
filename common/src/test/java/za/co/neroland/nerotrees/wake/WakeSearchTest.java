package za.co.neroland.nerotrees.wake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Stage;

class WakeSearchTest {

    /** A trunk of six logs at x with a ball of leaves around its top; the foot is at y = -2. */
    private static int oak(int x, int y, int z) {
        if (x == 0 && z == 0 && y >= -2 && y <= 3) {
            return WakeSearch.LOG;
        }
        int far = Math.abs(x) + Math.abs(z) + Math.max(0, y - 3);
        return y >= 1 && y <= 5 && far >= 1 && far <= 3 ? far : WakeSearch.NOTHING;
    }

    @Test
    void findsTheWholeTreeFromAnyLog() {
        WakeSearch.Tree tree = WakeSearch.find(WakeSearchTest::oak);
        assertNotNull(tree);
        assertEquals(6, tree.logs().size());
        assertEquals(Cells.at(0, -2, 0), tree.foot());
        assertEquals(7, tree.height());
        assertTrue(tree.leaves().size() > 40);
    }

    @Test
    void aPostOrAWallIsNoTree() {
        assertNull(WakeSearch.find((x, y, z) -> x == 0 && z == 0 && Math.abs(y) < 5 ? WakeSearch.LOG : WakeSearch.NOTHING));
        assertNull(WakeSearch.find((x, y, z) -> z == 0 ? WakeSearch.LOG : 1), "endless wood stops the search");
    }

    @Test
    void leavesOfTheNeighbourStay() {
        // The neighbour's trunk is 5 away: leaves nearer to it say so, and are not taken.
        WakeSearch.Tree tree = WakeSearch.find((x, y, z) -> {
            if (y < 0 || y > 4 || z != 0) {
                return WakeSearch.NOTHING;
            }
            return x == 0 ? WakeSearch.LOG : x > 0 && x < 5 && y > 1 ? Math.min(x, 5 - x) : x < 0 && x > -3 && y > 1 ? -x
                    : WakeSearch.NOTHING;
        });
        assertNotNull(tree);
        for (int i = 0; i < tree.leaves().size(); i++) {
            assertTrue(Cells.x(tree.leaves().getInt(i)) <= 2);
        }
    }

    @Test
    void anOrdinaryTreeWakesAsASaplingOrGrownTreeNeverAnElder() {
        for (int height = 1; height < 60; height++) {
            int growth = WakeSearch.growth(height, 18);
            float age = WakeSearch.age(growth);
            assertTrue(growth >= Stage.SAPLING.growth() && growth < Stage.GROWN);
            assertTrue(age >= Stage.SAPLING.day() && age < Stage.ELDER.day());
        }
    }
}
