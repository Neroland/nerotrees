package za.co.neroland.nerotrees.gift;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** The pod in which a Veinroot puts the ore it drank. What is in it lies in its block entity, and nowhere else. */
public class GeodePodBlock extends ToneBlock implements EntityBlock {

    public GeodePodBlock(BlockBehaviour.Properties properties, Identifier gives, int wide, int high) {
        super(properties, gives, wide, high);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GeodePodBlockEntity(pos, state);
    }

    @Override
    public ItemStack content(ServerLevel level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof GeodePodBlockEntity pod ? pod.content().copy() : ItemStack.EMPTY;
    }

    @Override
    public ItemStack take(ServerLevel level, BlockPos pos, BlockState state) {
        ItemStack out = level.getBlockEntity(pos) instanceof GeodePodBlockEntity pod ? pod.take() : ItemStack.EMPTY;
        super.take(level, pos, state);
        return out;
    }

    /** Fills an empty pod. */
    public static boolean fill(ServerLevel level, BlockPos pos, ItemStack stack, int tone) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof GeodePodBlock) || state.getValue(RIPE)
                || !(level.getBlockEntity(pos) instanceof GeodePodBlockEntity pod) || !pod.content().isEmpty()) {
            return false;
        }
        pod.fill(stack);
        level.setBlock(pos, state.setValue(RIPE, true).setValue(TONE, tone), Block.UPDATE_CLIENTS);
        return true;
    }

    // From 1.21.5 the block entity itself is told that its block is going.
    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState newState,
            boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof GeodePodBlockEntity pod) {
            Block.popResource(server, pos, pod.take());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}
}
