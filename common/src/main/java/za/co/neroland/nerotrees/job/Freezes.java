package za.co.neroland.nerotrees.job;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.gift.Land;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/** Frostspire: turns the still water around it into ice, puts fires out, and drinks from the ice. */
final class Freezes implements Job {

    private static final String KEY = "ice";
    private static final int REACH = 6;
    private static final int ELDER_REACH = 10;

    @Override
    public void thinks(ServerLevel level, HeartBlockEntity tree) {
        boolean elder = tree.data().stage == Stage.ELDER;
        Around.some(level, tree, elder ? ELDER_REACH : REACH, 3, 48, pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.WATER) && state.getValue(LiquidBlock.LEVEL) == 0
                    && level.getBlockState(pos.above()).isAir() && Land.may(level, tree, pos)) {
                // Real ice, not the thin kind, or a lantern beside it would melt it again and again.
                level.setBlockAndUpdate(pos, Blocks.PACKED_ICE.defaultBlockState());
                remember(tree, true);
            }
            Around.douse(level, tree, pos);
        });
        look(level, tree);
    }

    @Override
    public void ends(ServerLevel level, HeartBlockEntity tree) {
        if (!tree.isRemoved()) {
            look(level, tree);
        }
    }

    private static void look(ServerLevel level, HeartBlockEntity tree) {
        if (!tree.data().more.contains(KEY) || level.getRandom().nextInt(12) == 0) {
            remember(tree, level.getBiome(tree.getBlockPos()).value().coldEnoughToSnow(tree.getBlockPos(), level.getSeaLevel())
                    || Around.any(level, tree, 5, Freezes::cold));
        }
    }

    private static void remember(HeartBlockEntity tree, boolean ice) {
        tree.data().more.putInt(KEY, ice ? 1 : 0);
        tree.changed();
    }

    private static boolean cold(BlockPos pos, BlockState state) {
        return state.is(BlockTags.ICE) || state.is(BlockTags.SNOW);
    }

    @Override
    public boolean waters(HeartBlockEntity tree) {
        return Tags.number(tree.data().more, KEY, 0) != 0;
    }
}
