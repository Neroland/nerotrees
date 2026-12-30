package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

/** Looks after players and animals that are on or in the way of a moving tree. */
final class Bystanders {

    private Bystanders() {
    }

    /** Everybody who stands on a piece of the tree more than two blocks above its Heart. */
    static List<LivingEntity> on(ServerLevel level, BlockPos heart, List<Piece> pieces) {
        it.unimi.dsi.fastutil.longs.LongSet places = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        AABB box = new AABB(heart);
        for (Piece piece : pieces) {
            BlockPos pos = Move.at(heart, piece.cell());
            places.add(pos.asLong());
            box = box.minmax(new AABB(pos));
        }
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, box.inflate(0.5, 2, 0.5))) {
            if (one.isPassenger() || one.isSpectator() || one.getY() < heart.getY() + 2) {
                continue;
            }
            BlockPos feet = BlockPos.containing(one.getX(), one.getY() - 0.2, one.getZ());
            boolean stands = places.contains(feet.asLong()) || places.contains(feet.above().asLong());
            for (int i = 0; !stands && one.onGround() && i < 9; i++) {
                stands = places.contains(feet.offset(i % 3 - 1, 0, i / 3 - 1).asLong());
            }
            if (stands) {
                out.add(one);
            }
        }
        return out;
    }

    /** A free place on the ground around {@code from}, the nearest first. */
    static @Nullable Vec3 ground(ServerLevel level, Entity who, Vec3 from) {
        for (int[] at : Spiral.around(3, 12, who.getX() - from.x, who.getZ() - from.z)) {
            int x = (int) Math.floor(from.x) + at[0];
            int z = (int) Math.floor(from.z) + at[1];
            for (int y = (int) Math.floor(from.y) + 4; y > from.y - 12; y--) {
                Vec3 spot = new Vec3(x + 0.5, y, z + 0.5);
                BlockPos below = BlockPos.containing(spot).below();
                if (level.isLoaded(below) && Handling.solid(level, below, level.getBlockState(below))
                        && level.noCollision(who, who.getDimensions(who.getPose()).makeBoundingBox(spot))) {
                    if (!level.containsAnyLiquid(who.getDimensions(who.getPose()).makeBoundingBox(spot))) {
                        return spot;
                    }
                    break;
                }
            }
        }
        return null;
    }

    static void setDown(ServerLevel level, LivingEntity who, Vec3 from) {
        Vec3 spot = ground(level, who, from);
        if (spot != null) {
            who.teleportTo(spot.x, spot.y, spot.z);
            who.resetFallDistance();
        }
    }

    /** Brings everybody out of the blocks that have just been put down. */
    static void free(ServerLevel level, BlockPos heart, double reach) {
        Vec3 middle = Vec3.atBottomCenterOf(heart);
        AABB box = new AABB(heart).inflate(reach, 3, reach);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!one.isPassenger() && !one.isSpectator() && !one.noPhysics
                    && !level.noCollision(one, one.getBoundingBox().deflate(0.1))) {
                setDown(level, one, middle);
            }
        }
    }

    static void shove(LivingEntity one, double x, double y, double z) {
        one.push(x, y, z);
        //? if >=26.3 {
        one.syncVelocity = true;
        //?} else {
        /*one.hurtMarked = true;
        *///?}
    }

    /** Gently out of the way of the trunk. Players see to that themselves. */
    static void push(ServerLevel level, Vec3 middle, double radius) {
        AABB box = new AABB(middle.x - radius, middle.y - 3, middle.z - radius, middle.x + radius, middle.y + 4,
                middle.z + radius);
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, box)) {
            double x = one.getX() - middle.x;
            double z = one.getZ() - middle.z;
            double far = Math.hypot(x, z);
            if (!one.isPassenger() && !(one instanceof Player) && far < radius && far > 1e-3) {
                double speed = 0.12 * (1.3 - far / radius);
                shove(one, x / far * speed, 0, z / far * speed);
            }
        }
    }
}
