package za.co.neroland.nerotrees.mixin;

import java.util.List;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import za.co.neroland.nerotrees.move.Solid;

/** Nobody gets through the wood of a tree that walks, although its blocks are not in the world. */
@Mixin(Entity.class)
abstract class EntityMixin {

    //? if >=26.2 {
    @Inject(method = "collectCollidersIgnoringWorldBorder(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/world/level/Level;Ljava/util/List;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    //?} else if >=1.21 {
    /*@Inject(method = "collectColliders(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/world/level/Level;Ljava/util/List;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    *///?}
    //? if >=1.21 {
    private static void nerotrees$walkingTrees(Entity who, Level level, List<VoxelShape> shapes, AABB box,
            CallbackInfoReturnable<List<VoxelShape>> info) {
        List<VoxelShape> before = info.getReturnValue();
        List<VoxelShape> all = Solid.with(who, level, before, box);
        if (all != before) {
            info.setReturnValue(all);
        }
    }
    //?} else {
    /*// Before 1.21 everything is collected in here. The trees join what it begins with, and it goes once more.
    @Inject(method = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;"
            + "Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)"
            + "Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"), cancellable = true)
    private static void nerotrees$walkingTrees(Entity who, net.minecraft.world.phys.Vec3 by, AABB box, Level level,
            List<VoxelShape> shapes, CallbackInfoReturnable<net.minecraft.world.phys.Vec3> info) {
        boolean[] inner = Solid.INNER.get();
        if (inner[0]) {
            return;
        }
        List<VoxelShape> all = Solid.with(who, level, shapes, box.expandTowards(by));
        if (all != shapes) {
            inner[0] = true;
            try {
                info.setReturnValue(Entity.collideBoundingBox(who, by, box, level, all));
            } finally {
                inner[0] = false;
            }
        }
    }
    *///?}
}
