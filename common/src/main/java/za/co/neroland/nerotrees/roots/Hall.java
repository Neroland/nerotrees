package za.co.neroland.nerotrees.roots;

import java.util.Locale;

/** The rooms between the roots of an Ancestor. All but the last four come from something that happened to the tree. */
public enum Hall {
    /** Nothing special happened here. */
    HOLLOW,
    /** It drank ore: crystals of the metals it drank. */
    GEODE,
    /** It carried grafts: their fruit still grows here. */
    LARDER,
    /** It was watered often: a pool under glowing strands. */
    POOL,
    /** Lightning struck it: a gallery that still crackles. */
    SCAR,
    /** It went thirsty: cracked wood that sings. */
    DRY,
    /** It lived among other trees: a garden of moss. */
    MOSS,
    /** Its happiest days: small scenes of its life hang in amber. */
    AMBER,
    /** Where the way down from the trunk ends and the great roots part. */
    HUB,
    /** The lowest room, with the Heart. */
    HEART,
    /** A small side room. */
    BURROW;

    private static final Hall[] ALL = values();

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Hall byNumber(int number) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, number))];
    }
}
