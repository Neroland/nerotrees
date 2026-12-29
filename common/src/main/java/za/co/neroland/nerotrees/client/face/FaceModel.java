package za.co.neroland.nerotrees.client.face;

/**
 * Carves a face out of boxes. Pure geometry: the middle of the trunk at the height of the eyes is 0, 0, 0, the face looks
 * to -z, and its right eye, seen from outside on the left, is at +x. One unit is a block.
 */
public final class FaceModel {

    /** The parts of {@code textures/entity/face.png}, in pixels. */
    public enum Part {
        SOCKET(0, 0, 16, 16, false), BALL(16, 0, 16, 16, true), IRIS(32, 0, 16, 16, true), PUPIL(48, 0, 16, 16, true),
        LID(0, 16, 32, 16, false), LOWER(32, 16, 32, 16, false), BROW(0, 32, 32, 16, false), NOSE(32, 32, 32, 16, false),
        LEAF(0, 48, 16, 16, false), PLAIN(16, 48, 16, 16, true), INSIDE(32, 48, 16, 16, true),
        BLOSSOM(48, 48, 16, 16, true);

        private final int u;
        private final int v;
        private final int wide;
        private final int high;
        /** Whether all of it is shown, however large the box is. The others show as much as fits. */
        private final boolean whole;

        Part(int u, int v, int wide, int high, boolean whole) {
            this.u = u;
            this.v = v;
            this.wide = wide;
            this.high = high;
            this.whole = whole;
        }
    }

    /** Takes the corners of one quad, against the clock as somebody in front of it sees them, from the lower left. */
    @FunctionalInterface
    public interface Out {
        /** @param glows whether it is bright in the dark; {@code at} is used again for the next quad */
        void quad(boolean glows, float[] at, float nx, float ny, float nz, float u0, float v0, float u1, float v1, int argb);
    }

    /** How far the trunk reaches towards somebody in front of it. */
    @FunctionalInterface
    public interface Front {
        /** In front of everything between these places, {@code x} to the side and {@code y} up, in blocks. */
        float at(float x0, float x1, float y0, float y1);
    }

    /**
     * How all of it is drawn.
     *
     * @param size   blocks for one part of the style, so the radius of the trunk
     * @param bark   the colour of the bark and {@code sap} of the sap, {@code 0xRRGGBB}
     * @param carved whether it is an Ancestor's: silver, and nothing glows
     * @param fine   whether somebody is near enough to see the small things
     */
    public record Skin(float size, int bark, int sap, boolean carved, boolean fine) {
    }

    private static final int WHITE = 0xFFFFFF;
    private static final int SILVER = 0xC3CCD6;
    private static final int ROSE = 0xFF7F8C;
    private static final float PIXELS = 16;
    private static final int TEETH = 9;
    private static final int[] METALS = {0xFFD35A, 0xF39A6B, 0x6FE3F0, 0xF2F4FA};

    private final FaceStyle style;
    private final Skin skin;
    private final Out out;
    private final float[] at = new float[12];
    private final float size;
    private final int bark;
    private final int light;
    private final int dark;

    private FaceModel(FaceStyle style, Skin skin, Out out) {
        this.style = style;
        this.skin = skin;
        this.out = out;
        this.size = skin.size;
        // The picture has its own shades: a little light on top keeps the face apart from the trunk.
        this.bark = skin.carved ? SILVER : mix(skin.bark, WHITE, 0.10F);
        this.light = mix(bark, WHITE, 0.16F);
        this.dark = mix(bark, 0x301828, 0.28F);
    }

    public static void draw(FaceStyle style, Skin skin, FaceMind mind, Front front, Out out) {
        new FaceModel(style, skin, out).face(mind, front);
    }

    // The face, in parts of the radius.

    private void face(FaceMind mind, Front front) {
        Look look = mind.look();
        float half = style.apart() + style.eye() / 2 + 0.06F;
        float eyes = front.at(-half * size, half * size, -style.tall() / 2 * size, style.tall() / 2 * size) / size;
        float noseEnd = -0.06F - style.nose();
        float mouth = Math.min(-style.tall() / 2 - 0.36F, noseEnd - 0.24F);
        float wide = style.mouth() / 2;
        float below = front.at(-wide * size, wide * size, (mouth - 0.12F) * size, (mouth + 0.12F) * size) / size;
        float lips = Math.max(below, eyes - 0.1F);
        eye(mind, look, eyes, 1);
        eye(mind, look, eyes, -1);
        nose(mind, look, Math.max(eyes, lips - 0.1F), noseEnd);
        mouth(mind, look, lips, mouth);
        if (skin.fine) {
            cheeks(look, eyes, lips, mouth);
            trait(mind, look, eyes, lips, mouth, noseEnd);
        }
    }

    /** @param side 1 for its right eye, on the left as you see it */
    private void eye(FaceMind mind, Look look, float z, int side) {
        float x = side * style.apart();
        float w = style.eye();
        float h = style.tall();
        float shut = mind.lid(side > 0);
        // The rim, which goes into the trunk so that nothing hangs in the air on a round one.
        box(Part.LID, dark, x, 0, w + 0.10F, h + 0.10F, z + 0.05F, 0.5F, 0);
        float low = Math.min(look.cheek(), 1 - shut * 0.8F);
        if (shut < 0.97F && !skin.carved) {
            plate(Part.BALL, false, WHITE, x, 0, w, h, z + 0.065F);
            float iris = Math.min(w, h) * style.iris();
            float gx = -mind.gazeX() * (w - iris) * 0.42F;
            float gy = mind.gazeY() * (h - iris) * 0.42F;
            int sap = mix(mix(skin.sap, 0x6A5560, 0.55F), skin.sap, look.glow());
            plate(Part.IRIS, true, sap, x + gx, gy, iris, iris, z + 0.08F);
            float pupil = iris * (look.open() > 0.8F ? 0.92F : 0.82F);
            plate(Part.PUPIL, true, WHITE, x + gx * 1.12F, gy, pupil, pupil, z + 0.095F);
            if (skin.fine) {
                // Bark in the corners makes it round.
                float cut = Math.min(w, h) * 0.2F;
                for (int i = 0; i < 4; i++) {
                    box(Part.LID, i < 2 ? light : bark, x + ((i & 1) * 2 - 1) * (w - cut) / 2, (i < 2 ? 1 : -1) * (h - cut) / 2, cut, cut,
                            z + 0.11F, 0.1F, 0);
                }
            }
        }
        float lid = 0.09F + shut * (h - 0.04F);
        box(Part.LID, light, x, h / 2 + 0.07F - lid / 2, w + 0.06F, lid, z + 0.17F, 0.2F, 0);
        if (shut > 0.6F && skin.fine) {
            // The line where the lids meet.
            float line = h / 2 + 0.07F - lid - 0.015F;
            box(Part.INSIDE, skin.carved ? 0x8E97A6 : WHITE, x, line, w + 0.06F, 0.05F, z + 0.155F, 0.1F, 0);
        }
        float under = 0.07F + low * h * 0.8F;
        box(Part.LOWER, bark, x, -h / 2 - 0.07F + under / 2, w * 0.84F, under, z + 0.13F, 0.16F, 0);
        brow(mind, look, z, side);
    }

    private void brow(FaceMind mind, Look look, float z, int side) {
        float w = style.eye() + 0.24F;
        float thick = style.brow();
        float x = side * (style.apart() + 0.02F);
        float raised = look.brow() * 0.13F + style.wry() * side * 0.05F * (1 - Math.abs(look.curve() - 0.5F))
                - mind.lid(side > 0) * 0.05F;
        float y = style.tall() / 2 + 0.11F + thick / 2 + raised;
        float turn = side * (look.frown() + style.stern());
        switch (style.trait()) {
            case MOUSTACHE, BEARD -> {
                box(Part.LEAF, leaf(1), x, y, w, thick, z + 0.27F, 0.4F, turn);
                box(Part.LEAF, leaf(0.86F), x + side * w * 0.42F, y - 0.05F, w * 0.3F, thick * 0.8F, z + 0.24F, 0.35F, turn);
            }
            case ICICLES -> box(Part.PLAIN, leaf(1), x, y, w, thick, z + 0.27F, 0.4F, turn);
            case FLAMES -> {
                box(Part.LEAF, leaf(1), x, y, w, thick, z + 0.27F, 0.4F, turn);
                for (int i = -1; i <= 1; i++) {
                    float lick = 0.13F + 0.05F * (float) Math.sin(mind.clock() * 0.12 + i * 2 + side);
                    box(Part.LEAF, i == 0 ? 0xFF9130 : leaf(1), x + i * w * 0.33F, y + thick / 2 + lick / 2, w * 0.24F, lick,
                            z + 0.24F, 0.2F, turn);
                }
            }
            default -> box(Part.BROW, light, x, y, w, thick, z + 0.27F, 0.42F, turn);
        }
    }

    private void nose(FaceMind mind, Look look, float z, float end) {
        float length = style.nose();
        if (length > 0.2F) {
            box(Part.NOSE, bark, 0, -0.03F - length * 0.4F, 0.17F, length * 0.8F, z + 0.17F, 0.4F, 0);
        }
        float tip = Math.min(0.24F, 0.12F + length * 0.3F);
        box(Part.NOSE, light, 0, end + tip / 2, 0.21F + tip * 0.35F, tip, z + 0.24F + length * 0.16F, 0.6F, 0);
        if (look.lid() > 0.95F && !skin.carved && skin.fine) {
            // It sleeps: a bubble of sap comes and goes with its breath.
            float bubble = 0.05F + 0.13F * (mind.breath() + 1) / 2;
            float out = z + 0.24F + length * 0.16F;
            glow(0xB0000000 | mix(skin.sap, WHITE, 0.25F), -0.12F, end + 0.02F - bubble / 2, bubble, bubble, out + bubble * 0.8F, bubble);
        }
    }

    private void mouth(FaceMind mind, Look look, float z, float y) {
        float half = style.mouth() / 2 * look.wide();
        float open = look.open();
        if (style.trait() == FaceStyle.Trait.SINGS && look.curve() > 0.3F && !skin.carved && look.lid() < 0.9F) {
            // It hums to itself.
            half *= 0.62F;
            open = Math.max(open, 0.45F) * (0.75F + 0.25F * mind.breath());
        } else if (look.lid() > 0.95F) {
            open *= 0.6F + 0.4F * mind.breath();
        }
        int inside = skin.carved ? 0x8E97A6 : WHITE;
        float step = 2 * half / TEETH;
        for (int i = 0; i < TEETH; i++) {
            float u = (i - TEETH / 2) / (float) (TEETH / 2);
            float x = u * (half - step / 2);
            float bend = look.curve() * (u * u - 0.45F) * 0.24F + style.wry() * u * 0.05F * Math.max(0, look.curve());
            float high = 0.075F + open * (1 - u * u * 0.85F) * 0.30F;
            float top = y + bend + 0.04F;
            box(Part.INSIDE, inside, x, top - high / 2, step * 1.02F, high, z + 0.05F, 0.3F, 0);
            box(Part.LOWER, light, x, top - high - 0.045F, step * 1.02F, 0.09F, z + 0.12F, 0.4F, 0);
            if (skin.fine && (i == 0 || i == TEETH - 1)) {
                // The corners, where a smile folds the bark.
                box(Part.LID, bark, x + u * step * 0.9F, top - high / 2 + 0.02F, step * 0.8F, 0.17F, z + 0.13F, 0.4F, 0);
            }
        }
        if (skin.carved) {
            return;
        }
        float middle = y - look.curve() * 0.45F * 0.24F + 0.04F;
        if (look.tongue() > 0.05F) {
            float hangs = 0.10F + 0.24F * look.tongue();
            box(Part.PLAIN, 0xF08795, 0.02F, middle - 0.075F - open * 0.14F - hangs / 2, half * 0.62F, hangs, z + 0.15F, 0.1F, 0);
            box(Part.PLAIN, 0xD96A7C, 0.02F, middle - 0.075F - open * 0.14F - hangs / 2 + 0.03F, 0.03F, hangs * 0.7F, z + 0.16F, 0.02F, 0);
        } else if (open > 0.4F) {
            float up = (0.075F + open * 0.30F) * 0.42F;
            box(Part.PLAIN, 0xF08795, 0, middle - 0.075F - open * 0.30F + up / 2 + 0.02F, half * 0.9F, up, z + 0.075F, 0.03F, 0);
        }
    }

    private void cheeks(Look look, float eyes, float lips, float mouth) {
        float x = Math.min(0.82F, style.apart() + style.eye() * 0.42F);
        float y = -style.tall() / 2 - 0.20F;
        float z = Math.max(eyes, lips - 0.06F);
        boolean round = style.trait() == FaceStyle.Trait.CHEEKS;
        for (int side = -1; side <= 1; side += 2) {
            if (round) {
                box(Part.LOWER, light, side * x * 0.96F, y - 0.04F, 0.36F, 0.30F, z + 0.17F, 0.5F, 0);
                box(Part.PLAIN, mix(light, shade(style.accent()), 0.35F + look.blush() * 0.5F), side * x * 0.96F, y - 0.03F, 0.22F, 0.17F,
                        z + 0.21F, 0.1F, 0);
            } else if (look.blush() > 0.05F && !skin.carved) {
                box(Part.PLAIN, mix(bark, ROSE, look.blush() * 0.6F), side * x, y, 0.21F, 0.11F, z + 0.045F, 0.3F, 0);
            }
        }
    }

    private void trait(FaceMind mind, Look look, float eyes, float lips, float mouth, float noseEnd) {
        float breath = mind.breath();
        float drop = look.curve() * 0.108F;
        switch (style.trait()) {
            case MOUSTACHE -> {
                for (int side = -1; side <= 1; side += 2) {
                    float up = look.curve() * 9 + breath * 1.5F;
                    box(Part.LEAF, leaf(1), side * 0.20F, noseEnd - 0.05F, 0.36F, 0.17F, lips + 0.25F, 0.3F, side * -8 + side * up * 0.5F);
                    box(Part.LEAF, leaf(0.9F), side * 0.47F, noseEnd - 0.07F + look.curve() * 0.05F, 0.26F, 0.13F, lips + 0.22F, 0.3F,
                            side * up * 1.6F);
                }
            }
            case BEARD -> {
                for (int i = -3; i <= 3; i++) {
                    float hangs = 0.40F - Math.abs(i) * 0.07F + (i & 1) * 0.12F;
                    box(Part.LEAF, leaf(1 - (i & 1) * 0.12F), i * 0.135F, mouth - drop - 0.10F - hangs / 2 - look.open() * 0.28F, 0.14F, hangs,
                            lips + 0.17F + (i & 1) * 0.05F, 0.4F, breath * 1.2F);
                }
            }
            case ICICLES -> {
                for (int i = -2; i <= 2; i++) {
                    float hangs = 0.42F - Math.abs(i) * 0.09F;
                    float top = mouth - drop - 0.14F - look.open() * 0.28F;
                    box(Part.PLAIN, leaf(1), i * 0.17F, top - hangs * 0.3F, 0.13F, hangs * 0.6F, lips + 0.2F, 0.4F, 0);
                    box(Part.PLAIN, leaf(0.94F), i * 0.17F, top - hangs * 0.75F, 0.07F, hangs * 0.5F, lips + 0.17F, 0.12F, 0);
                }
            }
            case NUGGETS -> {
                float x = style.apart() + style.eye() * 0.45F;
                for (int side = -1; side <= 1; side += 2) {
                    nugget(side + 1, side * x, -style.tall() / 2 - 0.20F, 0.16F, eyes + 0.13F);
                    nugget(side + 2, side * (x + 0.13F), -style.tall() / 2 - 0.35F, 0.10F, eyes + 0.10F);
                }
                nugget(3, 0.05F, style.tall() / 2 + 0.28F, 0.15F, eyes + 0.14F);
            }
            case LASHES -> {
                for (int side = -1; side <= 1; side += 2) {
                    float lid = style.tall() / 2 - 0.03F - mind.lid(side > 0) * (style.tall() - 0.04F);
                    for (int i = 0; i < 3; i++) {
                        box(Part.PLAIN, leaf(1), side * (style.apart() + style.eye() * 0.5F + 0.05F + i * 0.01F), lid + i * 0.075F,
                                0.17F - i * 0.02F, 0.045F, eyes + 0.19F - i * 0.01F, 0.05F, side * (-14 + i * 26));
                    }
                    dot(side * (style.apart() + 0.10F), -style.tall() / 2 - 0.23F, 0.06F, eyes + 0.07F, look);
                    dot(side * (style.apart() + 0.25F), -style.tall() / 2 - 0.19F, 0.05F, eyes + 0.07F, look);
                }
            }
            case SPROUT -> {
                float z = eyes + 0.24F + style.nose() * 0.16F;
                box(Part.BROW, light, 0.08F, noseEnd + 0.30F, 0.05F, 0.20F, z, 0.05F, -14);
                box(Part.LEAF, leaf(1), 0.16F, noseEnd + 0.41F + breath * 0.01F, 0.16F, 0.09F, z + 0.02F, 0.07F, 22 + breath * 6);
                box(Part.LEAF, leaf(0.88F), 0.01F, noseEnd + 0.40F - breath * 0.01F, 0.12F, 0.08F, z + 0.02F, 0.07F, -26 - breath * 6);
            }
            case TUSKS -> {
                for (int side = -1; side <= 1; side += 2) {
                    float u = 0.62F;
                    float y = mouth + look.curve() * (u * u - 0.45F) * 0.24F - look.open() * 0.2F;
                    float x = side * u * style.mouth() / 2 * look.wide();
                    box(Part.PLAIN, leaf(1), x, y + 0.04F, 0.10F, 0.17F, lips + 0.17F, 0.2F, 0);
                    box(Part.PLAIN, leaf(1), x, y + 0.15F, 0.06F, 0.09F, lips + 0.155F, 0.1F, 0);
                    // A thorn over each eye.
                    float ty = style.tall() / 2 + 0.16F + style.brow() + look.brow() * 0.13F;
                    float tx = side * (style.apart() + style.eye() * 0.34F);
                    box(Part.PLAIN, leaf(0.95F), tx, ty + 0.05F, 0.12F, 0.15F, eyes + 0.24F, 0.2F, 0);
                    box(Part.PLAIN, leaf(1), tx + side * 0.03F, ty + 0.18F, 0.07F, 0.13F, eyes + 0.21F, 0.1F, 0);
                }
            }
            case BLOSSOM -> {
                float y = style.tall() / 2 + 0.22F;
                flower(-(style.apart() + style.eye() * 0.52F), y, 0.36F, eyes + 0.30F, breath * 4);
                flower(-(style.apart() + style.eye() * 0.52F) + 0.27F, y + 0.14F, 0.24F, eyes + 0.28F, -breath * 5 + 20);
                flower(style.apart() + style.eye() * 0.5F, -style.tall() / 2 - 0.22F, 0.20F, eyes + 0.12F, 40);
            }
            case STARS -> {
                for (int i = -1; i <= 1; i++) {
                    float shines = skin.carved ? 1 : 0.75F + 0.25F * (float) Math.sin(mind.clock() * 0.06 + i * 2);
                    star(i * 0.27F, style.tall() / 2 + (i == 0 ? 0.42F : 0.34F), i == 0 ? 0.15F : 0.09F, eyes + 0.10F, shines);
                }
                for (int side = -1; side <= 1; side += 2) {
                    star(side * (style.apart() + 0.16F), -style.tall() / 2 - 0.23F, 0.05F, eyes + 0.08F, 1);
                    star(side * (style.apart() + 0.02F), -style.tall() / 2 - 0.27F, 0.05F, eyes + 0.08F, 1);
                }
            }
            case SINGS -> {
                int[] colours = {0xFFA9C8, 0xA6F1D8};
                for (int side = -1; side <= 1; side += 2) {
                    float x = side * (style.apart() + style.eye() / 2 + 0.19F);
                    float swing = breath * 7 + side * 2;
                    box(Part.BROW, light, x, 0.18F, 0.05F, 0.30F, eyes + 0.18F, 0.05F, 0);
                    box(Part.PLAIN, crystal(colours[(side + 1) / 2]), x + swing * 0.002F, -0.07F, 0.13F, 0.22F, eyes + 0.22F, 0.13F, swing);
                    box(Part.PLAIN, crystal(WHITE), x + swing * 0.003F, -0.22F, 0.07F, 0.09F, eyes + 0.19F, 0.07F, swing);
                }
            }
            default -> {
            }
        }
        if (look.tear() > 0.05F && !skin.carved) {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 2; i++) {
                    float runs = (float) ((mind.clock() * 0.014 + i * 0.5 + (side > 0 ? 0.23 : 0)) % 1);
                    float drop2 = 0.11F * look.tear() * Math.min(1, runs * 6) * Math.min(1, (1 - runs) * 5);
                    glow(0xFF000000 | mix(skin.sap, WHITE, 0.15F), side * (style.apart() + style.eye() * 0.18F),
                            -style.tall() / 2 - 0.04F - runs * 0.62F, drop2, drop2 * 1.5F, Math.max(eyes, lips - 0.05F) + 0.19F, 0.06F);
                }
            }
        }
    }

    private void nugget(int which, float x, float y, float wide, float z) {
        box(Part.PLAIN, skin.carved ? SILVER : METALS[Math.floorMod(which, METALS.length)], x, y, wide, wide * 0.8F, z, 0.4F, 0);
        box(Part.PLAIN, skin.carved ? WHITE : mix(METALS[Math.floorMod(which, METALS.length)], WHITE, 0.6F), x + wide * 0.2F, y + wide * 0.18F,
                wide * 0.3F, wide * 0.25F, z + 0.012F, 0.05F, 0);
    }

    private void dot(float x, float y, float wide, float z, Look look) {
        if (skin.carved) {
            box(Part.PLAIN, WHITE, x, y, wide, wide, z, 0.1F, 0);
        } else {
            glow(0xFF000000 | mix(bark, mix(skin.sap, WHITE, 0.3F), 0.35F + 0.65F * look.glow()), x, y, wide, wide, z, 0.1F);
        }
    }

    private void star(float x, float y, float wide, float z, float shines) {
        int colour = skin.carved ? WHITE : mix(0x5E45AA, mix(style.accent(), WHITE, 0.35F), shines);
        for (int i = 0; i < 2; i++) {
            float w = i == 0 ? wide : wide * 0.42F;
            float h = i == 0 ? wide * 0.42F : wide;
            if (skin.carved) {
                box(Part.PLAIN, colour, x, y, w, h, z, 0.1F, 0);
            } else {
                glow(0xFF000000 | colour, x, y, w, h, z + i * 0.01F, 0.1F);
            }
        }
    }

    private void flower(float x, float y, float wide, float z, float turn) {
        put(Part.BLOSSOM, false, 0xFF000000 | shade(mix(style.accent(), WHITE, 0.25F)), x, y, wide, wide, z, 0, turn);
    }

    private int leaf(float bright) {
        return mix(0, shade(style.accent()), bright);
    }

    private int crystal(int colour) {
        return shade(colour);
    }

    /** Everything turns silver when a tree becomes an Ancestor, but for a hint of what it was. */
    private int shade(int colour) {
        return skin.carved ? mix(colour, SILVER, 0.88F) : colour;
    }

    // Boxes, in parts of the radius. The middle of their front is at x, y, and z in front of the middle of the trunk.

    private void box(Part part, int rgb, float x, float y, float w, float h, float z, float deep, float turn) {
        put(part, false, 0xFF000000 | rgb, x, y, w, h, z, deep, turn);
    }

    private void glow(int argb, float x, float y, float w, float h, float z, float deep) {
        put(Part.PLAIN, true, argb, x, y, w, h, z, deep, 0);
    }

    private void plate(Part part, boolean glows, int rgb, float x, float y, float w, float h, float z) {
        put(part, glows && !skin.carved, 0xFF000000 | rgb, x, y, w, h, z, 0, 0);
    }

    private void put(Part part, boolean glows, int argb, float x, float y, float w, float h, float z, float deep, float turn) {
        float px = part.whole ? part.wide : Math.min(part.wide, Math.max(1, w * size * PIXELS));
        float py = part.whole ? part.high : Math.min(part.high, Math.max(1, h * size * PIXELS));
        float pz = Math.min(Math.min(part.wide, part.high), Math.max(1, deep * size * PIXELS));
        double angle = Math.toRadians(turn);
        float cos = (float) Math.cos(angle) * size;
        float sin = (float) Math.sin(angle) * size;
        float hx = w / 2;
        float hy = h / 2;
        float front = -z * size;
        float back = front + deep * size;
        // The four corners of the front, upper left first, as they are seen from outside; +x is on the left.
        float x0 = x * size + hx * cos - hy * sin;
        float y0 = y * size + hx * sin + hy * cos;
        float x1 = x * size - hx * cos - hy * sin;
        float y1 = y * size - hx * sin + hy * cos;
        float x2 = x * size - hx * cos + hy * sin;
        float y2 = y * size - hx * sin - hy * cos;
        float x3 = x * size + hx * cos + hy * sin;
        float y3 = y * size + hx * sin - hy * cos;
        float nx = cos / size;
        float ny = sin / size;
        quad(glows, argb, x3, y3, front, x2, y2, front, x1, y1, front, x0, y0, front, 0, 0, -1, part, 0, 0, px, py);
        if (deep <= 0) {
            return;
        }
        quad(glows, argb, x0, y0, front, x1, y1, front, x1, y1, back, x0, y0, back, -ny, nx, 0, part, 0, 0, px, pz);
        quad(glows, argb, x3, y3, back, x2, y2, back, x2, y2, front, x3, y3, front, ny, -nx, 0, part, 0, py - Math.min(py, pz), px,
                Math.min(py, pz));
        quad(glows, argb, x3, y3, back, x3, y3, front, x0, y0, front, x0, y0, back, nx, ny, 0, part, 0, 0, pz, py);
        quad(glows, argb, x2, y2, front, x2, y2, back, x1, y1, back, x1, y1, front, -nx, -ny, 0, part, 0, 0, pz, py);
    }

    private void quad(boolean glows, int argb, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy,
            float cz, float dx, float dy, float dz, float nx, float ny, float nz, Part part, float u, float v, float w, float h) {
        at[0] = ax;
        at[1] = ay;
        at[2] = az;
        at[3] = bx;
        at[4] = by;
        at[5] = bz;
        at[6] = cx;
        at[7] = cy;
        at[8] = cz;
        at[9] = dx;
        at[10] = dy;
        at[11] = dz;
        float edge = 0.02F;
        out.quad(glows, at, nx, ny, nz, (part.u + u + edge) / 64, (part.v + v + edge) / 64, (part.u + u + w - edge) / 64,
                (part.v + v + h - edge) / 64, argb);
    }

    static int mix(int a, int b, float part) {
        float p = Math.max(0, Math.min(1, part));
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            float from = a >> shift & 0xFF;
            out |= Math.round(from + ((b >> shift & 0xFF) - from) * p) << shift;
        }
        return out;
    }
}
