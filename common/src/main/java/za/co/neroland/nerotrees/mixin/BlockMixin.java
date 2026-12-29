package za.co.neroland.nerotrees.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.heart.TreeTouch;
import za.co.neroland.nerotrees.leaves.LeafGifts;

/** Breaking ordinary leaves and landing on them; leaves have neither method of their own. */
@Mixin(Block.class)
abstract class BlockMixin {

    /** Our own blocks tell their tree themselves. */
    //? if >=1.20.3 {
    @Inject(method = "playerWillDestroy", at = @At("HEAD"))
    private void nerotrees$breaks(Level level, BlockPos pos, BlockState state, Player player,
            CallbackInfoReturnable<BlockState> info) {
        nerotrees$tell(level, pos, state, player);
    }
    //?} else {
    /*@Inject(method = "playerWillDestroy", at = @At("HEAD"))
    private void nerotrees$breaks(Level level, BlockPos pos, BlockState state, Player player, CallbackInfo info) {
        nerotrees$tell(level, pos, state, player);
    }
    *///?}

    @Unique
    private static void nerotrees$tell(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer who
                && !(state.getBlock() instanceof LivingBlock) && LivingBlock.ofTree(state)) {
            TreeTouch.broken(server, pos, state, who);
        }
    }

    //? if >=26.3 {
    @Inject(method = "playerDestroy", at = @At("TAIL"))
    private void nerotrees$broken(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state,
            BlockEntity entity, ItemStack tool, CallbackInfo info) {
        LeafGifts.broken(level, player, pos, state);
    }
    //?} else {
    /*@Inject(method = "playerDestroy", at = @At("TAIL"))
    private void nerotrees$broken(Level level, Player player, BlockPos pos, BlockState state,
            BlockEntity entity, ItemStack tool, CallbackInfo info) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer who) {
            LeafGifts.broken(server, who, pos, state);
        }
    }
    *///?}

    //? if >=1.21.5 {
    @Inject(method = "fallOn", at = @At("HEAD"), cancellable = true)
    private void nerotrees$landed(Level level, BlockState state, BlockPos pos, Entity entity, double far,
            CallbackInfo info) {
        if (LeafGifts.soft(state)) {
            entity.causeFallDamage(far, LeafGifts.SOFT, entity.damageSources().fall());
            info.cancel();
        }
    }
    //?} else {
    /*@Inject(method = "fallOn", at = @At("HEAD"), cancellable = true)
    private void nerotrees$landed(Level level, BlockState state, BlockPos pos, Entity entity, float far,
            CallbackInfo info) {
        if (LeafGifts.soft(state)) {
            entity.causeFallDamage(far, LeafGifts.SOFT, entity.damageSources().fall());
            info.cancel();
        }
    }
    *///?}
}
