package za.co.neroland.nerotrees.registry.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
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

import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.LivingLeavesBlock;
import za.co.neroland.nerotrees.gift.GeodePodBlock;
import za.co.neroland.nerotrees.gift.GeodePodBlockEntity;
import za.co.neroland.nerotrees.gift.GiftBlock;
import za.co.neroland.nerotrees.gift.ToneBlock;
import za.co.neroland.nerotrees.graft.GraftItem;
import za.co.neroland.nerotrees.hollow.RootHollowBlock;
import za.co.neroland.nerotrees.hollow.RootHollowBlockEntity;
import za.co.neroland.nerotrees.item.GiftItem;
import za.co.neroland.nerotrees.item.TreeBlockItem;
import za.co.neroland.nerotrees.ore.VeinRootBlock;
import za.co.neroland.nerotrees.registry.ModRegistries;

/** What trees bear and what belongs to it. The same names as in {@code tools/content/food.py} and {@code ties.py}. */
public final class GiftContent {

    /** A Larder Tree that stands on Luna is one of these. No seed gives it. */
    public static final String MOONWHEEL = "moonwheel";

    private static final Map<String, RegistryEntry<Block>> GIFTS = new LinkedHashMap<>();
    private static final List<RegistryEntry<Item>> GRAFTS = new ArrayList<>();

    static {
        gift("heartsap_bead", 6, 7);
        gift("geode_pod", 8, 8);
        gift("applebread", 7, 7);
        gift("honeycomb_pod", 7, 10);
        gift("sun_melon", 8, 8);
        gift("night_plum", 6, 7);
        gift("moon_cheese", 8, 5);
        gift("lantern_bud", 6, 8);
        gift("amber_bead", 5, 6);
        gift("burr", 7, 7);
        gift("thorn", 4, 10);
        gift("air_pod", 8, 8);
        gift("ember_nut", 6, 7);
        gift("frost_cone", 5, 11);
        gift("void_fruit", 7, 9);
        gift("crystal_chime", 4, 12);
        item("applebread", p -> GiftItem.food(p, 5, 0.6F));
        item("honeycomb_pod", p -> GiftItem.antidote(p, 3, 0.4F));
        item("sun_melon", p -> GiftItem.food(p, 2, 0.6F));
        item("night_plum", p -> GiftItem.food(p, 2, 0.4F, MobEffects.NIGHT_VISION, 20));
        item("moon_cheese", p -> GiftItem.food(p, 6, 0.6F));
        item("lantern_bud", p -> p);
        item("amber_bead", p -> p);
        item("burr", p -> p);
        item("thorn", p -> p);
        item("air_pod", p -> GiftItem.food(p, 1, 0.1F, MobEffects.WATER_BREATHING, 30));
        item("ember_nut", GiftContent::fuel);
        item("frost_cone", p -> p);
        item("void_fruit", p -> GiftItem.food(p, 2, 0.4F, MobEffects.SLOW_FALLING, 30));
        item("crystal_chime", p -> p);
        item("grove_platter", p -> GiftItem.food(p, 11, 0.7F));
        item("plum_tart", p -> GiftItem.food(p, 7, 0.6F, MobEffects.NIGHT_VISION, 60));
    }

    public static final RegistryEntry<BlockEntityType<GeodePodBlockEntity>> GEODE_POD =
            ModRegistries.blockEntity("geode_pod", GeodePodBlockEntity::new, List.of(GIFTS.get("geode_pod")));

    public static final RegistryEntry<Block> VEIN_ROOT = ModRegistries.block("vein_root",
            p -> new VeinRootBlock(SpeciesContent.wood(p).lightLevel(state -> 5)));
    public static final RegistryEntry<Block> SPENT_STONE = ModRegistries.block("spent_stone",
            p -> new Block(stone(p).mapColor(MapColor.STONE).strength(1.5F, 6).requiresCorrectToolForDrops()));
    public static final RegistryEntry<Block> ROOT_HOLLOW = ModRegistries.block("root_hollow",
            p -> new RootHollowBlock(SpeciesContent.wood(p)));
    public static final RegistryEntry<BlockEntityType<RootHollowBlockEntity>> HOLLOW =
            ModRegistries.blockEntity("root_hollow", RootHollowBlockEntity::new, List.of(ROOT_HOLLOW));

    public static final RegistryEntry<Block> MOONWHEEL_LEAVES = ModRegistries.block(MOONWHEEL + "_leaves",
            p -> new LivingLeavesBlock(SpeciesContent.green(p).strength(0.2F).lightLevel(state -> 5)
                    .isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false)));

    public static final RegistryEntry<Item> KNIFE = ModRegistries.item("grafting_knife",
            p -> new GiftItem(p.durability(64), tooltip("item", "grafting_knife")));

    static {
        blockItem("root_hollow", ROOT_HOLLOW);
        blockItem("spent_stone", SPENT_STONE);
        ModRegistries.blockItem(MOONWHEEL + "_leaves", MOONWHEEL_LEAVES::get);
        SpeciesContent.SPECIES.forEach(GiftContent::graft);
        graft(MOONWHEEL);
    }

    private GiftContent() {
    }

    public static void init() {
    }

    /** The block of a gift, by its short name. */
    public static GiftBlock gift(String id) {
        return (GiftBlock) GIFTS.get(id).get();
    }

    public static Item graftOf(Identifier species) {
        for (RegistryEntry<Item> graft : GRAFTS) {
            if (((GraftItem) graft.get()).species().equals(species)) {
                return graft.get();
            }
        }
        return null;
    }

    private static void gift(String id, int wide, int high) {
        Identifier gives = id.equals("heartsap_bead") ? Identifier.fromNamespaceAndPath("nerolandcore", "heartsap")
                : Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, id);
        GIFTS.put(id, ModRegistries.block(id, p -> {
            BlockBehaviour.Properties made = SpeciesContent.green(p).strength(0.1F).pushReaction(PushReaction.POPPED);
            return switch (id) {
                case "geode_pod" -> new GeodePodBlock(made, gives, wide, high);
                case "crystal_chime" -> new ToneBlock(made, gives, wide, high);
                default -> new GiftBlock(made, gives, wide, high);
            };
        }));
    }

    private static void item(String id, UnaryOperator<Item.Properties> more) {
        ModRegistries.item(id, p -> new GiftItem(more.apply(p), tooltip("item", id)));
    }

    private static void graft(String species) {
        GRAFTS.add(ModRegistries.item(species + "_graft", p -> new GraftItem(p, species)));
    }

    private static void blockItem(String id, RegistryEntry<Block> block) {
        ModRegistries.item(id, p -> new TreeBlockItem(block.get(), p.useBlockDescriptionPrefix(), tooltip("block", id)));
    }

    private static String tooltip(String kind, String id) {
        return kind + "." + NeroTreesCommon.MOD_ID + "." + id + ".tooltip";
    }

    /** Burns for twice as long as coal. */
    private static Item.Properties fuel(Item.Properties properties) {
        //? if >=26.3 {
        return properties.component(net.minecraft.core.component.DataComponents.COOKING_FUEL,
                new net.minecraft.world.item.component.CookingFuel(
                        new net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt.Constant(3_200),
                        net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat.fromKey(
                                net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders
                                        .COOKING_DEFAULT_SPEED_MULTIPLIER)));
        //?} else {
        /*return properties;
        *///?}
    }

    private static BlockBehaviour.Properties stone(BlockBehaviour.Properties properties) {
        //? if >=26.4 {
        return properties.sound(BlockSoundSets.STONE);
        //?} else {
        /*return properties.sound(SoundType.STONE);
        *///?}
    }
}
