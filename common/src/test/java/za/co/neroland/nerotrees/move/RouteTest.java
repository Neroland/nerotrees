package za.co.neroland.nerotrees.move;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class RouteTest {

    private static Route.State run(Route route) {
        Route.State state = route.work(10);
        for (int i = 0; i < 2000 && state == Route.State.SEARCHING; i++) {
            state = route.work(10);
        }
        return state;
    }

    @Test
    void overAMeadowItGoesStraight() {
        Route route = new Route((x, z, from) -> 64, 0, 64, 0, 21, 64, 9, 60, 5000);
        assertEquals(Route.State.FOUND, run(route));
        List<int[]> way = route.way();
        assertArrayEquals(new int[] {0, 64, 0}, way.get(0));
        assertArrayEquals(new int[] {21, 64, 9}, way.get(way.size() - 1));
        double length = WalkWay.through(way, (x, z, from) -> 64).length();
        assertTrue(length < Math.hypot(21, 9) * 1.15, "a detour of " + length);
    }

    @Test
    void itGoesAroundAWall() {
        Route.Ground ground = (x, z, from) -> x >= 9 && x <= 11 && Math.abs(z) < 12 ? Route.NO : 64;
        Route route = new Route(ground, 0, 64, 0, 20, 64, 0, 60, 5000);
        assertEquals(Route.State.FOUND, run(route));
        List<int[]> way = route.way();
        for (int i = 1; i < way.size(); i++) {
            int[] a = way.get(i - 1);
            int[] b = way.get(i);
            for (int s = 0; s <= 20; s++) {
                long x = Math.round(a[0] + (b[0] - a[0]) * s / 20.0);
                long z = Math.round(a[2] + (b[2] - a[2]) * s / 20.0);
                assertTrue(x != 10 || Math.abs(z) >= 11, "through the wall at " + x + " " + z);
            }
        }
    }

    @Test
    void itGivesUpWhenThereIsNoWay() {
        Route.Ground ground = (x, z, from) -> Math.max(Math.abs(x), Math.abs(z)) == 8 || Math.max(Math.abs(x),
                Math.abs(z)) == 9 ? Route.NO : 64;
        assertEquals(Route.State.NONE, run(new Route(ground, 0, 64, 0, 30, 64, 0, 60, 5000)));
        // And when it is too far to look.
        assertEquals(Route.State.NONE, run(new Route((x, z, from) -> 64, 0, 64, 0, 60, 64, 0, 60, 40)));
    }

    @Test
    void overAHillItStaysOnTheGround() {
        Route.Ground hill = (x, z, from) -> 64 + (int) Math.round(5 * Math.exp(-(x - 15) * (x - 15) / 40.0));
        Route route = new Route(hill, 0, 64, 0, 30, 64, 0, 60, 5000);
        assertEquals(Route.State.FOUND, run(route));
        WalkWay way = WalkWay.through(route.way(), hill);
        assertArrayEquals(new double[] {0, 64, 0}, way.at(0), 1e-3);
        assertArrayEquals(new double[] {30, 64, 0}, way.at(way.length()), 1e-3);
        for (double gone = 0; gone < way.length(); gone += 0.5) {
            double[] at = way.at(gone);
            assertEquals(hill.floor((int) Math.round(at[0]), 0, 0), at[1], 1.3, "at " + at[0]);
        }
    }

    @Test
    void theNearestPlacesComeFirstAndThoseOnItsSide() {
        List<int[]> places = Spiral.around(3, 9, -1, 0);
        int[] first = places.get(0);
        assertEquals(-3, first[0]);
        assertEquals(0, first[1]);
        for (int[] place : places) {
            double far = Math.hypot(place[0], place[1]);
            assertTrue(far >= 3 && far <= 9);
        }
        assertNotEquals(0, places.size());
        assertEquals(places.size(), places.stream().map(place -> place[0] + " " + place[1]).distinct().count());
    }
}
