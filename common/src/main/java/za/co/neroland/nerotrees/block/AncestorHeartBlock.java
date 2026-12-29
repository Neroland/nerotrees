package za.co.neroland.nerotrees.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.ancestor.AncestorHeartEntity;

/** The great Heart in the lowest room: a ball of these, and the one in the middle knows whose Heart it is. */
public class AncestorHeartBlock extends Block implements EntityBlock {

    /** Whether it is the one in the middle. */
    public static final BooleanProperty CORE = BooleanProperty.create("core");
    /** Until somebody has reached it. */
    public static final BooleanProperty AWAKE = BooleanProperty.create("awake");
    /** The ball is at most this wide from its middle. */
    public static final int REACH = 4;

    public AncestorHeartBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(CORE, false).setValue(AWAKE, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CORE, AWAKE);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(CORE) ? new AncestorHeartEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() || !state.getValue(CORE) ? null : (in, pos, now, entity) -> {
            if (entity instanceof AncestorHeartEntity heart) {
                heart.tick((ServerLevel) in);
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer who) {
            for (BlockPos at : BlockPos.betweenClosed(pos.offset(-REACH, -REACH, -REACH), pos.offset(REACH, REACH, REACH))) {
                if (server.getBlockState(at).is(this) && server.getBlockEntity(at) instanceof AncestorHeartEntity heart) {
                    heart.touched(server, who);
                    break;
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(state.getValue(AWAKE) ? 3 : 14) == 0) {
            SapVeinBlock.Motes.outOf(level, pos, random.nextInt(3) == 0 ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON,
                    random, 0.05);
        }
    }
}
