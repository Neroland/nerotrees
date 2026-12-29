package za.co.neroland.nerotrees.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import za.co.neroland.nerotrees.move.Moves;

/** The journal of moving trees has to know when what they dropped is on the disk. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {

    @Inject(method = "save", at = @At("TAIL"))
    private void nerotrees$saved(ProgressListener progress, boolean flush, boolean off, CallbackInfo info) {
        if (!off) {
            Moves.saved((ServerLevel) (Object) this);
        }
    }
}
