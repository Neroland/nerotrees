package za.co.neroland.nerotrees.heart;

import java.util.Locale;

/** How a tree feels. Saved and sent by number: append only. */
public enum Mood {
    THRIVING(150),
    CONTENT(100),
    THIRSTY(50),
    WOUNDED(0),
    /** At night, when nothing is wrong. */
    DREAMING(100);

    private static final Mood[] ALL = values();

    /** How fast gifts come, in percent. */
    private final int gifts;

    Mood(int gifts) {
        this.gifts = gifts;
    }

    public int gifts() {
        return gifts;
    }

    /** Whether the tree gets older. */
    public boolean grows() {
        return this != THIRSTY && this != WOUNDED;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Mood byNumber(int number) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, number))];
    }

    /** @param night whether it is dark outside */
    public static Mood of(float hurt, float water, boolean light, boolean roomy, boolean night) {
        if (hurt >= 5) {
            return WOUNDED;
        }
        if (water <= 0) {
            return THIRSTY;
        }
        if (night) {
            return DREAMING;
        }
        return light && roomy && water >= Why.ENOUGH ? THRIVING : CONTENT;
    }
}
