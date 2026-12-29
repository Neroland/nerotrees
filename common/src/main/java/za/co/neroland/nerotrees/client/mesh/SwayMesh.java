package za.co.neroland.nerotrees.client.mesh;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.IntArrayList;

import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;

/**
 * What moves on one tree: tufts that stick out of its leaves and strands that hang from them. Everything belongs to one
 * of at most {@link #PIVOTS} pivots, so a frame only has to work out where those have swung to. Pure geometry around the
 * middle of the Heart, made once in the background.
 */
public final class SwayMesh {

    public static final int PIVOTS = 12;
    public static final int MOST_VERTICES = 3_000;
    /** Of each corner: from its anchor x, y, z; in its picture u, v; how far it follows its pivot. */
    public static final int CORNER = 6;

    private static final int MOST_QUADS = MOST_VERTICES / 4;
    private static final int MOST_STRANDS = 40;
    private static final int LONGEST_STRAND = 4;
    private static final float OUT = 0.34F;

    /** One picture: the leaves or strand of the species itself ({@code graft} 0) or of a graft. */
    public record Picture(int graft, int tone, boolean strand, boolean end) {
        private int number() {
            return graft << 6 | tone << 2 | (strand ? 2 : 0) | (end ? 1 : 0);
        }
    }

    private final List<Picture> pictures = new ArrayList<>();
    private final float[] pivots;
    /** Per quad: pivot, picture, the block it grows from. The first of them are enough for a tree further away, however many. */
    private final int[] pivot;
    private final int[] picture;
    private final int[] cell;
    private final float[] anchors;
    private final float[] corners;
    private final int[] shades;

    private SwayMesh(float[] pivots, Builder from) {
        this.pivots = pivots;
        this.pictures.addAll(from.pictures.values());
        TreeMap<Integer, Integer> places = new TreeMap<>();
        for (int number : from.pictures.keySet()) {
            places.put(number, places.size());
        }
        this.pivot = from.pivot.toIntArray();
        this.picture = from.picture.intStream().map(places::get).toArray();
        this.cell = from.cell.toIntArray();
        this.anchors = from.anchors.toFloatArray();
        this.corners = from.corners.toFloatArray();
        this.shades = from.shades.toIntArray();
    }

    public int quads() {
        return pivot.length;
    }

    public List<Picture> pictures() {
        return pictures;
    }

    /** Where the pivots are: x, y, z of each. */
    public float[] pivots() {
        return pivots;
    }

    public int pivot(int quad) {
        return pivot[quad];
    }

    public int picture(int quad) {
        return picture[quad];
    }

    /** The {@link Cells} place of the leaf it grows from. When that is gone, it is not drawn. */
    public int cell(int quad) {
        return cell[quad];
    }

    /** The colour to draw it in: a shade of grey, for blocks get darker towards their underside as well. */
    public int shade(int quad) {
        return shades[quad];
    }

    public float[] anchors() {
        return anchors;
    }

    public float[] corners() {
        return corners;
    }

    private static final class Builder {
        private final TreeMap<Integer, Picture> pictures = new TreeMap<>();
        private final IntArrayList pivot = new IntArrayList();
        private final IntArrayList picture = new IntArrayList();
        private final IntArrayList cell = new IntArrayList();
        private final FloatArrayList anchors = new FloatArrayList();
        private final FloatArrayList corners = new FloatArrayList();
        private final IntArrayList shades = new IntArrayList();

        private void quad(int of, int at, Picture shown, float light, float x, float y, float z) {
            int grey = Math.round(light * 255);
            shades.add(0xFF000000 | grey << 16 | grey << 8 | grey);
            pictures.putIfAbsent(shown.number(), shown);
            pivot.add(of);
            picture.add(shown.number());
            cell.add(at);
            anchors.add(x);
            anchors.add(y);
            anchors.add(z);
        }

        private void corner(float x, float y, float z, float u, float v, float swings) {
            corners.add(x);
            corners.add(y);
            corners.add(z);
            corners.add(u);
            corners.add(v);
            corners.add(swings);
        }
    }

    /** @param seed so that the same tree always has the same tufts */
    public static SwayMesh of(Plan plan, long seed) {
        Builder out = new Builder();
        float[] pivots = pivots(plan);
        if (pivots.length == 0) {
            return new SwayMesh(pivots, out);
        }
        List<long[]> free = new ArrayList<>();
        boolean hangs = false;
        for (int cell : plan.order()) {
            Part part = Voxel.part(plan.voxel(cell));
            hangs |= part == Part.STRAND;
            if (part == Part.LEAF && open(plan, cell)) {
                free.add(new long[] {Cells.hash(seed, Cells.x(cell), Cells.y(cell), Cells.z(cell)) & 0xFFFFFFFFL, cell});
            }
        }
        // By chance, but the same every time: the first ones are spread as evenly as all of them.
        free.sort((a, b) -> Long.compare(a[0], b[0]));
        List<int[]> strands = new ArrayList<>();
        for (int i = 0; hangs && i < free.size() && strands.size() < MOST_STRANDS; i++) {
            int cell = (int) free.get(i)[1];
            int room = room(plan, cell);
            if (room > 1) {
                strands.add(new int[] {cell, Math.min(room - 1, 2 + (int) (free.get(i)[0] >> 8 & 3))});
            }
        }
        int strand = 0;
        for (int i = 0; i < free.size() && out.pivot.size() + 2 + 2 * LONGEST_STRAND <= MOST_QUADS; i++) {
            tuft(out, plan, pivots, (int) free.get(i)[1], free.get(i)[0]);
            if (i % 4 == 0 && strand < strands.size()) {
                strand(out, plan, pivots, strands.get(strand)[0], strands.get(strand++)[1]);
            }
        }
        return new SwayMesh(pivots, out);
    }

    /** Whether it can be seen from a side or from above. */
    private static boolean open(Plan plan, int cell) {
        return free(plan, cell, 0, 1, 0) || free(plan, cell, 1, 0, 0) || free(plan, cell, -1, 0, 0)
                || free(plan, cell, 0, 0, 1) || free(plan, cell, 0, 0, -1);
    }

    private static boolean free(Plan plan, int cell, int x, int y, int z) {
        return !plan.has(Cells.move(cell, x, y, z));
    }

    private static int out(Plan plan, int cell, int x, int y, int z) {
        return (free(plan, cell, x, y, z) ? 1 : 0) - (free(plan, cell, -x, -y, -z) ? 1 : 0);
    }

    /** How many free blocks are below, up to one more than a strand can hang down. */
    private static int room(Plan plan, int cell) {
        int free = 0;
        while (free <= LONGEST_STRAND && !plan.has(Cells.move(cell, 0, -1 - free, 0))) {
            free++;
        }
        return Cells.y(cell) - free < 2 ? 0 : free;
    }

    /** Two pictures through each other, leaning by chance, that stick out of their block where there is room. */
    private static void tuft(Builder out, Plan plan, float[] pivots, int cell, long chance) {
        int voxel = plan.voxel(cell);
        Picture shown = new Picture(Voxel.graft(voxel), Voxel.tone(voxel), false, false);
        boolean top = free(plan, cell, 0, 1, 0);
        float x = Cells.x(cell) + OUT * out(plan, cell, 1, 0, 0);
        float y = Cells.y(cell) + OUT * out(plan, cell, 0, 1, 0);
        float z = Cells.z(cell) + OUT * out(plan, cell, 0, 0, 1);
        float light = top ? 0.98F : free(plan, cell, 0, -1, 0) ? 0.6F : 0.76F;
        float turn = (chance & 255) / 255F * 0.8F + 0.385F;
        float lean = ((chance >> 8 & 255) / 255F - 0.5F) * 0.9F;
        float half = 0.56F + (chance >> 16 & 255) / 255F * 0.16F;
        int of = nearest(pivots, x, y, z);
        for (int i = 0; i < 2; i++) {
            float angle = turn + i * (float) Math.PI / 2;
            float along = (float) Math.cos(angle) * half;
            float across = (float) Math.sin(angle) * half;
            // The upper edge leans away sideways from the lower one.
            float sx = (float) -Math.sin(angle) * lean * half;
            float sz = (float) Math.cos(angle) * lean * half;
            float up = (float) Math.sqrt(1 - lean * lean) * half;
            out.quad(of, cell, shown, light, x, y, z);
            out.corner(-along - sx, -up, -across - sz, 0, 1, 0.7F);
            out.corner(along - sx, -up, across - sz, 1, 1, 0.7F);
            out.corner(along + sx, up, across + sz, 1, 0, 1.3F);
            out.corner(-along + sx, up, -across + sz, 0, 0, 1.3F);
            lean = -lean;
        }
    }

    /** Crossed pictures down from a leaf; the further down, the wider they swing. */
    private static void strand(Builder out, Plan plan, float[] pivots, int cell, int length) {
        int voxel = plan.voxel(cell);
        float x = Cells.x(cell);
        float y = Cells.y(cell) - 0.5F;
        float z = Cells.z(cell);
        int of = nearest(pivots, x, y, z);
        float side = 0.36F;
        for (int down = 0; down < length; down++) {
            Picture shown = new Picture(Voxel.graft(voxel), 0, true, down == length - 1);
            for (int i = 0; i < 2; i++) {
                float across = i == 0 ? side : -side;
                float upper = down * down * 0.35F;
                float lower = (down + 1) * (down + 1) * 0.35F;
                out.quad(of, cell, shown, 0.9F, x, y, z);
                out.corner(-side, -down - 1, -across, 0, 1, lower);
                out.corner(side, -down - 1, across, 1, 1, lower);
                out.corner(side, -down, across, 1, 0, upper);
                out.corner(-side, -down, -across, 0, 0, upper);
            }
        }
    }

    /** Up to {@link #PIVOTS} ends of limbs, each as far as possible from those before it. */
    static float[] pivots(Plan plan) {
        List<Plan.Tip> tips = plan.tips();
        int count = Math.min(PIVOTS, tips.size());
        float[] out = new float[count * 3];
        float[] far = new float[tips.size()];
        java.util.Arrays.fill(far, Float.MAX_VALUE);
        int next = 0;
        for (int i = 0; i < count; i++) {
            Plan.Tip tip = tips.get(next);
            out[i * 3] = tip.x();
            out[i * 3 + 1] = tip.y();
            out[i * 3 + 2] = tip.z();
            float best = -1;
            for (int j = 0; j < far.length; j++) {
                Plan.Tip other = tips.get(j);
                float dx = other.x() - tip.x();
                float dy = other.y() - tip.y();
                float dz = other.z() - tip.z();
                far[j] = Math.min(far[j], dx * dx + dy * dy + dz * dz);
                if (far[j] > best) {
                    best = far[j];
                    next = j;
                }
            }
        }
        return out;
    }

    private static int nearest(float[] pivots, float x, float y, float z) {
        int best = 0;
        float near = Float.MAX_VALUE;
        for (int i = 0; i < pivots.length; i += 3) {
            float dx = pivots[i] - x;
            float dy = pivots[i + 1] - y;
            float dz = pivots[i + 2] - z;
            float far = dx * dx + dy * dy + dz * dz;
            if (far < near) {
                near = far;
                best = i / 3;
            }
        }
        return best;
    }
}
