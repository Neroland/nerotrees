package za.co.neroland.nerotrees.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.forest.Forests;
import za.co.neroland.nerotrees.forest.GroveHandles;
import za.co.neroland.nerotrees.heart.Mood;

/** The companion app gets a player's own groves and not a word more. */
class TreeLinkTest {

    private final Forests forest = new Forests();
    private final TreeLinkSnapshots link = new TreeLinkSnapshots(forest);

    @Test
    void ownersSeeTheirOwnGroves() {
        forest.groves.add(Forests.grove(8, Forests.STRANGER, Mood.WOUNDED));
        JsonObject out = link.snapshot(Forests.OWNER, "groves", Map.of());
        assertEquals(1, out.get("count").getAsInt());
        JsonObject row = out.getAsJsonArray("groves").get(0).getAsJsonObject();
        assertEquals(Set.of("grove", "open", "tree_count", "ripe", "hurt", "trees"), row.keySet());
        assertEquals(GroveHandles.of(7), row.get("grove").getAsString());
        assertEquals(6, row.get("ripe").getAsInt());
        JsonObject tree = row.getAsJsonArray("trees").get(0).getAsJsonObject();
        assertEquals(Set.of("species", "stage", "mood", "ripe", "unripe"), tree.keySet());
        assertEquals("content", tree.get("mood").getAsString());
    }

    @Test
    void neverAPlaceOrAPlayer() {
        String text = link.snapshot(Forests.OWNER, "groves", Map.of()).toString()
                .replace(GroveHandles.of(7), "handle"); // a handle is random and may hold any digits
        assertFalse(text.contains(Forests.OWNER.toString()));
        assertFalse(text.contains("overworld"));
        assertFalse(text.contains("64"));
        assertEquals(Set.of("grove", "count"), TreeLinkEvents.payload(7, 1).keySet());
    }

    @Test
    void oneGroveOrNothing() {
        assertEquals(1, link.snapshot(Forests.OWNER, "groves", Map.of("grove", GroveHandles.of(7))).get("count").getAsInt());
        assertEquals(0, link.snapshot(Forests.OWNER, "groves", Map.of("grove", "000000000000")).get("count").getAsInt());
        assertEquals(0, link.snapshot(Forests.STRANGER, "groves", null).get("count").getAsInt());
        assertTrue(link.snapshot(Forests.OWNER, "nothing", Map.of()).keySet().isEmpty());
        forest.link = false;
        assertTrue(link.snapshot(Forests.OWNER, "groves", Map.of()).keySet().isEmpty());
    }
}
