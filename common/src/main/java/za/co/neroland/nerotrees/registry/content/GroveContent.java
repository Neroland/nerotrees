package za.co.neroland.nerotrees.registry.content;

import java.util.List;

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
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.grove.GroveRibbon;
import za.co.neroland.nerotrees.grove.GrovekeepersStoneBlock;
import za.co.neroland.nerotrees.grove.GrovekeepersStoneBlockEntity;
import za.co.neroland.nerotrees.grove.Rootweb;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.item.TipItem;
import za.co.neroland.nerotrees.item.TreeBlockItem;
import za.co.neroland.nerotrees.platform.Services;
import za.co.neroland.nerotrees.registry.ModRegistries;
import za.co.neroland.nerotrees.tender.GroveTenderBlock;
import za.co.neroland.nerotrees.tender.GroveTenderBlockEntity;

/** What looks after a whole grove: the machine, the stone that says whose it is, and the ribbon. */
public final class GroveContent {

    public static final RegistryEntry<Block> TENDER_BLOCK = ModRegistries.block("grove_tender",
            p -> new GroveTenderBlock(metal(p).mapColor(MapColor.METAL).strength(3, 6).requiresCorrectToolForDrops()
                    .noOcclusion().lightLevel(state -> state.getValue(GroveTenderBlock.LIT) ? 7 : 0)));
    public static final RegistryEntry<Block> STONE_BLOCK = ModRegistries.block("grovekeepers_stone",
            p -> new GrovekeepersStoneBlock(stone(p).mapColor(MapColor.STONE).strength(4, 1_200)
                    .requiresCorrectToolForDrops().pushReaction(PushReaction.IMMOVEABLE)
                    .lightLevel(state -> state.getValue(GrovekeepersStoneBlock.OPEN) ? 0 : 9)));

    public static final RegistryEntry<BlockEntityType<GroveTenderBlockEntity>> TENDER =
            ModRegistries.blockEntity("grove_tender", Services.PLATFORM::groveTender, List.of(TENDER_BLOCK));
    public static final RegistryEntry<BlockEntityType<GrovekeepersStoneBlockEntity>> STONE =
            ModRegistries.blockEntity("grovekeepers_stone", GrovekeepersStoneBlockEntity::new, List.of(STONE_BLOCK));

    public static final RegistryEntry<Item> RIBBON;

    static {
        blockItem("grove_tender", TENDER_BLOCK);
        blockItem("grovekeepers_stone", STONE_BLOCK);
        RIBBON = ModRegistries.item("grove_ribbon", p -> new TipItem(p, "item.nerotrees.grove_ribbon.tooltip"));
    }

    private GroveContent() {
    }

    /** The guard listens before every other feature: whoever it refuses does nothing to a tree. */
    public static void init() {
        Groves.listen(new GroveGuard());
        Groves.breakRule(GroveGuard::breakSpeed);
        Groves.listen(new GroveRibbon());
        Groves.listen(new Rootweb());
        Groves.ticker(Rootweb::tick);
        Groves.ticker(GroveGuard::tick);
    }

    /** The server is stopping. */
    public static void forget() {
        Rootweb.forget();
        GroveGuard.forget();
    }

    private static void blockItem(String id, RegistryEntry<Block> block) {
        ModRegistries.item(id, p -> new TreeBlockItem(block.get(), p.useBlockDescriptionPrefix(),
                "block.nerotrees." + id + ".tooltip"));
    }

    private static BlockBehaviour.Properties metal(BlockBehaviour.Properties properties) {
        //? if >=26.4 {
        return properties.sound(BlockSoundSets.METAL);
        //?} else {
        /*return properties.sound(SoundType.METAL);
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
