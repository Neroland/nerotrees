package za.co.neroland.nerotrees.knot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.TreeData;

class WhisperTest {

    private static final long LONG_AGO = 1_000_000;

    private static TreeData tree(Stage stage) {
        return TreeData.at(Identifier.fromNamespaceAndPath("nerotrees", "heartoak"), 1, stage);
    }

    @Test
    void itSaysOneThingOnly() {
        TreeData tree = tree(Stage.MATURE);
        for (Whisper one : Whisper.values()) {
            assertFalse(one.said(tree, LONG_AGO), one + " of a tree that is well");
        }
        tree.water = 10;
        assertTrue(Whisper.THIRSTY.said(tree, LONG_AGO));
        assertFalse(Whisper.HURT.said(tree, LONG_AGO));
        tree.water = 80;
        tree.hurt = 12;
        assertTrue(Whisper.HURT.said(tree, LONG_AGO));
        assertFalse(Whisper.THIRSTY.said(tree, LONG_AGO));
    }

    @Test
    void itTellsTheAges() {
        assertTrue(Whisper.ELDER.said(tree(Stage.ELDER), LONG_AGO));
        assertTrue(Whisper.ELDER.said(tree(Stage.ANCESTOR), LONG_AGO));
        TreeData elder = tree(Stage.ELDER);
        assertFalse(Whisper.READY.said(elder, LONG_AGO));
        elder.age = Stage.ANCESTOR.day();
        assertTrue(Whisper.READY.said(elder, LONG_AGO));
        assertFalse(Whisper.READY.said(tree(Stage.ANCESTOR), LONG_AGO), "it is one already");
    }

    @Test
    void aWarningIsShort() {
        assertTrue(Whisper.WARNING.said(tree(Stage.SAPLING), 0));
        assertFalse(Whisper.WARNING.said(tree(Stage.SAPLING), Whisper.HEARD));
    }

    @Test
    void itGoesRoundBothWays() {
        for (Whisper one : Whisper.values()) {
            assertEquals(one, one.step(1).step(-1));
        }
        assertEquals(Whisper.RIPE, Whisper.WARNING.step(1));
    }
}
