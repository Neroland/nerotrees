package za.co.neroland.nerotrees.client.mesh;

import java.util.Arrays;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Blocks once turned into corners, kept to be drawn again every frame. A corner can belong to a leg and goes with its foot
 * by a part of the way.
 */
public final class BlockMesh implements VertexConsumer {

    /** x, y, z, u, v, normal x, y, z, and how far it goes with its foot. */
    public static final int FLOATS = 9;
    /** Colour, light, leg, and from where it is hidden, see {@link Veil}. */
    public static final int INTS = 4;

    /** Beside the sides of a {@link Veil}: a leaf behind the outermost ones, which only shows through their holes. */
    public static final int INNER = 1 << 30;

    /** How far a corner of the block that is being drawn goes with its foot. */
    public interface Follows {
        float at(float x, float y, float z);
    }

    private float[] floats = new float[1024 * FLOATS];
    private int[] ints = new int[1024 * INTS];
    /** What a frame asks of every square before it touches its corners: which way it looks and how far out, and its veil. */
    private float[] ways = new float[0];
    private int[] veils = new int[0];
    private int count;
    private int leg = -1;
    private int veil;
    private Follows follows = (x, y, z) -> 0;

    /** Which side a square looks to, and what becomes of it. */
    public interface Sift {
        /** @param side in the order down, up, north, south, west, east; the veil it gets, or below 0 to leave it out */
        int veil(int side);
    }

    /** Goes over the squares that came after a corner: Minecraft does not tell their sides while it makes them. */
    public void sift(int from, Sift by) {
        int keep = from;
        for (int at = from; at + 4 <= count; at += 4) {
            int veil = by.veil(side(at));
            if (veil < 0) {
                continue;
            }
            if (keep != at) {
                System.arraycopy(floats, at * FLOATS, floats, keep * FLOATS, 4 * FLOATS);
                System.arraycopy(ints, at * INTS, ints, keep * INTS, 4 * INTS);
            }
            for (int corner = 0; corner < 4; corner++) {
                ints[(keep + corner) * INTS + 3] = veil;
            }
            keep += 4;
        }
        count = keep;
    }

    private int side(int corner) {
        float x = floats[corner * FLOATS + 5];
        float y = floats[corner * FLOATS + 6];
        float z = floats[corner * FLOATS + 7];
        if (Math.abs(y) >= Math.abs(x) && Math.abs(y) >= Math.abs(z)) {
            return y < 0 ? 0 : 1;
        }
        return Math.abs(z) >= Math.abs(x) ? z < 0 ? 2 : 3 : x < 0 ? 4 : 5;
    }

    /** Which leg the next corners are part of; -1 for none. */
    public void leg(int number, Follows by) {
        leg = number;
        follows = by;
    }

    /** From where the next corners are hidden behind other blocks. */
    public void veil(int sides) {
        veil = sides;
    }

    public int count() {
        return count;
    }

    public float[] floats() {
        return floats;
    }

    public int[] ints() {
        return ints;
    }

    /** Gives every corner of a square that keeps its shape the way the square really looks; no square looks nowhere. */
    private void ways() {
        ways = new float[count];
        veils = new int[count / 4];
        for (int quad = 0; quad < count / 4; quad++) {
            veils[quad] = ints[quad * 4 * INTS + 3];
            int a = quad * 4 * FLOATS;
            int b = a + FLOATS;
            int c = b + FLOATS;
            int d = c + FLOATS;
            boolean bends = false;
            for (int corner = 0; corner < 4; corner++) {
                bends |= ints[(quad * 4 + corner) * INTS + 2] >= 0;
            }
            if (!bends) {
                float x1 = floats[c] - floats[a];
                float y1 = floats[c + 1] - floats[a + 1];
                float z1 = floats[c + 2] - floats[a + 2];
                float x2 = floats[d] - floats[b];
                float y2 = floats[d + 1] - floats[b + 1];
                float z2 = floats[d + 2] - floats[b + 2];
                ways[quad * 4] = y1 * z2 - z1 * y2;
                ways[quad * 4 + 1] = z1 * x2 - x1 * z2;
                ways[quad * 4 + 2] = x1 * y2 - y1 * x2;
                ways[quad * 4 + 3] = -(ways[quad * 4] * floats[a] + ways[quad * 4 + 1] * floats[a + 1]
                        + ways[quad * 4 + 2] * floats[a + 2]);
            }
        }
    }

    /** Whether a square cannot be seen from a place, because it looks away. The graphics card would leave it out too. */
    public boolean away(int quad, float x, float y, float z) {
        int at = quad * 4;
        return ways[at] * x + ways[at + 1] * y + ways[at + 2] * z + ways[at + 3] < 0;
    }

    /** Its veil, with {@link #INNER}. */
    public int covered(int quad) {
        return veils[quad];
    }

    public BlockMesh trim() {
        floats = Arrays.copyOf(floats, count * FLOATS);
        ints = Arrays.copyOf(ints, count * INTS);
        ways();
        return this;
    }

    //? if >=1.21 {
    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        begin(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        return setColor(a << 24 | r << 16 | g << 8 | b);
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        set(3, u);
        set(4, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        ints[(count - 1) * INTS + 1] = u & 0xFFFF | v << 16;
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        set(5, x);
        set(6, y);
        set(7, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int argb) {
        ints[(count - 1) * INTS] = argb;
        return this;
    }
    //?}

    //? if <1.21 {
    /*@Override
    public VertexConsumer vertex(double x, double y, double z) {
        begin((float) x, (float) y, (float) z);
        return this;
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        ints[(count - 1) * INTS] = a << 24 | r << 16 | g << 8 | b;
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        set(3, u);
        set(4, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        ints[(count - 1) * INTS + 1] = u & 0xFFFF | v << 16;
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        set(5, x);
        set(6, y);
        set(7, z);
        return this;
    }

    @Override
    public void endVertex() {
    }

    @Override
    public void defaultColor(int r, int g, int b, int a) {
    }

    @Override
    public void unsetDefaultColor() {
    }
    *///?}

    //? if >=26.3 {
    @Override
    public VertexConsumer setUv3(float u, float v) {
        return this;
    }
    //?}

    //? if >=1.21.11 {
    @Override
    public VertexConsumer setLineWidth(float width) {
        return this;
    }
    //?}

    private void set(int at, float value) {
        floats[(count - 1) * FLOATS + at] = value;
    }

    private void begin(float x, float y, float z) {
        if ((count + 1) * FLOATS > floats.length) {
            floats = Arrays.copyOf(floats, floats.length * 2);
            ints = Arrays.copyOf(ints, ints.length * 2);
        }
        count++;
        set(0, x);
        set(1, y);
        set(2, z);
        float part = leg < 0 ? 0 : follows.at(x, y, z);
        set(8, part);
        ints[(count - 1) * INTS] = -1;
        ints[(count - 1) * INTS + 2] = part > 0 ? leg : -1;
        ints[(count - 1) * INTS + 3] = veil;
    }
}
