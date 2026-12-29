package za.co.neroland.nerotrees.job;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** How much an elder helps a field, and what the heat of an Emberpalm is worth. */
class ElderHelpTest {

    @Test
    void aFieldGrowsByThePercentItSays() {
        int blocks = (2 * Fields.REACH + 1) * (2 * Fields.REACH + 1) * (2 * Fields.UP + 1);
        // 3 random ticks in 4096 blocks, for the hundred ticks between two thoughts.
        double usual = blocks * 300.0 / 4096;
        assertEquals(0, Fields.places(0));
        assertEquals(0.5, Fields.places(50) / usual, 0.01);
        assertEquals(3, Fields.places(300) / usual, 0.01);
    }

    @Test
    void anElderPalmGivesTwice() {
        assertEquals(800, DrinksHeat.energy(8, false));
        assertEquals(1_600, DrinksHeat.energy(8, true));
        assertEquals(0, DrinksHeat.energy(0, true));
    }
}
