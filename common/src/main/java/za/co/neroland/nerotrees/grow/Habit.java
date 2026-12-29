package za.co.neroland.nerotrees.grow;

import java.util.Locale;

/** The way a species builds its body. The numbers in {@link Shape} say how much of it. */
public enum Habit {
    /** Limbs all round, each with its own cloud of leaves. */
    ROUND,
    /** A wide roof from which strands hang to the ground. */
    WEEPING,
    /** Rings of drooping branches, smaller to the top. */
    SPIRE,
    /** A bare, bent stem with a star of fronds. */
    PALM,
    /** Flat plates of leaves at several heights. */
    PLATES,
    /** A short, very thick and hollow trunk under a low, broad crown. */
    HOLLOW,
    /** Limbs that climb steeply and end in points. */
    TORCH,
    /** Upside down: the crown is a skirt near the ground and roots spread into the sky. */
    INVERTED;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Habit byId(String id) {
        return valueOf(id.toUpperCase(Locale.ROOT));
    }
}
