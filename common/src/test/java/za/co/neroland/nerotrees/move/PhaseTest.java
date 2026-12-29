package za.co.neroland.nerotrees.move;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.move.Phase.Deed;

/** The game can stop at any time, and every chunk can be from before or after that. The tree has to end up once. */
class PhaseTest {

    private static final int BLOCKS = 40;

    /** What is there once the deed is done, as blocks at the old and at the new place. */
    private static int[] after(Deed deed, int before, int after, int belong) {
        return switch (deed) {
            case NOTHING -> new int[] {before, after};
            case SWEEP -> new int[] {0, after};
            case SWEEP_AND_PLANT -> new int[] {0, belong};
        };
    }

    @Test
    void whatIsWrittenDownAloneIsTakenAwayFirst() {
        assertEquals(Deed.SWEEP, Phase.PREPARED.deed(BLOCKS, BLOCKS, 0, BLOCKS));
        assertEquals(Deed.SWEEP, Phase.PREPARED.deed(3, BLOCKS, 0, BLOCKS));
        assertEquals(Deed.NOTHING, Phase.PREPARED.deed(0, BLOCKS, 0, BLOCKS));
    }

    @Test
    void onItsWayNothingOfItIsInTheWorld() {
        assertEquals(Deed.NOTHING, Phase.MOVING.deed(2, BLOCKS, 0, BLOCKS));
    }

    @Test
    void plantedAgainItIsThereOnceWhateverTheChunkIsFrom() {
        // An old chunk, one from while it walked, and a new one.
        int[][] chunks = {{BLOCKS, 0}, {0, 0}, {0, BLOCKS}};
        for (int[] chunk : chunks) {
            int[] out = after(Phase.DONE.deed(chunk[0], BLOCKS, chunk[1], BLOCKS), chunk[0], chunk[1], BLOCKS);
            assertEquals(0, out[0]);
            assertEquals(BLOCKS, out[1]);
        }
    }

    @Test
    void aFewBlocksInBothPlacesDoNotFoolIt() {
        assertEquals(Deed.SWEEP_AND_PLANT, Phase.DONE.deed(BLOCKS, BLOCKS, 5, BLOCKS));
        assertEquals(Deed.NOTHING, Phase.DONE.deed(5, BLOCKS, BLOCKS, BLOCKS));
    }

    @Test
    void whereItOnlyStoodItGoes() {
        assertEquals(Deed.SWEEP, Phase.DONE.deed(BLOCKS, BLOCKS, 0, 0));
        assertEquals(Deed.NOTHING, Phase.DONE.deed(0, BLOCKS, 0, 0));
    }

    @Test
    void aNumberFromSomewhereElseIsAPhase() {
        assertEquals(Phase.DONE, Phase.byNumber(9));
        assertEquals(Phase.PREPARED, Phase.byNumber(-1));
        for (Phase phase : Phase.values()) {
            assertEquals(phase, Phase.byNumber(phase.ordinal()));
        }
    }
}
