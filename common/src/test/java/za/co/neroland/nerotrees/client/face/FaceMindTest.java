package za.co.neroland.nerotrees.client.face;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.heart.Mood;

class FaceMindTest {

    private static final FaceStyle STYLE = FaceStyle.of("heartoak", 1);

    private static void live(FaceMind mind, Mood mood, int from, int ticks, double far) {
        for (int i = 0; i < ticks; i++) {
            mind.step(mood, from + i, far, 1, 0, false, STYLE, 7);
        }
    }

    @Test
    void itWakesForSomebodyNearAndDozesOffAlone() {
        FaceMind mind = new FaceMind();
        live(mind, Mood.CONTENT, 0, 60, 100);
        assertTrue(mind.look().lid() > 0.6F);
        // Between the two distances it stays as it is.
        live(mind, Mood.CONTENT, 60, 60, 20);
        assertTrue(mind.look().lid() > 0.6F);
        live(mind, Mood.CONTENT, 120, 60, 6);
        assertTrue(mind.look().lid() < 0.2F);
        live(mind, Mood.CONTENT, 180, 60, 20);
        assertTrue(mind.look().lid() < 0.2F);
        assertTrue(mind.gazeX() > 0.9F, "it does not look at them");
    }

    @Test
    void itBlinksNowAndThenAndOpensItsEyesAgain() {
        FaceMind mind = new FaceMind();
        int blinks = 0;
        boolean shut = false;
        for (int i = 0; i < 1_200; i++) {
            mind.step(Mood.THRIVING, i, 4, 0, 0, false, STYLE, 3);
            boolean now = mind.lid(false) > 0.9F;
            blinks += now && !shut ? 1 : 0;
            shut = now;
        }
        assertTrue(blinks >= 5 && blinks <= 20, blinks + " blinks in a minute");
    }

    @Test
    void aCutMakesItWinceForAMoment() {
        FaceMind mind = new FaceMind();
        live(mind, Mood.THRIVING, 0, 40, 5);
        mind.feel(FaceMind.Feeling.HURT, 40);
        live(mind, Mood.THRIVING, 40, 10, 5);
        assertTrue(mind.look().curve() < 0);
        live(mind, Mood.THRIVING, 50, 80, 5);
        assertTrue(mind.look().curve() > 0.9F);
    }

    @Test
    void withReducedMotionNothingMovesByItself() {
        FaceMind mind = new FaceMind();
        mind.step(Mood.CONTENT, 0, 5, 0.4F, 0, true, STYLE, 3);
        float lid = mind.lid(false);
        for (int i = 1; i < 600; i++) {
            mind.step(Mood.CONTENT, i, 5, 0.4F, 0, true, STYLE, 3);
            assertEquals(lid, mind.lid(false), 1e-6);
            assertEquals(0, mind.breath());
        }
    }

    @Test
    void anAncestorIsStillForGood() {
        FaceMind mind = FaceMind.carved();
        assertEquals(1, mind.lid(false));
        assertEquals(1, mind.lid(true));
        assertEquals(0, mind.breath());
    }

    @Test
    void theEndsOfABlinkMeet() {
        assertEquals(0, FaceMind.blink(-1));
        assertEquals(1, FaceMind.blink(4));
        assertEquals(0, FaceMind.blink(11), 1e-6);
    }
}
