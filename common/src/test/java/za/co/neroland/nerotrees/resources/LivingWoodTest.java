package za.co.neroland.nerotrees.resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.JsonElement;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.testkit.Resources;

/** The wood of every species is what other Neroland mods look for: hulls that mend themselves, trees to fell. */
class LivingWoodTest {

    private static final Path DATA = Resources.data().getParent();

    @Test
    void theWoodOfAllTwelveIsInTheSharedTags() {
        Set<String> living = new TreeSet<>();
        for (Path file : Resources.jsonFiles(Resources.data().resolve("nerotrees/species"))) {
            String name = file.getFileName().toString().replace(".json", "");
            if (Resources.assets().resolve("blockstates/" + name + "_log.json").toFile().exists()) {
                living.add(name);
            }
        }
        assertEquals(12, living.size(), living.toString());
        Set<String> wood = tag("neroland", "block/living_wood");
        Set<String> logs = tag("neroland", "block/living_logs");
        Set<String> items = tag("neroland", "item/living_logs");
        Set<String> vanilla = tag("minecraft", "block/logs");
        for (String name : living) {
            for (String kind : new String[] {"_log", "_wood"}) {
                String id = "nerotrees:" + name + kind;
                assertTrue(wood.contains(id), id + " does not mend a hull");
                assertTrue(logs.contains(id), id + " is no living log");
                assertTrue(items.contains(id), id + " is no living log to hold");
                assertTrue(vanilla.contains(id), id + " is no log for a forester");
            }
            assertFalse(wood.contains("nerotrees:" + name + "_heart"), "a Heart is no hull");
        }
    }

    /** What is in a tag, also by way of our own tags. */
    private static Set<String> tag(String space, String path) {
        Set<String> out = new TreeSet<>();
        for (JsonElement value : Resources.object(DATA.resolve(space + "/tags/" + path + ".json")).getAsJsonArray("values")) {
            String id = value.isJsonPrimitive() ? value.getAsString() : value.getAsJsonObject().get("id").getAsString();
            if (id.startsWith("#nerotrees:")) {
                out.addAll(tag("nerotrees", path.substring(0, path.indexOf('/') + 1) + id.substring(11)));
            } else {
                out.add(id);
            }
        }
        return out;
    }
}
