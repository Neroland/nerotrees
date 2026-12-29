package za.co.neroland.nerotrees.move;

/** How far the journal has got with a tree. Saved by number: append only. */
public enum Phase {
    /** Written down. Its blocks may still be where they were, or some of them, or none. */
    PREPARED,
    /** Its blocks have gone, and the world without them has been saved. The journal alone has the tree now. */
    MOVING,
    /** Its blocks are where they belong, or its drops lie there; the world may not have been saved since. */
    DONE;

    public static Phase byNumber(int number) {
        return values()[Math.max(0, Math.min(2, number))];
    }

    /** What is left to do for a piece of the world that has just been loaded again. */
    public enum Deed {
        /** Nothing: it is as it should be. */
        NOTHING,
        /** Take away what still stands where the tree was. */
        SWEEP,
        /** Take that away and put the tree where it went. */
        SWEEP_AND_PLANT
    }

    /**
     * What a chunk needs after the game has stopped at a bad moment. A chunk is always saved whole, so its own blocks tell
     * which moment it is from.
     *
     * @param before how many of the blocks that stood here before are here
     * @param stood  how many stood here before
     * @param after  how many of those that belong here now are
     * @param belong how many belong here now
     */
    public Deed deed(int before, int stood, int after, int belong) {
        return switch (this) {
            case PREPARED -> before > 0 ? Deed.SWEEP : Deed.NOTHING;
            // It was saved without the tree: what looks like it now, somebody built.
            case MOVING -> Deed.NOTHING;
            case DONE -> belong == 0 ? before > 0 ? Deed.SWEEP : Deed.NOTHING
                    // The larger part tells: leaves may have found no room.
                    : after > 0 && (long) after * Math.max(1, stood) >= (long) before * belong ? Deed.NOTHING
                    : Deed.SWEEP_AND_PLANT;
        };
    }
}
