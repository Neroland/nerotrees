package za.co.neroland.nerotrees.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import za.co.neroland.nerotrees.move.Solid;

/** Whoever stands on a tree that walks does not fly. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "noBlocksAround(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void nerotrees$walkingTree(Entity who, CallbackInfoReturnable<Boolean> info) {
        if (nerotrees$onTree(who)) {
            info.setReturnValue(false);
        }
    }

    //? if >=26.3 {
    @Inject(method = "forceSendPlayerSupportBlocks()V", at = @At("HEAD"), cancellable = true)
    private void nerotrees$standsOnTree(CallbackInfo info) {
        if (nerotrees$onTree(player)) {
            info.cancel();
        }
    }
    //?}

    @Unique
    private static boolean nerotrees$onTree(Entity who) {
        AABB box = who.getBoundingBox().inflate(0.0625).expandTowards(0, -0.55, 0);
        return Solid.any(who.level(), box);
    }
}
