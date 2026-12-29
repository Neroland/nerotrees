package za.co.neroland.nerotrees.knot;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/**
 * A knot that sits on a living tree and gives a redstone signal for the one thing it listens for. It keeps nothing but
 * its state: twice a second it asks the tree it sits on.
 */
public class WhisperKnotBlock extends Block {

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final EnumProperty<Whisper> WHISPER = EnumProperty.create("whisper", Whisper.class);
    private static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private static final int LISTENS_EVERY = 10;
    private static final double FLAT = 13;
    private static final VoxelShape[] SHAPES = shapes();

    public WhisperKnotBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(POWERED, false)
                .setValue(WHISPER, Whisper.RIPE));
    }

    private static VoxelShape[] shapes() {
        VoxelShape[] out = new VoxelShape[6];
        out[Direction.UP.ordinal()] = Block.box(2, 0, 2, 14, 16 - FLAT, 14);
        out[Direction.DOWN.ordinal()] = Block.box(2, FLAT, 2, 14, 16, 14);
        out[Direction.NORTH.ordinal()] = Block.box(2, 2, FLAT, 14, 14, 16);
        out[Direction.SOUTH.ordinal()] = Block.box(2, 2, 0, 14, 14, 16 - FLAT);
        out[Direction.WEST.ordinal()] = Block.box(FLAT, 2, 2, 16, 14, 14);
        out[Direction.EAST.ordinal()] = Block.box(0, 2, 2, 16 - FLAT, 14, 14);
        return out;
    }

    /** The tree a knot sits on; null when it sits on something else. */
    public static @Nullable HeartBlockEntity tree(ServerLevel level, BlockPos pos, BlockState state) {
        return Groves.treeAt(level, pos.relative(state.getValue(FACING).getOpposite()));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, WHISPER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).ordinal()];
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction out = state.getValue(FACING);
        BlockPos on = pos.relative(out.getOpposite());
        return level.getBlockState(on).isFaceSturdy(level, on, out);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean movedByPiston) {
        if (!before.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        HeartBlockEntity tree = tree(level, pos, state);
        boolean said = tree != null && state.getValue(WHISPER).said(tree);
        if (said != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, said), Block.UPDATE_ALL);
            tell(level, pos, state);
            if (said) {
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 1.3F);
            }
        }
        level.scheduleTick(pos, this, LISTENS_EVERY);
    }

    /** The next thing to listen for, or the one before while sneaking. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!player.getAbilities().mayBuild) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer who) {
            Whisper next = state.getValue(WHISPER).step(player.isSecondaryUseActive() ? -1 : 1);
            BlockState now = state.setValue(WHISPER, next);
            level.setBlock(pos, now, Block.UPDATE_ALL);
            who.sendOverlayMessage(Component.translatable(tree(server, pos, state) == null
                    ? "nerotrees.whisper.alone" : "nerotrees.whisper." + next.getSerializedName()));
            level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.6F, 1 + next.ordinal() * 0.12F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED) && random.nextInt(3) == 0) {
            Direction out = state.getValue(FACING);
            double[] at = new double[3];
            for (Direction.Axis axis : Direction.Axis.values()) {
                at[axis.ordinal()] = 0.5 - 0.25 * out.getUnitVec3i().get(axis)
                        + (axis == out.getAxis() ? 0 : (random.nextDouble() - 0.5) * 0.6);
            }
            level.addParticle(ParticleTypes.WAX_ON, pos.getX() + at[0], pos.getY() + at[1], pos.getZ() + at[2],
                    0, 0.02, 0);
        }
    }

    private static void tell(Level level, BlockPos pos, BlockState state) {
        level.updateNeighborsAt(pos, state.getBlock());
        level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), state.getBlock());
    }

    //? if >=1.21.5 {
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        if (!movedByPiston && state.getValue(POWERED)) {
            tell(level, pos, state);
        }
    }
    //?} else {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean movedByPiston) {
        if (!movedByPiston && !state.is(now.getBlock()) && state.getValue(POWERED)) {
            tell(level, pos, state);
        }
        super.onRemove(state, level, pos, now, movedByPiston);
    }
    *///?}

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(FACING) == direction ? getSignal(state, level, pos, direction) : 0;
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
