package za.co.neroland.nerotrees.mixin;

import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import za.co.neroland.nerotrees.leaves.LeafGifts;

/** Lets a player put acacia leaves into the fuel slot. */
@Mixin(AbstractFurnaceMenu.class)
abstract class AbstractFurnaceMenuMixin {

    @Inject(method = "isFuel", at = @At("RETURN"), cancellable = true)
    private void nerotrees$fuel(ItemStack stack, CallbackInfoReturnable<Boolean> info) {
        if (!info.getReturnValue() && LeafGifts.burns(stack)) {
            info.setReturnValue(true);
        }
    }
}
