package za.co.neroland.nerotrees.ancestor;

import za.co.neroland.nerotrees.grow.Cells;

/** Where wild Ancestors may stand: the world is a grid of squares, and each has a few places that could suit one. */
final class WildGrid {

    /** So many places of a square are looked at. */
    static final int TRIES = 10;

    private WildGrid() {
    }

    /** Which square a chunk lies in, on one axis. */
    static int square(int chunk, int side) {
        return Math.floorDiv(chunk, side);
    }

    /** The chunk of the {@code number}th place of a square, far enough inside that no two Ancestors ever meet. */
    static int[] place(long seed, int side, int squareX, int squareZ, int number, int reach) {
        int free = Math.max(1, side - 2 * reach);
        int from = Math.min(reach, (side - 1) / 2);
        return new int[] {squareX * side + from + Math.floorMod(Cells.hash(seed, squareX, number * 2, squareZ), free),
            squareZ * side + from + Math.floorMod(Cells.hash(seed, squareX, number * 2 + 1, squareZ), free)};
    }

    /** Whether the ground round a tree is level enough, and dry. */
    static boolean level(int middle, int[] near, int[] far, int nearMost, int farMost) {
        for (int one : near) {
            if (Math.abs(one - middle) > nearMost) {
                return false;
            }
        }
        for (int one : far) {
            if (Math.abs(one - middle) > farMost) {
                return false;
            }
        }
        return true;
    }
}
