package za.co.neroland.nerotrees.tender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Stage;

class TenderRulesTest {

    @Test
    void timberTakesOnlyPlainGrownTrees() {
        for (Stage stage : Stage.values()) {
            assertEquals(stage == Stage.MATURE, TenderRules.fells(stage, false, 0, false));
        }
        assertFalse(TenderRules.fells(Stage.MATURE, true, 0, false));
        assertFalse(TenderRules.fells(Stage.MATURE, false, 1, false));
        assertFalse(TenderRules.fells(Stage.MATURE, false, 0, true));
    }

    @Test
    void aTreeIsFedNoFasterThanByAGoodGardener() {
        assertTrue(TenderRules.hungry(0, 5));
        assertFalse(TenderRules.hungry(100, 101));
        assertTrue(TenderRules.hungry(100, 100 + TenderRules.MEAL_EVERY / 20));
        assertTrue(TenderRules.hungry(900, 5), "a clock that starts again does not starve it");
        assertTrue(TenderRules.MEAL * 24_000 / TenderRules.MEAL_EVERY < 0.5F, "never half a day extra in a day");
    }

    @Test
    void theComparatorShowsWhatIsGathered() {
        assertEquals(0, TenderRules.signal(0, 576));
        assertEquals(1, TenderRules.signal(1, 576));
        assertEquals(15, TenderRules.signal(576, 576));
        assertEquals(0, TenderRules.signal(5, 0));
    }

    @Test
    void onePieceOfSapIsManyJobs() {
        assertEquals(40, TenderRules.SAP / TenderRules.JOB);
        assertTrue(TenderRules.SAP >= TenderRules.FELLING);
        assertEquals(TenderRules.Status.FULL, TenderRules.Status.byNumber(99));
    }
}
