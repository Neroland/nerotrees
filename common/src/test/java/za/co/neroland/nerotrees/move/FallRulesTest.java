package za.co.neroland.nerotrees.move;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class FallRulesTest {

    private static double[] all(double degrees) {
        double[] out = new double[FallRules.WAYS];
        Arrays.fill(out, degrees);
        return out;
    }

    @Test
    void everyWayFindsItself() {
        for (int way = 0; way < FallRules.WAYS; way++) {
            assertEquals(way, FallRules.way(FallRules.x(way) * 5, FallRules.z(way) * 5));
            assertEquals(1, Math.hypot(FallRules.x(way), FallRules.z(way)), 1e-9);
        }
        // North is away from somebody who stands in the south.
        assertEquals(0, FallRules.way(0, -1));
        assertEquals(2, FallRules.way(1, 0.2));
    }

    @Test
    void itFallsAwayFromWhoeverCutsItWhenItCan() {
        assertEquals(3, FallRules.pick(3, all(90)));
    }

    @Test
    void itTurnsAsLittleAsItCanTowardsFreeGround() {
        double[] degrees = all(20);
        degrees[5] = 88;
        degrees[7] = 88;
        assertEquals(5, FallRules.pick(4, degrees));
        assertEquals(7, FallRules.pick(0, degrees));
    }

    @Test
    void itTakesTheLowestPlaceWhenNoWayIsFree() {
        double[] degrees = all(35);
        degrees[6] = 55;
        assertEquals(6, FallRules.pick(1, degrees));
        assertEquals(-1, FallRules.pick(1, all(10)));
    }

    @Test
    void itLiesFlatOnFlatGroundAndLeansOnAWall() {
        double[] floors = new double[12];
        assertEquals(90, FallRules.lands(floors, 12), 0.01);
        floors[5] = 6;
        assertEquals(45, FallRules.lands(floors, 12), 0.01);
        Arrays.fill(floors, -8);
        assertTrue(FallRules.lands(floors, 12) > 90, "it hangs down a slope");
        // A wall out of its reach.
        Arrays.fill(floors, 0);
        floors[11] = 30;
        assertEquals(90, FallRules.lands(floors, 12), 0.01);
    }

    @Test
    void itFallsFasterAndFasterAndComesToRest() {
        int ticks = FallRules.ticks(14);
        double before = 0;
        double speed = 0;
        for (int t = 1; t <= ticks; t++) {
            double now = FallRules.angle(t, ticks, 90);
            assertTrue(now - before >= speed - 1e-9, "it slows down in the air");
            speed = now - before;
            before = now;
        }
        assertEquals(90, before, 1e-9);
        assertEquals(90, FallRules.angle(ticks + FallRules.LIES, ticks, 90), 1e-9);
        assertTrue(ticks >= 30 && ticks <= 44, "about two seconds");
    }

    @Test
    void biggerTreesTakeLonger() {
        assertEquals(1, FallRules.cut(0), 1e-6);
        assertTrue(FallRules.cut(30) < FallRules.cut(10));
        assertEquals(FallRules.cut(200), FallRules.cut(5000), 1e-6);
    }
}
