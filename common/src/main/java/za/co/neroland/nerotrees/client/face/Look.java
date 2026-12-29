package za.co.neroland.nerotrees.client.face;

import za.co.neroland.nerotrees.heart.Mood;

/**
 * What a face does at one moment. Every value can lie anywhere between two moods, so a face glides from one to the next.
 *
 * @param lid    how far the upper lids are closed, 0 to 1
 * @param cheek  how far the lower lids are pushed up, 0 to 1
 * @param brow   how high the brows are, -1 to 1
 * @param frown  degrees the inner ends of the brows go down; up when negative
 * @param curve  the mouth: 1 smiles, -1 is as sad as it gets
 * @param open   how far the mouth is open, 0 to 1
 * @param wide   how wide the mouth is, 1 as usual
 * @param glow   how bright the eyes are, 0 to 1
 * @param blush  how warm the cheeks are, 0 to 1
 * @param tongue how far the tongue hangs out, 0 to 1
 * @param tear   how much sap runs from the eyes, 0 to 1
 * @param down   how far it looks down by itself, 0 to 1
 */
public record Look(float lid, float cheek, float brow, float frown, float curve, float open, float wide, float glow,
        float blush, float tongue, float tear, float down) {

    private static final Look THRIVING = new Look(0, 0.24F, 0.55F, -5, 1, 0.62F, 1.05F, 1, 1, 0, 0, 0);
    private static final Look CONTENT = new Look(0.14F, 0.04F, 0, 0, 0.5F, 0, 0.9F, 0.85F, 0.35F, 0, 0, 0);
    private static final Look THIRSTY = new Look(0.44F, 0, -0.1F, -17, -0.35F, 0.34F, 0.62F, 0.35F, 0, 1, 0, 0.55F);
    private static final Look WOUNDED = new Look(0.20F, 0.30F, -0.35F, -27, -1, 0, 0.8F, 0.6F, 0, 0, 1, 0.3F);
    private static final Look DREAMING = new Look(1, 0.06F, 0.12F, -3, 0.35F, 0.16F, 0.45F, 0.3F, 0.5F, 0, 0, 0);
    /** Eyes closed for good, at peace. */
    public static final Look CARVED = new Look(1, 0.08F, 0.05F, -4, 0.55F, 0, 0.85F, 0, 0, 0, 0, 0);
    /** The moment something hurts it: eyes shut tight. */
    public static final Look WINCE = new Look(0.72F, 0.62F, -0.7F, 24, -0.8F, 0.30F, 0.95F, 1, 0, 0, 0.4F, 0);
    /** Another tree has been hurt. */
    public static final Look STARTLED = new Look(0, 0, 1, -12, -0.15F, 0.5F, 0.42F, 1, 0, 0, 0, 0);
    /** Somebody was good to it. */
    public static final Look DELIGHTED = new Look(0, 0.45F, 0.8F, -6, 1, 1, 1.12F, 1, 1, 0, 0, 0);

    public static Look of(Mood mood) {
        return switch (mood) {
            case THRIVING -> THRIVING;
            case CONTENT -> CONTENT;
            case THIRSTY -> THIRSTY;
            case WOUNDED -> WOUNDED;
            case DREAMING -> DREAMING;
        };
    }

    /** Dozing: nobody is there to look at. */
    public Look dozing() {
        return new Look(Math.max(lid, 0.62F), cheek, brow * 0.3F, frown, curve, open * 0.2F, wide, glow * 0.7F, blush, tongue,
                tear, Math.max(down, 0.5F));
    }

    /** The way from this one to {@code to}; {@code part} 0 to 1. */
    public Look towards(Look to, float part) {
        return new Look(mix(lid, to.lid, part), mix(cheek, to.cheek, part), mix(brow, to.brow, part),
                mix(frown, to.frown, part), mix(curve, to.curve, part), mix(open, to.open, part), mix(wide, to.wide, part),
                mix(glow, to.glow, part), mix(blush, to.blush, part), mix(tongue, to.tongue, part),
                mix(tear, to.tear, part), mix(down, to.down, part));
    }

    static float mix(float a, float b, float part) {
        return a + (b - a) * part;
    }
}
