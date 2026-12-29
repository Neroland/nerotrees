package za.co.neroland.nerotrees.ancestor;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/** An elder feels through the ground where the nearest wild Ancestor sleeps, and points whoever asks the way. */
final class FarRoots {

    /** So many squares of the grid it can feel in every direction. */
    private static final int SQUARES = 4;
    /** After so many places without one it gives up. */
    private static final int MOST_MISSING = 24;
    private static final int HERE = 130;
    static final String[] WAYS = {"north", "north_east", "east", "south_east", "south", "south_west", "west",
        "north_west"};
    /** Who waits for an answer. Only in memory, and only until it is there. */
    private static final Set<UUID> WAITING = new HashSet<>();

    private FarRoots() {
    }

    static void forget() {
        WAITING.clear();
    }

    static void forget(UUID player) {
        WAITING.remove(player);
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
        search(level, tree, new HashSet<>()).whenComplete((found, failed) -> level.getServer().execute(() -> {
            WAITING.remove(who);
            if (!player.isRemoved() && player.level() == level) {
                answer(level, tree, player, found == null ? null : found.orElse(null));
            }
        }));
    }

    /** The nearest one that stands or will stand: land that was made without it stays without it. */
    private static CompletableFuture<Optional<BlockPos>> search(ServerLevel level, BlockPos tree, Set<BlockPos> missing) {
        return CompletableFuture.supplyAsync(() -> Optional.ofNullable(WildAncestors.nearest(level, tree, SQUARES, missing)),
                Util.backgroundExecutor()).thenCompose(found -> {
                    if (found.isEmpty() || missing.size() >= MOST_MISSING) {
                        return CompletableFuture.completedFuture(found.filter(pos -> !missing.contains(pos)));
                    }
                    BlockPos heart = found.get();
                    return stands(level, heart).thenCompose(there -> {
                        if (there) {
                            return CompletableFuture.completedFuture(found);
                        }
                        missing.add(heart);
                        return search(level, tree, missing);
                    });
                });
    }

    /** Whether the Ancestor of {@code heart} is there, or its land is still to be made. Never loads a chunk. */
    static CompletableFuture<Boolean> stands(ServerLevel level, BlockPos heart) {
        int x = heart.getX() >> 4;
        int z = heart.getZ() >> 4;
        return CompletableFuture.supplyAsync(() -> {
            LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
            return chunk == null ? null : chunk.getBlockEntity(heart) instanceof HeartBlockEntity;
        }, level.getServer()).thenCompose(loaded -> {
            if (loaded != null) {
                return CompletableFuture.completedFuture(loaded);
            }
            CollectFields saved = new CollectFields(new FieldSelector(StringTag.TYPE, "Status"),
                    new FieldSelector(ListTag.TYPE, "block_entities"));
            return level.getChunkSource().chunkScanner().scanChunk(new ChunkPos(x, z), saved).thenApply(done ->
                    !(saved.getResult() instanceof CompoundTag tag) || !tag.contains("Status")
                            || !made(Tags.text(tag, "Status", "")) || heartIn(tag, heart));
        });
    }

    /** Whether land that got this far has its trees. The steps before that still get theirs. */
    static boolean made(String status) {
        return Set.of("features", "initialize_light", "light", "spawn", "heightmaps", "full")
                .contains(status.substring(status.indexOf(':') + 1));
    }

    private static boolean heartIn(CompoundTag chunk, BlockPos heart) {
        boolean[] out = new boolean[1];
        Tags.each(chunk, "block_entities", one -> out[0] |= Tags.number(one, "x", 0) == heart.getX()
                && Tags.number(one, "y", 0) == heart.getY() && Tags.number(one, "z", 0) == heart.getZ()
                && Tags.text(one, "id", "").equals(NeroTreesCommon.MOD_ID + ":heart"));
        return out[0];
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
