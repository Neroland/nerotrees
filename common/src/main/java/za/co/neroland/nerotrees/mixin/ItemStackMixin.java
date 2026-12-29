package za.co.neroland.nerotrees.mixin;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import za.co.neroland.nerotrees.leaves.LeafGifts;
import za.co.neroland.nerotrees.wake.Waking;

/** Heartsap on an ordinary tree, and what a bottle, a brush or bone meal does to ordinary leaves. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void nerotrees$useOn(UseOnContext context, CallbackInfoReturnable<InteractionResult> info) {
        ItemStack stack = (ItemStack) (Object) this;
        InteractionResult result = Waking.use(stack, context);
        if (result == null) {
            result = LeafGifts.use(stack, context);
        }
        if (result != null) {
            info.setReturnValue(result);
        }
    }
}
