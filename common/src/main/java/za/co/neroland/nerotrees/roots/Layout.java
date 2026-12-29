package za.co.neroland.nerotrees.roots;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerotrees.grow.Cells;

/**
 * Where the rooms of an Ancestor are and how its tunnels wind between them. The way down circles the trunk to the hub;
 * from there the rooms follow each other around the tree, each a little deeper than the last, and the deepest lead to
 * the Heart in the middle. Shortcuts make loops, and side burrows hide off the tunnels.
 */
final class Layout {

    /** The steepest a floor gets: half a block for every block. */
    static final float STEEPEST = 0.47F;
    /** How far below the ground the floor behind the door is. */
    static final int SILL = -3;
    private static final double TURN = Math.PI * 2;
    private static final int ATTEMPTS = 48;
    /** Two samples of a tunnel are this far apart. */
    static final float STEP = 0.5F;

    static final class Room {
        final Hall kind;
        final int number;
        final float x;
        final float z;
        final int floor;
        final float r;
        final float h;
        /** Longer one way than the other, for the scar gallery. */
        final double turn;
        final List<Double> ways = new ArrayList<>();

        Room(Hall kind, int number, float x, float z, int floor, float r, float h, double turn) {
            this.kind = kind;
            this.number = number;
            this.x = x;
            this.z = z;
            this.floor = floor;
            this.r = r;
            this.h = h;
            this.turn = turn;
        }
    }

    static final class Tunnel {
        final float[] x;
        final float[] z;
        final float[] f;
        final float w;
        final float h;
        final int number;
        final Room from;
        final Room to;
        /** Where its door is, counted in samples; -1 without one. */
        int door = -1;
        boolean gift;
        float minX = Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;

        Tunnel(float[] x, float[] z, float[] f, float w, float h, int number, Room from, Room to) {
            this.x = x;
            this.z = z;
            this.f = f;
            this.w = w;
            this.h = h;
            this.number = number;
            this.from = from;
            this.to = to;
            for (int i = 0; i < x.length; i++) {
                minX = Math.min(minX, x[i]);
                maxX = Math.max(maxX, x[i]);
                minZ = Math.min(minZ, z[i]);
                maxZ = Math.max(maxZ, z[i]);
            }
        }

        /** Where it goes at sample {@code i}, as an angle from north clockwise. */
        double heading(int i) {
            int a = Math.max(0, i - 2);
            int b = Math.min(x.length - 1, i + 2);
            return StrictMath.atan2(x[b] - x[a], -(z[b] - z[a]));
        }
    }

    /** One thing that stands at an exact place. */
    record Thing(int cell, int bit) {
    }

    final RootPlan plan;
    final List<Room> rooms = new ArrayList<>();
    final List<Tunnel> tunnels = new ArrayList<>();
    final List<Thing> things = new ArrayList<>();
    /** The middle of the ring around the trunk. */
    final float ring;
    final float ringWide = 1.9F;
    /** Where the swollen foot of the tree ends. */
    final float foot;
    final int attempts;
    private long seed;
    private boolean relaxed;

    Layout(RootPlan plan) {
        this.plan = plan;
        ring = plan.trunk() + 0.9F + ringWide;
        foot = ring + ringWide + 2.2F;
        int tries = 0;
        while (true) {
            seed = plan.seed() * 31 + tries * 0x5DEECE66DL;
            relaxed = tries >= ATTEMPTS;
            rooms.clear();
            tunnels.clear();
            if (build() || relaxed) {
                break;
            }
            tries++;
        }
        attempts = tries;
        burrows();
        doors();
        knots();
    }

    private float chance(int a, int b, int c) {
        return Cells.chance(seed, a, b, c);
    }

    static float sin(double angle) {
        return (float) StrictMath.sin(angle);
    }

    static float cos(double angle) {
        return (float) StrictMath.cos(angle);
    }

    double front() {
        return plan.way() * Math.PI / 2;
    }

    private boolean build() {
        List<Hall> kinds = new ArrayList<>(plan.rooms());
        int most = plan.radius() >= 80 ? 10 : 7;
        for (int i = 0; kinds.size() < most && i < (plan.radius() >= 80 ? 3 : 2); i++) {
            kinds.add(Math.floorMod(Cells.hash(seed, i, 71, 0), kinds.size() + 1), Hall.HOLLOW);
        }
        while (kinds.size() < 4) {
            kinds.add(Hall.HOLLOW);
        }
        int n = kinds.size();
        int bottom = -plan.depth() + 4;

        // The way down: a ramp to the door, half round the trunk, then deeper and out to the hub.
        int side = chance(1, 1, 1) < 0.5F ? 1 : -1;
        double further = Math.toRadians(30 + chance(1, 2, 1) * Math.min(170, (plan.depth() - 40) * 9));
        double end = Math.PI * 2 + further;
        float hubAway = ring + 15 + 3 * chance(1, 3, 1);
        float flat = (float) (Math.toRadians(150) * ring);
        float down = (float) (end * ring) - flat + 8;
        int hubFloor = SILL - (int) (down * 0.4F);
        double hubAngle = front() + side * (end + 0.35);
        Room hub = new Room(Hall.HUB, 0, sin(hubAngle) * hubAway, -cos(hubAngle) * hubAway, hubFloor, 7.5F, 7.5F, 0);
        rooms.add(hub);
        descent(side, end, hub, flat);

        // The Heart.
        Room heart = new Room(Hall.HEART, 1, 3 * (chance(2, 1, 1) - 0.5F), 3 * (chance(2, 2, 1) - 0.5F), bottom, 12.5F,
                Math.min(16, bottom * -1 - 24), 0);
        // The rooms, around the tree and down.
        float away = plan.radius() * (plan.radius() >= 80 ? 0.6F : 0.66F);
        int first = hubFloor - 3;
        int last = bottom + 8;
        double gap = TURN / (n + (n < 6 ? 0.6 : 0.25));
        for (int i = 0; i < n; i++) {
            Hall kind = kinds.get(i);
            float r = size(kind) + chance(3, i, 1) * 1.2F;
            double angle = hubAngle + side * (0.8 + gap * (i + 0.15 * (chance(3, i, 2) - 0.5F)));
            float far = Math.min(plan.radius() - r - 4, away * (0.93F + 0.14F * chance(3, i, 3)));
            int floor = Math.round(first + (last - first) * i / (float) (n - 1));
            Room room = new Room(kind, rooms.size() + 1, sin(angle) * far, -cos(angle) * far, floor, r, high(kind, r),
                    angle + Math.PI / 2);
            if (!fits(room)) {
                return false;
            }
            rooms.add(room);
        }
        rooms.add(heart);

        if (!link(hub, rooms.get(1), 5, true)) {
            return false;
        }
        for (int i = 1; i < n; i++) {
            if (!link(rooms.get(i), rooms.get(i + 1), 6, true)) {
                return false;
            }
        }
        if (!link(rooms.get(n), heart, 4, true)) {
            return false;
        }
        // Shortcuts, as far as there is room for them.
        link(rooms.get(n - 1), heart, 7, false);
        link(hub, rooms.get(2), 7, false);
        link(rooms.get(n - 2), heart, 9, false);
        if (n > 6) {
            link(hub, rooms.get(3), 9, false);
            link(rooms.get(3), heart, 9, false);
        }
        return true;
    }

    private static float size(Hall kind) {
        return switch (kind) {
            case GEODE, POOL -> 9;
            case AMBER, MOSS -> 8.6F;
            case SCAR -> 7.4F;
            case HOLLOW -> 6.2F;
            default -> 8;
        };
    }

    private static float high(Hall kind, float r) {
        return switch (kind) {
            case HOLLOW -> 6.5F;
            case SCAR -> 9;
            case DRY, GEODE, AMBER -> r + 1.5F;
            default -> r;
        };
    }

    private boolean fits(Room room) {
        for (Room other : rooms) {
            float dx = room.x - other.x;
            float dz = room.z - other.z;
            float near = room.r + other.r + 6;
            if (!relaxed && dx * dx + dz * dz < near * near && room.floor < other.floor + other.h + 5
                    && other.floor < room.floor + room.h + 5) {
                return false;
            }
        }
        return true;
    }

    /** From the grass down round the trunk to the hub, and a short arm to the other side of the hall behind the door. */
    private void descent(int side, double end, Room hub, float flat) {
        List<float[]> points = new ArrayList<>();
        float start = foot + 6.5F;
        double front = front();
        // Down the ramp and through the door.
        for (float d = start; d > ring; d -= STEP) {
            points.add(new float[] {sin(front) * d, -cos(front) * d, Math.max(SILL, -Math.max(0, start - 1 - d) * 0.5F)});
        }
        List<float[]> way = new ArrayList<>();
        int turns = (int) (end * ring / STEP);
        for (int i = 0; i <= turns; i++) {
            double angle = front + side * end * i / turns;
            way.add(new float[] {sin(angle) * ring, -cos(angle) * ring});
        }
        double heading = front + side * (end + Math.PI / 2);
        float hx = sin(front + side * end) * ring;
        float hz = -cos(front + side * end) * ring;
        double in = StrictMath.atan2(hub.x - hx, -(hub.z - hz));
        curve(way, new float[][] {
            {hx - sin(heading) * 2, hz + cos(heading) * 2}, {hx, hz},
            {hx + sin(heading) * 3.5F + sin(in), hz - cos(heading) * 3.5F - cos(in)},
            {hub.x - sin(in) * (hub.r - 1), hub.z + cos(in) * (hub.r - 1)}, {hub.x, hub.z}});
        float length = (way.size() - 1) * STEP;
        for (int i = 0; i < way.size(); i++) {
            float s = i * STEP;
            float part = Math.max(0, Math.min(1, (s - flat) / (length - flat - 5)));
            points.add(new float[] {way.get(i)[0], way.get(i)[1], SILL + (hub.floor - SILL) * part});
        }
        tunnels.add(tunnel(points, ringWide, 4, null, hub));
        hub.ways.add(in + Math.PI);
        List<float[]> arm = new ArrayList<>();
        // It ends before the way down is too close below it.
        double far = Math.max(0.3, Math.min(2.3, 3.66 - 14.5 / ring));
        for (int i = 0; i <= (int) (far * ring / STEP); i++) {
            double angle = front - side * i * STEP / ring;
            arm.add(new float[] {sin(angle) * ring, -cos(angle) * ring, SILL});
        }
        tunnels.add(tunnel(arm, ringWide, 4, null, null));
    }

    private Tunnel tunnel(List<float[]> points, float w, float h, Room from, Room to) {
        float[] x = new float[points.size()];
        float[] z = new float[x.length];
        float[] f = new float[x.length];
        for (int i = 0; i < x.length; i++) {
            x[i] = points.get(i)[0];
            z[i] = points.get(i)[1];
            f[i] = Math.round(points.get(i)[2] * 2) / 2F;
        }
        return new Tunnel(x, z, f, w, h, tunnels.size(), from, to);
    }

    /** Adds points {@link #STEP} apart along a smooth curve through all but the first and last of {@code through}. */
    private static void curve(List<float[]> out, float[][] through) {
        float left = 0;
        float[] last = null;
        for (int i = 1; i + 2 < through.length; i++) {
            float[] a = through[i - 1];
            float[] b = through[i];
            float[] c = through[i + 1];
            float[] d = through[i + 2];
            for (int k = 0; k < 160; k++) {
                float t = k / 160F;
                float[] p = {spline(a[0], b[0], c[0], d[0], t), spline(a[1], b[1], c[1], d[1], t)};
                if (last != null) {
                    float dx = p[0] - last[0];
                    float dz = p[1] - last[1];
                    left += (float) Math.sqrt(dx * dx + dz * dz);
                }
                last = p;
                if (left >= STEP) {
                    left -= STEP;
                    out.add(p);
                }
            }
        }
    }

    private static float spline(float a, float b, float c, float d, float t) {
        return 0.5F * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    /** Digs a winding tunnel between two rooms. @return false when none fits, or none is flat enough */
    private boolean link(Room a, Room b, int salt, boolean needed) {
        for (int i = 0; i < (needed ? 14 : 8); i++) {
            float swing = 2.5F + i * 1.1F;
            Tunnel made = wind(a, b, swing, salt * 100 + i);
            if (made != null && (clear(made) || relaxed && needed && i == 13)) {
                tunnels.add(made);
                a.ways.add(StrictMath.atan2(made.x[8] - a.x, -(made.z[8] - a.z)));
                int end = made.x.length - 9;
                b.ways.add(StrictMath.atan2(made.x[end] - b.x, -(made.z[end] - b.z)));
                return true;
            }
        }
        return false;
    }

    private Tunnel wind(Room a, Room b, float swing, int salt) {
        double to = StrictMath.atan2(b.x - a.x, -(b.z - a.z));
        double lean = (chance(salt, a.number, b.number) - 0.5F) * 1.1;
        double lean2 = (chance(salt, b.number, a.number) - 0.5F) * 1.1;
        double out = to + lean;
        double in = to + Math.PI + lean2;
        float ax = a.x + sin(out) * (a.r + 4);
        float az = a.z - cos(out) * (a.r + 4);
        float bx = b.x + sin(in) * (b.r + 4);
        float bz = b.z - cos(in) * (b.r + 4);
        float dx = bx - ax;
        float dz = bz - az;
        float straight = (float) Math.sqrt(dx * dx + dz * dz);
        if (straight < 3) {
            return null;
        }
        int bends = Math.max(1, Math.round(straight / (9 + 2 * chance(salt, 5, 5))));
        float[][] through = new float[bends + 6][];
        through[0] = new float[] {a.x, a.z};
        through[1] = new float[] {a.x + sin(out) * (a.r - 2), a.z - cos(out) * (a.r - 2)};
        through[2] = new float[] {ax, az};
        int sign = chance(salt, 6, 6) < 0.5F ? 1 : -1;
        for (int i = 0; i < bends; i++) {
            float t = (i + 1F) / (bends + 1);
            float off = sign * (i % 2 == 0 ? 1 : -1) * swing * (0.6F + 0.4F * chance(salt, 7, i));
            through[3 + i] = new float[] {ax + dx * t - dz / straight * off, az + dz * t + dx / straight * off};
        }
        through[bends + 3] = new float[] {bx, bz};
        through[bends + 4] = new float[] {b.x + sin(in) * (b.r - 2), b.z - cos(in) * (b.r - 2)};
        through[bends + 5] = new float[] {b.x, b.z};
        List<float[]> flat = new ArrayList<>();
        curve(flat, through);
        int n = flat.size();
        float length = (n - 1) * STEP;
        float level = 6.5F;
        if (Math.abs(b.floor - a.floor) > (length - 2 * level) * STEEPEST) {
            return null;
        }
        List<float[]> points = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            float part = Math.max(0, Math.min(1, (i * STEP - level) / (length - 2 * level)));
            points.add(new float[] {flat.get(i)[0], flat.get(i)[1], a.floor + (b.floor - a.floor) * part});
        }
        float w = 2.1F + 0.5F * chance(salt, 8, 8);
        return tunnel(points, w, 3.9F + 0.7F * chance(salt, 9, 9), a, b);
    }

    /** Whether nothing else is in the way of a tunnel, itself included. */
    private boolean clear(Tunnel made) {
        int n = made.x.length;
        int reach = plan.radius() - 5;
        for (int i = 0; i < n; i += 3) {
            float x = made.x[i];
            float z = made.z[i];
            float f = made.f[i];
            if (x * x + z * z > reach * reach) {
                return false;
            }
            for (int j = i + 24; j < n; j += 3) {
                if (close(x, z, f, made.x[j], made.z[j], made.f[j], made.w * 2 + 2)) {
                    return false;
                }
            }
            for (Room room : rooms) {
                if (room != made.from && room != made.to && f < room.floor + room.h + 2.5F && f > room.floor - 7
                        && near(x, z, room, made.w + 2.5F)) {
                    return false;
                }
            }
            for (Tunnel other : tunnels) {
                for (int j = 0; j < other.x.length; j += 3) {
                    if (close(x, z, f, other.x[j], other.z[j], other.f[j], made.w + other.w + 2)
                            && !meet(x, z, f, made, other, j)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean close(float x, float z, float f, float x2, float z2, float f2, float near) {
        float dx = x - x2;
        float dz = z - z2;
        return Math.abs(f - f2) < 7 && dx * dx + dz * dz < near * near;
    }

    private static boolean near(float x, float z, Room room, float more) {
        float dx = x - room.x;
        float dz = z - room.z;
        return dx * dx + dz * dz < (room.r + more) * (room.r + more);
    }

    /** Two tunnels may touch at the door of a room they both lead to, where both still are flat. */
    private static boolean meet(float x, float z, float f, Tunnel a, Tunnel b, int j) {
        for (Room room : new Room[] {a.from, a.to}) {
            if (room != null && (room == b.from || room == b.to) && f == room.floor && b.f[j] == room.floor
                    && near(x, z, room, 5.5F)) {
                return true;
            }
        }
        return false;
    }

    // ---- the side burrows, their doors, and what is hidden ------------------------------------------------------

    private void burrows() {
        int most = plan.radius() >= 80 ? 12 : 7;
        List<Tunnel> mains = List.copyOf(tunnels.subList(2, tunnels.size()));
        int made = 0;
        for (int round = 0; round < 3 && made < most; round++) {
            for (Tunnel main : mains) {
                if (made >= most) {
                    break;
                }
                int n = main.x.length;
                for (int t = 0; t < 6; t++) {
                    int salt = 1000 + main.number * 40 + round * 10 + t;
                    int at = (int) (n * (0.3F + 0.4F * chance(salt, 1, 1)));
                    double way = main.heading(at) + (chance(salt, 2, 1) < 0.5F ? 1 : -1) * (Math.PI / 2 + chance(salt, 3, 1) - 0.5);
                    if (burrow(main, at, way, 11 + 5 * chance(salt, 4, 1), salt)) {
                        made++;
                        break;
                    }
                }
            }
        }
    }

    private boolean burrow(Tunnel main, int at, double way, float length, int salt) {
        int floor = (int) Math.floor(main.f[at]) - 1;
        float r = 3.7F + 0.8F * chance(salt, 5, 1);
        float x = main.x[at] + sin(way) * (length + r);
        float z = main.z[at] - cos(way) * (length + r);
        Room room = new Room(Hall.BURROW, rooms.size(), x, z, floor, r, 4.4F, way);
        if (!fits(room) || (float) Math.sqrt(x * x + z * z) + r > plan.radius() - 2 || floor < -plan.depth() + 4) {
            return false;
        }
        for (Tunnel other : tunnels) {
            for (int j = 0; j < other.x.length; j += 3) {
                if (Math.abs(other.f[j] - floor) < 7.5F && near(other.x[j], other.z[j], room, other.w + 3)) {
                    return false;
                }
            }
        }
        List<float[]> points = new ArrayList<>();
        float bend = 2 * (chance(salt, 6, 1) - 0.5F);
        for (float s = 0; s < length + 1.5F; s += STEP) {
            float off = bend * sin(s / length * Math.PI);
            float f = main.f[at] + (floor - main.f[at]) * Math.max(0, Math.min(1, (s - main.w - 1) / 4));
            points.add(new float[] {main.x[at] + sin(way) * s + cos(way) * off, main.z[at] - cos(way) * s + sin(way) * off, f});
        }
        Tunnel made = tunnel(points, 1.55F, 3.2F, null, room);
        for (int i = (int) ((main.w + 3.5F) / STEP); i < made.x.length; i += 2) {
            for (Tunnel other : tunnels) {
                for (int j = 0; j < other.x.length; j += 3) {
                    boolean mouth = other == main && Math.abs(j - at) < 16;
                    if (close(made.x[i], made.z[i], made.f[i], other.x[j], other.z[j], other.f[j], made.w + other.w + (mouth ? 0.2F : 2))) {
                        return false;
                    }
                }
            }
            for (Room other : rooms) {
                if (made.f[i] < other.floor + other.h + 2.5F && made.f[i] > other.floor - 6
                        && near(made.x[i], made.z[i], other, made.w + 2.5F)) {
                    return false;
                }
            }
        }
        room.ways.add(way + Math.PI);
        rooms.add(room);
        tunnels.add(made);
        return true;
    }

    private void doors() {
        int count = 0;
        for (Tunnel tunnel : tunnels) {
            if (tunnel.to != null && tunnel.to.kind == Hall.BURROW) {
                int which = count++ % 3;
                if (which > 0) {
                    tunnel.door = tunnel.x.length - 11;
                    tunnel.gift = which == 2;
                }
            }
        }
        // One of the ways to the Heart opens with the pulse of the sap; there is always another without a door.
        List<Tunnel> down = tunnels.stream().filter(t -> t.to != null && t.to.kind == Hall.HEART).toList();
        if (down.size() > 1) {
            down.get(0).door = down.get(0).x.length - 13;
        }
    }

    private void knots() {
        for (Room room : rooms) {
            int count = switch (room.kind) {
                case BURROW -> 2;
                case HUB, HEART, POOL -> 0;
                default -> 1;
            };
            float deep = -room.floor / (float) plan.depth();
            int tier = deep < 0.4F ? 0 : deep < 0.72F ? 1 : 2;
            if (room.kind == Hall.BURROW && tunnels.stream().anyMatch(t -> t.to == room && t.gift)) {
                tier = Math.min(2, tier + 1);
            }
            for (int i = 0; i < count; i++) {
                double angle = quiet(room, i);
                float d = room.r - 1.4F;
                put(room, angle, d, 0, Bit.of(Bit.KNOT, tier, 0));
            }
            if (room.kind == Hall.BURROW || room.kind == Hall.HUB) {
                int lamps = room.kind == Hall.HUB ? 4 : 1;
                for (int i = 0; i < lamps; i++) {
                    put(room, quiet(room, i + 2), room.r - 1.3F, 0, Bit.of(Bit.LAMP, 0, 0));
                }
            }
        }
    }

    private void put(Room room, double angle, float d, int up, int bit) {
        int cell = Cells.at(Math.round(room.x + sin(angle) * d), room.floor + up, Math.round(room.z - cos(angle) * d));
        if (things.stream().noneMatch(thing -> thing.cell() == cell)) {
            things.add(new Thing(cell, bit));
        }
    }

    /** An angle of a room where no tunnel comes in. */
    private double quiet(Room room, int which) {
        double best = 0;
        double most = -1;
        for (int i = 0; i < 24; i++) {
            double angle = i * TURN / 24;
            double least = 9;
            for (double way : room.ways) {
                least = Math.min(least, apart(angle, way));
            }
            least = Math.min(least, 1.2) + 0.5 * chance(room.number, 40 + which, i);
            if (least > most) {
                most = least;
                best = angle;
            }
        }
        return best;
    }

    static double apart(double a, double b) {
        double off = StrictMath.abs(a - b) % TURN;
        return off > Math.PI ? TURN - off : off;
    }
}
