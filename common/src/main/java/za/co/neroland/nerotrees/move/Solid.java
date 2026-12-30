package za.co.neroland.nerotrees.move;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.grow.Cells;

/**
 * The wood of a tree while it walks, which nobody gets through: its blocks are not in the world then. The server and each
 * client work it out from the same way and the same steps; a client does it for its own player, the server for all others.
 * Leaves give way.
 */
public final class Solid {

    /** Before 1.21 the collision hook calls what it hangs in once more. */
    public static final ThreadLocal<boolean[]> INNER = ThreadLocal.withInitial(() -> new boolean[1]);

    private static final List<MovingTree> WALKING = new CopyOnWriteArrayList<>();
    /** Whoever is this deep in the wood after all is let out. */
    private static final double DEEP = 0.25;
    private static final double MOST = 2.6;
    private static final double TINY = 1e-4;

    private final Legs legs;
    private final IntOpenHashSet wood;
    private final WalkWay way;
    private double reach = 1;
    private double top = 1;

    // Where it is now.
    private Vec3 middle = Vec3.ZERO;
    private final double[] ahead = new double[Gait.LEGS];
    private final double[] up = new double[Gait.LEGS];
    private double[] heads = {0, 0};
    private double high;
    private boolean on;
    /** While it moves somebody itself, it is not in their way. */
    private boolean moves;

    /** @param wood the solid blocks of the tree and of what it carries, as cells around the Heart */
    public Solid(Legs legs, IntOpenHashSet wood, WalkWay way) {
        this.legs = legs;
        this.wood = wood;
        this.way = way;
        for (int cell : wood) {
            reach = Math.max(reach, Math.max(Math.abs(Cells.x(cell)), Math.abs(Cells.z(cell))) + 1);
            top = Math.max(top, Cells.y(cell) + 1);
        }
    }

    // Everybody.

    static void add(MovingTree tree) {
        // A client and a chunk that is let go drop an entity without a word.
        WALKING.removeIf(Entity::isRemoved);
        if (!WALKING.contains(tree)) {
            WALKING.add(tree);
        }
    }

    static void drop(MovingTree tree) {
        WALKING.remove(tree);
    }

    /** A client has left the world. */
    public static void leave(Level level) {
        WALKING.removeIf(tree -> tree.level() == level);
    }

    /** What is in the way of somebody who moves in {@code box}: {@code shapes}, and the trees that walk there. */
    public static List<VoxelShape> with(@Nullable Entity who, Level level, List<VoxelShape> shapes, AABB box) {
        // Where a player goes is decided by their own client.
        if (WALKING.isEmpty() || who == null || who instanceof ServerPlayer || !stops(who)) {
            return shapes;
        }
        List<VoxelShape> out = shapes;
        for (MovingTree tree : WALKING) {
            Solid solid = tree.solid();
            if (tree.level() != level || tree.isRemoved() || solid == null || solid.moves) {
                continue;
            }
            List<AABB> boxes = solid.boxes(box);
            if (boxes.isEmpty() || hits(boxes, who.getBoundingBox().deflate(DEEP))) {
                continue;
            }
            if (out == shapes) {
                out = new ArrayList<>(shapes);
            }
            for (AABB one : boxes) {
                out.add(Shapes.create(one));
            }
        }
        return out;
    }

    /** Whether there is wood of a tree that walks in {@code box}. */
    public static boolean any(Level level, AABB box) {
        for (MovingTree tree : WALKING) {
            Solid solid = tree.solid();
            if (tree.level() == level && !tree.isRemoved() && solid != null && !solid.boxes(box).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    static boolean stops(Entity who) {
        return !who.noPhysics && !who.isPassenger() && !who.isSpectator() && !(who instanceof MovingTree);
    }

    // One tree.

    /** All its wood that touches {@code box}, where it is now. */
    List<AABB> boxes(AABB box) {
        List<AABB> out = new ArrayList<>();
        if (!on || !bounds(0).intersects(box)) {
            return out;
        }
        AABB in = box.move(-middle.x, -middle.y, -middle.z);
        double side = Gait.STRIDE / 2;
        int fromX = (int) Math.floor(in.minX - side + 0.5);
        int toX = (int) Math.floor(in.maxX + side + 0.5);
        int fromZ = (int) Math.floor(in.minZ - side + 0.5);
        int toZ = (int) Math.floor(in.maxZ + side + 0.5);
        int fromY = Math.max(-2, (int) Math.floor(in.minY - TINY));
        int toY = Math.min((int) top, (int) Math.floor(in.maxY + high));
        for (int y = fromY; y <= toY; y++) {
            for (int x = fromX; x <= toX; x++) {
                for (int z = fromZ; z <= toZ; z++) {
                    int cell = Cells.at(x, y, z);
                    if (Math.abs(x) < reach && Math.abs(z) < reach && wood.contains(cell)) {
                        AABB one = at(cell, x, y, z);
                        if (one.intersects(box)) {
                            out.add(one);
                        }
                    }
                }
            }
        }
        return out;
    }

    private AABB at(int cell, int x, int y, int z) {
        double dx = middle.x + x - 0.5;
        double dy = middle.y + y;
        double dz = middle.z + z - 0.5;
        int leg = legs.leg(cell);
        if (leg >= 0) {
            double part = legs.follows(leg, x, y + 0.5, z);
            dx += heads[0] * ahead[leg] * part;
            dy += up[leg] * part;
            dz += heads[1] * ahead[leg] * part;
        }
        return new AABB(dx, dy, dz, dx + 1, dy + 1, dz + 1);
    }

    private AABB bounds(double more) {
        double wide = reach + Gait.STRIDE / 2 + more;
        return new AABB(middle.x - wide, middle.y - high - 2, middle.z - wide, middle.x + wide, middle.y + top + more,
                middle.z + wide);
    }

    /**
     * It has gone on: whoever stands on it comes along, and whoever is in its way is moved aside.
     *
     * @param tick   how long it is on its way; its blocks are in the world before that and after it
     * @param others who is moved here, among all in a box
     */
    public void step(double tick, Function<AABB, List<? extends Entity>> others) {
        double length = way.length();
        boolean now = tick >= 0 && tick < Gait.total(length);
        List<Entity> stand = new ArrayList<>();
        Vec3 before = middle;
        if (on && now) {
            for (Entity one : others.apply(bounds(1))) {
                if (stops(one) && one.onGround() && stands(one)) {
                    stand.add(one);
                }
            }
        }
        boolean was = on;
        on = now;
        if (!now) {
            return;
        }
        double gone = Gait.gone(tick, length);
        double[] place = way.at(gone);
        high = Gait.high(tick, length);
        middle = new Vec3(place[0] + 0.5, place[1] + high, place[2] + 0.5);
        heads = way.heads(gone);
        for (int leg = 0; leg < Gait.LEGS; leg++) {
            ahead[leg] = Gait.ahead(leg, gone, high);
            up[leg] = Gait.lifted(leg, gone, high) - high;
        }
        Vec3 step = middle.subtract(before);
        for (Entity one : was && step.length() < 1 ? stand : List.<Entity>of()) {
            move(one, step);
        }
        for (Entity one : others.apply(bounds(1))) {
            if (stops(one)) {
                aside(one);
            }
        }
    }

    /** Whether somebody stands on its trunk or a limb. A foot goes its own way. */
    private boolean stands(Entity who) {
        AABB box = who.getBoundingBox();
        AABB under = new AABB(box.minX, box.minY - 0.06, box.minZ, box.maxX, box.minY, box.maxZ);
        for (AABB one : boxes(under)) {
            int x = (int) Math.round(one.minX + 0.5 - middle.x);
            int y = (int) Math.round(one.minY - middle.y);
            int z = (int) Math.round(one.minZ + 0.5 - middle.z);
            if (one.maxY < box.minY + 0.01 && legs.leg(Cells.at(x, y, z)) < 0) {
                return true;
            }
        }
        return false;
    }

    private void aside(Entity who) {
        // The world can stop them half way out.
        for (int i = 0; i < 3 && !out(who); i++) {
            continue;
        }
    }

    /** @return whether nothing is left to do */
    private boolean out(Entity who) {
        // Vanilla lets through whoever is only this little in it.
        AABB box = who.getBoundingBox().deflate(1e-7);
        List<AABB> near = boxes(box.inflate(MOST));
        if (!hits(near, box)) {
            return true;
        }
        double x = who.getX() - middle.x;
        double z = who.getZ() - middle.z;
        double far = Math.hypot(x, z);
        List<Vec3> ways = new ArrayList<>();
        // Up when it stands on a foot that rises, and else the nearest way out.
        ways.add(new Vec3(0, 1, 0));
        if (far > TINY) {
            ways.add(new Vec3(x / far, 0, z / far));
        }
        for (int i = 0; i < 8; i++) {
            ways.add(new Vec3(Math.cos(i * Math.PI / 4), 0, Math.sin(i * Math.PI / 4)));
        }
        for (double d = 0.05; d <= MOST; d += 0.05) {
            for (Vec3 way : ways) {
                if (way.y > 0 && d > 0.6 || hits(near, box.move(way.scale(d)))) {
                    continue;
                }
                double less = d - 0.05;
                double enough = d;
                for (int i = 0; i < 6; i++) {
                    double half = (less + enough) / 2;
                    if (hits(near, box.move(way.scale(half)))) {
                        less = half;
                    } else {
                        enough = half;
                    }
                }
                if (move(who, way.scale(enough + 2 * TINY))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** @return whether the world let them go there */
    private boolean move(Entity who, Vec3 by) {
        boolean ground = who.onGround();
        Vec3 from = who.position();
        moves = true;
        try {
            who.move(MoverType.SHULKER_BOX, by);
        } finally {
            moves = false;
        }
        if (ground) {
            who.setOnGround(true);
        }
        return who.position().distanceTo(from) > by.length() * 0.5;
    }

    private static boolean hits(List<AABB> boxes, AABB box) {
        for (AABB one : boxes) {
            if (one.intersects(box)) {
                return true;
            }
        }
        return false;
    }
}
