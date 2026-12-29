package za.co.neroland.nerotrees.client.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.IntUnaryOperator;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Cells;

class VeilTest {

    /** A ball of leaves. */
    private static final IntUnaryOperator BALL = cell -> Math.sqrt(Cells.x(cell) * Cells.x(cell)
            + Cells.y(cell) * Cells.y(cell) + Cells.z(cell) * Cells.z(cell)) <= 8 ? 1 : 0;

    @Test
    void theBackOfACrownIsHiddenAndItsFrontAndRimAreNot() {
        int eye = Veil.near(30, 0, 0, 8);
        assertTrue(Veil.hides(Veil.of(Cells.at(-8, 0, 0), BALL), eye));
        assertFalse(Veil.hides(Veil.of(Cells.at(8, 0, 0), BALL), eye));
        assertFalse(Veil.hides(Veil.of(Cells.at(0, 8, 0), BALL), eye));
        assertFalse(Veil.hides(Veil.of(Cells.at(0, 0, -8), BALL), eye));
    }

    @Test
    void nothingIsHiddenFromCloseByOrByThinLeaves() {
        assertEquals(0, Veil.near(9, 0, 0, 8));
        assertFalse(Veil.hides(-1, 0));
        IntUnaryOperator thin = cell -> Cells.x(cell) == 0 ? 1 : 0;
        assertFalse(Veil.hides(Veil.of(Cells.at(-3, 0, 0), thin), Veil.near(30, 0, 0, 8)));
    }
}
