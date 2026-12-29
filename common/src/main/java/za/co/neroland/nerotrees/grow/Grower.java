package za.co.neroland.nerotrees.grow;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2IntLinkedOpenHashMap;

/**
 * Grows every tree, in the world and while a world is generated: gives a {@link Body} at an age its {@link Plan}. Pure
 * Java and the same everywhere. An older plan of the same body holds nearly all wood of a younger one, so a tree that
 * grows adds blocks and seldom takes any away.
 */
public final class Grower {

    private static final double GOLDEN = Math.PI * (3 - Math.sqrt(5));
    /** Only the outside of a cloud of leaves is there; nobody sees the rest. */
    private static final float SKIN = 1.9F;

    private final Body body;
    private final Shape shape;
    private final float grown;
    private final float high;
    private final long seed;
    private final Int2IntLinkedOpenHashMap wood = new Int2IntLinkedOpenHashMap();
    private final Int2IntLinkedOpenHashMap leaves = new Int2IntLinkedOpenHashMap();
    private final Int2IntLinkedOpenHashMap strands = new Int2IntLinkedOpenHashMap();
    private final List<Plan.Tip> tips = new ArrayList<>();

    private Grower(Body body, int growth) {
        this.body = body;
        this.shape = body.shape();
        this.seed = body.seed();
        this.grown = Math.max(0, Math.min(1, growth / (float) Stage.GROWN));
        this.high = Math.max(1, shape.height() * body.site().stunt() * (0.1F + 0.9F * grown));
    }

    /** @param growth from 0, a seed, to {@link Stage#GROWN} */
    public static Plan plan(Body body, int growth) {
        return new Grower(body, growth).grow(growth);
    }

    private Plan grow(int growth) {
        if (growth > 0) {
            if (growth < 60) {
                stalk();
            } else {
                trunk();
                roots();
                switch (shape.habit()) {
                    case ROUND, TORCH, WEEPING, HOLLOW -> limbs();
                    case SPIRE -> spire();
                    case PALM -> palm();
                    case PLATES -> plates();
                    case INVERTED -> inverted();
                }
            }
        }
        wood.putAndMoveToFirst(Cells.at(0, 0, 0), Voxel.of(Part.HEART, Voxel.AXIS_Y, 0, 0, 0));
        Int2IntLinkedOpenHashMap all = new Int2IntLinkedOpenHashMap(wood.size() + leaves.size() + strands.size());
        all.putAll(wood);
        leaves.int2IntEntrySet().forEach(e -> all.putIfAbsent(e.getIntKey(), e.getIntValue()));
        strands.int2IntEntrySet().forEach(e -> all.putIfAbsent(e.getIntKey(), e.getIntValue()));
        all.trim();
        float eyes = Math.min(high * 0.3F, 3 + shape.trunk() * 1.4F);
        Plan.Face face = new Plan.Face(lineX(eyes), eyes, lineZ(eyes), radius(eyes), Cells.hash(seed, 7, 7, 7) & 3);
        return new Plan(all, tips, face);
    }

    // ---- the trunk ---------------------------------------------------------------------------------------------

    private void stalk() {
        put(wood, 0, 1, 0, Part.WOOD, Voxel.AXIS_Y, 0, 0, 0);
        cloud(0, 2, 0, 1.2F, 1, 0, 0);
    }

    private float lineX(float y) {
        return body.site().leanX() * y / 10 + curve(y, 3);
    }

    private float lineZ(float y) {
        return body.site().leanZ() * y / 10 + curve(y, 5);
    }

    /** The bends of the trunk: none at the foot, so that the Heart is always inside. Measured on the full height. */
    private float curve(float y, int which) {
        float t = y / shape.height();
        float turn = Cells.chance(seed, which, 1, 0) * 6.28F;
        float wide = shape.bend() * (1.2F + shape.height() * 0.07F);
        return (float) (Math.sin(t * 5 + turn) - Math.sin(turn)) * wide * Math.min(1, t * 2.5F);
    }

    private float radius(float y) {
        float t = Math.min(1, y / high);
        float foot = shape.trunk() * (0.25F + 0.75F * grown);
        float taper = shape.habit() == Habit.PALM ? 1 - 0.35F * t : 1 - 0.8F * t;
        float flare = Math.max(0, 1 - y / (1.2F + shape.trunk())) * shape.trunk() * 0.55F * grown;
        return Math.max(0.5F, foot * taper + flare);
    }

    private void trunk() {
        for (int y = 0; y <= Math.round(high); y++) {
            disc(lineX(y), y, lineZ(y), radius(y), Part.LOG, 0);
            if (y > 0) {
                step(lineX(y - 1), y - 1, lineZ(y - 1), lineX(y), y, lineZ(y), 0);
            }
        }
    }

    private void disc(float cx, int y, float cz, float r, Part part, int limb) {
        int reach = (int) Math.ceil(r);
        int mx = Math.round(cx);
        int mz = Math.round(cz);
        put(wood, mx, y, mz, part, Voxel.AXIS_Y, 0, 0, limb);
        if (r <= 0.6F) {
            return;
        }
        for (int x = mx - reach; x <= mx + reach; x++) {
            for (int z = mz - reach; z <= mz + reach; z++) {
                float rough = 0.25F * Cells.chance(seed, x, 77, z);
                if ((x - cx) * (x - cx) + (z - cz) * (z - cz) <= (r - rough) * (r - rough)) {
                    put(wood, x, y, z, part, Voxel.AXIS_Y, 0, 0, limb);
                }
            }
        }
    }

    // ---- roots ------------------------------------------------------------------------------------------------

    private void roots() {
        int count = Math.round(shape.roots() * Math.min(1, grown * 1.4F));
        for (int i = 0; i < count; i++) {
            double angle = GOLDEN * i + Cells.chance(seed, i, 2, 9) * 0.8;
            float far = (2 + shape.trunk() * 1.8F) * grown * (0.7F + 0.6F * Cells.chance(seed, i, 3, 9)) + shape.trunk();
            int water = body.site().water();
            if (water >= 0) {
                double off = Math.cos(angle - water * Math.PI / 4);
                far *= (float) (1 + 0.6 * Math.max(0, off));
            }
            float top = Math.min(2, shape.trunk() * 0.8F) * grown;
            limb(0, top, 0, (float) Math.sin(angle) * far, -1.5F - 2.5F * grown, (float) -Math.cos(angle) * far, 0,
                    true, 0);
        }
    }

    // ---- limbs ------------------------------------------------------------------------------------------------

    /** Which graft a limb is, 0 for none: every graft takes one of the lowest limbs, the first ones to be there. */
    private int graft(int limb) {
        return limb >= 1 && limb <= body.grafts().size() ? limb : 0;
    }

    private Shape dress(int graft) {
        return graft == 0 ? body.leaves() : body.grafts().get(graft - 1);
    }

    /** How much of limb {@code i} is there, from 0 to 1: the lowest come first. */
    private float born(int i, int of) {
        float from = 0.05F + 0.45F * i / of;
        return Math.max(0, Math.min(1, (grown - from) / (1 - from) * 1.15F));
    }

    private void limbs() {
        int count = shape.limbs();
        float cloud = shape.cloud() * (0.35F + 0.65F * grown);
        for (int i = 0; i < count; i++) {
            float there = born(i, count);
            if (there <= 0) {
                continue;
            }
            float t = shape.bare() + (0.96F - shape.bare()) * (i + 0.5F) / count;
            double angle = GOLDEN * i + Cells.chance(seed, i, 4, 1) * 0.9;
            // The lower half reaches furthest, the top closes the crown.
            float profile = shape.habit() == Habit.TORCH ? 0.55F + 0.3F * (1 - t) : (float) Math.sqrt(Math.max(0.08, 1.15 - t));
            float far = Math.min(shape.spread() * profile * (0.25F + 0.75F * there), body.site().reach(angle)) - cloud * 0.6F;
            far = Math.max(1, far * (0.85F + 0.3F * Cells.chance(seed, i, 5, 1)));
            float rise = switch (shape.habit()) {
                case TORCH -> far * 1.5F;
                case WEEPING -> far * 0.35F;
                case HOLLOW -> far * 0.3F;
                default -> far * (0.35F + 0.35F * t);
            };
            float y = t * high;
            limbWithLeaves(i + 1, y, angle, far, rise, cloud * (0.8F + 0.4F * Cells.chance(seed, i, 6, 1)));
        }
        cloud(lineX(high), high, lineZ(high), cloud * (shape.habit() == Habit.TORCH ? 0.8F : 1.05F), 0.8F, 0, 0);
        tip(0, lineX(high), high, lineZ(high), cloud);
    }

    private void limbWithLeaves(int number, float y, double angle, float far, float rise, float cloud) {
        float x0 = lineX(y);
        float z0 = lineZ(y);
        float x = x0 + (float) Math.sin(angle) * far;
        float z = z0 - (float) Math.cos(angle) * far;
        float top = y + rise;
        limb(x0, y, z0, x, top, z, number, false, 0);
        int graft = graft(number);
        float flat = shape.habit() == Habit.TORCH ? 1.3F : shape.habit() == Habit.HOLLOW ? 0.6F : 0.75F;
        cloud(x, top, z, cloud, flat, number, graft);
        if (far > cloud * 1.6F) {
            cloud(x0 + (x - x0) * 0.55F, y + rise * 0.55F + 0.5F, z0 + (z - z0) * 0.55F, cloud * 0.7F, flat, number, graft);
        }
        tip(number, x, top, z, cloud);
        if (shape.habit() == Habit.WEEPING) {
            curtain(x, top, z, cloud, number, graft);
        }
    }

    /** A branch as a line of wood, a little crooked. */
    private void limb(float x0, float y0, float z0, float x1, float y1, float z1, int number, boolean root, int depth) {
        float length = (float) Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        int steps = Math.max(1, Math.round(length));
        float sway = shape.bend() * length * 0.12F;
        float px = x0;
        float py = y0;
        float pz = z0;
        for (int i = 1; i <= steps; i++) {
            float t = i / (float) steps;
            float off = (float) Math.sin(t * Math.PI) * sway * (Cells.chance(seed, number, 8, depth) * 2 - 1);
            float x = x0 + (x1 - x0) * t + off;
            // A root runs out along the ground first and dives at its end.
            float y = root ? y0 + (y1 - y0) * t * t : y0 + (y1 - y0) * t;
            float z = z0 + (z1 - z0) * t - off;
            step(px, py, pz, x, y, z, number);
            px = x;
            py = y;
            pz = z;
            if (!root && shape.trunk() > 2 && t < 0.35F && grown > 0.7F) {
                put(wood, Math.round(x), Math.round(y) - 1, Math.round(z), Part.WOOD, Voxel.AXIS_Y, 0, 0, number);
            }
        }
    }

    /** Joins two places by blocks that touch face to face, so no branch hangs on a corner. */
    private void step(float x0, float y0, float z0, float x1, float y1, float z1, int number) {
        int x = Math.round(x0);
        int y = Math.round(y0);
        int z = Math.round(z0);
        int tx = Math.round(x1);
        int ty = Math.round(y1);
        int tz = Math.round(z1);
        while (true) {
            int axis = Math.abs(tx - x) >= Math.abs(tz - z) ? tx == x ? Voxel.AXIS_Y : Voxel.AXIS_X : Voxel.AXIS_Z;
            boolean low = y < 0;
            put(wood, x, y, z, low ? Part.ROOT : number == 0 && axis == Voxel.AXIS_Y ? Part.LOG : Part.WOOD,
                    axis, 0, 0, number);
            if (x == tx && y == ty && z == tz) {
                return;
            }
            if (y != ty) {
                y += Integer.signum(ty - y);
            } else if (Math.abs(tx - x) >= Math.abs(tz - z)) {
                x += Integer.signum(tx - x);
            } else {
                z += Integer.signum(tz - z);
            }
        }
    }

    private void tip(int number, float x, float y, float z, float size) {
        tips.add(new Plan.Tip(number, graft(number), x, y, z, size));
    }

    // ---- leaves -----------------------------------------------------------------------------------------------

    private void cloud(float cx, float cy, float cz, float r, float flat, int number, int graft) {
        int reach = (int) Math.ceil(r);
        for (int y = -reach; y <= reach; y++) {
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    int bx = Math.round(cx) + x;
                    int by = Math.round(cy) + y;
                    int bz = Math.round(cz) + z;
                    float dy = (by - cy) / flat;
                    float d = (float) Math.sqrt((bx - cx) * (bx - cx) + dy * dy + (bz - cz) * (bz - cz));
                    float edge = r - 0.55F * Cells.chance(seed, bx, by, bz);
                    if (d <= edge && d > r - SKIN - 0.3F && by > 0) {
                        leaf(leaves, Part.LEAF, bx, by, bz, number, graft);
                    }
                }
            }
        }
    }

    private void leaf(Int2IntLinkedOpenHashMap into, Part part, int x, int y, int z, int number, int graft) {
        if (Math.abs(x) > Shape.WIDEST || Math.abs(z) > Shape.WIDEST) {
            return;
        }
        Shape dress = dress(graft);
        float bottom = Math.max(1, high * shape.bare() * 0.8F);
        float up = Math.max(0, Math.min(1, (y - bottom) / Math.max(1, high + 2 - bottom)));
        float round = (float) (Math.atan2(x + 0.01, -z) / (2 * Math.PI) + 1) % 1;
        float out = Math.min(1, (float) Math.sqrt(x * x + z * z) / shape.spread());
        int tone = dress.paint().tone(dress.tones(), up, round, out, number, Cells.chance(seed, x, y + 900, z));
        put(into, x, y, z, part, Voxel.AXIS_Y, tone, graft, number);
    }

    /** Strands below the edge of a cloud, down to a little above the ground. */
    private void curtain(float cx, float cy, float cz, float r, int number, int graft) {
        int reach = (int) Math.ceil(r);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                float d = (float) Math.sqrt(x * x + z * z);
                int bx = Math.round(cx) + x;
                int bz = Math.round(cz) + z;
                if (d > r || d < r - 1.8F || Cells.chance(seed, bx, 31, bz) > 0.55F) {
                    continue;
                }
                int top = Math.round(cy);
                while (top > 1 && !leaves.containsKey(Cells.at(bx, top, bz)) && top > cy - r) {
                    top--;
                }
                int length = Math.round((cy - 2) * (0.35F + 0.6F * Cells.chance(seed, bx, 32, bz)) * (0.3F + 0.7F * grown));
                for (int k = 1; k <= length && top - k > 1; k++) {
                    if (!leaves.containsKey(Cells.at(bx, top - k, bz))) {
                        leaf(strands, Part.STRAND, bx, top - k, bz, number, graft);
                    }
                }
            }
        }
    }

    // ---- the other habits ----------------------------------------------------------------------------------------

    private void spire() {
        int rings = Math.max(2, Math.round(shape.limbs() * (0.35F + 0.65F * grown)));
        float bottom = shape.bare() * high;
        for (int ring = 0; ring < rings; ring++) {
            float t = ring / (float) rings;
            float y = bottom + (high - bottom) * t;
            float r = Math.max(1.2F, (shape.spread() * (0.25F + 0.75F * grown)) * (1 - t) * (0.9F + 0.2F * Cells.chance(seed, ring, 9, 1)));
            int arms = 5;
            for (int arm = 0; arm < arms; arm++) {
                double angle = GOLDEN * ring + arm * 2 * Math.PI / arms;
                float far = Math.min(r, body.site().reach(angle));
                limb(lineX(y), y, lineZ(y), lineX(y) + (float) Math.sin(angle) * (far - 1), y - far * 0.25F,
                        lineZ(y) - (float) Math.cos(angle) * (far - 1), ring % 200 + 1, false, arm);
            }
            skirt(lineX(y), y + 0.6F, lineZ(y), r, 0.28F, ring + 1, graft(ring + 1));
            if (ring % 2 == 0) {
                double angle = GOLDEN * ring;
                tip(ring + 1, lineX(y) + (float) Math.sin(angle) * r * 0.7F, y, lineZ(y) - (float) Math.cos(angle) * r * 0.7F, r * 0.6F);
            }
        }
        cloud(lineX(high), high + 1, lineZ(high), 1.3F, 1.8F, 0, 0);
        tip(0, lineX(high), high + 1, lineZ(high), 1.3F);
    }

    /** A thin cone of leaves, open below. */
    private void skirt(float cx, float cy, float cz, float r, float drop, int number, int graft) {
        int reach = (int) Math.ceil(r);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                float d = (float) Math.sqrt(x * x + z * z);
                double angle = Math.atan2(x, -z);
                float most = Math.min(r, body.site().reach(angle));
                int bx = Math.round(cx) + x;
                int bz = Math.round(cz) + z;
                // Points like those of a star keep the rings from looking turned on a lathe.
                float edge = most * (0.86F + 0.14F * (float) Math.cos(angle * 5 + number)) - 0.5F * Cells.chance(seed, bx, number, bz);
                if (d > edge || d < most - 4.5F) {
                    continue;
                }
                int by = Math.round(cy - d * drop);
                if (by > 0) {
                    leaf(leaves, Part.LEAF, bx, by, bz, number, graft);
                    if (d > edge - 1.4F && by > 1) {
                        leaf(leaves, Part.LEAF, bx, by - 1, bz, number, graft);
                    }
                }
            }
        }
    }

    private void palm() {
        int fronds = Math.max(4, Math.round(shape.limbs() * (0.5F + 0.5F * grown)));
        float x0 = lineX(high);
        float z0 = lineZ(high);
        float long0 = shape.spread() * (0.3F + 0.7F * grown);
        for (int i = 0; i < fronds; i++) {
            double angle = GOLDEN * i;
            float far = Math.min(long0 * (0.8F + 0.3F * Cells.chance(seed, i, 11, 1)), body.site().reach(angle));
            boolean upper = i % 3 == 0;
            int number = i + 1;
            float lift = upper ? 0.9F : 0.45F;
            float ex = x0;
            float ey = high;
            float ez = z0;
            for (float d = 0.5F; d <= far; d += 0.5F) {
                float t = d / far;
                ex = x0 + (float) Math.sin(angle) * d;
                ez = z0 - (float) Math.cos(angle) * d;
                ey = high + 1 + (float) (Math.sin(t * Math.PI * 0.8) * far * lift * 0.55 - t * t * far * 0.5);
                int side = t > 0.2F && t < 0.8F ? 1 : 0;
                for (int w = -side; w <= side; w++) {
                    leaf(leaves, Part.LEAF, Math.round(ex + (float) Math.cos(angle) * w), Math.round(ey - Math.abs(w) * 0.5F),
                            Math.round(ez + (float) Math.sin(angle) * w), number, graft(number));
                }
            }
            tip(number, x0 + (ex - x0) * 0.7F, high + 1 + (ey - high - 1) * 0.5F, z0 + (ez - z0) * 0.7F, 1.6F);
        }
        cloud(x0, high + 1, z0, 1.6F, 0.7F, 0, 0);
    }

    private void plates() {
        int count = Math.max(2, Math.round(shape.limbs() * (0.35F + 0.65F * grown)));
        for (int i = 0; i < count; i++) {
            float t = shape.bare() + (1 - shape.bare()) * (i + 0.6F) / count;
            double angle = GOLDEN * i + Cells.chance(seed, i, 4, 1);
            float cloud = shape.cloud() * (0.45F + 0.55F * grown) * (1.25F - 0.45F * t);
            float far = Math.min(shape.spread() * (1.1F - 0.7F * t) * (0.3F + 0.7F * grown), body.site().reach(angle)) - cloud * 0.7F;
            far = Math.max(1, far);
            float y = t * high;
            float x = lineX(y) + (float) Math.sin(angle) * far;
            float z = lineZ(y) - (float) Math.cos(angle) * far;
            limb(lineX(y), y - far * 0.2F, lineZ(y), x, y + 1, z, i + 1, false, 0);
            plate(x, y + 2, z, cloud, i + 1);
            tip(i + 1, x, y + 2, z, cloud);
        }
        plate(lineX(high), high + 1, lineZ(high), shape.cloud() * (0.45F + 0.55F * grown), 0);
        tip(0, lineX(high), high + 1, lineZ(high), shape.cloud());
    }

    private void plate(float cx, float cy, float cz, float r, int number) {
        int graft = graft(number);
        int reach = (int) Math.ceil(r);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                int bx = Math.round(cx) + x;
                int bz = Math.round(cz) + z;
                float d = (float) Math.sqrt(x * x + z * z) + 0.7F * Cells.chance(seed, bx, number, bz);
                if (d <= r) {
                    leaf(leaves, Part.LEAF, bx, Math.round(cy), bz, number, graft);
                    if (d <= r * 0.55F) {
                        leaf(leaves, Part.LEAF, bx, Math.round(cy) + 1, bz, number, graft);
                    }
                }
            }
        }
    }

    /** Roots in the sky, and below them a hanging bell of leaves. */
    private void inverted() {
        int count = Math.max(3, Math.round(shape.limbs() * (0.4F + 0.6F * grown)));
        float x0 = lineX(high);
        float z0 = lineZ(high);
        for (int i = 0; i < count; i++) {
            double angle = GOLDEN * i + Cells.chance(seed, i, 4, 1) * 0.5;
            float far = Math.min(shape.spread() * (0.3F + 0.7F * grown) * (0.6F + 0.4F * Cells.chance(seed, i, 5, 1)), body.site().reach(angle));
            float x = x0 + (float) Math.sin(angle) * far;
            float z = z0 - (float) Math.cos(angle) * far;
            float from = high * (0.72F + 0.25F * i / count);
            // Out, then up into a point.
            limb(lineX(from), from, lineZ(from), x0 + (x - x0) * 0.65F, high + far * 0.15F, z0 + (z - z0) * 0.65F, i + 1, false, 0);
            limb(x0 + (x - x0) * 0.65F, high + far * 0.15F, z0 + (z - z0) * 0.65F, x, high + far * 0.75F, z, i + 1, false, 1);
        }
        float bell = shape.cloud() * (0.4F + 0.6F * grown);
        int bells = Math.max(3, count / 2);
        for (int i = 0; i < bells; i++) {
            double angle = GOLDEN * i + 1;
            float far = Math.min(shape.spread() * 0.6F * (0.3F + 0.7F * grown), body.site().reach(angle));
            float y = high * (0.62F + 0.12F * (i % 3));
            float x = lineX(y) + (float) Math.sin(angle) * far;
            float z = lineZ(y) - (float) Math.cos(angle) * far;
            int number = i + 1;
            limb(lineX(y), y + far * 0.3F, lineZ(y), x, y, z, number, false, 2);
            cloud(x, y - bell * 0.5F, z, bell, 1.1F, number, graft(number));
            curtain(x, y - bell * 0.5F, z, bell, number, graft(number));
            tip(number, x, y - bell, z, bell);
        }
    }

    // ---- placing ----------------------------------------------------------------------------------------------

    private static void put(Int2IntLinkedOpenHashMap into, int x, int y, int z, Part part, int axis, int tone, int graft, int limb) {
        if (Math.abs(x) > Shape.WIDEST || Math.abs(z) > Shape.WIDEST) {
            return;
        }
        into.putIfAbsent(Cells.at(x, y, z), Voxel.of(part, axis, tone, graft, Math.min(255, limb)));
    }
}
