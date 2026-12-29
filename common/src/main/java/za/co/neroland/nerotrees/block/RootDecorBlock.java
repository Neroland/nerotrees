package za.co.neroland.nerotrees.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerotrees.ancestor.Metal;

/** What lights the rooms of an Ancestor: crystals, strands and caps, in their colours. */
public final class RootDecorBlock {

    public static final EnumProperty<Metal> METAL = EnumProperty.create("metal", Metal.class);
    public static final int TONES = 5;
    public static final IntegerProperty TONE = IntegerProperty.create("tone", 0, TONES - 1);
    public static final BooleanProperty END = BooleanProperty.create("end");

    private RootDecorBlock() {
    }

    /** Stone that has turned into one of the metals the tree drank. */
    public static class Geode extends Block {

        public Geode(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(METAL, Metal.IRON));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(METAL);
        }
    }

    /** A cluster of crystals that grows out of a wall. */
    public static class Crystal extends Block {

        /** Away from the block it grows on. */
        public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
        private static final VoxelShape UP = Block.box(3, 0, 3, 13, 12, 13);
        private static final VoxelShape DOWN = Block.box(3, 4, 3, 13, 16, 13);
        private static final VoxelShape NORTH = Block.box(3, 3, 4, 13, 13, 16);
        private static final VoxelShape SOUTH = Block.box(3, 3, 0, 13, 13, 12);
        private static final VoxelShape WEST = Block.box(4, 3, 3, 16, 13, 13);
        private static final VoxelShape EAST = Block.box(0, 3, 3, 12, 13, 13);

        public Crystal(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(METAL, Metal.AMETHYST).setValue(FACING, Direction.UP));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(METAL, FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getClickedFace());
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(FACING)) {
                case UP -> UP;
                case DOWN -> DOWN;
                case NORTH -> NORTH;
                case SOUTH -> SOUTH;
                case WEST -> WEST;
                case EAST -> EAST;
            };
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(14) == 0) {
                spark(level, pos, ParticleTypes.END_ROD, random, 0.002);
            }
        }
    }

    /** A strand of light that hangs from the ceiling. One walks through it. */
    public static class Strand extends Block {

        private static final VoxelShape HANGS = Block.box(4, 0, 4, 12, 16, 12);

        public Strand(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(TONE, 0).setValue(END, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(TONE, END);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return HANGS;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState above = context.getLevel().getBlockState(context.getClickedPos().above());
            int tone = above.is(this) ? above.getValue(TONE)
                    : Math.floorMod(context.getClickedPos().getX() + context.getClickedPos().getZ(), TONES);
            return defaultBlockState().setValue(TONE, tone);
        }

        @Override
        protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                Direction side, BlockPos beside, BlockState neighbour, RandomSource random) {
            return side == Direction.DOWN ? state.setValue(END, !neighbour.is(this))
                    : super.updateShape(state, level, ticks, pos, side, beside, neighbour, random);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(END) && random.nextInt(9) == 0) {
                spark(level, pos, ParticleTypes.GLOW, random, 0.004);
            }
        }
    }

    /** A small cap that glows. */
    public static class Cap extends Block {

        private static final VoxelShape STANDS = Block.box(4, 0, 4, 12, 9, 12);

        public Cap(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(TONE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(TONE);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return STANDS;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(TONE,
                    Math.floorMod(context.getClickedPos().getX() + 2 * context.getClickedPos().getZ(), TONES));
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(16) == 0) {
                spark(level, pos, ParticleTypes.GLOW, random, 0.006);
            }
        }
    }

    private static void spark(Level level, BlockPos pos, ParticleOptions what, RandomSource random, double rise) {
        level.addParticle(what, pos.getX() + 0.2 + 0.6 * random.nextDouble(), pos.getY() + 0.2 + 0.6 * random.nextDouble(),
                pos.getZ() + 0.2 + 0.6 * random.nextDouble(), 0, rise, 0);
    }
}
