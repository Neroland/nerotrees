package za.co.neroland.nerotrees.wake;

import it.unimi.dsi.fastutil.ints.Int2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayFIFOQueue;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Stage;

/**
 * Finds out whether a log belongs to an ordinary tree, and which blocks are that tree: logs of one kind that touch, on
 * natural ground, with leaves that grew there. A house has logs too, but no such leaves. Never looks further than it has
 * to; pure Java, so the same rules can be tested without a world.
 */
public final class WakeSearch {

    public static final int NOTHING = -1;
    public static final int LOG = 0;
    /** The most logs an ordinary tree has: a large jungle tree or spruce has fewer. */
    public static final int MOST_LOGS = 320;
    private static final int MOST_LEAVES = 2_000;
    /** How far a tree reaches from the log that was asked for. */
    private static final int WIDE = 14;
    private static final int HIGH = 40;
    /** With fewer leaves than this it is a post. */
    private static final int FEWEST_LEAVES = 6;

    /** What stands at a place around the log. */
    @FunctionalInterface
    public interface Look {
        /** {@link #NOTHING}, {@link #LOG}, or for a leaf that grew there how far it is from its log, from 1. */
        int at(int x, int y, int z);
    }

    /** @param foot the lowest log. @param height from there to its highest log or leaf */
    public record Tree(int foot, int height, IntArrayList logs, IntArrayList leaves) {
    }

    private WakeSearch() {
    }

    /** Null when the log at 0, 0, 0 is not part of a tree, or of one that is too large. */
    public static @Nullable Tree find(Look look) {
        IntArrayList logs = new IntArrayList();
        Int2IntLinkedOpenHashMap seen = new Int2IntLinkedOpenHashMap();
        IntArrayFIFOQueue open = new IntArrayFIFOQueue();
        int start = Cells.at(0, 0, 0);
        open.enqueue(start);
        seen.put(start, LOG);
        int foot = start;
        while (!open.isEmpty()) {
            int cell = open.dequeueInt();
            logs.add(cell);
            if (logs.size() > MOST_LOGS) {
                return null;
            }
            if (lower(cell, foot)) {
                foot = cell;
            }
            for (int way = 0; way < 27; way++) {
                int x = Cells.x(cell) + way % 3 - 1;
                int y = Cells.y(cell) + way / 3 % 3 - 1;
                int z = Cells.z(cell) + way / 9 - 1;
                int next = Cells.at(x, y, z);
                if (inside(x, y, z) && !seen.containsKey(next) && look.at(x, y, z) == LOG) {
                    seen.put(next, LOG);
                    open.enqueue(next);
                }
            }
        }
        IntArrayList leaves = leaves(look, logs, seen);
        if (leaves.size() < FEWEST_LEAVES) {
            return null;
        }
        int top = 0;
        for (IntArrayList part : new IntArrayList[] {logs, leaves}) {
            for (int i = 0; i < part.size(); i++) {
                top = Math.max(top, Cells.y(part.getInt(i)) - Cells.y(foot));
            }
        }
        return new Tree(foot, top, logs, leaves);
    }

    /** The leaves that hang on these logs and on no other: each is as far from them as it says it is from any. */
    private static IntArrayList leaves(Look look, IntArrayList logs, Int2IntLinkedOpenHashMap seen) {
        IntArrayList out = new IntArrayList();
        IntArrayFIFOQueue open = new IntArrayFIFOQueue();
        logs.forEach(open::enqueue);
        while (!open.isEmpty() && out.size() < MOST_LEAVES) {
            int cell = open.dequeueInt();
            int far = seen.get(cell) + 1;
            for (int way = 0; way < 6; way++) {
                int step = way % 2 * 2 - 1;
                int x = Cells.x(cell) + (way < 2 ? step : 0);
                int y = Cells.y(cell) + (way / 2 == 1 ? step : 0);
                int z = Cells.z(cell) + (way > 3 ? step : 0);
                int next = Cells.at(x, y, z);
                if (inside(x, y, z) && !seen.containsKey(next) && look.at(x, y, z) == far) {
                    seen.put(next, far);
                    open.enqueue(next);
                    out.add(next);
                }
            }
        }
        return out;
    }

    private static boolean inside(int x, int y, int z) {
        return Math.abs(x) <= WIDE && Math.abs(z) <= WIDE && Math.abs(y) <= HIGH;
    }

    /** Of several lowest logs always the same one. */
    private static boolean lower(int a, int b) {
        int y = Cells.y(a) - Cells.y(b);
        int x = Cells.x(a) - Cells.x(b);
        return y < 0 || y == 0 && (x < 0 || x == 0 && Cells.z(a) < Cells.z(b));
    }

    /** How much of the way from a grown tree to an elder it has behind it: the higher, the older. */
    public static float age(int height) {
        return Stage.MATURE.day() + (Stage.ELDER.day() - Stage.MATURE.day()) * Math.max(0, Math.min(0.9F, height / 30F));
    }

    /** The logs in the column of the foot, or in the four of a thick trunk: these are the trunk. */
    public static IntOpenHashSet trunk(Tree tree) {
        IntOpenHashSet logs = new IntOpenHashSet(tree.logs());
        IntOpenHashSet out = new IntOpenHashSet();
        IntArrayList open = new IntArrayList(new int[] {tree.foot()});
        while (!open.isEmpty() && out.size() < 9) {
            int cell = open.removeInt(0);
            if (logs.contains(cell) && out.add(Cells.move(cell, 0, -Cells.y(cell), 0))) {
                for (int way = 0; way < 4; way++) {
                    open.add(Cells.move(cell, way < 2 ? way * 2 - 1 : 0, 0, way < 2 ? 0 : way * 2 - 5));
                }
            }
        }
        return out;
    }
}
