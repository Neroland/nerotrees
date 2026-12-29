package za.co.neroland.nerotrees.grow;

import java.util.Locale;

/** The ages of a tree. Saved and sent by number: append only. */
public enum Stage {
    SEED(0, 0),
    SPROUT(1, 120),
    SAPLING(3, 320),
    MATURE(8, 600),
    ELDER(30, 1000),
    /** An elder that has died and opened its roots. */
    ANCESTOR(130, 1000);

    private static final Stage[] ALL = values();
    /** How grown the largest tree is. */
    public static final int GROWN = 1000;

    /** The day on which a tree cared for well gets here. */
    private final int day;
    private final int growth;

    Stage(int day, int growth) {
        this.day = day;
        this.growth = growth;
    }

    public int day() {
        return day;
    }

    /** How grown a tree is, out of {@link #GROWN}, once it has filled out this stage. */
    public int growth() {
        return growth;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Only these have a face. An Ancestor's never moves. */
    public boolean hasFace() {
        return this == ELDER || this == ANCESTOR;
    }

    public boolean alive() {
        return this != ANCESTOR;
    }

    /** Whether cutting the trunk brings the whole tree down. */
    public boolean falls() {
        return this == SAPLING || this == MATURE;
    }

    public static Stage byNumber(int number) {
        return ALL[Math.max(0, Math.min(ALL.length - 1, number))];
    }
}
