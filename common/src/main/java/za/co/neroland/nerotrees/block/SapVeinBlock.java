package za.co.neroland.nerotrees.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Glowing sap in the wood. When light runs through it, it shines brighter for a moment. */
public class SapVeinBlock extends Block {

    public static final BooleanProperty BRIGHT = BooleanProperty.create("bright");
    private static final int SHINES = 50;

    private final ParticleOptions mote;
    private final int seldom;

    /** @param seldom a mote leaves it once in so many looks */
    public SapVeinBlock(BlockBehaviour.Properties properties, ParticleOptions mote, int seldom) {
        super(properties);
        this.mote = mote;
        this.seldom = seldom;
        registerDefaultState(defaultBlockState().setValue(BRIGHT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BRIGHT);
    }

    /** Lets it shine for a moment. */
    public void shine(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.getValue(BRIGHT)) {
            level.setBlock(pos, state.setValue(BRIGHT, true), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
        }
        level.scheduleTick(pos, this, SHINES);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(BRIGHT)) {
            level.setBlock(pos, state.setValue(BRIGHT, false), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(state.getValue(BRIGHT) ? 2 : seldom) == 0) {
            Motes.outOf(level, pos, mote, random, 0.02);
        }
    }

    /** Particles that leave the sides of a block. */
    public static final class Motes {

        private Motes() {
        }

        public static void outOf(Level level, BlockPos pos, ParticleOptions what, RandomSource random, double speed) {
            Direction side = Direction.getRandom(random);
            BlockPos beside = pos.relative(side);
            if (level.getBlockState(beside).isCollisionShapeFullBlock(level, beside)) {
                return;
            }
            double x = pos.getX() + 0.5 + side.getStepX() * 0.56 + (side.getStepX() == 0 ? random.nextDouble() - 0.5 : 0);
            double y = pos.getY() + 0.5 + side.getStepY() * 0.56 + (side.getStepY() == 0 ? random.nextDouble() - 0.5 : 0);
            double z = pos.getZ() + 0.5 + side.getStepZ() * 0.56 + (side.getStepZ() == 0 ? random.nextDouble() - 0.5 : 0);
            level.addParticle(what, x, y, z, side.getStepX() * speed, side.getStepY() * speed + 0.004,
                    side.getStepZ() * speed);
        }
    }
}
