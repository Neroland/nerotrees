package za.co.neroland.nerotrees.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A machine: a solid block whose front faces whoever placed it, with one lamp or switch in its state. */
public abstract class MachineBlock extends HorizontalDirectionalBlock {

    /** {@code lamp} is this machine's one on/off property; it starts off. */
    protected MachineBlock(BlockBehaviour.Properties properties, BooleanProperty lamp) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(lamp, false));
    }

    //? if >=1.20.3 <26.3 {
    /*// Between 1.20.3 and 26.2 every block has a codec; nothing reads this one.
    @Override
    protected com.mojang.serialization.MapCodec<? extends MachineBlock> codec() {
        return com.mojang.serialization.MapCodec.unit(this);
    }
    *///?}

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }
}
