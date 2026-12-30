package za.co.neroland.nerotrees.move;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Habit;
import za.co.neroland.nerotrees.grow.Paint;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Shape;
import za.co.neroland.nerotrees.grow.Stage;

class LegsTest {

    @Test
    void everyLegIsWoodAndTheTrunkIsNone() {
        for (Habit habit : Habit.values()) {
            for (int seed = 0; seed < 4; seed++) {
                Plan plan = Grower.plan(Body.of(seed, new Shape(habit, 30, 13, 2.5F, 12, 4, 0.35F, 0.5F, 7, Paint.RISING, 8)),
                        Stage.GROWN);
                int[] own = plan.order().clone();
                var wood = Legs.wood(plan, own);
                for (float hip : new float[] {0, 8}) {
                    Legs legs = Legs.of(plan, own, hip);
                    int with = 0;
                    for (int cell : own) {
                        int leg = legs.leg(cell);
                        if (leg < 0) {
                            continue;
                        }
                        with++;
                        assertTrue(leg < Gait.LEGS, habit + " has a leg " + leg);
                        assertTrue(wood.contains(cell) || hip == 0, habit + ": a leaf is a leg");
                        double follows = legs.follows(leg, Cells.x(cell), Cells.y(cell), Cells.z(cell));
                        assertTrue(follows >= 0 && follows <= 1, habit + " goes " + follows);
                    }
                    assertTrue(with > 0, habit + " has no legs");
                    assertEquals(hip > 0, legs.high());
                    assertTrue(legs.leg(Cells.at(0, 1, 0)) < 0, "the middle of the trunk is no leg");
                }
            }
        }
    }
}
