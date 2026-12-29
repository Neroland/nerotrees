package za.co.neroland.nerotrees.heart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Stage;

class GrowthTest {

    @Test
    void aTreeNeverShrinksWhileItAges() {
        Stage stage = Stage.SEED;
        int blooms = 0;
        int last = 0;
        for (float age = 0; age < 60; age += 0.05F) {
            if (Growth.blooms(age, blooms, stage)) {
                blooms++;
            }
            stage = Growth.stage(age, blooms, stage);
            int now = Growth.at(age, stage);
            assertTrue(now >= last, "at day " + age);
            last = now;
        }
        assertEquals(Stage.ELDER, stage);
        assertEquals(Stage.GROWN, last);
    }

    @Test
    void anElderHasBloomedThreeTimes() {
        assertEquals(Stage.MATURE, Growth.stage(100, Growth.BLOOMS - 1, Stage.SEED));
        assertEquals(Stage.ELDER, Growth.stage(Stage.ELDER.day(), Growth.BLOOMS, Stage.SEED));
    }

    @Test
    void nothingBecomesAnAncestorByAgeAlone() {
        assertEquals(Stage.ELDER, Growth.stage(10_000, 1_000, Stage.ELDER));
    }

    @Test
    void foodNeverSkipsAStage() {
        for (Stage stage : Stage.values()) {
            float fed = Growth.fed(stage.day(), 1_000, stage);
            assertTrue(fed >= stage.day());
            assertEquals(stage, Growth.stage(fed, 0, stage));
        }
    }

    @Test
    void onlyLivingGrownTreesBloom() {
        assertFalse(Growth.blooms(100, 0, Stage.SAPLING));
        assertFalse(Growth.blooms(100, 0, Stage.ANCESTOR));
        assertTrue(Growth.blooms(Growth.FIRST_BLOOM, 0, Stage.MATURE));
    }
}
