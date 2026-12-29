package za.co.neroland.nerotrees.ancestor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Wild Ancestors never meet, every chunk agrees on where they are, and an elder points the right way. */
class WildGridTest {

    private static final int REACH = 8;

    @Test
    void eachStaysInsideItsOwnSquare() {
        for (int side : new int[] {18, 25, 48, 1_000}) {
            for (int x = -3; x <= 3; x++) {
                for (int number = 0; number < WildGrid.TRIES; number++) {
                    int[] chunk = WildGrid.place(77, side, x, -x, number, REACH);
                    assertEquals(x, WildGrid.square(chunk[0] - REACH, side));
                    assertEquals(x, WildGrid.square(chunk[0] + REACH, side));
                    assertEquals(-x, WildGrid.square(chunk[1] - REACH, side));
                    assertEquals(-x, WildGrid.square(chunk[1] + REACH, side));
                    assertArrayEquals(chunk, WildGrid.place(77, side, x, -x, number, REACH));
                }
            }
        }
    }

    @Test
    void groundHasToBeLevel() {
        assertTrue(WildGrid.level(70, new int[] {68, 72}, new int[] {60, 80}, 3, 16));
        assertFalse(WildGrid.level(70, new int[] {66, 72}, new int[] {60, 80}, 3, 16));
        assertFalse(WildGrid.level(70, new int[] {68, 72}, new int[] {60, 90}, 3, 16));
    }

    @Test
    void anElderPointsTheRightWay() {
        for (String done : List.of("minecraft:full", "features", "minecraft:light")) {
            assertTrue(FarRoots.made(done), done);
        }
        for (String going : List.of("minecraft:noise", "carvers", "")) {
            assertFalse(FarRoots.made(going), going);
        }
        assertEquals("north", FarRoots.WAYS[FarRoots.eighth(0, -50)]);
        assertEquals("east", FarRoots.WAYS[FarRoots.eighth(50, 3)]);
        assertEquals("south", FarRoots.WAYS[FarRoots.eighth(-2, 50)]);
        assertEquals("west", FarRoots.WAYS[FarRoots.eighth(-50, 0)]);
    }
}
