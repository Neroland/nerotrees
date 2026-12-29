package za.co.neroland.nerotrees.client.face;

import za.co.neroland.nerotrees.grow.Cells;

/**
 * What makes the face of one tree its own. The species gives the character and the seed changes it a little, so that no
 * two faces are alike. All sizes are parts of the radius of the trunk.
 *
 * @param eye     how wide an eye is, and {@code tall} how high
 * @param apart   from the middle of the face to the middle of an eye
 * @param brow    how thick a brow is
 * @param stern   how far the inner end of a brow is lower than the outer one, in degrees
 * @param nose    how long the nose is; 0 for none
 * @param mouth   how wide the mouth is
 * @param sleepy  how far the lids hang when it is wide awake, 0 to 1
 * @param wry     how much higher one brow and one corner of the mouth is, -1 to 1
 * @param trait   what no other species has
 * @param accent  the colour of that, {@code 0xRRGGBB}
 * @param iris    how large the iris is, a part of the eye
 */
public record FaceStyle(float eye, float tall, float apart, float brow, float stern, float nose, float mouth,
        float sleepy, float wry, Trait trait, int accent, float iris) {

    /** One thing that belongs to a face. */
    public enum Trait {
        NONE, MOUSTACHE, NUGGETS, CHEEKS, LASHES, SPROUT, BEARD, TUSKS, BLOSSOM, FLAMES, ICICLES, STARS, SINGS
    }

    /** @param species the path of its id; one that is not ours gets a face of its own from the seed */
    public static FaceStyle of(String species, long seed) {
        FaceStyle base = switch (species) {
            case "heartoak" -> new FaceStyle(0.60F, 0.62F, 0.50F, 0.26F, 0, 0.42F, 1.05F, 0.08F, 0.1F,
                    Trait.MOUSTACHE, 0x7CC653, 0.66F);
            case "veinroot" -> new FaceStyle(0.52F, 0.48F, 0.52F, 0.32F, 6, 0.50F, 1.20F, 0.12F, 0.15F,
                    Trait.NUGGETS, 0xF2C14E, 0.70F);
            case "larder_tree" -> new FaceStyle(0.56F, 0.60F, 0.44F, 0.18F, -6, 0.24F, 1.25F, 0, 0,
                    Trait.CHEEKS, 0xF08A6C, 0.72F);
            case "lantern_willow" -> new FaceStyle(0.54F, 0.74F, 0.48F, 0.12F, -8, 0.34F, 0.70F, 0.22F, 0,
                    Trait.LASHES, 0xF4A6E4, 0.72F);
            case "strider_elm" -> new FaceStyle(0.54F, 0.62F, 0.47F, 0.20F, 2, 0.60F, 1.05F, 0.05F, 0.9F,
                    Trait.SPROUT, 0xFB8E48, 0.64F);
            case "hollowheart" -> new FaceStyle(0.50F, 0.54F, 0.42F, 0.20F, -4, 0.36F, 0.72F, 0.14F, 0,
                    Trait.BEARD, 0x5CB276, 0.66F);
            case "thornguard" -> new FaceStyle(0.58F, 0.50F, 0.50F, 0.26F, 15, 0.30F, 1.10F, 0.10F, 0,
                    Trait.TUSKS, 0xFFF0D8, 0.62F);
            case "airbloom" -> new FaceStyle(0.70F, 0.78F, 0.50F, 0.10F, -10, 0.14F, 0.56F, 0, 0,
                    Trait.BLOSSOM, 0xFFB3D1, 0.78F);
            case "emberpalm" -> new FaceStyle(0.62F, 0.56F, 0.52F, 0.20F, 4, 0.26F, 1.20F, 0.20F, 0.5F,
                    Trait.FLAMES, 0xFFBE3D, 0.66F);
            case "frostspire" -> new FaceStyle(0.60F, 0.62F, 0.50F, 0.22F, -2, 0.52F, 0.90F, 0.06F, 0,
                    Trait.ICICLES, 0xE6FBFF, 0.66F);
            case "voidbloom" -> new FaceStyle(0.68F, 0.74F, 0.52F, 0.14F, 5, 0.16F, 0.80F, 0.10F, 0.2F,
                    Trait.STARS, 0x54D6EE, 0.80F);
            case "chimewood" -> new FaceStyle(0.58F, 0.66F, 0.48F, 0.16F, -10, 0.24F, 0.74F, 0.04F, 0,
                    Trait.SINGS, 0xFA7FB0, 0.70F);
            default -> new FaceStyle(0.58F, 0.62F, 0.49F, 0.20F, 0, 0.35F, 0.95F, 0.08F, 0, Trait.NONE, 0xFFFFFF, 0.68F);
        };
        return new FaceStyle(base.eye * vary(seed, 1, 0.08F), base.tall * vary(seed, 2, 0.10F),
                base.apart * vary(seed, 3, 0.06F), base.brow * vary(seed, 4, 0.25F), base.stern + (vary(seed, 5, 1) - 1) * 6,
                base.nose * vary(seed, 6, 0.30F), base.mouth * vary(seed, 7, 0.12F), base.sleepy,
                Math.max(-1, Math.min(1, base.wry * (vary(seed, 9, 1) < 1 ? -1 : 1) + (vary(seed, 8, 1) - 1) * 0.35F)),
                base.trait, base.accent, base.iris);
    }

    /** From {@code 1 - by} to {@code 1 + by}. */
    private static float vary(long seed, int which, float by) {
        return 1 + (Cells.chance(seed, which, 71, 5) * 2 - 1) * by;
    }
}
