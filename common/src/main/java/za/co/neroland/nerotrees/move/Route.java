package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** Looks for a way over the ground, a few steps at a time: a search over places two blocks apart. Knows no blocks. */
public final class Route {

    /** No standing there, or no getting there. */
    public static final int NO = Integer.MIN_VALUE;
    static final int STEP = 2;

    /** The ground it walks on. */
    @FunctionalInterface
    public interface Ground {
        /** The height of the ground at a place, for somebody who comes from the height {@code from}; or {@link #NO}. */
        int floor(int x, int z, int from);
    }

    public enum State { SEARCHING, FOUND, NONE }

    private static final class Node {
        private final int x;
        private final int y;
        private final int z;
        private final Node before;
        private final double cost;
        private final double guess;
        private boolean done;

        private Node(int x, int y, int z, Node before, double cost, double guess) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.before = before;
            this.cost = cost;
            this.guess = guess;
        }
    }

    private final Ground ground;
    private final int tx;
    private final int ty;
    private final int tz;
    private final int reach;
    private final int most;
    private final Map<Long, Node> nodes = new HashMap<>();
    private final PriorityQueue<Node> open = new PriorityQueue<>((a, b) -> Double.compare(a.guess, b.guess));
    private State state = State.SEARCHING;
    private int looked;
    private Node end;

    /**
     * @param reach how far around its beginning it looks
     * @param most  so many places it looks at before it gives up
     */
    public Route(Ground ground, int x, int y, int z, int tx, int ty, int tz, int reach, int most) {
        this.ground = ground;
        this.tx = tx;
        this.ty = ty;
        this.tz = tz;
        this.reach = reach;
        this.most = most;
        Node first = new Node(x, y, z, null, 0, far(x, z));
        nodes.put(key(x, z), first);
        open.add(first);
        start = first;
    }

    private final Node start;

    /** @param places how many places it may look at now */
    public State work(int places) {
        for (int left = places; left > 0 && state == State.SEARCHING;) {
            Node node = open.poll();
            if (node == null || looked > most) {
                state = State.NONE;
                break;
            }
            if (node.done) {
                continue;
            }
            node.done = true;
            if (Math.abs(node.x - tx) < STEP && Math.abs(node.z - tz) < STEP && Math.abs(node.y - ty) <= 3) {
                end = node;
                state = State.FOUND;
                break;
            }
            for (int way = 0; way < 8; way++) {
                int dx = Integer.signum((int) Math.round(FallRules.x(way) * 2)) * STEP;
                int dz = Integer.signum((int) Math.round(FallRules.z(way) * 2)) * STEP;
                int x = node.x + dx;
                int z = node.z + dz;
                Node known = nodes.get(key(x, z));
                if (known != null && known.done || Math.abs(x - start.x) > reach || Math.abs(z - start.z) > reach) {
                    continue;
                }
                left--;
                looked++;
                int y = ground.floor(x, z, node.y);
                if (y == NO) {
                    continue;
                }
                double cost = node.cost + Math.hypot(dx, dz) + Math.abs(y - node.y) * 0.7;
                if (known == null || cost < known.cost) {
                    Node next = new Node(x, y, z, node, cost, cost + far(x, z));
                    nodes.put(key(x, z), next);
                    if (known != null) {
                        known.done = true;
                    }
                    open.add(next);
                }
            }
        }
        return state;
    }

    /** From the beginning to the end, each x, y, z; corners that are not needed left out. Once it has been found. */
    public List<int[]> way() {
        List<int[]> all = new ArrayList<>();
        for (Node node = end; node != null; node = node.before) {
            all.add(new int[] {node.x, node.y, node.z});
        }
        Collections.reverse(all);
        int[] target = {tx, ty, tz};
        if (all.size() > 1) {
            all.set(all.size() - 1, target);
        } else {
            all.add(target);
        }
        List<int[]> out = new ArrayList<>();
        out.add(all.get(0));
        int at = 0;
        while (at < all.size() - 1) {
            int next = at + 1;
            for (int far = Math.min(all.size() - 1, at + 12); far > at + 1; far--) {
                if (straight(all.get(at), all.get(far))) {
                    next = far;
                    break;
                }
            }
            out.add(all.get(next));
            at = next;
        }
        return out;
    }

    private boolean straight(int[] a, int[] b) {
        int steps = (int) Math.ceil(Math.hypot(b[0] - a[0], b[2] - a[2]) / STEP);
        int y = a[1];
        for (int i = 1; i < steps; i++) {
            y = ground.floor(a[0] + Math.round((b[0] - a[0]) * i / (float) steps),
                    a[2] + Math.round((b[2] - a[2]) * i / (float) steps), y);
            if (y == NO) {
                return false;
            }
        }
        return Math.abs(y - b[1]) <= 3;
    }

    private double far(int x, int z) {
        return Math.hypot(tx - x, tz - z);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }
}
