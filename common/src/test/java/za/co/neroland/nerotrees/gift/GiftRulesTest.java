package za.co.neroland.nerotrees.gift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import it.unimi.dsi.fastutil.ints.IntArrayList;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Habit;
import za.co.neroland.nerotrees.grow.Paint;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Shape;
import za.co.neroland.nerotrees.grow.Stage;

class GiftRulesTest {

    @Test
    void onlyGrownTreesBear() {
        for (Stage stage : Stage.values()) {
            boolean bears = stage == Stage.MATURE || stage == Stage.ELDER;
            assertEquals(bears, GiftRules.slots(stage, false) > 0, stage.id());
            assertEquals(bears, GiftRules.graftSlots(stage) > 0, stage.id());
        }
    }

    @Test
    void whatATreeGivesInADay() {
        // Four gifts in a day and a half on a content mature tree, eight on an elder.
        assertEquals(4 / 1.5F, GiftRules.perDay(Stage.MATURE, 100, 1, false), 0.001F);
        assertEquals(8 / 1.5F, GiftRules.perDay(Stage.ELDER, 100, 1, false), 0.001F);
        assertEquals(4 / 1.5F, GiftRules.perDay(Stage.ELDER, 50, 1, false), 0.001F);
        assertEquals(0, GiftRules.perDay(Stage.ELDER, 0, 1, false));
        assertEquals(0, GiftRules.perDay(Stage.SAPLING, 100, 1, false));
    }

    @Test
    void giftsHangBelowTheCrownAndApart() {
        for (Habit habit : Habit.values()) {
            for (int seed = 0; seed < 6; seed++) {
                Plan plan = Grower.plan(Body.of(seed, new Shape(habit, 30, 13, 2.5F, 12, 4, 0.35F, 0.5F, 7,
                        Paint.RISING, 8)), Stage.GROWN);
                IntArrayList all = GiftRules.places(plan, 0, seed, new IntArrayList(), 8);
                String who = habit + " " + seed;
                assertEquals(8, all.size(), who);
                assertEquals(all, GiftRules.places(plan, 0, seed, new IntArrayList(), 8), who);
                for (int i = 0; i < all.size(); i++) {
                    int cell = all.getInt(i);
                    assertFalse(plan.has(cell), who);
                    assertTrue(plan.has(Cells.move(cell, 0, 1, 0)), who);
                    assertTrue(Cells.y(cell) >= 2, who + " hangs on the ground");
                    for (int j = 0; j < i; j++) {
                        int other = all.getInt(j);
                        assertTrue(Math.max(Math.max(Math.abs(Cells.x(cell) - Cells.x(other)),
                                Math.abs(Cells.y(cell) - Cells.y(other))),
                                Math.abs(Cells.z(cell) - Cells.z(other))) >= 3, who + " touch");
                    }
                }
                // The next ones keep away from those that hang.
                for (int cell : GiftRules.places(plan, 0, seed, all, 4)) {
                    assertFalse(all.contains(cell), who);
                }
            }
        }
    }

    @Test
    void everyLarderBranchBringsAnotherFood() {
        List<String> foods = List.of("bread", "melon", "plum");
        assertEquals("bread", GiftRules.food("melon", foods, 0));
        assertEquals("plum", GiftRules.food("melon", foods, 1));
        assertNull(GiftRules.food("melon", foods, 2));
    }
}
