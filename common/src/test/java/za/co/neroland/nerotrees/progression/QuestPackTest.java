package za.co.neroland.nerotrees.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.testkit.Resources;

/** The NeroQuests pack follows the quest-pack contract: own namespace, keys not text, items and XP only. */
class QuestPackTest {

    static final String NS = "nerotrees";
    static final Set<String> OBJECTIVES = Set.of("neroquests:craft_item", "neroquests:gate_open");
    static final Set<String> REWARDS = Set.of("neroquests:xp", "neroquests:item");
    static final Pattern KEY = Pattern.compile("[a-z0-9_.]+");

    static Path pack() {
        return Resources.data().resolve("neroquests");
    }

    @Test
    void chapterListsEveryQuestOnce() {
        JsonObject chapter = Resources.object(pack().resolve("chapters/deep_roots.json"));
        assertFalse(chapter.has("allow_server_scope"));
        Set<String> listed = new HashSet<>();
        for (JsonElement e : chapter.getAsJsonArray("quests")) {
            assertTrue(listed.add(e.getAsJsonObject().get("quest").getAsString()));
        }
        List<Path> files = Resources.jsonFiles(pack().resolve("quests/deep_roots"));
        assertEquals(files.size(), listed.size());
        assertTrue(files.size() >= 12 && files.size() <= 18, "12 to 18 quests");
        for (Path f : files) {
            String id = NS + ":deep_roots/" + f.getFileName().toString().replace(".json", "");
            assertTrue(listed.contains(id), id);
        }
    }

    @Test
    void everyQuestKeepsTheContract() {
        JsonObject lang = Resources.lang();
        Set<String> gates = new HashSet<>();
        for (Path g : Resources.jsonFiles(Resources.data().resolve("neroland_gates"))) {
            gates.add(NS + ":" + Resources.data().resolve("neroland_gates").relativize(g).toString()
                    .replace('\\', '/').replace(".json", ""));
        }
        Set<String> quests = new HashSet<>();
        for (Path f : Resources.jsonFiles(pack().resolve("quests/deep_roots"))) {
            quests.add(NS + ":deep_roots/" + f.getFileName().toString().replace(".json", ""));
        }
        assertTrue(lang.has("chapter.nerotrees.deep_roots.title"));
        for (Path f : Resources.jsonFiles(pack().resolve("quests/deep_roots"))) {
            JsonObject q = Resources.object(f);
            String where = f.getFileName().toString();
            for (String k : List.of("title", "description")) {
                String key = q.get(k).getAsString();
                assertTrue(KEY.matcher(key).matches() && lang.has(key), where + " " + key);
            }
            assertEquals("player", q.get("scope").getAsString(), where);
            for (JsonElement p : q.getAsJsonArray("prerequisites")) {
                assertTrue(quests.contains(p.getAsString()), where + " prerequisite " + p);
            }
            for (JsonElement e : q.getAsJsonArray("objectives")) {
                JsonObject o = e.getAsJsonObject();
                String type = o.get("type").getAsString();
                assertTrue(OBJECTIVES.contains(type), where + " " + type);
                if (o.has("item")) {
                    assertTrue(o.get("item").getAsString().startsWith(NS + ":"), where);
                }
                if (type.equals("neroquests:gate_open")) {
                    assertTrue(gates.contains(o.get("gate").getAsString()), where + " gate");
                }
            }
            for (JsonElement e : q.getAsJsonArray("rewards")) {
                JsonObject r = e.getAsJsonObject();
                String type = r.get("type").getAsString();
                assertTrue(REWARDS.contains(type), where + " " + type);
                if (r.has("item")) {
                    assertTrue(Files.isRegularFile(Resources.assets().resolve("items/"
                            + r.get("item").getAsString().substring(NS.length() + 1) + ".json")), where + " " + r);
                }
            }
        }
    }

    @Test
    void gateFilesMatchTheMilestones() {
        Path dir = Resources.data().resolve("neroland_gates");
        for (var gate : TreeMilestones.all()) {
            Path f = dir.resolve(gate.getPath() + ".json");
            assertTrue(Files.isRegularFile(f), f.toString());
            JsonObject g = Resources.object(f);
            assertEquals("player", g.get("scope").getAsString());
            assertFalse(g.has("requires"), "a record gate has no requires");
        }
        for (String species : TreeMilestones.SPECIES) {
            assertTrue(Files.isRegularFile(Resources.data().resolve("nerotrees/species/" + species + ".json")), species);
        }
        assertEquals(TreeMilestones.all().size(), Resources.jsonFiles(dir).size());
    }

    /** What a server can switch off, or what needs another mod, holds nobody up. */
    @Test
    void nothingWaitsForAnOptionalMilestone() {
        for (Path f : Resources.jsonFiles(pack().resolve("quests/deep_roots"))) {
            JsonObject quest = Resources.object(f);
            assertFalse(quest.toString().contains("first_walk"), f.toString());
            assertFalse(quest.getAsJsonArray("prerequisites").toString().contains("first_pod"), f.toString());
            assertFalse(quest.getAsJsonArray("prerequisites").toString().contains("woken_tree"), f.toString());
        }
    }

    /** The last quest ends at an Ancestor's Heart, and it asks for no Ancestor of the player's own. */
    @Test
    void endsAtTheHeart() {
        JsonObject last = Resources.object(pack().resolve("quests/deep_roots/heart_reached.json"));
        assertEquals("nerotrees:heart_reached",
                last.getAsJsonArray("objectives").get(0).getAsJsonObject().get("gate").getAsString());
        assertFalse(last.getAsJsonArray("prerequisites").toString().contains("first_ancestor"));
    }

    @Test
    void trophiesNameShippedGatesAndKeys() {
        JsonObject lang = Resources.lang();
        Set<String> ids = new HashSet<>();
        for (Path f : Resources.jsonFiles(Resources.data().resolve("neroland_trophies"))) {
            JsonObject t = Resources.object(f);
            ids.add(NS + ":" + f.getFileName().toString().replace(".json", ""));
            assertTrue(Files.isRegularFile(Resources.assets().resolve("items/"
                    + t.get("icon").getAsString().substring(NS.length() + 1) + ".json")), f.toString());
            assertTrue(lang.has(t.get("title").getAsString()) && lang.has(t.get("description").getAsString()));
            if (t.has("trigger")) {
                String gate = t.getAsJsonObject("trigger").get("gate").getAsString();
                assertTrue(Files.isRegularFile(Resources.data().resolve("neroland_gates/"
                        + gate.substring(NS.length() + 1) + ".json")), gate);
            }
        }
        JsonObject c = Resources.object(Resources.data().resolve("neroland_trophy_collections/living_forest.json"));
        for (JsonElement m : c.getAsJsonArray("members")) {
            assertTrue(ids.contains(m.getAsString()), m.toString());
        }
        assertEquals(8, ids.size());
        assertTrue(ids.contains(c.get("trophy").getAsString()));
        assertFalse(ids.contains(NS + ":living_forest"), "a collection id differs from every trophy id");
    }
}
