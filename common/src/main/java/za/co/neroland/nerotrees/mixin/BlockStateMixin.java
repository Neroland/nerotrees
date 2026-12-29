package za.co.neroland.nerotrees.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.heart.TreeTouch;

/** The wood and leaves of a tree that Heartsap woke are ordinary blocks, but what is done to them reaches the tree. */
@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateMixin {

    @Shadow
    protected abstract BlockState asState();

    @Inject(method = "getDestroyProgress", at = @At("RETURN"), cancellable = true)
    private void nerotrees$breaks(Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> info) {
        BlockState state = asState();
        if (!(state.getBlock() instanceof LivingBlock) && LivingBlock.ofTree(state)) {
            float speed = TreeTouch.breakSpeed(state, player, level, pos);
            if (speed != 1) {
                info.setReturnValue(info.getReturnValue() * speed);
            }
        }
    }

    //? if >=1.21.2 {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void nerotrees$use(ItemStack stack, Level level, Player player, InteractionHand hand, BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> info) {
        if (!stack.isEmpty()) {
            InteractionResult result =
                    TreeTouch.useWoken(level, hit.getBlockPos(), asState(), player, hand, stack);
            if (result != InteractionResult.PASS) {
                info.setReturnValue(result);
            }
        }
    }
    //?} else if >=1.20.5 {
    /*@Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void nerotrees$use(ItemStack stack, Level level, Player player, InteractionHand hand, BlockHitResult hit,
            CallbackInfoReturnable<net.minecraft.world.ItemInteractionResult> info) {
        if (!stack.isEmpty()) {
            InteractionResult result =
                    TreeTouch.useWoken(level, hit.getBlockPos(), asState(), player, hand, stack);
            if (result != InteractionResult.PASS) {
                info.setReturnValue(result == InteractionResult.FAIL ? net.minecraft.world.ItemInteractionResult.FAIL
                        : net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide()));
            }
        }
    }
    *///?} else {
    /*@Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void nerotrees$use(Level level, Player player, InteractionHand hand, BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> info) {
        InteractionResult result = TreeTouch.useWoken(level, hit.getBlockPos(), asState(), player, hand,
                player.getItemInHand(hand));
        if (result != InteractionResult.PASS) {
            info.setReturnValue(result);
        }
    }
    *///?}

    //? if >=1.20.5 {
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void nerotrees$touch(Level level, Player player, BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> info) {
        InteractionResult result = TreeTouch.useWoken(level, hit.getBlockPos(), asState(), player,
                InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (result != InteractionResult.PASS) {
            info.setReturnValue(result);
        }
    }
    //?}
}
