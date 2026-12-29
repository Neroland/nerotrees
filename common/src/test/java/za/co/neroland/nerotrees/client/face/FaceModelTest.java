package za.co.neroland.nerotrees.client.face;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Habit;
import za.co.neroland.nerotrees.grow.Paint;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Shape;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Mood;

class FaceModelTest {

    private static final List<String> SPECIES = List.of("heartoak", "veinroot", "larder_tree", "lantern_willow",
            "strider_elm", "hollowheart", "thornguard", "airbloom", "emberpalm", "frostspire", "voidbloom", "chimewood");

    private static int[] draw(String species, Mood mood, boolean carved, boolean fine) {
        FaceMind mind = carved ? FaceMind.carved() : new FaceMind();
        FaceStyle style = FaceStyle.of(species, 5);
        if (!carved) {
            mind.step(mood, 0, 3, 0, 0, true, style, 5);
        }
        int[] out = new int[2];
        FaceModel.draw(style, new FaceModel.Skin(2, 0x805030, 0x50E070, carved, fine), mind, (x0, x1, y0, y1) -> 2,
                (glows, at, nx, ny, nz, u0, v0, u1, v1, argb) -> {
                    out[0]++;
                    out[1] += glows ? 1 : 0;
                    for (float one : at) {
                        assertTrue(Math.abs(one) < 8, species + " leaves its trunk: " + one);
                    }
                    assertTrue(Math.abs(nx * nx + ny * ny + nz * nz - 1) < 0.01F, "a crooked normal");
                });
        return out;
    }

    @Test
    void everySpeciesHasACharacterOfItsOwn() {
        Set<FaceStyle.Trait> traits = EnumSet.noneOf(FaceStyle.Trait.class);
        for (String species : SPECIES) {
            traits.add(FaceStyle.of(species, 1).trait());
        }
        assertEquals(SPECIES.size(), traits.size());
        assertEquals(FaceStyle.Trait.NONE, FaceStyle.of("oak", 1).trait());
        assertEquals(FaceStyle.of("oak", 1), FaceStyle.of("oak", 1));
        assertNotEquals(FaceStyle.of("oak", 1), FaceStyle.of("oak", 2));
    }

    @Test
    void everyFaceIsDrawnInEveryMoodForLittle() {
        for (String species : SPECIES) {
            for (Mood mood : Mood.values()) {
                int[] near = draw(species, mood, false, true);
                assertTrue(near[0] > 20 && near[0] < 700, species + " " + mood + " has " + near[0] + " quads");
                assertTrue(draw(species, mood, false, false)[0] <= near[0]);
            }
        }
    }

    @Test
    void nothingGlowsInAnAncestor() {
        for (String species : SPECIES) {
            assertEquals(0, draw(species, Mood.CONTENT, true, true)[1], species);
        }
    }

    @Test
    void theFaceLiesOnTheWoodOfEveryTrunk() {
        for (Habit habit : Habit.values()) {
            for (int seed = 0; seed < 12; seed++) {
                Plan plan = Grower.plan(Body.of(seed, new Shape(habit, 30, 13, 2.5F, 12, 4, 0.35F, 0.5F, 7, Paint.RISING, 8)),
                        Stage.GROWN);
                TrunkFront front = new TrunkFront(plan);
                String who = habit + " " + seed;
                float reach = front.at(-0.5F, 0.5F, -0.5F, 0.5F);
                assertTrue(reach >= plan.face().radius() * 0.6F, who);
                assertTrue(reach <= plan.face().radius() * 1.6F + 2.5F, who + " floats " + reach);
                assertTrue(front.size() > 0.5F, who + " is " + front.size());
                assertTrue(Math.abs(front.side()) <= 0.8F, who);
            }
        }
    }
}
