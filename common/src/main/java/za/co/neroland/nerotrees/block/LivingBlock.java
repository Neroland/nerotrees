package za.co.neroland.nerotrees.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import za.co.neroland.nerotrees.heart.TreeTouch;

/**
 * Any block of a living tree. It knows nothing itself: what a player does to it goes to the tree it belongs to, if there
 * is one ({@link TreeTouch}).
 */
public abstract class LivingBlock extends Block {

    protected LivingBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    /** Whether the tree is hurt when this is broken: wood, but not leaves. */
    public abstract boolean wooden();

    /** Whether it could be part of a tree: one of ours, or the wood or leaves of an ordinary tree, which may be awake. */
    public static boolean ofTree(BlockState state) {
        return state.getBlock() instanceof LivingBlock || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
    }

    /** Whether {@code state}, a block of a tree, is its wood. */
    public static boolean woody(BlockState state) {
        return state.getBlock() instanceof LivingBlock living ? living.wooden() : state.is(BlockTags.LOGS);
    }

    //? if >=1.20.3 {
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer who) {
            TreeTouch.broken(server, pos, state, who);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
    //?} else {
    /*@Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer who) {
            TreeTouch.broken(server, pos, state, who);
        }
        super.playerWillDestroy(level, pos, state, player);
    }
    *///?}

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return super.getDestroyProgress(state, player, level, pos)
                * TreeTouch.breakSpeed(state, player, level, pos);
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = stack.isEmpty() ? InteractionResult.PASS
                : TreeTouch.use(level, pos, state, player, hand, stack);
        return result == InteractionResult.PASS ? InteractionResult.TRY_WITH_EMPTY_HAND : result;
    }
    //?} else if >=1.20.5 {
    /*@Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = stack.isEmpty() ? InteractionResult.PASS
                : TreeTouch.use(level, pos, state, player, hand, stack);
        if (result == InteractionResult.PASS) {
            return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return result == InteractionResult.FAIL ? net.minecraft.world.ItemInteractionResult.FAIL
                : net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult result = stack.isEmpty() ? InteractionResult.PASS
                : TreeTouch.use(level, pos, state, player, hand, stack);
        return result != InteractionResult.PASS || hand != InteractionHand.MAIN_HAND ? result
                : TreeTouch.use(level, pos, state, player, hand, ItemStack.EMPTY);
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return TreeTouch.use(level, pos, state, player, InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
    //?}
}
