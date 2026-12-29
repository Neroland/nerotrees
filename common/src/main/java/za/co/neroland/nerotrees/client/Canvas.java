package za.co.neroland.nerotrees.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Collects quads for one tree and one frame. The same on every Minecraft version, and used again for the next frame, so
 * drawing allocates nothing.
 */
public final class Canvas {

    private static final int FLOATS = 8;
    /** Light that does not depend on where something is. */
    public static final int BRIGHT = 0x00F000F0;

    /** All quads with one texture. */
    public static final class Pen {
        private final Identifier texture;
        private final boolean glows;
        private float[] floats = new float[4 * FLOATS * 24];
        private int[] ints = new int[4 * 2 * 24];
        private int count;
        /** Where the next quads go: around the middle of the Heart, y up, in blocks. Change it freely. */
        public final Matrix4f place = new Matrix4f();
        private final Matrix3f turn = new Matrix3f();
        private final Vector3f point = new Vector3f();
        private final Vector3f normal = new Vector3f();
        private int colour = -1;
        private int light;
        private float width = 64;
        private float height = 64;

        private Pen(Identifier texture, boolean glows) {
            this.texture = texture;
            this.glows = glows;
        }

        /** How large the texture is, for {@link #box}. */
        public Pen sheet(int wide, int high) {
            width = wide;
            height = high;
            return this;
        }

        /** ARGB, multiplied with the texture. */
        public Pen colour(int argb) {
            colour = argb;
            return this;
        }

        public Pen light(int coords) {
            light = coords;
            return this;
        }

        /** One corner after the other, with places in the texture from 0 to 1; four make a quad. Call {@link #facing} first. */
        public Pen corner(float x, float y, float z, float u, float v) {
            if ((count + 1) * FLOATS > floats.length) {
                floats = Arrays.copyOf(floats, floats.length * 2);
                ints = Arrays.copyOf(ints, ints.length * 2);
            }
            place.transformPosition(point.set(x, y, z));
            int f = count * FLOATS;
            floats[f] = point.x;
            floats[f + 1] = point.y;
            floats[f + 2] = point.z;
            floats[f + 3] = u;
            floats[f + 4] = v;
            floats[f + 5] = normal.x;
            floats[f + 6] = normal.y;
            floats[f + 7] = normal.z;
            ints[count * 2] = colour;
            ints[count * 2 + 1] = glows ? BRIGHT : light;
            count++;
            return this;
        }

        /** Which way the next quad looks, before {@link #place} turns it. */
        public Pen facing(float x, float y, float z) {
            place.normal(turn);
            turn.transform(normal.set(x, y, z)).normalize();
            return this;
        }

        /**
         * Instead of {@link #facing}: how bright the next quad is by day, from 0.4 to 1, whichever way it looks. The game
         * lights from above, so this leans its normal that far up.
         */
        public Pen lit(float bright) {
            float up = Math.max(0.2F, Math.min(1, (bright - 0.4F) / 0.6F));
            normal.set((float) Math.sqrt(1 - up * up), up, 0);
            return this;
        }

        /**
         * A box in blocks. Its picture is unfolded in the texture as usual for a model box, {@code w} by {@code h} by
         * {@code d} pixels, from {@code u}, {@code v}: the front, which looks to -z, below the top and between the sides.
         */
        public Pen box(float x, float y, float z, float sx, float sy, float sz, int u, int v, int w, int h, int d) {
            float ex = x + sx;
            float ey = y + sy;
            float ez = z + sz;
            facing(0, 0, -1).side(ex, ey, z, x, y, z, u + d, v + d, w, h);
            facing(0, 0, 1).side(x, ey, ez, ex, y, ez, u + 2 * d + w, v + d, w, h);
            facing(1, 0, 0).side(ex, ey, ez, ex, y, z, u, v + d, d, h);
            facing(-1, 0, 0).side(x, ey, z, x, y, ez, u + d + w, v + d, d, h);
            facing(0, 1, 0).flat(x, z, ex, ez, ey, u + d, v, w, d, true);
            facing(0, -1, 0).flat(x, z, ex, ez, y, u + d + w, v, w, d, false);
            return this;
        }

        /** From the upper left corner, as somebody in front of it sees it, to the lower right one. */
        private void side(float x, float top, float z, float ex, float bottom, float ez, float u, float v, float w, float h) {
            float u0 = u / width;
            float u1 = (u + w) / width;
            float v0 = v / height;
            float v1 = (v + h) / height;
            corner(x, bottom, z, u0, v1).corner(ex, bottom, ez, u1, v1).corner(ex, top, ez, u1, v0).corner(x, top, z, u0, v0);
        }

        private void flat(float x, float z, float ex, float ez, float y, float u, float v, float w, float h, boolean up) {
            float u0 = u / width;
            float u1 = (u + w) / width;
            float v0 = v / height;
            float v1 = (v + h) / height;
            if (up) {
                corner(ex, y, z, u0, v1).corner(x, y, z, u1, v1).corner(x, y, ez, u1, v0).corner(ex, y, ez, u0, v0);
            } else {
                corner(ex, y, ez, u0, v0).corner(x, y, ez, u1, v0).corner(x, y, z, u1, v1).corner(ex, y, z, u0, v1);
            }
        }

        RenderType type() {
            return glows ? RenderTypes.entityTranslucentEmissive(texture) : RenderTypes.entityCutout(texture);
        }

        void write(Matrix4f m, Matrix3f n, VertexConsumer out) {
            for (int i = 0, f = 0; i < count; i++, f += FLOATS) {
                m.transformPosition(point.set(floats[f], floats[f + 1], floats[f + 2]));
                n.transform(normal.set(floats[f + 5], floats[f + 6], floats[f + 7]));
                Vertices.put(out, point.x, point.y, point.z, ints[i * 2], floats[f + 3], floats[f + 4], ints[i * 2 + 1],
                        OverlayTexture.NO_OVERLAY, normal.x, normal.y, normal.z);
            }
        }

        boolean empty() {
            return count == 0;
        }
    }

    private final List<Pen> pens = new ArrayList<>();
    private final List<Canvas> others = new ArrayList<>();

    /**
     * @param texture the whole path, such as {@code nerotrees:textures/entity/face.png}
     * @param glows   whether it is as bright at night as by day; only then parts of it may be half transparent
     * @return ready to draw, with everything back to how it starts
     */
    public Pen pen(Identifier texture, boolean glows, int light) {
        Pen found = null;
        for (Pen pen : pens) {
            if (pen.glows == glows && pen.texture.equals(texture)) {
                found = pen;
            }
        }
        if (found == null) {
            found = new Pen(texture, glows);
            pens.add(found);
        }
        found.place.identity();
        found.normal.set(0, 1, 0);
        found.width = 64;
        found.height = 64;
        return found.colour(-1).light(light);
    }

    /** Draws all of {@code other} as well this frame. For what is worked out less often than it is drawn. */
    void also(Canvas other) {
        others.add(other);
    }

    void clear() {
        others.clear();
        for (Pen pen : pens) {
            pen.count = 0;
        }
    }

    void each(java.util.function.Consumer<Pen> what) {
        for (Pen pen : pens) {
            if (!pen.empty()) {
                what.accept(pen);
            }
        }
        for (Canvas other : others) {
            other.each(what);
        }
    }
}
