package za.co.neroland.nerotrees.ore;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.gift.Tones;

/**
 * What a tree makes of an ore and in which colour, from the files in {@value #FOLDER}. An ore without a file gives twice
 * what a pickaxe gets out of it.
 */
public final class Metals {

    public static final String FOLDER = "nerotrees/metals";

    /** @param tone the number of its colour in {@link Tones} */
    public record Metal(ItemStack gives, int tone) {
    }

    private record Entry(List<String> ores, Identifier gives, int count, int tone) {
    }

    private static @Nullable ResourceManager from;
    private static List<Entry> entries = List.of();
    private static final Map<Block, Entry> KNOWN = new HashMap<>();

    private Metals() {
    }

    /** Server thread only. */
    public static Metal of(ServerLevel level, BlockPos pos, BlockState ore) {
        Entry entry = entry(level, ore);
        Item item = entry == null ? null : BuiltInRegistries.ITEM.getOptional(entry.gives).orElse(null);
        int tone = tone(level, ore);
        if (item != null && item != Items.AIR) {
            return new Metal(new ItemStack(item, entry.count), tone);
        }
        Item own = ore.getBlock().asItem();
        for (ItemStack drop : Block.getDrops(ore, level, pos, null, null, new ItemStack(Items.DIAMOND_PICKAXE))) {
            if (!drop.isEmpty() && drop.getItem() != own) {
                return new Metal(drop.copyWithCount(Math.min(drop.getMaxStackSize(), drop.getCount() * 2)), tone);
            }
        }
        // An ore that drops itself: two of them would be two new ores.
        return new Metal(new ItemStack(own), tone);
    }

    public static int tone(ServerLevel level, BlockState ore) {
        Entry entry = entry(level, ore);
        return entry != null ? entry.tone
                : Math.floorMod(BuiltInRegistries.BLOCK.getKey(ore.getBlock()).toString().hashCode(), Tones.COUNT);
    }

    private static @Nullable Entry entry(ServerLevel level, BlockState ore) {
        ResourceManager now = level.getServer().getResourceManager();
        if (from != now) {
            from = now;
            entries = load(now);
            KNOWN.clear();
        }
        Block block = ore.getBlock();
        if (!KNOWN.containsKey(block)) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            Entry found = null;
            for (Entry entry : entries) {
                for (String one : entry.ores) {
                    Identifier tag = one.startsWith("#") ? Identifier.tryParse(one.substring(1)) : null;
                    if (one.equals(id)) {
                        found = entry;
                    } else if (found == null && tag != null && ore.is(TagKey.create(Registries.BLOCK, tag))) {
                        found = entry;
                    }
                }
            }
            KNOWN.put(block, found);
        }
        return KNOWN.get(block);
    }

    private static List<Entry> load(ResourceManager manager) {
        Map<Identifier, Entry> out = new TreeMap<>();
        for (Map.Entry<Identifier, Resource> file : manager.listResources(FOLDER, id -> id.getPath().endsWith(".json"))
                .entrySet()) {
            try (BufferedReader reader = file.getValue().openAsReader()) {
                out.put(file.getKey(), parse(JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (IOException | JsonParseException | IllegalStateException | IllegalArgumentException e) {
                NeroTreesCommon.LOGGER.warn("[NeroTrees] Metal {} is left out: {}", file.getKey(), e.getMessage());
            }
        }
        return List.copyOf(out.values());
    }

    private static Entry parse(JsonObject json) {
        JsonElement ores = json.get("ores");
        Identifier gives = json.has("gives") ? Identifier.tryParse(json.get("gives").getAsString()) : null;
        if (ores == null || gives == null) {
            throw new JsonParseException("it needs ores and gives");
        }
        int count = json.has("count") ? json.get("count").getAsInt() : 2;
        String colour = json.has("colour") ? json.get("colour").getAsString() : "#FFFFFF";
        return new Entry(ores.getAsJsonArray().asList().stream().map(JsonElement::getAsString).toList(), gives,
                Math.max(1, Math.min(64, count)), Tones.nearest(Integer.parseInt(colour.replace("#", ""), 16)));
    }

    /** The server has stopped. */
    public static void forget() {
        from = null;
        entries = List.of();
        KNOWN.clear();
    }
}
