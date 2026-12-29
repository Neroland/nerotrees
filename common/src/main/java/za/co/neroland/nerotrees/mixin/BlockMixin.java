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
    @Inject(method = "playerWillDestroy", at = @At("HEAD"))
    private void nerotrees$breaks(Level level, BlockPos pos, BlockState state, Player player,
            CallbackInfoReturnable<BlockState> info) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer who
                && !(state.getBlock() instanceof LivingBlock) && LivingBlock.ofTree(state)) {
            TreeTouch.broken(server, pos, state, who);
        }
    }

    @Inject(method = "playerDestroy", at = @At("TAIL"))
    private void nerotrees$broken(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state,
            BlockEntity entity, ItemStack tool, CallbackInfo info) {
        LeafGifts.broken(level, player, pos, state);
    }

    @Inject(method = "fallOn", at = @At("HEAD"), cancellable = true)
    private void nerotrees$landed(Level level, BlockState state, BlockPos pos, Entity entity, double far,
            CallbackInfo info) {
        if (LeafGifts.soft(state)) {
            entity.causeFallDamage(far, LeafGifts.SOFT, entity.damageSources().fall());
            info.cancel();
        }
    }
}
