package za.co.neroland.nerotrees.grow;

import java.util.Locale;

/** How the shades of a species lie across its crown. */
public enum Paint {
    /** A sprinkle of all shades. */
    MIXED,
    /** From the lowest leaf to the highest. */
    RISING,
    /** Round the trunk, like a rainbow seen from above. */
    WHEEL,
    /** From the trunk outwards. */
    SPREADING,
    /** Every limb in a shade of its own. */
    LIMBS;

    /**
     * @param up    0 at the bottom of the crown, 1 at its top
     * @param round 0 to 1, once round the trunk
     * @param out   0 at the trunk, 1 at the edge of the crown
     * @param speck 0 to 1, by chance
     */
    int tone(int tones, float up, float round, float out, int limb, float speck) {
        if (tones < 2) {
            return 0;
        }
        float at = switch (this) {
            case MIXED -> speck;
            case RISING -> up + (speck - 0.5F) * 0.22F;
            case WHEEL -> {
                float turn = round + (speck - 0.5F) * 0.08F;
                yield turn - (float) Math.floor(turn);
            }
            case SPREADING -> out + (speck - 0.5F) * 0.22F;
            case LIMBS -> (Math.floorMod(limb * 3, tones) + 0.5F) / tones;
        };
        return Math.max(0, Math.min(tones - 1, (int) (at * tones)));
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Paint byId(String id) {
        return valueOf(id.toUpperCase(Locale.ROOT));
    }
}
