package za.co.neroland.nerotrees.grow;

/**
 * The body of a species, in blocks for a fully grown elder.
 *
 * @param height how high the crown reaches
 * @param spread how far the limbs reach from the trunk; at most {@link #WIDEST}
 * @param trunk  half the width of the trunk at its foot
 * @param limbs  how many limbs leave the trunk; at most {@link #MOST_LIMBS}
 * @param cloud  how large the cloud of leaves at the end of a limb is
 * @param bare   how much of the trunk, from 0 to 1, has no limbs
 * @param bend   how crooked the trunk and limbs are, from 0 to 1
 * @param roots  how many roots leave the foot
 */
public record Shape(Habit habit, int height, int spread, float trunk, int limbs, float cloud, float bare, float bend,
        int roots, Paint paint, int tones) {

    /** World generation may write one chunk away from the chunk it is at, so a tree stays within 16 blocks. */
    public static final int WIDEST = 15;
    public static final int MOST_LIMBS = 24;
    public static final int MOST_TONES = 8;

    public Shape {
        height = Math.max(6, Math.min(60, height));
        spread = Math.max(1, Math.min(WIDEST, spread));
        trunk = Math.max(0.5F, Math.min(5, trunk));
        limbs = Math.max(1, Math.min(MOST_LIMBS, limbs));
        cloud = Math.max(1, Math.min(7, cloud));
        bare = Math.max(0, Math.min(0.9F, bare));
        bend = Math.max(0, Math.min(1, bend));
        roots = Math.max(0, Math.min(12, roots));
        tones = Math.max(1, Math.min(MOST_TONES, tones));
    }
}
