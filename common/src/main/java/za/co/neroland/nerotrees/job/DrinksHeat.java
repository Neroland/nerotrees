package za.co.neroland.nerotrees.job;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.EnergyLookup;
import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/**
 * Emberpalm: stands beside lava, magma, a camp fire or a furnace that burns and needs no water there; its nuts ripen half
 * as fast again. It drinks fires that nobody meant to keep, and gives the heat to machines beside its trunk as energy.
 */
final class DrinksHeat implements Job {

    private static final String KEY = "heat";
    private static final int REACH = 5;
    /** How far from its Heart a machine still counts as beside the trunk. */
    private static final int BESIDE = 2;
    private static final int THOUGHT = 100;
    private static final float FASTER = 1.5F;

    @Override
    public void thinks(ServerLevel level, HeartBlockEntity tree) {
        look(level, tree);
        Around.some(level, tree, 8, 4, 48, pos -> Around.douse(level, tree, pos));
        if (waters(tree)) {
            power(level, tree, energy(NeroTreesConfig.emberpalmEnergy(), tree.data().stage == Stage.ELDER));
        }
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

    /** What one thought is worth. */
    static long energy(int perTick, boolean elder) {
        return (long) perTick * THOUGHT * (elder ? 2 : 1);
    }

    /** Fills the machines and batteries beside its trunk, one after the other. Returns how much they took. */
    static long power(ServerLevel level, HeartBlockEntity tree, long energy) {
        BlockPos heart = tree.getBlockPos();
        long left = energy;
        for (BlockPos pos : BlockPos.betweenClosed(heart.offset(-BESIDE, -1, -BESIDE), heart.offset(BESIDE, 2, BESIDE))) {
            if (left <= 0) {
                break;
            }
            if (level.isLoaded(pos) && level.getBlockState(pos).hasBlockEntity() && !pos.equals(heart)) {
                NeroEnergyStorage storage = EnergyLookup.INSTANCE.find(level, pos.immutable(), null);
                if (storage != null && storage.canReceive()) {
                    left -= storage.insert(left, false);
                }
            }
        }
        return energy - left;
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
