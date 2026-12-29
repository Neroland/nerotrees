package za.co.neroland.nerotrees.job;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/**
 * Emberpalm: stands beside lava, magma, a camp fire or a furnace that burns and needs no water there; its nuts ripen half
 * as fast again. It drinks fires that nobody meant to keep.
 */
final class DrinksHeat implements Job {

    private static final String KEY = "heat";
    private static final int REACH = 5;
    private static final float FASTER = 1.5F;

    @Override
    public void thinks(ServerLevel level, HeartBlockEntity tree) {
        look(level, tree);
        Around.some(level, tree, 8, 4, 48, pos -> Around.douse(level, tree, pos));
    }

    @Override
    public void ends(ServerLevel level, HeartBlockEntity tree) {
        if (!tree.isRemoved()) {
            look(level, tree);
        }
    }

    /** About once a minute. */
    private static void look(ServerLevel level, HeartBlockEntity tree) {
        if (!tree.data().more.contains(KEY) || level.getRandom().nextInt(12) == 0) {
            tree.data().more.putInt(KEY, Around.any(level, tree, REACH, DrinksHeat::hot) ? 1 : 0);
            tree.changed();
        }
    }

    private static boolean hot(BlockPos pos, BlockState state) {
        return state.getFluidState().is(FluidTags.LAVA) || state.is(Blocks.MAGMA_BLOCK)
                || state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT)
                        && state.getLightEmission() >= 10;
    }

    @Override
    public boolean waters(HeartBlockEntity tree) {
        return Tags.number(tree.data().more, KEY, 0) != 0;
    }

    @Override
    public float gifts(HeartBlockEntity tree) {
        return waters(tree) ? FASTER : 1;
    }
}
