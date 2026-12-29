package za.co.neroland.nerotrees.species;

import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrees.grow.Habit;
import za.co.neroland.nerotrees.grow.Paint;
import za.co.neroland.nerotrees.grow.Shape;

/** Reads a species file. The server and the client read the same text, so both grow the same trees. */
public final class SpeciesParser {

    /** No species file is longer than this. */
    public static final int LONGEST = 8192;

    private SpeciesParser() {
    }

    /** @throws JsonParseException when anything in it is missing or not understood */
    public static Species parse(Identifier id, String text) {
        if (text.length() > LONGEST) {
            throw new JsonParseException("longer than " + LONGEST + " characters");
        }
        try {
            JsonObject json = JsonParser.parseString(text).getAsJsonObject();
            JsonObject body = json.getAsJsonObject("shape");
            if (body == null) {
                throw new JsonParseException("no shape");
            }
            Habit habit = Habit.byId(string(body, "habit", null));
            Paint paint = Paint.byId(string(body, "paint", null));
            Shape shape = new Shape(habit, body.get("height").getAsInt(), body.get("spread").getAsInt(),
                    body.get("trunk").getAsFloat(), body.get("limbs").getAsInt(), body.get("cloud").getAsFloat(),
                    body.get("bare").getAsFloat(), body.get("bend").getAsFloat(), body.get("roots").getAsInt(), paint,
                    body.get("tones").getAsInt());
            JsonObject blocks = json.has("blocks") ? json.getAsJsonObject("blocks") : new JsonObject();
            return new Species(id, shape, colour(string(json, "sap", "#FFB36B")),
                    colour(string(json, "bark", "#6E4B36")),
                    id(string(json, "job", id.toString())), id(string(json, "gift", id + "_gift")),
                    json.has("walks") && json.get("walks").getAsBoolean(),
                    new Species.Blocks(block(blocks, id, "log"), block(blocks, id, "wood"),
                            block(blocks, id, "leaves"), block(blocks, id, "strand"), block(blocks, id, "heart")));
        } catch (JsonParseException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new JsonParseException("not a species: " + e.getMessage(), e);
        }
    }

    private static Identifier block(JsonObject blocks, Identifier species, String part) {
        return id(string(blocks, part, species + "_" + part));
    }

    private static String string(JsonObject json, String key, String otherwise) {
        JsonElement value = json.get(key);
        if (value == null) {
            if (otherwise == null) {
                throw new JsonParseException("no " + key);
            }
            return otherwise;
        }
        return value.getAsString();
    }

    private static Identifier id(String text) {
        Identifier id = Identifier.tryParse(text.toLowerCase(Locale.ROOT));
        if (id == null) {
            throw new JsonParseException("not an id: " + text);
        }
        return id;
    }

    private static int colour(String text) {
        if (!text.matches("#[0-9A-Fa-f]{6}")) {
            throw new JsonParseException("not a colour: " + text);
        }
        return Integer.parseInt(text.substring(1), 16);
    }
}
