package za.co.neroland.nerotrees.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.testkit.Resources;

/** Nothing breaks without the other Neroland mods: what their data files name is ours, Core's, Minecraft's or optional. */
class OptionalDataTest {

    private static final Set<String> ALWAYS = Set.of("nerotrees", "nerolandcore", "neroland", "minecraft");
    private static final Path ALL = Resources.data().getParent();

    @Test
    void tagsNameOnlyWhatIsAlwaysThere() {
        int tags = 0;
        for (Path file : Resources.jsonFiles(ALL)) {
            if (!ALL.relativize(file).toString().replace('\\', '/').matches("[^/]+/tags/.*")) {
                continue;
            }
            tags++;
            JsonObject tag = Resources.object(file);
            assertTrue(!tag.has("replace") || !tag.get("replace").getAsBoolean(), file + " replaces a tag");
            for (JsonElement value : tag.getAsJsonArray("values")) {
                if (value.isJsonPrimitive()) {
                    known(value.getAsString().replace("#", ""), file);
                } else {
                    JsonObject entry = value.getAsJsonObject();
                    if (entry.has("required") && !entry.get("required").getAsBoolean()) {
                        continue;
                    }
                    known(entry.get("id").getAsString().replace("#", ""), file);
                }
            }
        }
        assertTrue(tags > 20);
    }

    @Test
    void recipesOfOtherModsAskForThatModOnEveryLoader() {
        for (Path file : Resources.jsonFiles(Resources.data().resolve("recipe"))) {
            JsonObject recipe = Resources.object(file);
            String type = recipe.get("type").getAsString();
            String mod = type.substring(0, type.indexOf(':'));
            if (ALWAYS.contains(mod)) {
                continue;
            }
            for (String key : List.of("conditions", "forge:condition", "neoforge:conditions", "fabric:load_conditions")) {
                assertTrue(recipe.has(key) && recipe.get(key).toString().contains("\"" + mod + "\""), file + ": " + key);
            }
        }
    }

    @Test
    void mealsAreMadeOfWhatIsAlwaysThere() {
        for (Path file : files("neroagriculture/meals")) {
            JsonObject meal = Resources.object(file);
            item(meal.get("result").getAsString(), file);
            meal.getAsJsonArray("ingredients").forEach(one -> {
                JsonObject ingredient = one.getAsJsonObject();
                item((ingredient.has("item") ? ingredient.get("item") : ingredient.get("tag")).getAsString(), file);
            });
        }
    }

    @Test
    void contractsAskForThingsOfOurs() {
        for (Path file : files("nerofactions/contracts")) {
            JsonObject contract = Resources.object(file);
            assertTrue(contract.get("faction").getAsString().startsWith("nerofactions:"), file.toString());
            item(contract.get("target").getAsString().replace("#", ""), file);
        }
    }

    @Test
    void pricesNameOnlyWhatIsAlwaysThere() {
        for (Path file : files("neroeconomy/commodities")) {
            ids(Resources.object(file), file);
        }
    }

    @Test
    void storiesLeadForwardAndHaveTheirTexts() {
        JsonObject lang = Resources.lang();
        Set<String> played = new HashSet<>();
        for (Path file : files("neroevents/chains")) {
            JsonObject chain = Resources.object(file);
            texts(chain, lang, file);
            JsonArray steps = chain.getAsJsonArray("steps");
            Set<String> passed = new HashSet<>();
            Set<String> led = new HashSet<>();
            for (int i = 0; i < steps.size(); i++) {
                JsonObject step = steps.get(i).getAsJsonObject();
                String id = step.get("id").getAsString();
                assertTrue(i == 0 || led.contains(id), file + ": nothing leads to " + id);
                passed.add(id);
                for (JsonElement event : step.getAsJsonArray("events")) {
                    String path = event.getAsString().replace("nerotrees:", "");
                    played.add(path);
                    assertTrue(Files.exists(Resources.data().resolve("neroevents/events/" + path + ".json")), path);
                }
                if (step.has("branches")) {
                    for (JsonElement branch : step.getAsJsonArray("branches")) {
                        if (branch.getAsJsonObject().has("next")) {
                            String next = branch.getAsJsonObject().get("next").getAsString();
                            assertTrue(!passed.contains(next), file + " leads back to " + next);
                            led.add(next);
                        }
                    }
                }
            }
        }
        Path events = Resources.data().resolve("neroevents/events");
        Set<String> written = new HashSet<>();
        for (Path file : files("neroevents/events")) {
            written.add(events.relativize(file).toString().replace('\\', '/').replace(".json", ""));
            texts(Resources.object(file), lang, file);
            tables(Resources.object(file), file);
        }
        assertEquals(written, played);
    }

    private static List<Path> files(String dir) {
        List<Path> files = Resources.jsonFiles(Resources.data().resolve(dir));
        assertTrue(!files.isEmpty(), dir + " is empty");
        return files;
    }

    private static void known(String id, Path file) {
        assertTrue(ALWAYS.contains(id.contains(":") ? id.substring(0, id.indexOf(':')) : "minecraft"),
                file + " needs " + id);
    }

    private static void item(String id, Path file) {
        known(id, file);
        if (id.startsWith("nerotrees:") && !Files.exists(Resources.data().resolve("tags/item/" + id.substring(10) + ".json"))) {
            assertTrue(Resources.lang().has("item.nerotrees." + id.substring(10))
                    || Resources.lang().has("block.nerotrees." + id.substring(10)), file + ": there is no " + id);
        }
    }

    /** Every string that looks like an id. */
    private static void ids(JsonElement json, Path file) {
        if (json.isJsonObject()) {
            json.getAsJsonObject().entrySet().forEach(e -> {
                if (e.getKey().contains(":")) {
                    item(e.getKey().replace("#", ""), file);
                }
                ids(e.getValue(), file);
            });
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(e -> ids(e, file));
        } else if (json.isJsonPrimitive() && json.getAsString().matches("#?[a-z_]+:[a-z_/]+")) {
            item(json.getAsString().replace("#", ""), file);
        }
    }

    private static void texts(JsonElement json, JsonObject lang, Path file) {
        if (json.isJsonObject()) {
            json.getAsJsonObject().entrySet().forEach(e -> texts(e.getValue(), lang, file));
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(e -> texts(e, lang, file));
        } else if (json.isJsonPrimitive() && json.getAsString().matches("[a-z_]+\\.nerotrees\\..*")) {
            assertTrue(lang.has(json.getAsString()), file + ": no text " + json.getAsString());
        }
    }

    /** Loot tables of ours exist in both formats. */
    private static void tables(JsonElement json, Path file) {
        if (json.isJsonObject()) {
            json.getAsJsonObject().entrySet().forEach(e -> tables(e.getValue(), file));
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(e -> tables(e, file));
        } else if (json.isJsonPrimitive() && json.getAsString().startsWith("nerotrees:events/")) {
            String table = "loot_table/" + json.getAsString().substring(10) + ".json";
            assertTrue(Files.exists(Resources.data().resolve(table)), file + ": no " + table);
            assertTrue(Files.exists(Resources.data().resolve("../../../resources-26.3/data/nerotrees").resolve(table)),
                    file + ": no newer " + table);
        }
    }
}
