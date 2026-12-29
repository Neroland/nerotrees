package za.co.neroland.nerotrees.gift;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** A gift that takes a colour: {@link #TONE} is its number in {@link Tones}. */
public class ToneBlock extends GiftBlock {

    public static final IntegerProperty TONE = IntegerProperty.create("tone", 0, Tones.COUNT - 1);

    public ToneBlock(BlockBehaviour.Properties properties, Identifier gives, int wide, int high) {
        super(properties, gives, wide, high);
        registerDefaultState(defaultBlockState().setValue(TONE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TONE);
    }

    @Override
    public BlockState hung(int tone) {
        return defaultBlockState().setValue(TONE, tone % Tones.COUNT);
    }
}
