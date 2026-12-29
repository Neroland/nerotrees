package za.co.neroland.nerotrees.roots;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;

import za.co.neroland.nerotrees.grow.Cells;

/**
 * The hollow roots of an Ancestor, worked out one piece of 16 by 16 columns at a time. A piece depends on nothing but
 * the plan, so pieces can be made in any order, on any thread, and always fit each other. Places are counted from the
 * Heart of the tree, as in {@link Cells}.
 */
public final class Roots {

    /** One piece: the wood that has to stand first, and what comes into the hollow afterwards. */
    public record Slice(int[] shell, int[] shellBits, int[] hollow, int[] hollowBits) {
    }

    /** One stop on the way of the sap from the Heart up to the door. */
    public record Stop(float x, float y, float z) {
    }

    private static final int WIDE = 16;
    /** A piece looks this far into its neighbours. */
    private static final int PAD = 2;
    private static final int SPAN = WIDE + 2 * PAD;
    private static final int TOP = 9;
    private static final float RIB_EVERY = 8;

    private static final int NONE = -1;

    /** A column that belongs to a tunnel. */
    private static final class Lane {
        private Layout.Tunnel tunnel;
        private float floor;
        private float ceiling;
        private float near;
        private int sample;
        private boolean right;
        private float wide;
    }

    private final Layout layout;
    private final RootPlan plan;
    private final long seed;
    private final int bottom;
    private final int high;
    private final List<List<float[]>> cages = new ArrayList<>();
    /** What stands in the hollows by plan. Only read once it is made, so pieces on other threads may share it. */
    private final Int2IntOpenHashMap things = new Int2IntOpenHashMap();

    public Roots(RootPlan plan) {
        this.plan = plan;
        this.layout = new Layout(plan);
        this.seed = plan.seed() ^ 0x5EEDL;
        this.bottom = -plan.depth() - 1;
        this.high = TOP - bottom + 1;
        for (Layout.Thing thing : layout.things) {
            things.put(thing.cell(), thing.bit());
        }
        cage();
    }

    public RootPlan plan() {
        return plan;
    }

    int attempts() {
        return layout.attempts;
    }

    Layout layout() {
        return layout;
    }

    /** Where the Heart of the Ancestor hangs. */
    public int heart() {
        Layout.Room room = heartRoom();
        return Cells.at(Math.round(room.x), room.floor + HEART_UP, Math.round(room.z));
    }

    /** One room below the tree, measured from its Heart block: the middle of the floor, how far it reaches and how high. */
    public record Place(Hall kind, int number, float x, int floor, float z, float radius, float height) {
    }

    /** Every room, for a floor plan. */
    public List<Place> places() {
        return layout.rooms.stream().map(room -> new Place(room.kind, room.number, room.x, room.floor, room.z, room.r, room.h))
                .toList();
    }

    private Layout.Room heartRoom() {
        return layout.rooms.stream().filter(room -> room.kind == Hall.HEART).findFirst().orElseThrow();
    }

    /** Just outside the door, on the grass. */
    public int doorstep() {
        float d = layout.foot + 6.5F;
        return Cells.at(Math.round(Layout.sin(layout.front()) * d), 0, Math.round(-Layout.cos(layout.front()) * d));
    }

    /** The middle of a room's floor, for each room of a kind. */
    public List<Integer> rooms(Hall kind) {
        return layout.rooms.stream().filter(room -> room.kind == kind)
                .map(room -> Cells.at(Math.round(room.x), room.floor, Math.round(room.z))).toList();
    }

    /** The room at a place, or null between rooms. */
    public @org.jetbrains.annotations.Nullable Hall hallAt(int cell) {
        for (Layout.Room room : layout.rooms) {
            float dx = Cells.x(cell) - room.x;
            float dz = Cells.z(cell) - room.z;
            if (dx * dx + dz * dz < (room.r + 1) * (room.r + 1) && Cells.y(cell) >= room.floor - 3
                    && Cells.y(cell) <= room.floor + room.h + 1) {
                return room.kind;
            }
        }
        return null;
    }

    /** The shortest way of the sap from the Heart to the door, a stop every few blocks. */
    public List<Stop> vein() {
        List<Stop> out = new ArrayList<>();
        Layout.Room at = heartRoom();
        List<Layout.Tunnel> used = new ArrayList<>();
        for (int guard = 0; guard < 40 && at != null; guard++) {
            Layout.Tunnel next = null;
            boolean back = false;
            for (Layout.Tunnel tunnel : layout.tunnels) {
                if (used.contains(tunnel) || tunnel.to == null) {
                    continue;
                }
                Layout.Room other = tunnel.to == at ? tunnel.from : tunnel.from == at ? tunnel.to : null;
                if (tunnel.to == at && tunnel.from == null && at.kind == Hall.HUB) {
                    next = tunnel;
                    back = true;
                    break;
                }
                if (other != null && other.kind != Hall.BURROW && other.floor > at.floor
                        && (next == null || other.floor > (next.to == at ? next.from : next.to).floor)) {
                    next = tunnel;
                    back = tunnel.to == at;
                }
            }
            if (next == null) {
                break;
            }
            used.add(next);
            int n = next.x.length;
            for (int i = 0; i < n; i += 4) {
                int k = back ? n - 1 - i : i;
                out.add(new Stop(next.x[k], next.f[k] + 1.8F, next.z[k]));
            }
            at = back ? next.from : next.to;
        }
        return out;
    }

    /** The pieces of the grid that starts at (x0, z0) and that hold something, as x and z of their first columns. */
    public List<int[]> pieces(int x0, int z0) {
        List<int[]> out = new ArrayList<>();
        int reach = plan.radius() + 3;
        for (int x = x0 + Math.floorDiv(-reach - x0, WIDE) * WIDE; x <= reach; x += WIDE) {
            for (int z = z0 + Math.floorDiv(-reach - z0, WIDE) * WIDE; z <= reach; z += WIDE) {
                if (touched(x, z)) {
                    out.add(new int[] {x, z});
                }
            }
        }
        return out;
    }

    /** Whether anything of the roots is in the piece that starts at (x, z). */
    public boolean touched(int x, int z) {
        if (hits(x, z, -layout.foot - 8, -layout.foot - 8, layout.foot + 8, layout.foot + 8, 0)) {
            return true;
        }
        for (Layout.Room room : layout.rooms) {
            if (hits(x, z, room.x, room.z, room.x, room.z, room.r + 4)) {
                return true;
            }
        }
        for (Layout.Tunnel tunnel : layout.tunnels) {
            if (hits(x, z, tunnel.minX, tunnel.minZ, tunnel.maxX, tunnel.maxZ, 5)) {
                for (int i = 0; i < tunnel.x.length; i += 2) {
                    if (hits(x, z, tunnel.x[i], tunnel.z[i], tunnel.x[i], tunnel.z[i], 6)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hits(int x, int z, float minX, float minZ, float maxX, float maxZ, float more) {
        return x + WIDE + PAD > minX - more && x - PAD < maxX + more && z + WIDE + PAD > minZ - more && z - PAD < maxZ + more;
    }

    /** Works out the piece whose first column is (x0, z0). */
    public Slice slice(int x0, int z0) {
        return new Piece(x0, z0).make();
    }

    // ---- the cage of the Heart ----------------------------------------------------------------------------------

    static final int HEART_UP = 6;

    /** The thick roots that hold the Heart, as points with a width. */
    private void cage() {
        for (Layout.Room room : layout.rooms) {
            List<float[]> points = new ArrayList<>();
            if (room.kind == Hall.HEART) {
                float cy = room.floor + HEART_UP;
                for (int i = 0; i < 11; i++) {
                    double angle = i * 2.39996 + 5 * Cells.chance(seed, 9, 1, 1);
                    boolean down = i % 3 == 0;
                    float far = room.r * (down ? 0.72F : 0.98F);
                    float y1 = down ? room.floor - 0.5F : room.floor + room.h * (0.35F + 0.5F * Cells.chance(seed, 9, 2, i));
                    if (down) {
                        for (double way : room.ways) {
                            // Not across the way in.
                            angle += Layout.apart(angle, way) < 0.45 ? 0.6 : 0;
                        }
                    }
                    float swing = 2.4F * (Cells.chance(seed, 9, 3, i) - 0.5F) * 2;
                    for (int k = 0; k <= 40; k++) {
                        float t = k / 40F;
                        float out = 1.6F + (far - 1.6F) * t;
                        float bow = Layout.sin(t * Math.PI);
                        float y = cy + (down ? -0.5F : 0.7F) + (y1 - cy) * (down ? t * t : t * (0.4F + 0.6F * t)) + (down ? 1.6F * bow : 0);
                        points.add(new float[] {room.x + Layout.sin(angle) * out + Layout.cos(angle) * bow * swing, y,
                            room.z - Layout.cos(angle) * out + Layout.sin(angle) * bow * swing, 0.75F + 0.85F * t});
                    }
                }
            } else if (room.kind == Hall.GEODE) {
                for (int i = 0; i < 9; i++) {
                    double angle = i * 2.39996 + 5 * Cells.chance(seed, 8, room.number, 1);
                    boolean floor = i % 2 == 0;
                    float from = room.r * (floor ? 0.8F : 0.55F);
                    boolean mouth = false;
                    for (double way : room.ways) {
                        mouth |= floor && Layout.apart(angle, way) < 0.5;
                    }
                    if (mouth) {
                        continue;
                    }
                    float y0 = floor ? room.floor - 1 : room.floor + room.h * 0.85F;
                    float y1 = floor ? y0 + 5 + 2.5F * Cells.chance(seed, 8, 3, i) : y0 - 3.5F - 2 * Cells.chance(seed, 8, 4, i);
                    float to = from - (floor ? 2.8F : 0.8F);
                    int which = Cells.hash(seed, 8, 5, i) & 0x7F;
                    for (int k = 0; k <= 16; k++) {
                        float t = k / 16F;
                        float out = from + (to - from) * t;
                        points.add(new float[] {room.x + Layout.sin(angle) * out, y0 + (y1 - y0) * t, room.z - Layout.cos(angle) * out,
                            1.45F * (1 - t) + 0.35F, which});
                    }
                }
            }
            cages.add(points);
        }
    }

    // ---- one piece ----------------------------------------------------------------------------------------------

    private final class Piece {
        private final int x0;
        private final int z0;
        /** NONE, or a {@link Bit}. Hollow places first, then what is around them. */
        private final int[] bits = new int[SPAN * SPAN * high];
        @SuppressWarnings("unchecked")
        private final List<Lane>[] lanes = new List[SPAN * SPAN];
        private final List<Layout.Room> halls = new ArrayList<>();
        /** One bit for each place of a column, two numbers a column: what is hollow, and what touches it. */
        private final long[] openBits = new long[2 * SPAN * SPAN];
        private final long[] wallBits = new long[2 * SPAN * SPAN];

        private Piece(int x0, int z0) {
            this.x0 = x0;
            this.z0 = z0;
            java.util.Arrays.fill(bits, NONE);
        }

        private int at(int x, int y, int z) {
            return ((x - x0 + PAD) * SPAN + z - z0 + PAD) * high + y - bottom;
        }

        private int get(int x, int y, int z) {
            return y < bottom || y > TOP ? NONE : bits[at(x, y, z)];
        }

        private boolean open(int x, int y, int z) {
            return y >= bottom && y <= TOP && has(openBits, (x - x0 + PAD) * SPAN + z - z0 + PAD, y - bottom);
        }

        private static boolean has(long[] all, int column, int up) {
            return (all[2 * column + (up >> 6)] >>> up & 1) != 0;
        }

        /** Notes which places are hollow, and which touch one, corners included. */
        private void outline() {
            for (int column = 0; column < SPAN * SPAN; column++) {
                for (int up = 0; up < high; up++) {
                    int bit = bits[column * high + up];
                    if (bit != NONE && !Bit.bit(bit).shell()) {
                        openBits[2 * column + (up >> 6)] |= 1L << up;
                    }
                }
            }
            for (int x = 1; x < SPAN - 1; x++) {
                for (int z = 1; z < SPAN - 1; z++) {
                    long low = 0;
                    long top = 0;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            int column = (x + dx) * SPAN + z + dz;
                            low |= openBits[2 * column];
                            top |= openBits[2 * column + 1];
                        }
                    }
                    int column = x * SPAN + z;
                    wallBits[2 * column] = low | low << 1 | low >>> 1 | top << 63;
                    wallBits[2 * column + 1] = top | top << 1 | top >>> 1 | low >>> 63;
                }
            }
        }

        private void set(int x, int y, int z, int bit) {
            if (y >= bottom && y <= TOP) {
                bits[at(x, y, z)] = bit;
            }
        }

        private Slice make() {
            for (Layout.Tunnel tunnel : layout.tunnels) {
                if (hits(x0, z0, tunnel.minX, tunnel.minZ, tunnel.maxX, tunnel.maxZ, 5)) {
                    lay(tunnel);
                }
            }
            for (Layout.Room room : layout.rooms) {
                if (hits(x0, z0, room.x, room.z, room.x, room.z, room.r + 5)) {
                    halls.add(room);
                }
            }
            for (int x = x0 - PAD; x < x0 + WIDE + PAD; x++) {
                for (int z = z0 - PAD; z < z0 + WIDE + PAD; z++) {
                    hollow(x, z);
                }
            }
            outline();
            IntArrayList shell = new IntArrayList();
            IntArrayList shellBits = new IntArrayList();
            IntArrayList inside = new IntArrayList();
            IntArrayList insideBits = new IntArrayList();
            for (int y = TOP; y >= bottom; y--) {
                for (int x = x0; x < x0 + WIDE; x++) {
                    for (int z = z0; z < z0 + WIDE; z++) {
                        int cell = Cells.at(x, y, z);
                        if (open(x, y, z)) {
                            int bit = dressed(x, y, z, cell);
                            if (Bit.bit(bit).shell()) {
                                // Wood inside a hollow: pillars and roots. It stands before the hollow does.
                                shell.add(cell);
                                shellBits.add(bit);
                            } else {
                                inside.add(cell);
                                insideBits.add(bit);
                            }
                        } else {
                            int bit = wood(x, y, z);
                            if (bit != NONE) {
                                shell.add(cell);
                                shellBits.add(bit);
                            }
                        }
                    }
                }
            }
            return new Slice(shell.toIntArray(), shellBits.toIntArray(), inside.toIntArray(), insideBits.toIntArray());
        }

        // Which places are hollow.

        private void lay(Layout.Tunnel tunnel) {
            float reach = tunnel.w + 1.9F;
            int wide = (int) Math.ceil(reach);
            for (int i = 0; i < tunnel.x.length; i++) {
                float px = tunnel.x[i];
                float pz = tunnel.z[i];
                if (px < x0 - PAD - reach || px > x0 + WIDE + PAD + reach || pz < z0 - PAD - reach || pz > z0 + WIDE + PAD + reach) {
                    continue;
                }
                int cx = Math.round(px);
                int cz = Math.round(pz);
                for (int x = Math.max(x0 - PAD, cx - wide); x <= Math.min(x0 + WIDE + PAD - 1, cx + wide); x++) {
                    for (int z = Math.max(z0 - PAD, cz - wide); z <= Math.min(z0 + WIDE + PAD - 1, cz + wide); z++) {
                        float dx = x - px;
                        float dz = z - pz;
                        float d = (float) Math.sqrt(dx * dx + dz * dz);
                        if (d <= reach) {
                            lane(tunnel, i, x, z, d);
                        }
                    }
                }
            }
        }

        private void lane(Layout.Tunnel tunnel, int i, int x, int z, float d) {
            int column = (x - x0 + PAD) * SPAN + z - z0 + PAD;
            List<Lane> here = lanes[column];
            if (here == null) {
                here = new ArrayList<>(2);
                lanes[column] = here;
            }
            Lane lane = null;
            for (Lane other : here) {
                if (Math.abs(other.floor - tunnel.f[i]) < 3) {
                    lane = other;
                }
            }
            float near = d / tunnel.w;
            if (lane == null) {
                lane = new Lane();
                here.add(lane);
            } else if (near >= lane.near) {
                return;
            }
            int j = Math.min(tunnel.x.length - 1, i + 1);
            int k = Math.max(0, i - 1);
            lane.tunnel = tunnel;
            lane.floor = tunnel.f[i];
            lane.near = near;
            lane.sample = i;
            lane.right = (tunnel.x[j] - tunnel.x[k]) * (z - tunnel.z[i]) - (tunnel.z[j] - tunnel.z[k]) * (x - tunnel.x[i]) > 0;
            float s = i * Layout.STEP;
            // The way in is as smooth as a doorway; the tunnels breathe.
            boolean way = tunnel.from == null;
            float wide = way ? 1 : 1 + 0.14F * Layout.sin(s * 0.33 + tunnel.number * 1.7);
            if (!way && ribbed(tunnel, i)) {
                wide -= 0.62F / tunnel.w;
            }
            lane.wide = wide;
            float h = tunnel.h + (way ? 0 : 0.5F * Layout.sin(s * 0.21 + tunnel.number));
            float part = near / wide;
            lane.ceiling = tunnel.number == 0 && ramp(x, z)
                    // The door is pointed.
                    ? lane.floor + h - 0.2F + (part > 0.35F ? -(part - 0.35F) * 3.2F : 0)
                    : lane.floor + (part >= 1 ? 0 : 1.7F + (h - 1.7F) * (float) Math.sqrt(1 - part * part));
        }

        private boolean ramp(int x, int z) {
            return x * x + z * z > (layout.ring + layout.ringWide + 0.6F) * (layout.ring + layout.ringWide + 0.6F);
        }

        private void hollow(int x, int z) {
            for (Layout.Room room : halls) {
                float d = away(room, x, z);
                float edge = edge(room, x, z);
                if (d < edge) {
                    float part = d / edge;
                    float dome = room.h * (float) Math.sqrt(1 - part * part);
                    int top = room.floor + Math.max(3, Math.round(dome));
                    int low = room.floor - (room.kind == Hall.POOL ? part < 0.4F ? 3 : part < 0.56F ? 2 : part < 0.64F ? 1 : 0 : 0);
                    for (int y = low; y < top; y++) {
                        set(x, y, z, Bit.of(y < room.floor ? Bit.WATER : Bit.AIR, 0, 0));
                    }
                    if (lanes(x, z) != null) {
                        for (Lane lane : lanes(x, z)) {
                            if (Math.abs(lane.floor - room.floor) < 3) {
                                lane.ceiling += room.floor - lane.floor;
                                lane.floor = room.floor;
                                if (room.floor != low) {
                                    lane.near = 9;
                                }
                            }
                        }
                    }
                }
            }
            List<Lane> here = lanes(x, z);
            if (here == null) {
                return;
            }
            for (Lane lane : here) {
                if (lane.near >= lane.wide) {
                    continue;
                }
                int y = (int) Math.floor(lane.floor);
                if (lane.floor > y + 0.4F) {
                    if (get(x, y, z) == NONE) {
                        set(x, y, z, Bit.of(Bit.SLAB, 0, 0));
                    }
                    y++;
                }
                for (int first = y; y + 0.5F <= lane.ceiling || y < first + 2; y++) {
                    int old = get(x, y, z);
                    if (old == NONE || Bit.bit(old) == Bit.SLAB) {
                        set(x, y, z, Bit.of(Bit.AIR, 0, 0));
                    }
                }
            }
        }

        private List<Lane> lanes(int x, int z) {
            return lanes[(x - x0 + PAD) * SPAN + z - z0 + PAD];
        }

        // What is around them.

        private int wood(int x, int y, int z) {
            int mound = mound(x, y, z);
            if (y >= 0) {
                return mound;
            }
            if (!walled(x, y, z)) {
                if (mound != NONE) {
                    return mound;
                }
                return skin(x, y, z) ? Bit.of(Bit.SKIN, 0, 0) : NONE;
            }
            if (open(x, y + 1, z)) {
                return floor(x, y, z);
            }
            return wall(x, y, z);
        }

        private boolean skin(int x, int y, int z) {
            // The pad is two wide, so a wall one step away can be seen, but not every wall two steps away.
            return walled(x + 1, y, z) || walled(x - 1, y, z) || walled(x, y + 1, z) || walled(x, y - 1, z)
                    || walled(x, y, z + 1) || walled(x, y, z - 1);
        }

        private boolean walled(int x, int y, int z) {
            return y >= bottom && y <= TOP && has(wallBits, (x - x0 + PAD) * SPAN + z - z0 + PAD, y - bottom);
        }

        /** The swollen foot of the tree over the hall behind the door, and the great roots that run out from it. */
        private int mound(int x, int y, int z) {
            if (y < -4) {
                return NONE;
            }
            float d = (float) Math.sqrt(x * x + z * z);
            if (d > layout.foot + 9) {
                return NONE;
            }
            double angle = StrictMath.atan2(x, -z);
            double off = Layout.apart(angle, layout.front());
            float lobe = Layout.sin(angle * 7 + seed % 5 + 0.6 * Layout.sin(d * 0.5));
            float side = (float) Math.max(0, Math.min(1, (off - 0.45) / 0.5));
            float up;
            if (d < layout.foot) {
                float in = 1 - d / layout.foot;
                up = 2.2F + side * (1.1F + 0.9F * lobe) + in * in * 7 * side;
                if (d > layout.foot - 1.2F) {
                    up -= side > 0 && lobe < 0 ? 1.4F : 0.4F * side;
                }
            } else {
                float out = (d - layout.foot) / 9;
                // Beside the ramp two roots go along with it.
                float along = (float) (d * StrictMath.sin(Math.min(off, Math.PI / 2)));
                float rail = off < 1 && along > 2 && along < 3.7F ? 2.2F - out * 3.4F : -9;
                up = Math.max(rail, off > 0.55 && lobe > 0.25F + out * 0.6F ? (lobe - 0.25F) * 4.2F * (1 - out) + 0.5F - out * 1.5F : -9);
                if (up < -0.4F) {
                    return NONE;
                }
            }
            if (y > up) {
                return NONE;
            }
            if (d < layout.foot + 1.5F && d > layout.foot - 2 && off < 0.6 && y >= -2 && besideOpen(x, y, z)) {
                return Bit.of(Bit.VEIN, 0, 0);
            }
            return y < 0 && d >= layout.foot ? NONE : Bit.of(Bit.MOUND, 0, 0);
        }

        private boolean besideOpen(int x, int y, int z) {
            return open(x + 1, y, z) || open(x - 1, y, z) || open(x, y, z + 1) || open(x, y, z - 1) || open(x, y - 1, z);
        }

        private Layout.Room hall(int x, int y, int z, float more) {
            for (Layout.Room room : halls) {
                if (y >= room.floor - 5 && y <= room.floor + room.h + 2 && away(room, x, z) < edge(room, x, z) + more) {
                    return room;
                }
            }
            return null;
        }

        private Lane lane(int x, int y, int z) {
            List<Lane> here = lanes(x, z);
            if (here != null) {
                for (Lane lane : here) {
                    if (y >= lane.floor - 2 && y <= lane.floor + lane.tunnel.h + 2) {
                        return lane;
                    }
                }
            }
            return null;
        }

        private int floor(int x, int y, int z) {
            Layout.Room room = hall(x, y, z, 0);
            float luck = Cells.chance(seed, x, y, z);
            float patch = noise(x, y, z, 5);
            if (room == null) {
                Lane lane = lane(x, y, z);
                return Bit.of(lane != null && lane.tunnel.from != null && patch > 0.66F ? Bit.MOSS : Bit.FLOOR, 0, 0);
            }
            double angle = StrictMath.atan2(x - room.x, -(z - room.z));
            float d = away(room, x, z);
            return Bit.of(switch (room.kind) {
                case MOSS, LARDER -> Bit.MOSS;
                case HEART -> patch > 0.3F ? Bit.MOSS : Bit.FLOOR;
                case DRY -> Bit.CRACKED;
                case SCAR -> zigzag(x - room.x, z - room.z, room) ? Bit.SCAR : Bit.CHARRED;
                case AMBER -> d < 2.2F ? Bit.VEIN : Bit.SILVER_WOOD;
                case POOL -> open(x, y + 1, z) && Bit.bit(get(x, y + 1, z)) == Bit.WATER ? luck < 0.24F ? Bit.VEIN : Bit.MOSS : Bit.SILVER_WOOD;
                case GEODE -> patch > 0.62F ? Bit.GEODE : Bit.FLOOR;
                case HUB -> Math.abs(d - room.r * 0.55F) < 0.55F || d < 1.2F ? Bit.VEIN : Bit.SILVER_WOOD;
                default -> patch > 0.6F ? Bit.MOSS : Bit.FLOOR;
            }, room.kind == Hall.GEODE ? metal(x, y, z) : 0, (int) (angle * 0));
        }

        private boolean zigzag(float dx, float dz, Layout.Room room) {
            float along = dx * Layout.sin(room.turn) - dz * Layout.cos(room.turn);
            float across = dx * Layout.cos(room.turn) + dz * Layout.sin(room.turn);
            return Math.abs(across - tooth(along, 3.2F) * 1.8F) < 0.75F;
        }

        /** A zigzag between -1 and 1. */
        private static float tooth(float along, float half) {
            float t = along / half;
            float in = t - 2 * (float) Math.floor(t / 2);
            return in < 1 ? in * 2 - 1 : 3 - in * 2;
        }

        private int wall(int x, int y, int z) {
            Layout.Room room = hall(x, y, z, 1.8F);
            if (room != null) {
                float t = y - room.floor;
                double angle = StrictMath.atan2(x - room.x, -(z - room.z));
                float round = (float) (angle * room.r);
                float patch = noise(x, y, z, 4);
                boolean vein = Math.abs(t - (2.1F + 1.1F * Layout.sin(angle * 3 + room.number))) < 0.6F
                        || t > 2 && t < room.h * 0.92F && Math.abs(Layout.sin(angle * 2.5 + 0.25 * Layout.sin(t * 0.7))) < 0.11F;
                Bit bit = switch (room.kind) {
                    case GEODE -> patch > 0.42F ? Bit.GEODE : vein ? Bit.VEIN : Bit.WALL;
                    case SCAR -> Math.abs(t - room.h * 0.42F - tooth(round, 3.4F) * room.h * 0.3F) < 0.8F ? Bit.SCAR : Bit.CHARRED;
                    case DRY -> patch > 0.72F && vein ? Bit.VEIN : patch < 0.75F ? Bit.CRACKED : Bit.WALL;
                    case MOSS -> vein ? Bit.VEIN : patch > 0.45F ? Bit.MOSS : Bit.WALL;
                    case AMBER -> vein ? Bit.VEIN : patch > 0.6F ? Bit.AMBER : Bit.SILVER_WOOD;
                    case HEART -> t > 0 && t < room.h && Math.abs(Layout.sin(angle * 4 + 0.35 * Layout.sin(t * 0.6))) < 0.13F
                            || Math.abs(t - (1.8F + 0.8F * Layout.sin(angle * 5))) < 0.55F ? Bit.VEIN
                            : rib(angle, t) ? Bit.RIB : Bit.WALL;
                    default -> vein ? Bit.VEIN : rib(angle, t) ? Bit.RIB : Bit.WALL;
                };
                return Bit.of(bit, bit == Bit.GEODE ? metal(x, y, z) : 0, 0);
            }
            Lane lane = lane(x, y, z);
            if (lane == null) {
                return Bit.of(Bit.WALL, 0, 0);
            }
            float t = y - lane.floor;
            float s = lane.sample * Layout.STEP;
            int turn = lane.tunnel.number;
            float line = 1.7F + 0.95F * Layout.sin(s * 0.24 + turn * 2.1 + (lane.right ? 0 : 2.4));
            if (lane.near > 0.5F && Math.abs(t - line) < 0.58F) {
                return Bit.of(Bit.VEIN, 0, 0);
            }
            return Bit.of(lane.tunnel.from != null && ribbed(lane.tunnel, lane.sample) ? Bit.RIB : Bit.WALL, 0, 0);
        }

        private boolean rib(double angle, float t) {
            return t > -1 && Math.abs(Layout.sin(angle * 4.5 + 0.8 + 0.3 * Layout.sin(t * 0.5))) > 0.9F;
        }

        // What is in them.

        private int dressed(int x, int y, int z, int cell) {
            int bit = get(x, y, z);
            int thing = things.getOrDefault(cell, NONE);
            if (thing != NONE && Bit.bit(bit) == Bit.AIR && !open(x, y - 1, z)) {
                return thing;
            }
            if (Bit.bit(bit) == Bit.SLAB) {
                return bit;
            }
            Layout.Room room = hall(x, y, z, 0);
            if (room != null && y >= room.floor - 3) {
                return inHall(room, x, y, z, bit);
            }
            Lane lane = lane(x, y, z);
            return lane == null || Bit.bit(bit) == Bit.WATER ? bit : inTunnel(lane, x, y, z);
        }

        private int inTunnel(Lane lane, int x, int y, int z) {
            Layout.Tunnel tunnel = lane.tunnel;
            if (tunnel.door >= 0 && atDoor(tunnel, x, z)) {
                return Bit.of(tunnel.gift ? Bit.GIFT_DOOR : Bit.PULSE_DOOR, 0,
                        Math.abs(Layout.sin(tunnel.heading(tunnel.door))) > 0.707F ? 4 : 2);
            }
            float t = y - lane.floor;
            int tone = tunnel.number % 5;
            boolean ground = !open(x, y - 1, z);
            if (tunnel.from == null && tunnel.to != null && tunnel.to.kind != Hall.BURROW) {
                return Bit.of(Bit.AIR, 0, 0);
            }
            if (ground && lane.near > 0.62F * lane.wide && t < 1) {
                float luck = Cells.chance(seed, x, y, z);
                if (luck < 0.07F) {
                    return Bit.of(Bit.CAP, tone, 0);
                }
                if (luck < 0.16F) {
                    return Bit.of(noise(x, y - 1, z, 5) > 0.66F ? Bit.FERN : Bit.AIR, 0, 0);
                }
            }
            return strand(x, y, z, lane.floor + 2.4F, 0.1F, 2, tone);
        }

        private boolean atDoor(Layout.Tunnel tunnel, int x, int z) {
            int i = tunnel.door;
            double way = tunnel.heading(i);
            float dx = x - tunnel.x[i];
            float dz = z - tunnel.z[i];
            boolean east = Math.abs(Layout.sin(way)) > 0.707F;
            // One block thick along the way it mostly goes.
            return dx * dx + dz * dz < 20 && (east ? x == Math.round(tunnel.x[i]) : z == Math.round(tunnel.z[i]));
        }

        /** A strand that hangs from the ceiling over this place, if one does and reaches down to it. */
        private int strand(int x, int y, int z, float lowest, float often, int longest, int tone) {
            if (y < lowest || Cells.chance(seed, x, 3, z) >= often) {
                return Bit.of(Bit.AIR, 0, 0);
            }
            int top = y;
            while (open(x, top + 1, z) && top - y <= longest) {
                top++;
            }
            int length = 1 + (int) (Cells.chance(seed, x, 4, z) * longest);
            return Bit.of(top - y < length ? Bit.STRAND : Bit.AIR, tone, 0);
        }

        private int held(int x, int y, int z) {
            int[][] sides = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
            for (int i = 0; i < sides.length; i++) {
                int[] side = sides[i];
                if (!open(x + side[0], y + side[1], z + side[2])) {
                    return i;
                }
            }
            return -1;
        }

        private int inHall(Layout.Room room, int x, int y, int z, int bit) {
            float t = y - room.floor;
            float dx = x - room.x;
            float dz = z - room.z;
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            double angle = StrictMath.atan2(dx, -dz);
            float luck = Cells.chance(seed, x, y, z);
            boolean ground = !open(x, y - 1, z);
            if (Bit.bit(bit) == Bit.WATER) {
                return bit;
            }
            List<float[]> cage = cages.get(layout.rooms.indexOf(room));
            float rr = edge(room, x, z);
            boolean path = false;
            for (double way : room.ways) {
                path |= d > 2 && Math.abs(Layout.sin(angle - way) * d) < 1.6F && Layout.apart(angle, way) < 1.2;
            }
            switch (room.kind) {
                case HEART -> {
                    float hy = t - HEART_UP;
                    float wide = hy > 0 ? 2.75F - 0.12F * hy * hy : 2.75F * (1 - (hy / 3.7F) * (hy / 3.7F));
                    // Two lobes at the top, a tip at the bottom.
                    float notch = hy > 1.6F ? 1.3F - Math.min(1.3F, Math.abs(dx * 0.7F + dz * 0.7F)) : 0;
                    if (hy > -3.6F && hy < 3.2F - notch && d < wide) {
                        return Bit.of(Bit.HEART, 0, 0);
                    }
                    if (touches(cage, x, y, z) >= 0) {
                        return Bit.of(Bit.RIB, 0, 0);
                    }
                    if (ground && !path && d > 4) {
                        if (d > rr * 0.6F && luck < 0.2F) {
                            return Bit.of(Bit.CRYSTAL, metal(x, y, z), 0);
                        }
                        if (noise(x, y - 1, z, 5) > 0.3F) {
                            return Bit.of(luck < 0.34F ? Bit.FERN : luck < 0.4F ? Bit.CAP : luck < 0.5F ? Bit.CARPET : Bit.AIR, (int) (luck * 1000) % 5, 0);
                        }
                    }
                    return strand(x, y, z, room.floor + 5.5F, 0.2F, 5, Cells.hash(seed, x, 5, z) & 0x7F);
                }
                case GEODE -> {
                    int spike = touches(cage, x, y, z);
                    if (spike >= 0) {
                        return Bit.of(Bit.GEODE, spike, 0);
                    }
                    int held = held(x, y, z);
                    if (held >= 0 && luck < 0.34F && !(ground && path)) {
                        return Bit.of(Bit.CRYSTAL, metal(x, y, z), held);
                    }
                    return bit;
                }
                case LARDER -> {
                    float bush = noise(x, y, z, 3);
                    float from = room.h * (1 - 0.32F * bush) * (float) Math.sqrt(Math.max(0, 1 - d * d / (rr * rr)));
                    int graft = (int) ((angle + Math.PI) / (Math.PI * 2) * 60);
                    if (t >= Math.max(3.4F, from - 1) && bush > 0.42F) {
                        return Bit.of(Bit.GREEN, graft, 0);
                    }
                    if (t >= 2.5F && bush > 0.36F && Cells.chance(seed, x, 6, z) < 0.42F && t >= Math.max(2.5F, from - 2.1F)) {
                        return Bit.of(Bit.FRUIT, graft, 1);
                    }
                    if (ground && !path && luck < 0.16F) {
                        return Bit.of(luck < 0.1F ? Bit.FERN : Bit.CARPET, 0, 0);
                    }
                    return bit;
                }
                case POOL -> {
                    if (ground && !path && d > rr * 0.7F && luck < 0.16F) {
                        return Bit.of(luck < 0.08F ? Bit.CAP : Bit.FERN, 0, 0);
                    }
                    return strand(x, y, z, room.floor + (d < rr * 0.6F ? 1.6F : 3), 0.34F, 7, 0);
                }
                case DRY -> {
                    if (pillar(room, d, angle, t, 5, 0.55F, rr) || ground && !path && luck < 0.05F
                            || !path && t < 1 + 3 * Cells.chance(seed, x, 7, z) && Cells.chance(seed, x, 8, z) < 0.045F && d > 2) {
                        return Bit.of(Bit.CRACKED, 0, 0);
                    }
                    return bit;
                }
                case SCAR -> {
                    return pillar(room, d, angle, t, 3, 0.62F, rr) && !path ? Bit.of(Bit.CHARRED, 0, 0) : bit;
                }
                case MOSS -> {
                    if (ground && !path) {
                        if (luck < 0.2F) {
                            return Bit.of(Bit.CAP, (int) (noise(x, 0, z, 3) * 9) % 5, 0);
                        }
                        if (luck < 0.5F) {
                            return Bit.of(luck < 0.38F ? Bit.FERN : Bit.CARPET, 0, 0);
                        }
                    }
                    return strand(x, y, z, room.floor + 3, 0.24F, 4, 1 + (Cells.hash(seed, x, 5, z) & 1) * 2);
                }
                case AMBER -> {
                    if (pillar(room, d, angle, t, 6, 0.68F, rr) && !path) {
                        return Bit.of(t >= 2 && t < 3 ? Bit.LAMP : Bit.AMBER, 0, 0);
                    }
                    for (int i = 0; i < 6; i++) {
                        double way = room.turn + i * Math.PI / 3;
                        int sx = Math.round(room.x + Layout.sin(way) * room.r * 0.4F);
                        int sz = Math.round(room.z - Layout.cos(way) * room.r * 0.4F);
                        if (sx == x && sz == z && t >= 2) {
                            return t < 3 ? Bit.of(Bit.SCENE, i, 0) : Bit.of(Bit.AMBER, 0, 0);
                        }
                    }
                    return bit;
                }
                case HOLLOW, HUB -> {
                    if (room.kind == Hall.HOLLOW && d < 1.1F + 0.25F * (t - room.h / 2) * (t - room.h / 2) * 0.35F) {
                        return Bit.of(Math.floorMod((int) Math.round(angle * 1.3 + t), 4) == 0 ? Bit.VEIN : Bit.RIB, 0, 0);
                    }
                    if (ground && !path && luck < 0.08F && d > rr * 0.6F) {
                        return Bit.of(Bit.CAP, room.number % 5, 0);
                    }
                    return strand(x, y, z, room.floor + 3.4F, 0.16F, 3, room.kind == Hall.HUB ? 3 : room.number % 5);
                }
                default -> {
                    return strand(x, y, z, room.floor + 2.4F, 0.2F, 2, room.number % 5);
                }
            }
        }

        private static boolean pillar(Layout.Room room, float d, double angle, float t, int count, float out, float rr) {
            double part = Math.PI * 2 / count;
            double off = angle - room.turn - 0.4;
            off -= part * StrictMath.rint(off / part);
            float px = d * Layout.sin(off);
            float pz = d * Layout.cos(off) - rr * out;
            float middle = 2 * t / (room.h * 0.75F) - 1;
            float wide = 0.75F + 0.75F * middle * middle;
            return px * px + pz * pz < wide * wide;
        }

        private static int touches(List<float[]> points, int x, int y, int z) {
            for (float[] p : points) {
                float dx = x - p[0];
                float dy = y - p[1];
                float dz = z - p[2];
                if (dx * dx + dy * dy + dz * dz < p[3] * p[3]) {
                    return p.length > 4 ? (int) p[4] : 0;
                }
            }
            return -1;
        }
    }

    private static boolean ribbed(Layout.Tunnel tunnel, int sample) {
        float s = sample * Layout.STEP + tunnel.number * 3;
        return tunnel.w > 1.8F && s % RIB_EVERY < 1.2F && sample > 8 && sample < tunnel.x.length - 9;
    }

    private static float away(Layout.Room room, int x, int z) {
        float dx = x - room.x;
        float dz = z - room.z;
        if (room.kind == Hall.SCAR) {
            // Long and narrow.
            float along = dx * Layout.sin(room.turn) - dz * Layout.cos(room.turn);
            float across = dx * Layout.cos(room.turn) + dz * Layout.sin(room.turn);
            dx = along * 0.92F;
            dz = across * 1.25F;
        }
        return (float) Math.sqrt(dx * dx + dz * dz);
    }

    private float edge(Layout.Room room, int x, int z) {
        double angle = StrictMath.atan2(x - room.x, -(z - room.z));
        float wave = 0.06F * Layout.sin(angle * 3 + room.number) + 0.04F * Layout.sin(angle * 7 + room.number * 2);
        return room.r * (0.97F + wave);
    }

    private int metal(int x, int y, int z) {
        return (int) (noise(x, y, z, 6) * 997) / 3 & 0x7F;
    }

    /** Soft noise from 0 to 1 that changes over {@code wide} blocks. */
    private float noise(int x, int y, int z, int wide) {
        int bx = Math.floorDiv(x, wide);
        int by = Math.floorDiv(y, wide);
        int bz = Math.floorDiv(z, wide);
        float fx = smooth((x - bx * wide) / (float) wide);
        float fy = smooth((y - by * wide) / (float) wide);
        float fz = smooth((z - bz * wide) / (float) wide);
        float sum = 0;
        for (int i = 0; i < 8; i++) {
            float part = ((i & 1) == 0 ? 1 - fx : fx) * ((i & 2) == 0 ? 1 - fy : fy) * ((i & 4) == 0 ? 1 - fz : fz);
            sum += part * Cells.chance(seed + wide, bx + (i & 1), by + (i >> 1 & 1), bz + (i >> 2));
        }
        // Pulled apart, as sums of eight numbers rarely get far from the middle.
        return Math.max(0, Math.min(0.999F, 0.5F + (sum - 0.5F) * 1.7F));
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }
}
