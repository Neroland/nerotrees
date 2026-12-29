package za.co.neroland.nerotrees.job;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerolandcore.entity.EntityTags;
import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/** Thornguard: its roots hold monsters and raiders where they stand. They are held, never hurt. */
final class Guards implements Job {

    private static final int REACH = 8;
    private static final int ELDER_REACH = 12;

    @Override
    public void second(ServerLevel level, HeartBlockEntity tree, boolean elder) {
        int reach = elder ? ELDER_REACH : REACH;
        AABB around = new AABB(tree.getBlockPos()).inflate(reach, 5, reach);
        boolean strangers = elder && NeroTreesConfig.thornguardHoldsStrangers();
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, around, LivingEntity::isAlive)) {
            if (one instanceof Enemy || one.getType().builtInRegistryHolder().is(EntityTags.RAIDERS)) {
                one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 6, true, false));
                one.setDeltaMovement(0, Math.min(0, one.getDeltaMovement().y), 0);
                level.sendParticles(ParticleTypes.COMPOSTER, one.getX(), one.getY() + 0.1, one.getZ(), 4, 0.3, 0.05, 0.3, 0);
            } else if (strangers && one instanceof ServerPlayer player && !player.isSpectator() && !player.isCreative()
                    && ClaimChecks.isProtected(level, tree.getBlockPos())
                    && !ClaimChecks.mayInteract(player, level, tree.getBlockPos())) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2, true, false));
            }
        }
    }
}
