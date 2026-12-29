package za.co.neroland.nerotrees.ancestor;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Dress;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.progression.TreeMilestones;
import za.co.neroland.nerotrees.roots.RootPlan;

/**
 * Every tree that is becoming an Ancestor, and how one comes to: after a hundred days as an elder it tells whoever stands
 * near that it is ready. It waits as long as they like. Only a player can agree, with an empty hand, and twice.
 */
public final class Openings {

    /** The bottom of the world stays shut. */
    private static final int ABOVE_BOTTOM = 6;
    /** All of them together, in one tick: so it takes most of a day. */
    private static final int BLOCKS = 5;
    /** How long the first yes counts. */
    private static final int YES_LASTS = 200;
    /** How often a tree that is ready says so. */
    private static final int SAYS_EVERY = 2_400;
    private static final int HEARD = 12;

    private record Asked(BlockPos tree, long until) {
    }

    private static final Map<HeartBlockEntity, Opening> RUNNING = new LinkedHashMap<>();
    /** Who has said yes once. Only in memory, and only for ten seconds. */
    private static final Map<UUID, Asked> ASKED = new HashMap<>();
    private static final Map<BlockPos, Long> SAID = new HashMap<>();
    private static long lastTook;
    /** A server that has just started begins slowly, and works at full speed after so many ticks of this. */
    private static final int WARM = 300;
    private static int worked;

    private Openings() {
    }

    /** Common init. */
    public static void init() {
        Groves.listen(new Listener());
        Groves.ticker(Openings::tick);
    }

    public static int running() {
        return RUNNING.size();
    }

    /** How many nanoseconds all of it took in the last tick. */
    public static long lastTook() {
        return lastTook;
    }

    /** Whether {@code tree} is old enough to be asked. */
    public static boolean ready(HeartBlockEntity tree) {
        TreeData data = tree.data();
        return !tree.woken() && data.stage == Stage.ELDER && Math.max(data.age, data.lived) >= Stage.ANCESTOR.day();
    }

    /** How deep its roots could go, or less than {@link RootPlan#LEAST_DEPTH} where the ground is too thin. */
    static int depth(ServerLevel level, BlockPos heart) {
        return Math.min(RootPlan.DEPTH, heart.getY() - level.getMinY() - ABOVE_BOTTOM);
    }

    /** Starts at once; nothing when its roots have no room. */
    static void start(HeartBlockEntity tree, @Nullable ServerPlayer who) {
        if (!(tree.getLevel() instanceof ServerLevel level) || Opening.step(tree) > 0 || RUNNING.containsKey(tree)) {
            return;
        }
        BlockPos heart = tree.getBlockPos();
        Dress dress = tree.standing();
        Plan plan = tree.plan();
        int depth = depth(level, heart);
        if (dress == null || plan == null || depth < RootPlan.LEAST_DEPTH) {
            return;
        }
        Opening.begin(tree, AncestorStory.of(tree.data(), plan.face().way(), RootPlan.RADIUS, depth,
                dress.species().shape().trunk()), who == null ? new byte[0] : allowed(level, heart, who), Opening.LETTING_GO);
        resume(tree);
    }

    /** The claimed chunks round the tree that {@code who} may build in, as steps from the chunk of its Heart. */
    private static byte[] allowed(ServerLevel level, BlockPos heart, ServerPlayer who) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int reach = (RootPlan.RADIUS >> 4) + 1;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                BlockPos middle = new BlockPos((heart.getX() >> 4) + x << 4 | 8, heart.getY(), (heart.getZ() >> 4) + z << 4 | 8);
                if (ClaimChecks.isProtected(level, middle) && ClaimChecks.mayInteract(who, level, middle)) {
                    out.write(x);
                    out.write(z);
                }
            }
        }
        return out.toByteArray();
    }

    private static @Nullable Opening resume(HeartBlockEntity tree) {
        Opening now = RUNNING.get(tree);
        if (now == null) {
            now = Opening.of(tree);
            if (now != null) {
                RUNNING.put(tree, now);
            }
        }
        return now;
    }

    /** Opens all of it at once, as far as its chunks are loaded. For commands and tests; does nothing for a living tree. */
    public static void now(HeartBlockEntity tree) {
        if (tree.data().stage != Stage.ANCESTOR) {
            return;
        }
        start(tree, null);
        Opening opening = resume(tree);
        for (int idle = 0; opening != null && !opening.over() && idle < 3;) {
            opening.await();
            long before = opening.progress();
            opening.work(Integer.MAX_VALUE, Integer.MAX_VALUE);
            idle = opening.progress() != before ? 0 : idle + 1;
        }
    }

    private static void tick(MinecraftServer server) {
        if (RUNNING.isEmpty()) {
            lastTook = 0;
            return;
        }
        long start = System.nanoTime();
        RUNNING.values().removeIf(Opening::over);
        int left = Groves.spare(Math.min(BLOCKS, NeroTreesConfig.growthBlocksPerTick()));
        for (Opening opening : java.util.List.copyOf(RUNNING.values())) {
            if (left <= 0) {
                break;
            }
            left -= opening.work(left, Math.min(1, ++worked / (float) WARM));
            // Whoever had a turn goes to the end.
            RUNNING.remove(opening.tree);
            RUNNING.put(opening.tree, opening);
        }
        lastTook = System.nanoTime() - start;
    }

    static void opened(ServerLevel level, BlockPos door) {
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(door, 64)) {
                player.sendOverlayMessage(Component.translatable("nerotrees.ancestor.opened"));
            }
        }
    }

    /** What a player said or asked in the last seconds. */
    public static void forget(UUID player) {
        ASKED.remove(player);
        FarRoots.forget(player);
    }

    /** Everything is saved with the trees. */
    public static void stop() {
        RUNNING.clear();
        worked = 0;
        ASKED.clear();
        SAID.clear();
        WildAncestors.forget();
        FarRoots.forget();
    }

    private static final class Listener implements HeartListener {

        @Override
        public void joined(HeartBlockEntity tree) {
            if (tree.data().stage == Stage.ANCESTOR) {
                resume(tree);
            }
        }

        @Override
        public void stage(HeartBlockEntity tree, Stage before, Stage now) {
            if (now == Stage.ANCESTOR) {
                start(tree, null);
            }
        }

        @Override
        public void thinks(HeartBlockEntity tree, long ticks) {
            if (!ready(tree) || !(tree.getLevel() instanceof ServerLevel level)) {
                return;
            }
            BlockPos heart = tree.getBlockPos();
            Long before = SAID.get(heart);
            if (before != null && level.getGameTime() - before < SAYS_EVERY && level.getGameTime() >= before) {
                return;
            }
            boolean heard = false;
            for (ServerPlayer player : level.players()) {
                if (player.blockPosition().closerThan(heart, HEARD)) {
                    player.sendOverlayMessage(Component.translatable("nerotrees.ancestor.ready"));
                    heard = true;
                }
            }
            if (heard) {
                SAID.put(heart.immutable(), level.getGameTime());
                level.sendParticles(ParticleTypes.END_ROD, heart.getX() + 0.5, heart.getY() + 4, heart.getZ() + 0.5, 30, 2, 2, 2,
                        0.02);
                level.playSound(null, heart, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5F, 0.5F);
            }
        }

        @Override
        public boolean wants(ItemStack stack) {
            return stack.isEmpty();
        }

        @Override
        public InteractionResult use(HeartBlockEntity tree, BlockPos pos, BlockState state, ServerPlayer player,
                InteractionHand hand, ItemStack stack) {
            if (!stack.isEmpty() || !player.isShiftKeyDown() || tree.data().stage != Stage.ELDER || tree.lifted()
                    || tree.woken()) {
                return InteractionResult.PASS;
            }
            ServerLevel level = (ServerLevel) player.level();
            BlockPos heart = tree.getBlockPos();
            if (!ready(tree)) {
                FarRoots.ask(level, heart, player);
                return InteractionResult.SUCCESS;
            }
            if (!ClaimChecks.mayInteract(player, level, heart) || !GroveGuard.mayTouch(player, level, heart)) {
                return InteractionResult.PASS;
            }
            if (depth(level, heart) < RootPlan.LEAST_DEPTH) {
                player.sendOverlayMessage(Component.translatable("nerotrees.ancestor.shallow"));
                return InteractionResult.SUCCESS;
            }
            Asked before = ASKED.remove(player.getUUID());
            if (before != null && before.tree().equals(heart) && level.getGameTime() <= before.until()) {
                agree(tree, player);
            } else {
                ASKED.values().removeIf(asked -> asked.until() < level.getGameTime());
                ASKED.put(player.getUUID(), new Asked(heart, level.getGameTime() + YES_LASTS));
                player.sendOverlayMessage(Component.translatable("nerotrees.ancestor.ask"));
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.6F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public boolean gone(HeartBlockEntity tree, @Nullable Cut cut) {
            // It has no leaves left to lose.
            return tree.data().stage == Stage.ANCESTOR;
        }
    }

    /** Somebody has let it go. */
    public static void agree(HeartBlockEntity tree, ServerPlayer player) {
        start(tree, player);
        if (Opening.of(tree) != null) {
            tree.setStage(Stage.ANCESTOR);
            player.sendOverlayMessage(Component.translatable("nerotrees.ancestor.agreed"));
            TreeMilestones.record(player, TreeMilestones.FIRST_ANCESTOR);
        }
    }
}
