package za.co.neroland.nerotrees.move;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

/**
 * One block that moves with a tree.
 *
 * @param cell  where it is around the Heart
 * @param under what is left behind in its place
 * @param more  what a chest has in it, or anything else a block knows
 * @param load  whether somebody built it on the tree; otherwise it is the tree's own
 */
record Piece(int cell, BlockState state, BlockState under, @Nullable CompoundTag more, boolean load) {
}
