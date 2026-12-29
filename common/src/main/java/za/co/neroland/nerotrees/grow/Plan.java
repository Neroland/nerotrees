package za.co.neroland.nerotrees.grow;

import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntIterator;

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
        this.cells = cells;
        this.tips = List.copyOf(tips);
        this.face = face;
        int top = 0;
        int low = 0;
        int wide = 0;
        for (IntIterator it = cells.keySet().iterator(); it.hasNext();) {
            int cell = it.nextInt();
            top = Math.max(top, Cells.y(cell));
            low = Math.min(low, Cells.y(cell));
            wide = Math.max(wide, Math.max(Math.abs(Cells.x(cell)), Math.abs(Cells.z(cell))));
        }
        this.height = top + 1;
        this.lowest = low;
        this.width = wide;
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
