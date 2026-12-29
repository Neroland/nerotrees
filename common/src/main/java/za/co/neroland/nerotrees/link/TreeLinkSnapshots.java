package za.co.neroland.nerotrees.link;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import za.co.neroland.nerolandcore.link.LinkSnapshotProvider;
import za.co.neroland.nerotrees.forest.ForestSource;
import za.co.neroland.nerotrees.forest.GroveHandles;
import za.co.neroland.nerotrees.forest.GroveView;
import za.co.neroland.nerotrees.forest.TreeView;

/** The section {@code groves}: those of the player who asks, by handle, without a place, a world or a player. */
final class TreeLinkSnapshots implements LinkSnapshotProvider {

    /** Trees in one row; the counts are of all of them. */
    static final int MOST_TREES = 64;

    private final ForestSource source;

    TreeLinkSnapshots(ForestSource source) {
        this.source = source;
    }

    @Override
    public String moduleId() {
        return TreeLinkModule.MODULE_ID;
    }

    @Override
    public int schemaVersion() {
        return TreeLinkModule.SCHEMA_VERSION;
    }

    @Override
    public List<String> sections() {
        return TreeLinkModule.SECTIONS;
    }

    @Override
    public JsonObject snapshot(UUID player, String section, Map<String, String> params) {
        JsonObject out = new JsonObject();
        if (player == null || !TreeLinkModule.SECTION_GROVES.equals(section) || !source.linkEnabled()) {
            return out;
        }
        String only = params == null ? null : params.get(TreeLinkModule.PARAM_GROVE);
        JsonArray rows = new JsonArray();
        for (GroveView grove : source.groves()) {
            if (grove.owner().equals(player) && (only == null || only.equals(GroveHandles.of(grove)))) {
                rows.add(row(grove));
            }
        }
        out.add("groves", rows);
        out.addProperty("count", rows.size());
        return out;
    }

    private static JsonObject row(GroveView grove) {
        JsonObject row = new JsonObject();
        row.addProperty("grove", GroveHandles.of(grove));
        row.addProperty("open", grove.open());
        row.addProperty("tree_count", grove.trees().size());
        row.addProperty("ripe", grove.ripe());
        row.addProperty("hurt", grove.hurt());
        JsonArray trees = new JsonArray();
        for (TreeView tree : grove.trees()) {
            if (trees.size() >= MOST_TREES) {
                break;
            }
            JsonObject one = new JsonObject();
            one.addProperty("species", tree.species());
            one.addProperty("stage", tree.stage().name().toLowerCase(Locale.ROOT));
            one.addProperty("mood", tree.mood().name().toLowerCase(Locale.ROOT));
            one.addProperty("ripe", tree.ripe());
            one.addProperty("unripe", tree.unripe());
            trees.add(one);
        }
        row.add("trees", trees);
        return row;
    }
}
