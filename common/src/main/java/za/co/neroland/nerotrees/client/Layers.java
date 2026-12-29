package za.co.neroland.nerotrees.client;

// From 26.1 the game sees by itself which blocks have holes; before it, somebody has to say so, or leaves and strands are
// drawn with black between them. All our blocks go to the layer for holes, which draws full blocks the same.
//? if <26.1 {
/*import java.util.function.BiConsumer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

import za.co.neroland.nerotrees.NeroTreesCommon;

public final class Layers {

    private Layers() {
    }
*///?}

    //? if >=1.21.6 <26.1 {
    /*public static void register(BiConsumer<Block, net.minecraft.client.renderer.chunk.ChunkSectionLayer> to) {
        each(block -> to.accept(block, net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT));
    }
    *///?} else if <1.21.6 {
    /*public static void register(BiConsumer<Block, net.minecraft.client.renderer.RenderType> to) {
        each(block -> to.accept(block, net.minecraft.client.renderer.RenderType.cutoutMipped()));
    }
    *///?}

    //? if <26.1 {
    /*private static void each(java.util.function.Consumer<Block> to) {
        for (Block block : BuiltInRegistries.BLOCK) {
            if (BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(NeroTreesCommon.MOD_ID)) {
                to.accept(block);
            }
        }
    }
}
*///?}
