package za.co.neroland.nerotrees.ore;

import java.util.PriorityQueue;
import java.util.function.IntUnaryOperator;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntCollection;
import it.unimi.dsi.fastutil.ints.IntIterator;
import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.grow.Cells;

/** The cheapest way for a root from where the tree has roots to a block of ore. No Minecraft in here. */
public final class RootPath {

    /** The least a block may cost. */
    public static final int CHEAPEST = 2;
    /** Blocks further out than this have no cell. */
    private static final int EDGE = 500;
    private static final int[][] WAYS = {{0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}};

    /** @param turn a fixed number for each place: of ways that are as short, a root takes one that winds */
    private record Step(int cell, int gone, int guess, int turn) {

        Step(int cell, int gone, int guess) {
            this(cell, gone, guess, (int) (Cells.chance(41, Cells.x(cell), Cells.y(cell), Cells.z(cell)) * 1000));
        }
    }

    private RootPath() {
    }

    /**
     * @param from  where the tree has roots
     * @param ore   where it wants to go
     * @param cost  what it costs to grow into a place, at least {@link #CHEAPEST}; 0 or less when it cannot
     * @param most  so many places it looks at before it gives up
     * @return the way: a root it starts from, then every place beside the last one, without the ore. Null when there is none
     */
    public static int @Nullable [] find(IntCollection from, int ore, IntUnaryOperator cost, int most) {
        PriorityQueue<Step> next = new PriorityQueue<>((a, b) -> a.guess != b.guess ? Integer.compare(a.guess, b.guess)
                : a.gone != b.gone ? Integer.compare(b.gone, a.gone)
                : a.turn != b.turn ? Integer.compare(a.turn, b.turn) : Integer.compare(a.cell, b.cell));
        Int2IntOpenHashMap gone = new Int2IntOpenHashMap();
        Int2IntOpenHashMap back = new Int2IntOpenHashMap();
        gone.defaultReturnValue(Integer.MAX_VALUE);
        for (IntIterator it = from.iterator(); it.hasNext();) {
            int cell = it.nextInt();
            gone.put(cell, 0);
            next.add(new Step(cell, 0, guess(cell, ore)));
        }
        int looked = 0;
        while (!next.isEmpty() && looked < most) {
            Step step = next.poll();
            if (step.gone > gone.get(step.cell)) {
                continue;
            }
            if (apart(step.cell, ore) == 1) {
                return way(step.cell, back);
            }
            looked++;
            for (int[] way : WAYS) {
                int x = Cells.x(step.cell) + way[0];
                int y = Cells.y(step.cell) + way[1];
                int z = Cells.z(step.cell) + way[2];
                if (Math.abs(x) > EDGE || Math.abs(y) > EDGE || Math.abs(z) > EDGE) {
                    continue;
                }
                int cell = Cells.at(x, y, z);
                int costs = gone.get(cell) == 0 || cell == ore ? 0 : cost.applyAsInt(cell);
                int all = step.gone + costs;
                if (costs > 0 && all < gone.get(cell)) {
                    gone.put(cell, all);
                    back.put(cell, step.cell);
                    next.add(new Step(cell, all, all + guess(cell, ore)));
                }
            }
        }
        return null;
    }

    private static int guess(int cell, int ore) {
        return Math.max(0, apart(cell, ore) - 1) * CHEAPEST;
    }

    private static int apart(int a, int b) {
        return Math.abs(Cells.x(a) - Cells.x(b)) + Math.abs(Cells.y(a) - Cells.y(b)) + Math.abs(Cells.z(a) - Cells.z(b));
    }

    private static int[] way(int last, Int2IntOpenHashMap back) {
        IntArrayList out = new IntArrayList();
        int cell = last;
        while (true) {
            out.add(cell);
            if (!back.containsKey(cell)) {
                break;
            }
            cell = back.get(cell);
        }
        int[] way = new int[out.size()];
        for (int i = 0; i < way.length; i++) {
            way[i] = out.getInt(way.length - 1 - i);
        }
        return way;
    }
}
