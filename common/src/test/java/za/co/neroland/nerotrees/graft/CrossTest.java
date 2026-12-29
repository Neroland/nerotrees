package za.co.neroland.nerotrees.graft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.graft.Cross.Child;

class CrossTest {

    @Test
    void theSameBloomLeavesTheSameSeed() {
        for (int bloom = 0; bloom < 50; bloom++) {
            assertEquals(Cross.child("heartoak", 5, "veinroot", 9, bloom), Cross.child("heartoak", 5, "veinroot", 9, bloom));
            assertEquals(Cross.seeds(5, 9, bloom), Cross.seeds(5, 9, bloom));
        }
    }

    @Test
    void aThirdOfTheBloomsLeaveASeed() {
        int seeds = 0;
        for (int bloom = 0; bloom < 3000; bloom++) {
            seeds += Cross.seeds(77, 1234, bloom) ? 1 : 0;
        }
        assertEquals(1000, seeds, 120);
    }

    @Test
    void everyMixtureComesAndNoneIsPlain() {
        Set<Child> all = new HashSet<>();
        for (int bloom = 0; bloom < 500; bloom++) {
            Child child = Cross.child("heartoak", 5, "veinroot", 9, bloom);
            assertFalse(child.shape().equals(child.leaves()) && child.leaves().equals(child.gift()), child.toString());
            all.add(child);
        }
        assertEquals(6, all.size());
    }

    @Test
    void rareKindsComeFromTheirTwoParents() {
        assertEquals("airbloom", Cross.rare("heartoak", "lantern_willow"));
        assertEquals("airbloom", Cross.rare("lantern_willow", "heartoak"));
        assertNull(Cross.rare("heartoak", "veinroot"));
        int rare = 0;
        for (int bloom = 0; bloom < 3000; bloom++) {
            Child child = Cross.child("veinroot", bloom * 31L, "hollowheart", 9, bloom);
            boolean special = child.shape().equals("voidbloom");
            assertEquals(special, child.equals(new Child("voidbloom", "voidbloom", "voidbloom")));
            rare += special ? 1 : 0;
        }
        assertTrue(rare > 800 && rare < 1200, "" + rare);
    }
}
