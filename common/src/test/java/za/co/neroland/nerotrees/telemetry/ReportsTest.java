package za.co.neroland.nerotrees.telemetry;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Only a player's own game reports, and only when they have not turned it off. */
class ReportsTest {

    @Test
    void gamesOfDevelopersAndTestsStaySilent() {
        assertFalse(NeroTreesTelemetry.reports(true, true));
        assertFalse(NeroTreesTelemetry.reports(false, true));
        assertFalse(NeroTreesTelemetry.reports(false, false));
        assertTrue(NeroTreesTelemetry.reports(true, false));
    }

    @Test
    void nothingIsSentFromHere() {
        assertFalse(NeroTreesTelemetry.isActive());
        assertFalse(NeroTreesTelemetry.sendTestEvent("test"));
    }
}
