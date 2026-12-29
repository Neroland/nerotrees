package za.co.neroland.nerotrees.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OreRulesTest {

    private static final long DAY = 24_000;
    private static final long EVERY = 3 * DAY;

    @Test
    void anElderSensesTwiceAsFar() {
        assertEquals(24, OreRules.reach(false));
        assertEquals(48, OreRules.reach(true));
    }

    @Test
    void twoForEachOre() {
        assertEquals(new OreRules.Yield(2, 0), OreRules.yield(2, 100, 0));
        assertEquals(new OreRules.Yield(0, 0), OreRules.yield(2, 0, 0));
    }

    @Test
    void whatIsLeftOverIsNotLost() {
        int rest = 0;
        int all = 0;
        for (int ore = 0; ore < 100; ore++) {
            OreRules.Yield got = OreRules.yield(1, 33, rest);
            all += got.count();
            rest = got.rest();
        }
        assertEquals(33, all);
        assertEquals(0, rest);
    }

    @Test
    void oneStoneFillsInThreeDays() {
        OreRules.Refill two = OreRules.refill(0, 2 * DAY, EVERY, 5);
        assertEquals(0, two.stones());
        OreRules.Refill three = OreRules.refill(two.clock(), DAY, EVERY, 5);
        assertEquals(1, three.stones());
        assertEquals(0, three.clock());
    }

    /** However the time is cut up, the same number comes out, and never more than were drunk. */
    @Test
    void refillingFollowsTheClock() {
        for (long step : new long[] {100, 7_001, DAY, 5 * DAY}) {
            float clock = 0;
            int spent = 6;
            int back = 0;
            for (long time = step; time <= 9 * DAY; time += step) {
                OreRules.Refill done = OreRules.refill(clock, step, EVERY, spent);
                clock = done.clock();
                spent -= done.stones();
                back += done.stones();
            }
            assertEquals(9 * DAY / step * step / EVERY, back, "in steps of " + step);
        }
        assertEquals(2, OreRules.refill(0, 100 * DAY, EVERY, 2).stones());
        assertTrue(OreRules.refill(0, 1000 * DAY, EVERY, 60).stones() <= OreRules.REFILLS);
    }

    @Test
    void nothingRefillsWhenItIsOff() {
        assertEquals(new OreRules.Refill(0, 0), OreRules.refill(500, 1_000_000, 0, 5));
        assertEquals(new OreRules.Refill(0, 0), OreRules.refill(500, 1_000_000, EVERY, 0));
    }
}
