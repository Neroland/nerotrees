package za.co.neroland.nerotrees.block;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.gift.Land;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.item.SeedTraits;
import za.co.neroland.nerotrees.progression.TreeMilestones;
import za.co.neroland.nerotrees.registry.ModTags;

/** The Heart: the one block of a tree that holds data. As an item it is the seed. */
public class HeartBlock extends LivingBlock implements EntityBlock {

    /** False while it still is a seed in the ground. */
    public static final BooleanProperty GROWN = BooleanProperty.create("grown");
    private static final VoxelShape SEED = Block.box(5, 0, 5, 11, 7, 11);

    public HeartBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(GROWN, false));
    }

    @Override
    public boolean wooden() {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GROWN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(GROWN) ? Shapes.block() : SEED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeartBlockEntity(pos, state);
    }

    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int what, int more) {
        BlockEntity heart = level.getBlockEntity(pos);
        return heart != null && heart.triggerEvent(what, more);
    }

    /** A seed comes out of the ground at a touch. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return super.getDestroyProgress(state, player, level, pos) * (state.getValue(GROWN) ? 1 : 15);
    }

    /** A seed needs ground it can root in; a tree that stands no longer asks. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(GROWN) || level.getBlockState(pos.below()).is(ModTags.GROWS_ON);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos beside, BlockState neighbour, RandomSource random) {
        return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, side, beside, neighbour, random);
    }

    /** A seed dug up again still is the same seed. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof HeartBlockEntity heart) {
            if (heart.data().woken != null) {
                // There is no seed in it, only the ground it is in.
                return List.of(new ItemStack(heart.data().woken.ground().getBlock()));
            }
            drops.stream().filter(stack -> stack.is(asItem())).forEach(heart.traits()::put);
        }
        return drops;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof HeartBlockEntity heart) {
            heart.planted(SeedTraits.of(stack));
            if (by instanceof ServerPlayer player) {
                Land.planted(player.level(), heart, player);
                TreeMilestones.planted(player, heart.data().species.getPath(), SeedTraits.of(stack));
            }
        }
    }

    // From 1.21.5 the block entity itself is told that its block is going.
    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel
                && level.getBlockEntity(pos) instanceof HeartBlockEntity heart) {
            heart.lost();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}
}
