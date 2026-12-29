package za.co.neroland.nerotrees.job;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BreathRulesTest {

    @Test
    void anElderReachesFurther() {
        assertEquals(8, BreathRules.reach(false));
        assertEquals(16, BreathRules.reach(true));
    }

    @Test
    void theSettingTurnsScrubbingOff() {
        assertEquals(0, BreathRules.scrubs(0, true));
        assertEquals(0, BreathRules.scrubs(-1, true));
        assertEquals(2, BreathRules.scrubs(2, false));
        assertEquals(6, BreathRules.scrubs(2, true));
    }

    @Test
    void onlyAWorldWithoutAirIsMadeFriendlier() {
        assertEquals(0, BreathRules.terraforms(false, true, true));
        assertEquals(0, BreathRules.terraforms(true, false, true));
        assertEquals(1, BreathRules.terraforms(true, true, false));
        assertEquals(2, BreathRules.terraforms(true, true, true));
    }
}
