package za.co.neroland.nerotrees.grow;

/** What one block of a tree is. Saved nowhere, but sent: append only. */
public enum Part {
    /** The one block with data. */
    HEART,
    LOG,
    /** Bark on every side, for branch ends, knots and roots above the ground. */
    WOOD,
    ROOT,
    LEAF,
    /** Hangs below a leaf or another strand. */
    STRAND;

    private static final Part[] ALL = values();

    static Part byNumber(int number) {
        return ALL[number];
    }

    /** Whether the tree stands on it: leaves and strands only hang. */
    public boolean wooden() {
        return this != LEAF && this != STRAND;
    }
}
