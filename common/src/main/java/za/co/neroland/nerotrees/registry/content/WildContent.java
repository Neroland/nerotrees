package za.co.neroland.nerotrees.registry.content;

//? if >=26.3 {
import com.mojang.serialization.MapCodec;

//?}
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.item.TipItem;
import za.co.neroland.nerotrees.leaves.LeafGifts;
import za.co.neroland.nerotrees.registry.ModRegistries;
import za.co.neroland.nerotrees.wild.WildTreeFeature;

/** Living trees in new chunks, and what the ordinary ones give. Fabric adds the feature to the biomes in code, NeoForge and Forge by a file. */
public final class WildContent {

    /** Every biome where some species grows by itself. */
    public static final TagKey<Biome> GROWS_WILD = TagKey.create(Registries.BIOME, id("grows_wild"));
    public static final ResourceKey<PlacedFeature> WILD_TREE = ResourceKey.create(Registries.PLACED_FEATURE,
            id("wild_tree"));

    //? if >=26.3 {
    private static final RegistrationProvider<MapCodec<? extends Feature>> FEATURES =
            RegistrationProvider.get(Registries.FEATURE_TYPE, NeroTreesCommon.MOD_ID);
    //?} else {
    /*private static final RegistrationProvider<Feature<?>> FEATURES =
            RegistrationProvider.get(Registries.FEATURE, NeroTreesCommon.MOD_ID);
    *///?}

    /** What birch leaves drop now and then; it makes paper. */
    public static final RegistryEntry<Item> PAPER_BARK = ModRegistries.item("paper_bark",
            properties -> new TipItem(properties, "item.nerotrees.paper_bark.tooltip"));

    private WildContent() {
    }

    public static void init() {
        //? if >=26.3 {
        FEATURES.register("wild_tree", key -> WildTreeFeature.CODEC);
        //?} else {
        /*FEATURES.register("wild_tree", key -> new WildTreeFeature());
        *///?}
        Groves.ticker(LeafGifts::tick);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path);
    }
}
