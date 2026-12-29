package za.co.neroland.nerotrees.forest;

import java.util.List;
import java.util.UUID;

/**
 * What one Grovekeeper's Stone looks after. {@code owner} only decides who may see it and is never sent, and the place is
 * for the owner's map only.
 */
public record GroveView(long id, String dimension, int x, int y, int z, boolean open, UUID owner, List<TreeView> trees) {

    public int ripe() {
        return trees.stream().mapToInt(TreeView::ripe).sum();
    }

    public int hurt() {
        return (int) trees.stream().filter(TreeView::hurt).count();
    }
}
