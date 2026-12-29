package za.co.neroland.nerotrees.move;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GaitTest {

    @Test
    void itBeginsAndEndsStanding() {
        for (double length : new double[] {0, 0.8, 2, 7, 40}) {
            int total = Gait.total(length);
            double before = 0;
            for (int t = 0; t <= total; t++) {
                double gone = Gait.gone(t, length);
                assertTrue(gone >= before - 1e-9 && gone - before <= Gait.FAST + 1e-9, "a jump at " + t + " of " + length);
                assertTrue(gone == before || Gait.high(t, length) > Gait.HIGH * 0.99, "it slides over the ground");
                before = gone;
            }
            assertEquals(length, before, 1e-6);
            assertEquals(0, Gait.high(0, length), 1e-9);
            assertEquals(0, Gait.high(total, length), 1e-9);
        }
    }

    @Test
    void aFootOnTheGroundStaysWhereItIs() {
        for (int leg = 0; leg < Gait.LEGS; leg++) {
            for (double gone = 0; gone < 20; gone += 0.01) {
                double next = gone + 0.01;
                if (Gait.lifted(leg, gone, Gait.HIGH) == 0 && Gait.lifted(leg, next, Gait.HIGH) == 0
                        && Gait.round(leg, next) > Gait.round(leg, gone)) {
                    assertEquals(gone + Gait.ahead(leg, gone, Gait.HIGH), next + Gait.ahead(leg, next, Gait.HIGH), 1e-6);
                }
            }
        }
    }

    @Test
    void someFeetAreAlwaysOnTheGround() {
        for (double gone = 0; gone < 20; gone += 0.05) {
            int stand = 0;
            for (int leg = 0; leg < Gait.LEGS; leg++) {
                stand += Gait.lifted(leg, gone, Gait.HIGH) == 0 ? 1 : 0;
            }
            assertTrue(stand >= 3, "only " + stand + " feet on the ground at " + gone);
        }
    }

    @Test
    void theTrunkDoesNotGoWithAFoot() {
        assertEquals(0, Gait.follows(1, 2, 8), 1e-9);
        assertEquals(1, Gait.follows(8, 2, 8), 1e-9);
        assertTrue(Gait.follows(4, 2, 8) < Gait.follows(6, 2, 8));
    }
}
