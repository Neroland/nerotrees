package za.co.neroland.nerotrees.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import za.co.neroland.nerotrees.leaves.LeafGifts;

/** Acacia leaves burn. */
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class AbstractFurnaceBlockEntityMixin {

    private static final int NEROTREES$FUEL = 1;

    //? if >=26.3 {
    @Inject(method = "getBurnDuration", at = @At("RETURN"), cancellable = true)
    private void nerotrees$burns(ServerLevel level, ItemStack stack, CallbackInfoReturnable<Integer> info) {
        if (info.getReturnValue() < LeafGifts.BURNS && LeafGifts.burns(stack)) {
            info.setReturnValue(LeafGifts.BURNS);
        }
    }
    //?} else if >=1.21.2 {
    /*@Inject(method = "getBurnDuration", at = @At("RETURN"), cancellable = true)
    private void nerotrees$burns(net.minecraft.world.level.block.entity.FuelValues fuels, ItemStack stack,
            CallbackInfoReturnable<Integer> info) {
        if (info.getReturnValue() < LeafGifts.BURNS && LeafGifts.burns(stack)) {
            info.setReturnValue(LeafGifts.BURNS);
        }
    }
    *///?} else {
    /*@Inject(method = "getBurnDuration", at = @At("RETURN"), cancellable = true)
    private void nerotrees$burns(ItemStack stack, CallbackInfoReturnable<Integer> info) {
        if (info.getReturnValue() < LeafGifts.BURNS && LeafGifts.burns(stack)) {
            info.setReturnValue(LeafGifts.BURNS);
        }
    }
    *///?}

    @Inject(method = "canPlaceItem", at = @At("RETURN"), cancellable = true)
    private void nerotrees$fuel(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (slot == NEROTREES$FUEL && !info.getReturnValue() && LeafGifts.burns(stack)) {
            info.setReturnValue(true);
        }
    }
}
