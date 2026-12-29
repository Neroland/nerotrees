package za.co.neroland.nerotrees.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One block of a strand that hangs from the leaves. You walk through it. */
public class StrandBlock extends LivingBlock {

    /** Whether it is the lowest one. */
    public static final BooleanProperty END = BooleanProperty.create("end");
    private static final VoxelShape HANGING = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape LOWEST = Block.box(4, 3, 4, 12, 16, 12);

    public StrandBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(END, true));
    }

    @Override
    public boolean wooden() {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(END);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(END) ? LOWEST : HANGING;
    }
}
