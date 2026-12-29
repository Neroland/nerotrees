package za.co.neroland.nerotrees.registry.content;

import net.minecraft.world.item.Item;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerotrees.grove.Rootweb;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.Moods;
import za.co.neroland.nerotrees.forest.SoilReading;
import za.co.neroland.nerotrees.item.RingSliceItem;
import za.co.neroland.nerotrees.knot.WhisperKnotBlock;
import za.co.neroland.nerotrees.registry.ModRegistries;
import za.co.neroland.nerotrees.rings.Slices;

/** What a player understands a tree with: the Ring Lens, the Ring Slice and the Whisper Knot. */
public final class RingContent {

    public static final RegistryEntry<Item> RING_LENS =
            ModRegistries.item("ring_lens", p -> new SoilReading(p.stacksTo(1)));
    public static final RegistryEntry<Item> RING_SLICE =
            ModRegistries.item("ring_slice", p -> new RingSliceItem(p.stacksTo(1)));
    public static final RegistryEntry<Block> WHISPER_KNOT = ModRegistries.block("whisper_knot",
            p -> new WhisperKnotBlock(wood(p).lightLevel(state -> state.getValue(WhisperKnotBlock.POWERED) ? 7 : 0)));

    static {
        ModRegistries.blockItem("whisper_knot", WHISPER_KNOT::get, "block.nerotrees.whisper_knot.tooltip");
    }

    private RingContent() {
    }

    public static void init() {
        Groves.listen(new Slices());
        Rootweb.onWarning((hurt, other) -> Moods.warned(other));
    }

    private static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        //? if >=26.4 {
        properties.sound(BlockSoundSets.WOOD);
        //?} else {
        /*properties.sound(SoundType.WOOD);
        *///?}
        return properties.mapColor(MapColor.WOOD).strength(0.6F).noCollision().noOcclusion()
                .pushReaction(PushReaction.POPPED);
    }
}
