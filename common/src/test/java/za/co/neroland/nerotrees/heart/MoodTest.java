package za.co.neroland.nerotrees.heart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class MoodTest {

    @Test
    void theWorstComesFirst() {
        assertEquals(Mood.WOUNDED, Mood.of(5, 0, false, false, true));
        assertEquals(Mood.THIRSTY, Mood.of(4, 0, true, true, true));
        assertEquals(Mood.DREAMING, Mood.of(0, 80, true, true, true));
        assertEquals(Mood.THRIVING, Mood.of(0, 80, true, true, false));
        assertEquals(Mood.CONTENT, Mood.of(0, 80, false, true, false));
        assertEquals(Mood.CONTENT, Mood.of(0, 80, true, false, false));
        assertEquals(Mood.CONTENT, Mood.of(0, 20, true, true, false));
    }

    /** Whatever keeps a tree from thriving is told, and a thriving one has nothing to complain about. */
    @Test
    void everyMoodHasItsReason() {
        for (int bits = 0; bits < 32; bits++) {
            for (float water : new float[] {0, 10, 39.9F, 40, 100}) {
                float hurt = (bits & 1) != 0 ? 20 : 0;
                boolean light = (bits & 2) != 0;
                boolean roomy = (bits & 4) != 0;
                boolean night = (bits & 8) != 0;
                int near = bits >> 4;
                Mood mood = Mood.of(hurt, water, light, roomy, night);
                List<Why> why = Why.of(hurt, water, light, roomy, night, near);
                boolean bad = why.stream().anyMatch(one -> one.good() < 0);
                assertTrue(mood != Mood.THRIVING || !bad, mood + " but " + why);
                assertTrue(mood != Mood.CONTENT || bad, mood + " but " + why);
                assertEquals(mood == Mood.WOUNDED, why.contains(Why.WOUNDED));
                assertEquals(near > 0, why.contains(Why.COMPANY));
                for (int i = 1; i < why.size(); i++) {
                    assertTrue(why.get(i - 1).good() <= why.get(i).good(), "good things before bad ones: " + why);
                }
            }
        }
    }
}
