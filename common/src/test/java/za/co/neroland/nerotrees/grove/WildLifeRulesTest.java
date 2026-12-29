package za.co.neroland.nerotrees.grove;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.heart.Mood;

class WildLifeRulesTest {

    @Test
    void aGroveOfHappyTreesIsWorthMost() {
        assertEquals(1, WildLifeRules.health(Collections.nCopies(4, Mood.THRIVING)), 1e-9);
        assertEquals(1, WildLifeRules.health(Collections.nCopies(30, Mood.THRIVING)), 1e-9);
        assertEquals(0.25, WildLifeRules.health(List.of(Mood.THRIVING)), 1e-9);
    }

    @Test
    void hurtTreesHelpNobody() {
        assertEquals(0, WildLifeRules.health(List.of()));
        assertEquals(0, WildLifeRules.health(Collections.nCopies(9, Mood.WOUNDED)), 1e-9);
        for (Mood mood : Mood.values()) {
            double health = WildLifeRules.health(Collections.nCopies(5, mood));
            assertTrue(health >= 0 && health <= 1, mood.id());
        }
    }

    @Test
    void onceADayAlsoWhenTheClockGoesBack() {
        assertFalse(WildLifeRules.newDay(5, 5));
        assertTrue(WildLifeRules.newDay(5, 6));
        assertTrue(WildLifeRules.newDay(5, 2));
    }
}
