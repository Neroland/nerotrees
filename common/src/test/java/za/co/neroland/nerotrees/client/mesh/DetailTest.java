package za.co.neroland.nerotrees.client.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DetailTest {

    @Test
    void aTreeThinsOutWithoutAStep() {
        assertEquals(1, Detail.share(0, 1));
        assertEquals(1, Detail.share(16, 1));
        float last = 1;
        for (double away = 16; away < 70; away += 0.1) {
            float now = Detail.share(away, 1);
            assertTrue(now <= last && last - now < 0.01F, "a step at " + away);
            last = now;
        }
        assertEquals(0, last);
        assertEquals(Detail.share(20, 1), Detail.share(40, 2), 1e-6);
        assertEquals(0, Detail.share(1, 0));
    }

    @Test
    void aCrowdStaysNearTheBudgetAndTheNearestKeepMost() {
        assertEquals(1, Detail.crowded(1, 30, Detail.BUDGET));
        assertEquals(0.5F, Detail.crowded(1, 30, Detail.BUDGET * 2), 1e-6);
        assertTrue(Detail.crowded(1, 0, Detail.BUDGET * 2) > 0.9F);
        assertTrue(Detail.crowded(1, 0, Detail.BUDGET * 2) > Detail.crowded(1, 8, Detail.BUDGET * 2));
    }

    @Test
    void theLastQuadsFadeByTheirSize() {
        assertEquals(700, Detail.count(1, 700));
        assertEquals(700, Detail.whole(1, 700));
        assertEquals(350, Detail.count(0.5F, 700));
        assertTrue(Detail.whole(0.5F, 700) < 350);
        assertEquals(0, Detail.count(0, 700));
        assertEquals(1, Detail.grown(1));
        assertTrue(Detail.grown(0.3F) > 1.2F);
    }

    @Test
    void theQuickSineIsOne() {
        for (double x = -50; x < 5_000; x += 0.137) {
            assertEquals(Math.sin(x), Sway.sin(x), 0.002, "at " + x);
        }
    }
}
