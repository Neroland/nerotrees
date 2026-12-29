package za.co.neroland.nerotrees.grow;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BoughsTest {

    @Test
    void aBoughIsFreeWoodHighUpAndOutOnALimb() {
        for (Habit habit : Habit.values()) {
            Plan plan = Grower.plan(Body.of(7, new Shape(habit, 30, 13, 2.5F, 12, 4, 0.35F, 0.5F, 7, Paint.RISING, 8)), 1000);
            int last = Integer.MAX_VALUE;
            for (int cell : Boughs.of(plan)) {
                int below = Cells.move(cell, 0, -1, 0);
                assertFalse(plan.has(cell), habit + " grows there");
                assertTrue(plan.has(below) && Voxel.part(plan.voxel(below)).wooden(), habit + ": no wood below");
                assertTrue(Cells.y(cell) > 4, habit + ": too low");
                int far = Cells.x(cell) * Cells.x(cell) + Cells.z(cell) * Cells.z(cell);
                assertTrue(far <= last, habit + ": not the furthest first");
                last = far;
            }
        }
    }

    @Test
    void aSeedHasNone() {
        assertTrue(Boughs.of(Grower.plan(Body.of(1, new Shape(Habit.ROUND, 30, 13, 2.5F, 12, 4, 0.35F, 0.5F, 7,
                Paint.RISING, 8)), 0)).length == 0);
    }
}
