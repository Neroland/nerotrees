package za.co.neroland.nerotrees.roots;

/** What belongs at one place of the roots, packed into an int: the bit, a number that says which one, and a side. */
public enum Bit {
    /** Hollow. */
    AIR,
    WATER,
    /** Half a step of the floor. */
    SLAB,
    FLOOR,
    WALL,
    /** A root that shows in the wall. */
    RIB,
    /** Glowing sap. */
    VEIN,
    /** The outside of a wall, where it would show in a cave. */
    SKIN,
    /** The swollen foot of the tree, above the ground. */
    MOUND,
    SILVER_WOOD,
    MOSS,
    CRACKED,
    CHARRED,
    /** The way the lightning took. */
    SCAR,
    AMBER,
    LAMP,
    /** Which scene. */
    SCENE,
    /** Which of the metals it drank. */
    GEODE,
    /** Which metal; the side it grows from. */
    CRYSTAL,
    /** Which graft. */
    GREEN,
    FRUIT,
    /** Which colour. */
    STRAND,
    CAP,
    FERN,
    CARPET,
    /** Opens with the pulse of the sap. */
    PULSE_DOOR,
    /** Opens for something the tree loved. */
    GIFT_DOOR,
    /** Holds something: how deep, 0 to 2. */
    KNOT,
    HEART;

    private static final Bit[] ALL = values();

    public static int of(Bit bit, int which, int side) {
        return bit.ordinal() | (which & 0xFF) << 8 | (side & 7) << 16;
    }

    public static Bit bit(int packed) {
        return ALL[packed & 0xFF];
    }

    public static int which(int packed) {
        return packed >> 8 & 0xFF;
    }

    /** 0 down, 1 up, 2 north, 3 south, 4 west, 5 east: where it is held. */
    public static int side(int packed) {
        return packed >> 16 & 7;
    }

    /** Whether it is part of the wood around the hollow, and so has to be there before anything is hollowed out. */
    public boolean shell() {
        return switch (this) {
            case FLOOR, WALL, RIB, VEIN, SKIN, MOUND, SILVER_WOOD, MOSS, CRACKED, CHARRED, SCAR, GEODE -> true;
            default -> false;
        };
    }

    /** Whether it stops somebody who walks. */
    public boolean solid() {
        return switch (this) {
            case AIR, WATER, SLAB, CRYSTAL, STRAND, CAP, FERN, CARPET, PULSE_DOOR, FRUIT -> false;
            default -> true;
        };
    }
}
