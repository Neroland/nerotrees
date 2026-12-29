package za.co.neroland.nerotrees.grove;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Stage;

class RootwebRulesTest {

    @Test
    void rootsGrowWithTheTree() {
        float young = RootwebRules.reach(8, Stage.SAPLING.growth());
        float old = RootwebRules.reach(8, Stage.GROWN);
        assertTrue(young < old);
        assertEquals(11, old, 0.01F);
        assertTrue(RootwebRules.touch(22, 0, old, old));
        assertFalse(RootwebRules.touch(22, 3, old, old));
    }

    @Test
    void aRowOfTreesIsOneWeb() {
        // Each touches the next only.
        RootwebRules.Web<Integer> web = RootwebRules.web(3, i -> List.of(i - 1, i + 1).stream()
                .filter(n -> n >= 0 && n < 6).toList());
        assertEquals(List.of(3, 2, 4, 1, 5, 0), web.trees());
        assertArrayEquals(new int[] {-1, 0, 0, 1, 2, 3}, web.from());
        assertEquals(RootwebRules.MOST, RootwebRules.web(0, i -> List.of(i + 1)).trees().size());
    }

    @Test
    void oneTreeByAPondKeepsFiveHappy() {
        assertTrue(RootwebRules.supplied(1, 4));
        assertFalse(RootwebRules.supplied(1, 5));
        assertTrue(RootwebRules.supplied(2, 9));
        assertFalse(RootwebRules.supplied(0, 0));
    }
}
