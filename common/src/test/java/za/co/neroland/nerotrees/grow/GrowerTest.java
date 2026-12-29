package za.co.neroland.nerotrees.grow;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import org.junit.jupiter.api.Test;

class GrowerTest {

    private static final int MOST_BLOCKS = 6000;

    private static Shape shape(Habit habit) {
        return new Shape(habit, 30, 13, 2.5F, 12, 4, 0.35F, 0.5F, 7, Paint.RISING, 8);
    }

    @Test
    void theSameTreeComesOutTheSame() {
        for (Habit habit : Habit.values()) {
            Plan one = Grower.plan(Body.of(42, shape(habit)), 1000);
            Plan two = Grower.plan(Body.of(42, shape(habit)), 1000);
            assertArrayEquals(one.order(), two.order());
        }
    }

    @Test
    void aSeedIsOneBlock() {
        assertEquals(1, Grower.plan(Body.of(1, shape(Habit.ROUND)), 0).size());
    }

    @Test
    void allWoodHangsTogetherAndStaysInReach() {
        for (Habit habit : Habit.values()) {
            for (int seed = 0; seed < 12; seed++) {
                for (int growth = 0; growth <= 1000; growth += 125) {
                    Plan plan = Grower.plan(Body.of(seed, shape(habit)), growth);
                    String who = habit + " seed " + seed + " growth " + growth;
                    assertTrue(plan.width() <= Shape.WIDEST, who);
                    assertTrue(plan.size() <= MOST_BLOCKS, who + " has " + plan.size());
                    IntOpenHashSet wood = new IntOpenHashSet();
                    for (int cell : plan.order()) {
                        if (Voxel.part(plan.voxel(cell)).wooden()) {
                            wood.add(cell);
                        }
                    }
                    assertEquals(wood.size(), reached(wood), who);
                }
            }
        }
    }

    private static int reached(IntOpenHashSet wood) {
        IntOpenHashSet seen = new IntOpenHashSet();
        ArrayDeque<Integer> open = new ArrayDeque<>();
        int heart = Cells.at(0, 0, 0);
        seen.add(heart);
        open.add(heart);
        while (!open.isEmpty()) {
            int cell = open.poll();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int next = Cells.move(cell, dx, dy, dz);
                        if (wood.contains(next) && seen.add(next)) {
                            open.add(next);
                        }
                    }
                }
            }
        }
        return seen.size();
    }

    @Test
    void growingKeepsMostWood() {
        for (Habit habit : Habit.values()) {
            Plan young = Grower.plan(Body.of(9, shape(habit)), 900);
            Plan old = Grower.plan(Body.of(9, shape(habit)), 1000);
            assertTrue(old.size() > young.size() * 0.95, habit.id());
        }
    }

    @Test
    void cellsKeepTheirPlaces() {
        for (int v : new int[] {-511, -1, 0, 1, 300, 511}) {
            assertEquals(v, Cells.x(Cells.at(v, 3, -4)));
            assertEquals(v, Cells.y(Cells.at(3, v, -4)));
            assertEquals(v, Cells.z(Cells.at(3, -4, v)));
        }
    }
}
