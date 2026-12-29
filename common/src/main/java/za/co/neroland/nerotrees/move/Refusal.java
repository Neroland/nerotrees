package za.co.neroland.nerotrees.move;

import java.util.Locale;

/** Why a tree does not walk. Sent by number: append only. */
public enum Refusal {
    /** No tree that can walk is near. */
    NOBODY,
    /** Something is built on it, and it is no carrier. */
    BUILT_ON,
    /** More is built on it than it can carry. */
    TOO_HEAVY,
    /** What is built on it stands on the ground as well. */
    TIED,
    /** Pictures and frames hang on it. */
    PICTURES,
    /** No place with room for it. */
    NO_PLACE,
    /** No way that is wide enough. */
    NO_WAY,
    /** The land is somebody's who has not allowed it. */
    CLAIMED,
    /** Its owner keeps it where it is. */
    HELD,
    /** The other end is not loaded. */
    AWAY,
    /** The server does not let trees walk. */
    OFF,
    /** Something nests on it. */
    NEST;

    public String key() {
        return "notice.nerotrees.walk." + name().toLowerCase(Locale.ROOT);
    }

    public static Refusal byNumber(int number) {
        return values()[Math.max(0, Math.min(values().length - 1, number))];
    }
}
