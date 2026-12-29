package za.co.neroland.nerotrees.registry.content;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.HeartBlock;
import za.co.neroland.nerotrees.block.LivingLeavesBlock;
import za.co.neroland.nerotrees.block.LivingLogBlock;
import za.co.neroland.nerotrees.block.StrandBlock;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.item.TreeBlockItem;
import za.co.neroland.nerotrees.registry.ModRegistries;

/** The twelve species: log, wood, leaves, strand and Heart of each, and the seed that is the Heart's item. */
public final class SpeciesContent {

    /** The same names, in the same order, as {@code tools/species.py}. */
    public static final List<String> SPECIES = List.of("heartoak", "veinroot", "larder_tree", "lantern_willow",
            "strider_elm", "hollowheart", "thornguard", "airbloom", "emberpalm", "frostspire", "voidbloom",
            "chimewood");

    /** What one species is made of. */
    public record Set(RegistryEntry<Block> log, RegistryEntry<Block> wood, RegistryEntry<Block> leaves,
            RegistryEntry<Block> strand, RegistryEntry<Block> heart, RegistryEntry<Item> seed) {
    }

    private static final Map<String, Set> SETS = new LinkedHashMap<>();

    static {
        SPECIES.forEach(id -> SETS.put(id, register(id)));
        for (String id : SPECIES) {
            Set set = SETS.get(id);
            ModRegistries.blockItem(id + "_log", set.log()::get);
            ModRegistries.blockItem(id + "_wood", set.wood()::get);
            ModRegistries.blockItem(id + "_leaves", set.leaves()::get);
            ModRegistries.blockItem(id + "_strand", set.strand()::get);
        }
    }

    /** One type for the Hearts of all species. */
    public static final RegistryEntry<BlockEntityType<HeartBlockEntity>> HEART = ModRegistries.blockEntity("heart",
            HeartBlockEntity::new, SETS.values().stream().map(Set::heart).toList());

    private SpeciesContent() {
    }

    public static void init() {
    }

    public static Set of(String species) {
        return SETS.get(species);
    }

    public static Map<String, Set> all() {
        return SETS;
    }

    /** The species whose Heart {@code block} is. */
    public static @Nullable Identifier speciesOf(Block block) {
        for (Map.Entry<String, Set> entry : SETS.entrySet()) {
            if (entry.getValue().heart().get() == block) {
                return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, entry.getKey());
            }
        }
        return null;
    }

    private static Set register(String id) {
        int leaf = switch (id) {
            case "voidbloom" -> 5;
            case "emberpalm" -> 4;
            default -> 0;
        };
        int strand = switch (id) {
            case "lantern_willow" -> 11;
            case "chimewood" -> 4;
            case "voidbloom" -> 6;
            case "emberpalm" -> 7;
            default -> 0;
        };
        RegistryEntry<Block> log = ModRegistries.block(id + "_log", p -> new LivingLogBlock(wood(p)));
        RegistryEntry<Block> wood = ModRegistries.block(id + "_wood", p -> new LivingLogBlock(wood(p)));
        RegistryEntry<Block> leaves = ModRegistries.block(id + "_leaves", p -> new LivingLeavesBlock(
                green(p).strength(0.2F).lightLevel(state -> leaf).isSuffocating((state, level, pos) -> false)
                        .isRedstoneConductor((state, level, pos) -> false)));
        RegistryEntry<Block> strands = ModRegistries.block(id + "_strand", p -> new StrandBlock(
                green(p).strength(0.1F).noCollision().lightLevel(state -> strand)));
        RegistryEntry<Block> heart = ModRegistries.block(id + "_heart", p -> new HeartBlock(
                wood(p).lightLevel(state -> state.getValue(HeartBlock.GROWN) ? 7 : 4)
                        .pushReaction(PushReaction.IMMOVEABLE)));
        RegistryEntry<Item> seed = ModRegistries.item(id + "_seed",
                p -> new TreeBlockItem(heart.get(), p, "item." + NeroTreesCommon.MOD_ID + "." + id + "_seed.tooltip"));
        return new Set(log, wood, leaves, strands, heart, seed);
    }

    private static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        //? if >=26.4 {
        properties.sound(BlockSoundSets.WOOD);
        //?} else {
        /*properties.sound(SoundType.WOOD);
        *///?}
        return properties.mapColor(MapColor.WOOD).strength(2);
    }

    private static BlockBehaviour.Properties green(BlockBehaviour.Properties properties) {
        //? if >=26.4 {
        properties.sound(BlockSoundSets.CHERRY_LEAVES);
        //?} else {
        /*properties.sound(SoundType.CHERRY_LEAVES);
        *///?}
        return properties.mapColor(MapColor.PLANT).noOcclusion().pushReaction(PushReaction.POPPED);
    }
}
