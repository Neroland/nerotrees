package za.co.neroland.nerotrees.registry.content;

import java.util.List;
import java.util.function.Function;

//? if >=26.3 {
import com.mojang.serialization.MapCodec;

//?}
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.ancestor.AncestorHeartEntity;
import za.co.neroland.nerotrees.ancestor.WildAncestorFeature;
import za.co.neroland.nerotrees.block.AncestorHeartBlock;
import za.co.neroland.nerotrees.block.RootDecorBlock;
import za.co.neroland.nerotrees.block.RootThings;
import za.co.neroland.nerotrees.block.SapDoorBlock;
import za.co.neroland.nerotrees.block.SapVeinBlock;
import za.co.neroland.nerotrees.item.AncestorSeedItem;
import za.co.neroland.nerotrees.registry.ModRegistries;

/** What an Ancestor and the rooms in its roots are made of. */
public final class AncestorContent {

    /** Every biome of the ordinary world: the roots of a wild one go on under all of them. */
    public static final TagKey<Biome> ROOTS_REACH = TagKey.create(Registries.BIOME, id("wild_ancestor_roots"));
    public static final ResourceKey<PlacedFeature> WILD_ANCESTOR = ResourceKey.create(Registries.PLACED_FEATURE,
            id("wild_ancestor"));

    //? if >=26.3 {
    private static final RegistrationProvider<MapCodec<? extends Feature>> FEATURES =
            RegistrationProvider.get(Registries.FEATURE_TYPE, NeroTreesCommon.MOD_ID);
    //?} else {
    /*private static final RegistrationProvider<Feature<?>> FEATURES =
            RegistrationProvider.get(Registries.FEATURE, NeroTreesCommon.MOD_ID);
    *///?}

    private enum Feel { WOOD, STONE, GLASS, SOFT, GREEN, MOSS }

    public static final RegistryEntry<Block> SILVER_BARK = wood("silver_bark", p -> new RotatedPillarBlock(p), 0);
    public static final RegistryEntry<Block> SILVER_WOOD = wood("silver_wood", p -> new Block(p), 0);
    public static final RegistryEntry<Block> ROOT_WOOD = wood("root_wood", p -> new Block(p), 0);
    public static final RegistryEntry<Block> ROOT_RIB = wood("root_rib", p -> new Block(p), 0);
    public static final RegistryEntry<Block> ROOT_PATH = wood("root_path", p -> new Block(p), 5);
    public static final RegistryEntry<Block> ROOT_PATH_SLAB = wood("root_path_slab", p -> new SlabBlock(p), 0);
    public static final RegistryEntry<Block> CRACKED_WOOD = wood("cracked_wood", p -> new RootThings.Singing(p), 6);
    public static final RegistryEntry<Block> CHARRED_WOOD = wood("charred_wood", p -> new Block(p), 4);
    /** Bright moss with small lights in it. */
    public static final RegistryEntry<Block> GLOW_MOSS = block("glow_moss", Feel.MOSS,
            p -> new Block(p.strength(0.2F).lightLevel(state -> 9)));
    public static final RegistryEntry<Block> SAP_VEIN = block("sap_vein", Feel.WOOD, p -> new SapVeinBlock(
            p.strength(1.5F).lightLevel(state -> state.getValue(SapVeinBlock.BRIGHT) ? 15 : 14), ParticleTypes.WAX_ON, 12));
    public static final RegistryEntry<Block> SCAR_VEIN = block("scar_vein", Feel.WOOD, p -> new SapVeinBlock(
            p.strength(1.5F).lightLevel(state -> state.getValue(SapVeinBlock.BRIGHT) ? 15 : 12),
            ParticleTypes.ELECTRIC_SPARK, 5));
    /** Tough, but not for ever: whoever has no gift can still cut their way with some patience. */
    public static final RegistryEntry<Block> SAP_DOOR = block("sap_door", Feel.WOOD, p -> new SapDoorBlock(
            p.strength(12, 12).lightLevel(state -> state.getValue(SapDoorBlock.OPEN) ? 0 : 9).noOcclusion().randomTicks()
                    .pushReaction(PushReaction.IMMOVEABLE)));
    public static final RegistryEntry<Block> AMBER = block("amber", Feel.GLASS, p -> new Block(
            p.strength(0.8F).lightLevel(state -> 6)));
    public static final RegistryEntry<Block> AMBER_LAMP = block("amber_lamp", Feel.GLASS, p -> new Block(
            p.strength(0.8F).lightLevel(state -> 15)));
    public static final RegistryEntry<Block> AMBER_SCENE = block("amber_scene", Feel.GLASS, p -> new RootThings.Scene(
            p.strength(0.8F).lightLevel(state -> 12)));
    public static final RegistryEntry<Block> GEODE_STONE = block("geode_stone", Feel.STONE, p -> new RootDecorBlock.Geode(
            p.strength(1.5F, 6).requiresCorrectToolForDrops()));
    public static final RegistryEntry<Block> CRYSTAL_CLUSTER = block("crystal_cluster", Feel.GLASS,
            p -> new RootDecorBlock.Crystal(p.strength(0.5F).lightLevel(state -> 9).noOcclusion().noCollision()
                    .pushReaction(PushReaction.POPPED)));
    public static final RegistryEntry<Block> GLOW_STRAND = block("glow_strand", Feel.GREEN,
            p -> new RootDecorBlock.Strand(p.strength(0.1F).lightLevel(state -> state.getValue(RootDecorBlock.END) ? 11 : 6)
                    .noOcclusion().noCollision().pushReaction(PushReaction.POPPED)));
    public static final RegistryEntry<Block> GLOW_CAP = block("glow_cap", Feel.SOFT, p -> new RootDecorBlock.Cap(
            p.strength(0.1F).lightLevel(state -> 10).noOcclusion().noCollision().pushReaction(PushReaction.POPPED)));
    public static final RegistryEntry<Block> GLOW_FERN = block("glow_fern", Feel.MOSS, p -> new RootDecorBlock.Cap(
            p.strength(0.1F).lightLevel(state -> 7).noOcclusion().noCollision().pushReaction(PushReaction.POPPED)));
    public static final RegistryEntry<Block> SAP_KNOT = block("sap_knot", Feel.WOOD, p -> new RootThings.Knot(
            p.strength(2.5F).lightLevel(state -> state.getValue(RootThings.Knot.FULL) ? 12 : 0)
                    .pushReaction(PushReaction.IMMOVEABLE)));
    /** Nobody takes the Heart itself with them. */
    public static final RegistryEntry<Block> ANCESTOR_HEART = block("ancestor_heart", Feel.SOFT,
            p -> new AncestorHeartBlock(p.strength(-1, 3_600_000).lightLevel(
                    state -> state.getValue(AncestorHeartBlock.AWAKE) ? 15 : 9).pushReaction(PushReaction.IMMOVEABLE)
                    .isValidSpawn((state, level, pos, type) -> false)));

    public static final RegistryEntry<BlockEntityType<AncestorHeartEntity>> HEART_ENTITY =
            ModRegistries.blockEntity("ancestor_heart", AncestorHeartEntity::new, List.of(ANCESTOR_HEART));

    public static final RegistryEntry<Item> ANCESTOR_SEED = ModRegistries.item("ancestor_seed",
            p -> new AncestorSeedItem(p.stacksTo(1).rarity(Rarity.EPIC)));

    static {
        for (RegistryEntry<Block> block : List.of(SILVER_BARK, SILVER_WOOD, ROOT_WOOD, ROOT_RIB, ROOT_PATH, ROOT_PATH_SLAB,
                CRACKED_WOOD, CHARRED_WOOD, GLOW_MOSS, SAP_VEIN, SCAR_VEIN, AMBER, AMBER_LAMP, AMBER_SCENE, GEODE_STONE,
                CRYSTAL_CLUSTER, GLOW_STRAND, GLOW_CAP, GLOW_FERN, SAP_KNOT, SAP_DOOR, ANCESTOR_HEART)) {
            ModRegistries.blockItem(block.id().getPath(), block::get);
        }
    }

    private AncestorContent() {
    }

    public static void init() {
        //? if >=26.3 {
        FEATURES.register("wild_ancestor", key -> WildAncestorFeature.CODEC);
        //?} else {
        /*FEATURES.register("wild_ancestor", key -> new WildAncestorFeature());
        *///?}
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path);
    }

    private static RegistryEntry<Block> wood(String id, Function<BlockBehaviour.Properties, Block> make, int light) {
        return block(id, Feel.WOOD, p -> make.apply(p.strength(2, 3).lightLevel(state -> light)));
    }

    private static RegistryEntry<Block> block(String id, Feel feel, Function<BlockBehaviour.Properties, Block> make) {
        return ModRegistries.block(id, properties -> {
            //? if >=26.4 {
            properties.sound(switch (feel) {
                case WOOD -> BlockSoundSets.WOOD;
                case STONE -> BlockSoundSets.AMETHYST_BLOCK;
                case GLASS -> BlockSoundSets.AMETHYST_CLUSTER;
                case SOFT -> BlockSoundSets.SHROOMLIGHT;
                case GREEN -> BlockSoundSets.CAVE_VINES;
                case MOSS -> BlockSoundSets.MOSS;
            });
            //?} else {
            /*properties.sound(switch (feel) {
                case WOOD -> SoundType.WOOD;
                case STONE -> SoundType.AMETHYST;
                case GLASS -> SoundType.AMETHYST_CLUSTER;
                case SOFT -> SoundType.SHROOMLIGHT;
                case GREEN -> SoundType.CAVE_VINES;
                case MOSS -> SoundType.MOSS;
            });
            *///?}
            return make.apply(properties.mapColor(feel == Feel.WOOD ? MapColor.WOOD : MapColor.COLOR_ORANGE));
        });
    }
}
