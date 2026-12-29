package za.co.neroland.nerotrees.ore;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

import za.co.neroland.nerotrees.gift.ToneBlock;

/** A root that a tree sent to a vein, in the colour of what it drinks. */
public class VeinRootBlock extends RotatedPillarBlock {

    public VeinRootBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ToneBlock.TONE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ToneBlock.TONE);
    }
}
