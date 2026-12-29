package za.co.neroland.nerotrees.grow;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2IntLinkedOpenHashMap;

/**
 * Grows every tree, in the world and while a world is generated: gives a {@link Body} at an age its {@link Plan}. Pure
 * Java and the same everywhere, so all curves come from {@link StrictMath}. An older plan of the same body looks like a
 * larger one of the same tree, so a tree that grows seldom takes away what it does not put back close by.
 */
public final class Grower {

    private static final double GOLDEN = Math.PI * (3 - Math.sqrt(5));
    private static final double TURN = Math.PI * 2;
    /** Only the outside of a cloud of leaves is there; nobody sees the rest. */
    private static final float SKIN = 1.9F;
    /** The most limbs, legs and roots may stick out: a little less than the leaves. */
    private static final float WOOD_REACH = Shape.WIDEST - 1.5F;

    private final Body body;
    private final Shape shape;
    private final float grown;
    private final float high;
    private final long seed;
    private final int way;
    private final Int2IntLinkedOpenHashMap wood = new Int2IntLinkedOpenHashMap();
    private final Int2IntLinkedOpenHashMap leaves = new Int2IntLinkedOpenHashMap();
    private final Int2IntLinkedOpenHashMap strands = new Int2IntLinkedOpenHashMap();
    private final List<Plan.Tip> tips = new ArrayList<>();
    private final List<Cloud> clouds = new ArrayList<>();
    private double[] ways = new double[0];

    /** A cloud of leaves: {@code over} and {@code under} are how high it is above and below its middle, for each block of {@code r}. */
    private record Cloud(float x, float y, float z, float r, float over, float under, int limb, int graft) {

        /** 0 in the middle, 1 at the edge. */
        float at(float px, float py, float pz) {
            float dy = (py - y) / (py > y ? over : under);
            return (float) Math.sqrt((px - x) * (px - x) + dy * dy + (pz - z) * (pz - z)) / r;
        }
    }

    private Grower(Body body, int growth) {
        this.body = body;
        this.shape = body.shape();
        this.seed = body.seed();
        this.way = way(seed);
        this.grown = Math.max(0, Math.min(1, growth / (float) Stage.GROWN));
        this.high = Math.max(1, shape.height() * body.site().stunt() * (0.1F + 0.9F * grown));
    }

    /** @param growth from 0, a seed, to {@link Stage#GROWN} */
    public static Plan plan(Body body, int growth) {
        return new Grower(body, growth).grow(growth);
    }

    /** How high the legs of this body reach; 0 for one that stands on roots. */
    public static float hip(Body body, int growth) {
        Grower grower = new Grower(body, growth);
        return grower.walks() ? grower.hip() : 0;
    }

    private Plan grow(int growth) {
        if (growth > 0) {
            if (growth < 60) {
                stalk();
            } else {
                aim();
                trunk();
                roots();
                switch (shape.habit()) {
                    case ROUND, WEEPING, HOLLOW -> limbs();
                    case TORCH -> torch();
                    case SPIRE -> spire();
                    case PALM -> palm();
                    case PLATES -> plates();
                    case INVERTED -> inverted();
                }
                clouds();
                if (shape.habit() == Habit.WEEPING) {
                    curtains();
                }
            }
        }
        wood.putAndMoveToFirst(Cells.at(0, 0, 0), Voxel.of(Part.HEART, Voxel.AXIS_Y, 0, 0, 0));
        Int2IntLinkedOpenHashMap all = new Int2IntLinkedOpenHashMap(wood.size() + leaves.size() + strands.size());
        all.putAll(wood);
        leaves.int2IntEntrySet().forEach(e -> all.putIfAbsent(e.getIntKey(), e.getIntValue()));
        strands.int2IntEntrySet().forEach(e -> all.putIfAbsent(e.getIntKey(), e.getIntValue()));
        all.trim();
        float eyes = eyes();
        return new Plan(all, tips, new Plan.Face(lineX(eyes), eyes, lineZ(eyes), radius(eyes), way));
    }

    /** How high the eyes of an elder are. */
    private float eyes() {
        return switch (shape.habit()) {
            // Above its legs, and above the bell of an upside-down tree.
            case PLATES -> high * 0.36F;
            case INVERTED -> high * 0.52F;
            default -> Math.min(high * 0.3F, 3 + shape.trunk());
        };
    }

    // ---- small helpers -----------------------------------------------------------------------------------------

    private static float sin(double a) {
        return (float) StrictMath.sin(a);
    }

    private static float cos(double a) {
        return (float) StrictMath.cos(a);
    }

    private static float clamp(float v) {
        return Math.max(0, Math.min(1, v));
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** From 0 to 1 without a corner at either end. */
    private static float smooth(float t) {
        float c = clamp(t);
        return c * c * (3 - 2 * c);
    }

    /** A value from 0 to 1 that changes slowly from block to block: the lumps of a crown and the patches of its shades. */
    private float soft(float x, float y, float z, float size, int which) {
        float fx = x / size;
        float fy = y / size;
        float fz = z / size;
        int ix = (int) Math.floor(fx);
        int iy = (int) Math.floor(fy);
        int iz = (int) Math.floor(fz);
        float tx = smooth(fx - ix);
        float ty = smooth(fy - iy);
        float tz = smooth(fz - iz);
        float sum = 0;
        for (int i = 0; i < 8; i++) {
            float part = ((i & 1) == 0 ? 1 - tx : tx) * ((i & 2) == 0 ? 1 - ty : ty) * ((i & 4) == 0 ? 1 - tz : tz);
            if (part > 0) {
                sum += part * Cells.chance(seed + which, ix + (i & 1), iy + (i >> 1 & 1), iz + (i >> 2));
            }
        }
        return sum;
    }

    /** How far from the trunk the middle of something this wide may be, at most {@code far}. */
    private float room(double angle, float far, float size) {
        return Math.max(1, Math.min(far, Math.min(body.site().reach(angle), Shape.WIDEST + 0.4F) - size));
    }

    /** Where the face of a tree looks: 0 to 3, from north clockwise. */
    public static int way(long seed) {
        return Cells.hash(seed, 7, 7, 7) & 3;
    }

    /** The angle between a direction and the way the face looks, 0 to pi. */
    private double fromFace(double angle) {
        double off = StrictMath.abs(angle - way * Math.PI / 2) % TURN;
        return off > Math.PI ? TURN - off : off;
    }

    // ---- the trunk ---------------------------------------------------------------------------------------------

    private void stalk() {
        put(wood, 0, 1, 0, Part.WOOD, Voxel.AXIS_Y, 0, 0, 0);
        clouds.add(new Cloud(0, 2, 0, 1.2F, 1, 1, 0, 0));
        clouds();
    }

    private float lineX(float y) {
        return body.site().leanX() * y / 10 + curve(y, 3);
    }

    private float lineZ(float y) {
        return body.site().leanZ() * y / 10 + curve(y, 5);
    }

    /** The bends of the trunk: none at the foot, so that the Heart is always inside. Measured on the full height. */
    private float curve(float y, int which) {
        float t = Math.max(0, y) / shape.height();
        float turn = Cells.chance(seed, which, 1, 0) * 6.28F;
        float wide = shape.bend() * (0.9F + shape.height() * 0.06F);
        return (sin(t * 4.2 + turn) - sin(turn)) * wide * smooth(t * 2);
    }

    private float radius(float y) {
        float t = clamp(y / high);
        float full = shape.trunk() * (0.2F + 0.8F * grown);
        float r = switch (shape.habit()) {
            case PALM -> full * (1 - 0.4F * smooth(t * 1.6F));
            // As thick at the top as others are at the foot: that is where its roots are.
            case INVERTED -> full * (0.8F + 0.55F * smooth((t - 0.6F) * 3));
            case HOLLOW -> full * (1 - 0.18F * smooth(t * 2.2F) - 0.65F * smooth((t - 0.55F) * 2.4F));
            case PLATES -> full * (1 - 0.6F * smooth((t - 0.5F) * 2));
            default -> full * (1 - 0.3F * smooth((t - 0.2F) * 3) - 0.45F * smooth((t - 0.5F) * 2));
        };
        return Math.max(0.5F, r);
    }

    private void trunk() {
        boolean legs = walks();
        float hip = hip();
        for (int y = 0; y <= Math.round(high); y++) {
            float r = radius(y);
            if (legs && y < hip) {
                // Between the legs only the stem that holds the Heart goes down.
                r = y > hip - 2 ? r * 0.75F : Math.min(r, 0.95F);
            }
            disc(lineX(y), y, lineZ(y), r, legs && y < hip ? 0 : flare(y));
            if (y > 0) {
                step(lineX(y - 1), y - 1, lineZ(y - 1), lineX(y), y, lineZ(y), 0);
            }
        }
        // Into the ground, so that it still stands where the ground falls away.
        for (int y = -1; y >= -2 && grown > 0.25F; y--) {
            int r = Math.round(radius(0) * (y == -1 ? 0.9F : 0.5F));
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + z * z <= r * r + 1) {
                        put(wood, x, y, z, Part.ROOT, Voxel.AXIS_Y, 0, 0, 0);
                    }
                }
            }
        }
    }

    /** How far the foot swells out towards its roots at this height. */
    private float flare(float y) {
        float up = clamp(1 - y / (1.5F + shape.trunk() * 1.1F));
        return up * up * (0.6F + shape.trunk() * 0.5F) * grown;
    }

    /** One slice of the trunk; it swells only towards its roots, so its foot has folds. */
    private void disc(float cx, int y, float cz, float r, float flare) {
        int mx = Math.round(cx);
        int mz = Math.round(cz);
        put(wood, mx, y, mz, Part.LOG, Voxel.AXIS_Y, 0, 0, 0);
        int reach = (int) Math.ceil(r + flare);
        if (r <= 0.6F) {
            return;
        }
        for (int x = mx - reach; x <= mx + reach; x++) {
            for (int z = mz - reach; z <= mz + reach; z++) {
                float d = (float) Math.sqrt((x - cx) * (x - cx) + (z - cz) * (z - cz));
                float edge = r - 0.35F * soft(x, y * 0.4F, z, 2.5F, 77);
                if (flare > 0 && d > edge) {
                    edge += flare * fold(StrictMath.atan2(x - cx, cz - z));
                }
                if (d <= edge) {
                    put(wood, x, y, z, Part.LOG, Voxel.AXIS_Y, 0, 0, 0);
                }
            }
        }
    }

    /** 1 in the direction of a root, less beside it. */
    private float fold(double angle) {
        float most = 0;
        for (double root : ways) {
            most = Math.max(most, cos(angle - root));
        }
        return smooth((most - 0.55F) * 2.4F);
    }

    // ---- roots ------------------------------------------------------------------------------------------------

    /** Where the legs of a walker leave the trunk. */
    private float hip() {
        return high * 0.24F;
    }

    private boolean walks() {
        return shape.habit() == Habit.PLATES && grown > 0.3F;
    }

    /** Which way the roots go; the foot of the trunk swells towards them. */
    private void aim() {
        if (walks()) {
            return;
        }
        ways = new double[Math.round(shape.roots() * clamp(0.25F + grown * 0.85F))];
        double first = Cells.chance(seed, 1, 2, 9) * TURN;
        for (int i = 0; i < ways.length; i++) {
            ways[i] = first + (i + (Cells.chance(seed, i, 2, 9) - 0.5) * 0.6) * TURN / ways.length;
        }
    }

    private void roots() {
        if (walks()) {
            legs();
            return;
        }
        for (int i = 0; i < ways.length; i++) {
            double angle = ways[i];
            float r = radius(0);
            float far = r + 1 + (2.2F + shape.trunk() * 1.5F) * grown * (0.7F + 0.75F * Cells.chance(seed, i, 3, 9));
            int water = body.site().water();
            if (water >= 0) {
                far *= 1 + 0.6F * Math.max(0, cos(angle - water * Math.PI / 4));
            }
            root(i, angle, Math.min(far, WOOD_REACH), (1 + shape.trunk() * 0.75F) * grown, r);
        }
    }

    /**
     * A root as an arm on the ground: it leaves the trunk high, falls quickly, then winds out over the ground, thinner and
     * thinner, forks once and dives.
     */
    private void root(int i, double angle, float far, float top, float from) {
        float bow = (Cells.chance(seed, i, 12, 9) - 0.5F) * (0.6F + shape.bend());
        float px = 0;
        float py = top;
        float pz = 0;
        int steps = Math.max(2, Math.round(far * 1.5F));
        for (int k = 1; k <= steps; k++) {
            float t = k / (float) steps;
            double a = angle + bow * t * t + 0.16 * sin(t * 7 + i) * t;
            float d = far * t;
            float x = sin(a) * d;
            float z = -cos(a) * d;
            float out = clamp((d - from * 0.6F) / Math.max(1, far - from * 0.6F));
            float y = top * (1 - out) * (1 - out) * (1 - out);
            if (t > 0.88F) {
                y = -1 - Math.round((t - 0.88F) * 12 * grown);
            }
            step(px, py, pz, x, y, z, 0);
            if (out < 0.55F && grown > 0.55F && y >= 0) {
                // Twice as wide where it is thick, and always down to the ground.
                int side = Math.abs(cos(a)) > 0.7F ? 1 : 0;
                int way = Cells.chance(seed, i, 13, 9) < 0.5F ? 1 : -1;
                for (int h = Math.round(y); h >= 0; h--) {
                    put(wood, Math.round(x), h, Math.round(z), Part.WOOD, Voxel.AXIS_Y, 0, 0, 0);
                    if (h < y || out < 0.3F) {
                        put(wood, Math.round(x) + side * way, h, Math.round(z) + (1 - side) * way, Part.WOOD, Voxel.AXIS_Y, 0, 0, 0);
                    }
                }
            }
            if (y > -0.5F && d > from) {
                put(wood, Math.round(x), -1, Math.round(z), Part.ROOT, Voxel.AXIS_Y, 0, 0, 0);
            }
            if (k == Math.round(steps * 0.55F) && grown > 0.6F && Cells.chance(seed, i, 14, 9) < 0.6F) {
                double b = a + (bow > 0 ? -0.75 : 0.75);
                float on = far * 0.33F;
                step(x, 0, z, x + sin(b) * on * 0.6F, 0, z - cos(b) * on * 0.6F, 0);
                step(x + sin(b) * on * 0.6F, 0, z - cos(b) * on * 0.6F, x + sin(b) * on, -1, z - cos(b) * on, 0);
            }
            px = x;
            py = y;
            pz = z;
        }
    }

    /** The legs of a walker: out from the hip, over a knee and down to a foot with toes. */
    private void legs() {
        int count = Math.max(4, Math.min(6, shape.roots()));
        float hip = hip();
        float wide = (2.2F + shape.trunk() * 1.3F) * grown;
        // The first gap is in front, so that the face looks out between two legs.
        for (int i = 0; i < count; i++) {
            double angle = way * Math.PI / 2 + (i + 0.5 + (Cells.chance(seed, i, 2, 9) - 0.5) * 0.25) * TURN / count;
            float sx = sin(angle);
            float sz = -cos(angle);
            float knee = hip * (0.85F + 0.2F * Cells.chance(seed, i, 3, 9));
            float far = wide * (0.95F + 0.2F * Cells.chance(seed, i, 4, 9));
            float thick = Math.max(0.6F, shape.trunk() * 0.5F * grown);
            float x = lineX(hip);
            float z = lineZ(hip);
            thick(x, hip + 1, z, sx * far * 0.8F, knee, sz * far * 0.8F, thick * 1.15F, thick, 0);
            thick(sx * far * 0.8F, knee, sz * far * 0.8F, sx * far * 1.1F, 0, sz * far * 1.1F, thick, thick * 0.85F, 0);
            for (int toe = -1; toe <= 1; toe++) {
                double a = angle + toe * 0.7;
                float tx = sx * far * 1.1F + sin(a) * (1.4F + thick);
                float tz = sz * far * 1.1F - cos(a) * (1.4F + thick);
                step(sx * far * 1.1F, 0, sz * far * 1.1F, tx, 0, tz, 0);
                step(tx, 0, tz, tx + sin(a) * 0.8F, -1, tz - cos(a) * 0.8F, 0);
            }
        }
    }

    // ---- wood --------------------------------------------------------------------------------------------------

    /** A branch as a line of wood, a little crooked. */
    private void limb(float x0, float y0, float z0, float x1, float y1, float z1, int number, int depth, float lift) {
        float length = (float) Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        int steps = Math.max(1, Math.round(length));
        float sway = shape.bend() * length * 0.1F * (Cells.chance(seed, number, 8, depth) * 2 - 1);
        float heavy = shape.trunk() * 0.36F * grown;
        float px = x0;
        float py = y0;
        float pz = z0;
        for (int i = 1; i <= steps; i++) {
            float t = i / (float) steps;
            float off = sin(t * Math.PI) * sway;
            float x = mix(x0, x1, t) + off;
            // Out first and then up, or the other way round.
            float y = mix(y0, y1, t) - sin(t * Math.PI) * lift * length;
            float z = mix(z0, z1, t) - off;
            step(px, py, pz, x, y, z, number);
            float r = heavy * (1 - t * 1.3F);
            if (r > 0.45F) {
                ball(x, y, z, Math.max(0.9F, r), number);
            }
            px = x;
            py = y;
            pz = z;
        }
    }

    private void thick(float x0, float y0, float z0, float x1, float y1, float z1, float r0, float r1, int number) {
        float length = (float) Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
        int steps = Math.max(1, Math.round(length * 1.5F));
        step(x0, y0, z0, x1, y1, z1, number);
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            ball(mix(x0, x1, t), mix(y0, y1, t), mix(z0, z1, t), mix(r0, r1, t), number);
        }
    }

    private void ball(float cx, float cy, float cz, float r, int number) {
        int reach = (int) Math.ceil(r);
        for (int x = Math.round(cx) - reach; x <= Math.round(cx) + reach; x++) {
            for (int y = Math.max(0, Math.round(cy) - reach); y <= Math.round(cy) + reach; y++) {
                for (int z = Math.round(cz) - reach; z <= Math.round(cz) + reach; z++) {
                    if ((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz) <= r * r) {
                        put(wood, x, y, z, Part.WOOD, Voxel.AXIS_Y, 0, 0, number);
                    }
                }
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
        return clamp((grown - from) / (1 - from) * 1.15F);
    }

    private void tip(int number, float x, float y, float z, float size) {
        tips.add(new Plan.Tip(number, graft(number), x, y, z, size));
    }

    /**
     * A dome: the lowest limbs reach out furthest and end at nearly the same height, all round, so that no cloud of leaves
     * hangs alone below the others. Every limb leaves the trunk below its leaves and climbs to them.
     */
    private void limbs() {
        int count = shape.limbs();
        float size = shape.cloud() * (0.38F + 0.62F * grown);
        float bottom = high * shape.bare();
        boolean flat = shape.habit() == Habit.WEEPING;
        double first = Cells.chance(seed, 4, 4, 4) * TURN;
        // One ring of the widest limbs, spread evenly, then the rest in a spiral above it.
        int ring = Math.min(count, Math.max(4, Math.round(count * 0.45F)));
        for (int i = 0; i < count; i++) {
            float there = born(i, count);
            if (there <= 0) {
                continue;
            }
            boolean low = i < ring;
            // The ring is grown in this order, so that a young tree is not lopsided: 0, 2, 4, 1, 3.
            int place = low ? i * 2 % ring + (ring % 2 == 0 && i * 2 >= ring ? 1 : 0) : 0;
            double angle = low ? first + (place + (Cells.chance(seed, i, 4, 1) - 0.5) * 0.35) * TURN / ring
                    : first + GOLDEN * i + Cells.chance(seed, i, 4, 1) * 0.5;
            float t = low ? 0.1F * Cells.chance(seed, i, 9, 1) : 0.22F + 0.6F * (i - ring + 0.5F) / Math.max(1, count - ring);
            float cloud = size * (low ? 0.92F + 0.2F * Cells.chance(seed, i, 6, 1) : 1.02F - 0.2F * t);
            float dome = (float) Math.sqrt(1 - t * t * 0.92F) * (low ? 1 : 0.8F);
            float far = shape.spread() * dome * (0.3F + 0.7F * grown) * (0.3F + 0.7F * there) * (0.9F + 0.15F * Cells.chance(seed, i, 5, 1));
            far = room(angle, far - cloud * 0.55F, cloud);
            float y = bottom + (high - bottom) * (flat ? 0.45F + 0.5F * t : 0.12F + 0.8F * t) + cloud * 0.25F;
            float from = Math.max(Math.min(bottom, y - 1) * 0.92F, y - far * (flat ? 0.85F : 0.75F) - 1);
            float x = lineX(y) + sin(angle) * far;
            float z = lineZ(y) - cos(angle) * far;
            int number = i + 1;
            limb(lineX(from), from, lineZ(from), x, y, z, number, 0, flat ? -0.12F : 0.06F);
            clouds.add(new Cloud(x, y, z, cloud, flat ? 0.6F : 0.78F, flat ? 0.4F : 0.5F, number, graft(number)));
            tip(number, x, y, z, cloud);
        }
        if (shape.paint() != Paint.LIMBS && !flat) {
            // Leaves round the trunk too, or it would show bare between the limbs.
            for (int i = 1; i <= 2; i++) {
                float y = mix(bottom, high, 0.1F + 0.27F * i);
                float r = size * (1.12F - 0.1F * i) * smooth(grown * 1.4F);
                double angle = GOLDEN * i + first;
                clouds.add(new Cloud(lineX(y) + sin(angle) * r * 0.2F, y, lineZ(y) - cos(angle) * r * 0.2F, r, 0.95F, 0.6F, 0, 0));
            }
        }
        float top = size * (flat ? 1.15F : 1.05F);
        clouds.add(new Cloud(lineX(high), high - top * 0.3F, lineZ(high), top, 0.8F, 0.5F, 0, 0));
        tip(0, lineX(high), high, lineZ(high), top);
    }

    /** Dark, bare forks, each with a flame of leaves at its end, and thorns all the way up. */
    private void torch() {
        int count = shape.limbs();
        float bottom = high * shape.bare();
        for (int i = 0; i < count; i++) {
            float there = born(i, count);
            if (there <= 0) {
                continue;
            }
            float t = (i + 0.5F) / count;
            double angle = GOLDEN * i + Cells.chance(seed, i, 4, 1) * 0.5;
            float r = shape.cloud() * (0.4F + 0.6F * grown) * (0.8F + 0.4F * Cells.chance(seed, i, 6, 1));
            float far = room(angle, shape.spread() * (1.1F - 0.7F * t) * (0.3F + 0.7F * grown) * (0.35F + 0.65F * there), r + 0.5F);
            float from = bottom + (high * 0.8F - bottom) * t * 0.8F;
            float y = from + far * 0.75F + 1.5F * grown;
            float x = lineX(from) + sin(angle) * far;
            float z = lineZ(from) - cos(angle) * far;
            int number = i + 1;
            limb(lineX(from), from, lineZ(from), x, y, z, number, 0, 0.16F);
            flame(x, y, z, r, r * (2.1F + 1.0F * Cells.chance(seed, i, 10, 1)), angle, number);
            tip(number, x, y + r, z, r);
        }
        float r = shape.cloud() * (0.45F + 0.6F * grown);
        flame(lineX(high), high * 0.86F, lineZ(high), r, r * 3.0F, seed & 7, 0);
        tip(0, lineX(high), high, lineZ(high), r);
        int thorns = Math.round(10 * grown);
        for (int i = 0; i < thorns && grown > 0.5F; i++) {
            float y = high * 0.16F + (bottom + high * 0.12F) * i / thorns;
            double angle = GOLDEN * i + 1;
            if (fromFace(angle) < 0.9 && y < eyes() + 3) {
                continue;
            }
            float d = radius(y) + 1.6F;
            float x = lineX(y) + sin(angle) * d;
            float z = lineZ(y) - cos(angle) * d;
            step(lineX(y), y, lineZ(y), x, y, z, 0);
            step(x, y, z, x, y + 1, z, 0);
        }
    }

    /** A tongue of leaves: round below, a point above, and it licks to one side. */
    private void flame(float cx, float cy, float cz, float r, float tall, double angle, int number) {
        int graft = graft(number);
        int from = Math.round(cy - r * 0.6F);
        int to = Math.round(cy + tall);
        float curl = 0.5F + 0.6F * Cells.chance(seed, number, 15, 2);
        for (int y = from; y <= to; y++) {
            float u = (y - from) / (float) Math.max(1, to - from);
            float wide = r * (u < 0.28F ? 0.55F + 0.45F * smooth(u / 0.28F) : (float) StrictMath.pow(1 - (u - 0.28F) / 0.72F, 0.85));
            float lean = curl * r * u * u;
            float turn = sin(u * 4 + number) * r * 0.22F;
            float x0 = cx + sin(angle) * lean + cos(angle) * turn;
            float z0 = cz - cos(angle) * lean + sin(angle) * turn;
            int reach = (int) Math.ceil(wide);
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    int bx = Math.round(x0) + x;
                    int bz = Math.round(z0) + z;
                    float d = (float) Math.sqrt((bx - x0) * (bx - x0) + (bz - z0) * (bz - z0));
                    if (d <= Math.max(0.78F, wide) && y > 0) {
                        leaf(leaves, Part.LEAF, bx, y, bz, number, graft, 0.25F * (cy / high) + 0.8F * u);
                    }
                }
            }
        }
    }

    // ---- leaves -----------------------------------------------------------------------------------------------

    /** All clouds at once: where two of them meet, only their common outside is there. */
    private void clouds() {
        for (Cloud cloud : clouds) {
            int reach = (int) Math.ceil(cloud.r());
            int mx = Math.round(cloud.x());
            int my = Math.round(cloud.y());
            int mz = Math.round(cloud.z());
            for (int y = my - reach; y <= my + reach; y++) {
                for (int x = mx - reach; x <= mx + reach; x++) {
                    for (int z = mz - reach; z <= mz + reach; z++) {
                        float d = cloud.at(x, y, z) * cloud.r();
                        float lump = Math.min(1.3F, cloud.r() * 0.35F) * soft(x, y, z, 2.6F, 31);
                        if (y > 0 && d <= cloud.r() - lump + 0.15F && d > cloud.r() - SKIN - 1 && !inside(cloud, x, y, z)) {
                            // Light above, darker below, in patches.
                            float high = (y - cloud.y()) / (cloud.r() * 1.6F) + 0.5F;
                            leaf(leaves, Part.LEAF, x, y, z, cloud.limb(), cloud.graft(), 0.6F * high + 0.4F * soft(x, y, z, 1.7F, 57));
                        }
                    }
                }
            }
        }
    }

    private boolean inside(Cloud own, int x, int y, int z) {
        for (Cloud other : clouds) {
            if (other != own && other.at(x, y, z) * other.r() < other.r() - SKIN - 1) {
                return true;
            }
        }
        return false;
    }

    private void leaf(Int2IntLinkedOpenHashMap into, Part part, int x, int y, int z, int number, int graft, float speck) {
        if (Math.abs(x) > Shape.WIDEST || Math.abs(z) > Shape.WIDEST) {
            return;
        }
        Shape dress = dress(graft);
        float bottom = Math.max(1, high * shape.bare());
        float up = shape.habit() == Habit.TORCH ? clamp(speck) : clamp((y - bottom) / Math.max(1, high + 2 - bottom));
        double turn = StrictMath.atan2(x + 0.01, -z) / TURN + 1;
        float round = (float) (turn - Math.floor(turn));
        float out = Math.min(1, (float) Math.sqrt(x * x + z * z) / shape.spread());
        int tone = dress.paint().tone(dress.tones(), up, round, out, number, Math.max(0, Math.min(0.999F, speck)));
        put(into, x, y, z, part, Voxel.AXIS_Y, tone, graft, number);
    }

    /**
     * Strands below the edge of the roof. They hang in waves, longest between two limbs, and part before the face like the
     * two halves of a curtain.
     */
    private void curtains() {
        float ground = 2 + 1.5F * grown;
        for (Cloud cloud : clouds) {
            int reach = (int) Math.ceil(cloud.r());
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    int bx = Math.round(cloud.x()) + x;
                    int bz = Math.round(cloud.z()) + z;
                    float d = (float) Math.sqrt(x * x + z * z);
                    float out = (float) Math.sqrt(bx * bx + bz * bz);
                    if (d > cloud.r() || out < shape.spread() * 0.45F * grown || Cells.chance(seed, bx, 31, bz) > 0.35F) {
                        continue;
                    }
                    int top = Math.round(cloud.y());
                    int least = top - reach;
                    while (top > least && !(leaves.containsKey(Cells.at(bx, top, bz)) && !leaves.containsKey(Cells.at(bx, top - 1, bz)))) {
                        top--;
                    }
                    if (top <= least) {
                        continue;
                    }
                    double angle = StrictMath.atan2(bx, -bz);
                    float wave = 0.5F + 0.5F * sin(angle * 5 + (seed & 7)) * 0.6F;
                    float share = 0.3F + 0.4F * wave + 0.3F * Cells.chance(seed, bx, 32, bz);
                    // A window before the face.
                    float open = smooth((float) (fromFace(angle) - 0.35) * 2.2F);
                    int length = Math.round((top - ground) * share * (0.22F + 0.78F * open) * (0.35F + 0.65F * grown));
                    for (int k = 1; k <= length && top - k > 1; k++) {
                        leaf(strands, Part.STRAND, bx, top - k, bz, cloud.limb(), cloud.graft(), 0.5F);
                    }
                }
            }
        }
    }

    // ---- the other habits ----------------------------------------------------------------------------------------

    /** Roofs of leaves one above the other, with a gap between them, and ice at their edges. */
    private void spire() {
        int rings = Math.max(2, Math.round(shape.limbs() * (0.35F + 0.65F * grown)));
        float bottom = high * shape.bare();
        for (int ring = 0; ring < rings; ring++) {
            float t = ring / (float) rings;
            // Closer together towards the top.
            float y = bottom + (high - bottom) * (1 - (1 - t) * (1 - t * 0.15F));
            float r = Math.max(1.6F, shape.spread() * (0.25F + 0.75F * grown) * (1 - 0.86F * t));
            float deep = Math.max(1.6F, (high - bottom) / rings * 0.5F);
            int number = ring + 1;
            int points = Math.max(4, 7 - ring / 2);
            double first = GOLDEN * ring + Cells.chance(seed, ring, 9, 1);
            tier(lineX(y), y, lineZ(y), r, deep, points, first, number);
            for (int arm = 0; arm < points && r > 4.5F; arm++) {
                double angle = first + arm * TURN / points;
                float far = Math.min(r * 0.72F, body.site().reach(angle));
                limb(lineX(y), y, lineZ(y), lineX(y) + sin(angle) * far, y - deep * 0.7F - 0.5F, lineZ(y) - cos(angle) * far, number, arm, 0);
                if (arm % 3 == ring % 3) {
                    tip(number, lineX(y) + sin(angle) * r * 0.7F, y, lineZ(y) - cos(angle) * r * 0.7F, r * 0.5F);
                }
            }
        }
        for (int k = 0; k < 4; k++) {
            leaf(leaves, Part.LEAF, Math.round(lineX(high)), Math.round(high) + 1 + k, Math.round(lineZ(high)), 0, 0, 0.6F);
        }
        clouds.add(new Cloud(lineX(high), high, lineZ(high), 1.6F, 1.2F, 1, 0, 0));
        tip(0, lineX(high), high + 1, lineZ(high), 1.6F);
    }

    /** One roof: a drooping star, thick at the trunk and thin at its points. */
    private void tier(float cx, float cy, float cz, float r, float deep, int points, double first, int number) {
        int graft = graft(number);
        int reach = (int) Math.ceil(r);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                int bx = Math.round(cx) + x;
                int bz = Math.round(cz) + z;
                float d = (float) Math.sqrt((bx - cx) * (bx - cx) + (bz - cz) * (bz - cz));
                double angle = StrictMath.atan2(bx - cx, cz - bz);
                float star = 0.5F + 0.5F * cos((angle - first) * points);
                float edge = Math.min(r, body.site().reach(angle)) * (0.76F + 0.24F * star);
                if (d > edge) {
                    continue;
                }
                float u = d / Math.max(1, edge);
                boolean front = fromFace(angle) < 0.6;
                float upper = cy + 1 - (u * u * 0.9F + u * 0.25F) * deep;
                int top = Math.round(upper);
                int low = Math.round(upper - mix(1.6F, 0.6F, u));
                for (int y = top; y >= low; y--) {
                    if (y > 1) {
                        leaf(leaves, Part.LEAF, bx, y, bz, number, graft, 0.5F + 0.5F * (soft(bx, y, bz, 2, 57) - 0.5F));
                    }
                }
                if (u > 0.8F && grown > 0.4F && !(front && number == 1) && Cells.chance(seed, bx, number, bz) < 0.34F) {
                    int length = 1 + Math.round(Cells.chance(seed, bx, number + 50, bz) * 1.9F);
                    for (int k = 1; k <= length && low - k > 1; k++) {
                        leaf(strands, Part.STRAND, bx, low - k, bz, number, graft, 0.5F);
                    }
                }
            }
        }
    }

    /** Two rings of broad fronds: the upper one arches up, the lower one falls like water. */
    private void palm() {
        int fronds = Math.max(5, Math.round(shape.limbs() * (0.5F + 0.5F * grown)));
        int upper = fronds * 2 / 5;
        float x0 = lineX(high);
        float z0 = lineZ(high);
        float most = shape.spread() * (0.32F + 0.68F * grown);
        double first = Cells.chance(seed, 4, 4, 4) * TURN;
        for (int i = 0; i < fronds; i++) {
            boolean up = i < upper;
            int of = up ? upper : fronds - upper;
            double angle = first + ((up ? i : i - upper) + (up ? 0.5 : 0) + (Cells.chance(seed, i, 11, 3) - 0.5) * 0.3) * TURN / of;
            float far = room(angle, most * (up ? 0.78F : 1) * (0.9F + 0.2F * Cells.chance(seed, i, 11, 1)), 0.5F);
            float lift = far * (up ? 0.5F : 0.26F);
            float fall = far * (up ? 0.42F : 0.72F);
            int number = i + 1;
            float sx = sin(angle);
            float sz = -cos(angle);
            for (float d = 0.5F; d <= far; d += 0.4F) {
                float t = d / far;
                float y = high + 1 + sin(t * Math.PI * 0.75) * lift * 1.2F - t * t * t * fall;
                float wide = (0.6F + most * 0.13F) * sin(Math.min(1, 0.18 + t * 0.95) * Math.PI);
                for (float w = -wide; w <= wide; w += 0.5F) {
                    float x = x0 + sx * d - sz * w;
                    float z = z0 + sz * d + sx * w;
                    // The leaflets hang from the middle like a saddle roof.
                    int by = Math.round(y - Math.abs(w) * 0.55F);
                    leaf(leaves, Part.LEAF, Math.round(x), by, Math.round(z), number, graft(number), soft(x, y, z, 2, 57));
                }
                if (t > 0.72F) {
                    leaf(leaves, Part.LEAF, Math.round(x0 + sx * d), Math.round(y) - 1, Math.round(z0 + sz * d), number, graft(number), 0.8F);
                }
            }
            float ty = high + 1 + sin(0.7 * Math.PI * 0.75) * lift * 1.2F - 0.34F * fall;
            tip(number, x0 + sx * far * 0.7F, ty, z0 + sz * far * 0.7F, 2);
        }
        clouds.add(new Cloud(x0, high + 0.5F, z0, 1 + 1.3F * grown, 0.9F, 0.7F, 0, 0));
    }

    /** Broad shelves of leaves at several heights, each a little smaller than the one below. */
    private void plates() {
        int count = Math.max(2, Math.round(shape.limbs() * (0.35F + 0.65F * grown)));
        double first = Cells.chance(seed, 4, 4, 4) * TURN;
        for (int i = 0; i < count; i++) {
            float t = (i + 0.3F) / count;
            double angle = first + GOLDEN * i + Cells.chance(seed, i, 4, 1) * 0.4;
            float cloud = shape.cloud() * (0.4F + 0.6F * grown) * (1.1F - 0.35F * t);
            float far = room(angle, shape.spread() * (1.05F - 0.65F * t) * (0.3F + 0.7F * grown) - cloud * 0.55F, cloud);
            float y = high * (shape.bare() + (1 - shape.bare()) * t);
            float x = lineX(y) + sin(angle) * far;
            float z = lineZ(y) - cos(angle) * far;
            float from = Math.max(high * shape.bare() * 0.85F, y - far * 0.6F);
            limb(lineX(from), from, lineZ(from), x, y, z, i + 1, 0, 0.1F);
            clouds.add(new Cloud(x, y, z, cloud, 0.42F, 0.24F, i + 1, graft(i + 1)));
            tip(i + 1, x, y + 1, z, cloud);
        }
        float top = shape.cloud() * (0.4F + 0.45F * grown);
        clouds.add(new Cloud(lineX(high), high, lineZ(high), top, 0.5F, 0.3F, 0, 0));
        tip(0, lineX(high), high + 1, lineZ(high), top);
        if (grown > 0.75F) {
            // Two bare arms beside the face.
            for (int s = -1; s <= 1; s += 2) {
                double angle = way * Math.PI / 2 + s * 1.75;
                float y = eyes() + 1;
                float far = radius(y) + 3;
                float ex = lineX(y) + sin(angle) * far;
                float ez = lineZ(y) - cos(angle) * far;
                float ey = y + (s < 0 ? 2 : -0.5F);
                limb(lineX(y), y, lineZ(y), ex, ey, ez, 0, 40 + s, 0);
                step(ex, ey, ez, ex + sin(angle) * 1.6F, ey + (s < 0 ? 2.4F : -2.4F), ez - cos(angle) * 1.6F, 0);
            }
        }
    }

    /** Upside down: a bell of petals round the foot, a bare trunk with the face, and roots that spread into the sky. */
    private void inverted() {
        float x0 = lineX(high * 0.86F);
        float z0 = lineZ(high * 0.86F);
        int count = Math.max(4, Math.round(shape.limbs() * (0.4F + 0.6F * grown)));
        float base = high * 0.7F;
        for (int i = 0; i < count; i++) {
            double angle = GOLDEN * i + Cells.chance(seed, i, 4, 1) * 0.4;
            boolean outer = i < (count + 1) / 2;
            float far = room(angle, shape.spread() * (0.3F + 0.7F * grown) * (outer ? 0.95F : 0.5F) * (0.85F + 0.2F * Cells.chance(seed, i, 5, 1)), 1);
            float from = base + high * 0.12F * i / count;
            float knee = from + far * (outer ? 0.28F : 0.6F);
            float end = high * (outer ? 1.0F : 1.12F) + 3 * Cells.chance(seed, i, 6, 1) * grown;
            float sx = sin(angle);
            float sz = -cos(angle);
            int number = i + 1;
            // Out, up, and the last end curls back in.
            limb(lineX(from), from, lineZ(from), x0 + sx * far * 0.75F, knee, z0 + sz * far * 0.75F, number, 0, 0.1F);
            limb(x0 + sx * far * 0.75F, knee, z0 + sz * far * 0.75F, x0 + sx * far, mix(knee, end, 0.6F), z0 + sz * far, number, 1, 0);
            limb(x0 + sx * far, mix(knee, end, 0.6F), z0 + sz * far, x0 + sx * far * 0.86F, end, z0 + sz * far * 0.86F, number, 2, 0);
            if (outer && grown > 0.6F) {
                double fork = angle + (Cells.chance(seed, i, 7, 1) < 0.5F ? 0.5 : -0.5);
                float out = room(fork, far * 0.95F, 1);
                limb(x0 + sx * far * 0.75F, knee, z0 + sz * far * 0.75F, x0 + sin(fork) * out, mix(knee, end, 0.5F),
                        z0 - cos(fork) * out, number, 3, 0);
            }
            tip(number, x0 + sx * far, mix(knee, end, 0.6F), z0 + sz * far, 1.5F);
        }
        bell();
    }

    /** A flower that hangs open to the ground: petals that overlap, ruffled at the hem, with strands below. */
    private void bell() {
        float top = high * shape.bare() * 0.9F;
        float most = shape.cloud() * 2.1F * (0.3F + 0.7F * grown);
        int petals = 8;
        double first = Cells.chance(seed, 4, 4, 4) * TURN;
        int reach = Math.min(Shape.WIDEST, (int) Math.ceil(most * 1.2F));
        float lowest = 1.4F + 1.6F * grown;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double angle = StrictMath.atan2(x, -z);
                double turn = (angle - first) / TURN + 1;
                float at = (float) (turn - Math.floor(turn)) * petals;
                int petal = (int) at % petals;
                float middle = 1 - Math.abs(at - (int) at - 0.5F) * 2;
                float edge = Math.min(most * (0.84F + 0.22F * (float) Math.sqrt(middle)), body.site().reach(angle));
                float d = (float) Math.sqrt(x * x + z * z);
                if (d > edge) {
                    continue;
                }
                float u = d / edge;
                // Steep at the neck, wide in the middle, turned up a little at the hem.
                float y = mix(top, lowest, (float) StrictMath.pow(u, 1.55)) + (u > 0.86F ? 1 : 0) + middle * 0.8F;
                float next = mix(top, lowest, (float) StrictMath.pow(Math.min(1, u + 1.2F / edge), 1.55)) + middle * 0.8F;
                int from = Math.round(y);
                int to = Math.min(from - 1, Math.round(next));
                int number = petal + 1;
                for (int k = from; k >= to && k > 1; k--) {
                    leaf(leaves, Part.LEAF, x, k, z, number, graft(number), (petal * 5 % 8 + 0.5F) / 8 + 0.06F * soft(x, k, z, 2, 57));
                }
                if (u > 0.72F && grown > 0.4F && Cells.chance(seed, x, 33, z) < 0.45F) {
                    for (int k = to - 1; k > 0 && k > to - 4; k--) {
                        leaf(strands, Part.STRAND, x, k, z, number, graft(number), (petal * 5 % 8 + 0.5F) / 8);
                    }
                }
            }
        }
        for (int petal = 0; petal < petals; petal += 2) {
            double angle = first + (petal + 0.5) * TURN / petals;
            tip(petal + 1, sin(angle) * most * 0.9F, lowest + 1, -cos(angle) * most * 0.9F, most * 0.35F);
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
