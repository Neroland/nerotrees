package za.co.neroland.nerotrees.grow;

import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntIterator;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

/**
 * Every block of one tree at one age, in the order they grow: wood from the foot outwards, then leaves, then what hangs
 * from them. Places are {@link Cells} around the Heart, blocks are {@link Voxel}s. Never changed once made, so one plan
 * can be read from any thread.
 */
public final class Plan {

    /** The end of a limb: where its leaves are, and what a client turns when they sway. */
    public record Tip(int limb, int graft, float x, float y, float z, float size) {
    }

    /** Where the face is: in the middle of the trunk, this high, looking {@code way} (0 to 3 from north clockwise). */
    public record Face(float x, float y, float z, float radius, int way) {
    }

    private final Int2IntLinkedOpenHashMap cells;
    private final List<Tip> tips;
    private final Face face;
    private final int height;
    private final int lowest;
    private final float width;

    Plan(Int2IntLinkedOpenHashMap cells, List<Tip> tips, Face face) {
        this.cells = rooted(cells);
        this.tips = List.copyOf(tips);
        this.face = face;
        int top = 0;
        int low = 0;
        int wide = 0;
        for (IntIterator it = this.cells.keySet().iterator(); it.hasNext();) {
            int cell = it.nextInt();
            top = Math.max(top, Cells.y(cell));
            low = Math.min(low, Cells.y(cell));
            wide = Math.max(wide, Math.max(Math.abs(Cells.x(cell)), Math.abs(Cells.z(cell))));
        }
        this.height = top + 1;
        this.lowest = low;
        this.width = wide;
    }

    /** The same blocks in the same order, without those that hang on nothing that leads back to the Heart. */
    private static Int2IntLinkedOpenHashMap rooted(Int2IntLinkedOpenHashMap cells) {
        if (cells.isEmpty()) {
            return cells;
        }
        IntOpenHashSet reached = new IntOpenHashSet(cells.size());
        IntArrayList next = new IntArrayList();
        int heart = Cells.at(0, 0, 0);
        int first = cells.containsKey(heart) ? heart : cells.firstIntKey();
        reached.add(first);
        next.add(first);
        while (!next.isEmpty()) {
            int cell = next.popInt();
            for (int i = 0; i < 27; i++) {
                int beside = Cells.move(cell, i % 3 - 1, i / 9 - 1, i / 3 % 3 - 1);
                if (cells.containsKey(beside) && reached.add(beside)) {
                    next.add(beside);
                }
            }
        }
        if (reached.size() == cells.size()) {
            return cells;
        }
        Int2IntLinkedOpenHashMap out = new Int2IntLinkedOpenHashMap(reached.size());
        for (Int2IntMap.Entry entry : cells.int2IntEntrySet()) {
            if (reached.contains(entry.getIntKey())) {
                out.put(entry.getIntKey(), entry.getIntValue());
            }
        }
        out.trim();
        return out;
    }

    /** What belongs at {@code cell}, or -1. */
    public int voxel(int cell) {
        return cells.getOrDefault(cell, -1);
    }

    public boolean has(int cell) {
        return cells.containsKey(cell);
    }

    public int size() {
        return cells.size();
    }

    /** The places, in the order they grow. */
    public int[] order() {
        return cells.keySet().toIntArray();
    }

    public List<Tip> tips() {
        return tips;
    }

    public Face face() {
        return face;
    }

    /** How many blocks high it is, from the Heart up. */
    public int height() {
        return height;
    }

    public int lowest() {
        return lowest;
    }

    /** How far its widest block is from the Heart. */
    public float width() {
        return width;
    }
}
