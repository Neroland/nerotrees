package za.co.neroland.nerotrees.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import za.co.neroland.nerotrees.grow.Shape;

/** Living leaves. They never decay by themselves: their tree looks after them. */
public class LivingLeavesBlock extends LivingBlock {

    /** Which of its species' colours it has. */
    public static final IntegerProperty TONE = IntegerProperty.create("tone", 0, Shape.MOST_TONES - 1);

    public LivingLeavesBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(TONE, 0));
    }

    @Override
    public boolean wooden() {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TONE);
    }
}
