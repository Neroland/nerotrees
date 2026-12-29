package za.co.neroland.nerotrees.wild;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.levelgen.structure.BoundingBox;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Stage;

class WildRulesTest {

    @Test
    void oneInSixChunksAndNoneWhenOff() {
        int here = 0;
        for (int i = 0; i < 6_000; i++) {
            here += WildRules.here(6, i / 6_000F) ? 1 : 0;
            assertFalse(WildRules.here(0, i / 6_000F));
        }
        assertEquals(1_000, here, 2);
    }

    @Test
    void smallChancesLeaveChunksWithoutATree() {
        float[] chances = {0.2F, 0.3F};
        assertEquals(0, WildRules.pick(chances, 0.1F));
        assertEquals(1, WildRules.pick(chances, 0.4F));
        assertEquals(-1, WildRules.pick(chances, 0.6F));
        // Together above 1 every chunk gets one.
        assertEquals(1, WildRules.pick(new float[] {0.9F, 0.9F}, 0.99F));
        assertEquals(-1, WildRules.pick(new float[0], 0));
    }

    @Test
    void agesStayInsideTheirStage() {
        int elders = 0;
        for (int i = 0; i < 100; i++) {
            for (float part = 0; part < 1; part += 0.24F) {
                WildRules.Age age = WildRules.age(i / 100F, part);
                assertTrue(age.age() >= age.stage().day() && age.age() < Stage.ANCESTOR.day());
                assertTrue(age.stage() != Stage.SAPLING || age.age() < Stage.MATURE.day());
                assertTrue(age.stage() != Stage.MATURE || age.age() < Stage.ELDER.day());
            }
            elders += WildRules.age(i / 100F, 0).stage() == Stage.ELDER ? 1 : 0;
        }
        assertEquals(10, elders, 1);
    }

    @Test
    void boxesMeet() {
        int[] a = {0, 0, 10, 10};
        assertTrue(WildRules.meets(a, new int[] {12, 0, 20, 10}, 2));
        assertFalse(WildRules.meets(a, new int[] {13, 0, 20, 10}, 2));
        assertFalse(WildRules.meets(a, new int[] {0, -9, 10, -3}, 2));
    }

    @Test
    void aTreeKeepsOffHousesButNotOffWhatLiesDeepBelow() {
        BoundingBox house = new BoundingBox(100, 64, 100, 110, 72, 110);
        assertTrue(WildRules.inTheWay(house, 105, 64, 105, 9));
        assertTrue(WildRules.inTheWay(house, 119, 66, 105, 9));
        assertFalse(WildRules.inTheWay(house, 120, 66, 105, 9));
        assertFalse(WildRules.inTheWay(house, 105, 64, 90, 9));
        BoundingBox mine = new BoundingBox(100, 10, 100, 110, 20, 110);
        assertFalse(WildRules.inTheWay(mine, 105, 64, 105, 9));
    }
}
