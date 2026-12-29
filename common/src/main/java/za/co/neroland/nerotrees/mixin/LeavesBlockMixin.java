package za.co.neroland.nerotrees.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import za.co.neroland.nerotrees.leaves.LeafGifts;

/** Pale oak leaves rustle. Only ever called on a client, for a few blocks around the player. */
@Mixin(LeavesBlock.class)
abstract class LeavesBlockMixin {

    @Inject(method = "animateTick", at = @At("HEAD"))
    private void nerotrees$rustle(BlockState state, Level level, BlockPos pos, RandomSource random, CallbackInfo info) {
        LeafGifts.rustle(state, level, pos, random);
    }
}
