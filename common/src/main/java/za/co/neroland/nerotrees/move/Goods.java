package za.co.neroland.nerotrees.move;

import java.util.Locale;

/** What a Strider Elm does at a Wander Post with what it carries. Saved by number: append only. */
public enum Goods {
    /** It only rests here. */
    NONE,
    /** It fills up from the containers that touch the post. */
    LOAD,
    /** It puts everything into them. */
    UNLOAD;

    public String key() {
        return "notice.nerotrees.post." + name().toLowerCase(Locale.ROOT);
    }

    public static Goods byNumber(int number) {
        return values()[Math.max(0, Math.min(values().length - 1, number))];
    }
}
