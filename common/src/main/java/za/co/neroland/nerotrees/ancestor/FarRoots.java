package za.co.neroland.nerotrees.ancestor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

/** An elder feels through the ground where the nearest wild Ancestor sleeps, and points whoever asks the way. */
final class FarRoots {

    /** So many squares of the grid it can feel in every direction. */
    private static final int SQUARES = 4;
    private static final int HERE = 130;
    private static final String[] WAYS = {"north", "north_east", "east", "south_east", "south", "south_west", "west",
        "north_west"};
    /** Who waits for an answer. Only in memory, and only until it is there. */
    private static final Set<UUID> WAITING = new HashSet<>();

    private FarRoots() {
    }

    static void forget() {
        WAITING.clear();
    }

    /** North is 0, then clockwise in eighths. */
    static int eighth(double dx, double dz) {
        return Math.floorMod((int) Math.round(Math.atan2(dx, -dz) / (Math.PI / 4)), 8);
    }

    static void ask(ServerLevel level, BlockPos tree, ServerPlayer player) {
        UUID who = player.getUUID();
        if (!WAITING.add(who)) {
            return;
        }
        level.playSound(null, tree, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1, 0.6F);
        CompletableFuture.supplyAsync(() -> java.util.Optional.ofNullable(WildAncestors.nearest(level, tree, SQUARES)),
                Util.backgroundExecutor()).whenComplete((found, failed) -> level.getServer().execute(() -> {
                    WAITING.remove(who);
                    if (!player.isRemoved() && player.level() == level) {
                        answer(level, tree, player, found == null ? null : found.orElse(null));
                    }
                }));
    }

    private static void answer(ServerLevel level, BlockPos tree, ServerPlayer player, @Nullable BlockPos found) {
        if (found == null) {
            player.sendOverlayMessage(Component.translatable("nerotrees.ancestor.far.none"));
            return;
        }
        double dx = found.getX() - tree.getX();
        double dz = found.getZ() - tree.getZ();
        double far = Math.sqrt(dx * dx + dz * dz);
        if (far < HERE) {
            player.sendOverlayMessage(Component.translatable("nerotrees.ancestor.far.here"));
            return;
        }
        player.sendOverlayMessage(Component.translatable("nerotrees.ancestor.far.way",
                Component.translatable("nerotrees.way." + WAYS[eighth(dx, dz)]), Math.round(far / 100) * 100));
        Vec3 from = new Vec3(tree.getX() + 0.5, player.getY() + 1.2, tree.getZ() + 0.5);
        for (int i = 4; i < 22; i++) {
            level.sendParticles(ParticleTypes.END_ROD, from.x + dx / far * i, from.y, from.z + dz / far * i, 3, 0.12, 0.12,
                    0.12, 0);
        }
        level.playSound(null, tree, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4F, 0.7F);
    }
}
