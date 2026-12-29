package za.co.neroland.nerotrees.job;

import java.util.function.BiPredicate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.tags.BlockTags;

import za.co.neroland.nerotrees.gift.Land;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/** Looks at the blocks near a tree without looking at all of them at once. */
final class Around {

    private Around() {
    }

    /** Whether one of the blocks within {@code reach} of its foot, four up and down, is one of those. */
    static boolean any(ServerLevel level, HeartBlockEntity tree, int reach, BiPredicate<BlockPos, BlockState> what) {
        BlockPos heart = tree.getBlockPos();
        for (BlockPos pos : BlockPos.betweenClosed(heart.offset(-reach, -4, -reach), heart.offset(reach, 4, reach))) {
            if (level.isLoaded(pos) && what.test(pos, level.getBlockState(pos))) {
                return true;
            }
        }
        return false;
    }

    /** A few places near it, picked anew every time. */
    static void some(ServerLevel level, HeartBlockEntity tree, int reach, int up, int many, java.util.function.Consumer<BlockPos> with) {
        BlockPos heart = tree.getBlockPos();
        RandomSource random = level.getRandom();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < many; i++) {
            int x = random.nextInt(2 * reach + 1) - reach;
            int z = random.nextInt(2 * reach + 1) - reach;
            if (x * x + z * z <= reach * reach) {
                pos.set(heart.getX() + x, heart.getY() + random.nextInt(2 * up + 1) - up, heart.getZ() + z);
                if (level.isLoaded(pos)) {
                    with.accept(pos);
                }
            }
        }
    }

    /** Puts a fire out, where the tree may. */
    static void douse(ServerLevel level, HeartBlockEntity tree, BlockPos pos) {
        if (level.getBlockState(pos).is(BlockTags.FIRE) && !level.getBlockState(pos.below()).is(Blocks.NETHERRACK)
                && Land.may(level, tree, pos)) {
            level.removeBlock(pos, false);
            level.gameEvent(null, GameEvent.BLOCK_DESTROY, pos);
        }
    }
}
