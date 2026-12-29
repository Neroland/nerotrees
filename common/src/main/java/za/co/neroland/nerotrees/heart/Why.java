package za.co.neroland.nerotrees.heart;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What makes a tree feel the way it does. Pure: {@link Mood#of} decides, and this explains it to a player. */
public enum Why {

    WOUNDED(-1),
    /** No water at all. */
    DRY(-1),
    /** It drinks from what it has left. */
    LOW_WATER(-1),
    SHADED(-1),
    CRAMPED(-1),
    NIGHT(0),
    /** No other living tree near it. That does no harm, but company heals. */
    ALONE(0),
    WATERED(1),
    SUN(1),
    ROOM(1),
    COMPANY(1);

    /** From this much water on, out of 100, a tree does not miss any. */
    public static final float ENOUGH = 40;

    private final int good;

    Why(int good) {
        this.good = good;
    }

    /** Below 0 for what a player should do something about, above 0 for what is right. */
    public int good() {
        return good;
    }

    /** The key of its line. */
    public String key() {
        return "nerotrees.why." + name().toLowerCase(Locale.ROOT);
    }

    /** The key of what to do about it; only for what is not {@link #good()}. */
    public String need() {
        return "nerotrees.need." + name().toLowerCase(Locale.ROOT);
    }

    /** All that counts right now, the worst first. */
    public static List<Why> of(float hurt, float water, boolean light, boolean roomy, boolean night, int neighbours) {
        List<Why> out = new ArrayList<>();
        if (hurt >= 5) {
            out.add(WOUNDED);
        }
        if (water <= 0) {
            out.add(DRY);
        } else if (water < ENOUGH) {
            out.add(LOW_WATER);
        }
        if (!light) {
            out.add(SHADED);
        }
        if (!roomy) {
            out.add(CRAMPED);
        }
        if (night) {
            out.add(NIGHT);
        }
        if (neighbours == 0) {
            out.add(ALONE);
        }
        if (water >= ENOUGH) {
            out.add(WATERED);
        }
        if (light) {
            out.add(SUN);
        }
        if (roomy) {
            out.add(ROOM);
        }
        if (neighbours > 0) {
            out.add(COMPANY);
        }
        return out;
    }
}
