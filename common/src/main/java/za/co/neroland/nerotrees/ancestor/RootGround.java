package za.co.neroland.nerotrees.ancestor;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.registry.ModTags;

/** What the roots of an Ancestor may go through. Whatever it does not know, it leaves alone. */
final class RootGround {

    /** So far the roots keep away from anything that somebody may have built. */
    private static final int KEEPS_OFF = 3;

    private RootGround() {
    }

    /** @param room whether it makes way for a room, and not only for a wall */
    static boolean passes(BlockState state, boolean room) {
        if (state.isAir()) {
            return true;
        }
        if (state.hasBlockEntity() || state.is(ModTags.LIVING)) {
            return false;
        }
        return state.canBeReplaced() || state.is(ModTags.ANCESTOR_PASSES) || state.is(ModTags.MAKES_WAY)
                || room && state.is(ModTags.ANCESTOR_KEEPS);
    }

    /** Neither nature nor a tree has put it there. */
    private static boolean built(BlockState state) {
        return !state.isAir() && !passes(state, true) && !state.is(ModTags.LIVING) && !state.is(ModTags.ANCESTOR)
                && !state.is(ModTags.GIFTS) && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)
                && !state.is(Blocks.BEDROCK);
    }

    /** Whether there is something near that somebody may have built. */
    static boolean nearBuilt(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        // Underground most of it is the same stone: ask once.
        BlockState fine = Blocks.AIR.defaultBlockState();
        for (int y = -KEEPS_OFF; y <= KEEPS_OFF; y++) {
            for (int x = -KEEPS_OFF; x <= KEEPS_OFF; x++) {
                for (int z = -KEEPS_OFF; z <= KEEPS_OFF; z++) {
                    BlockState state = level.getBlockState(at.setWithOffset(pos, x, y, z));
                    if (state != fine) {
                        if (built(state)) {
                            return true;
                        }
                        fine = state;
                    }
                }
            }
        }
        return false;
    }

    /** Whether it holds water, lava, sand and people out. */
    static boolean holds(BlockState state) {
        return state.isSolid() && !(state.getBlock() instanceof FallingBlock);
    }
}
