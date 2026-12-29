package za.co.neroland.nerotrees.ancestor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.heart.Dress;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.content.AncestorContent;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;
import za.co.neroland.nerotrees.roots.Bit;
import za.co.neroland.nerotrees.roots.Roots;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * One tree on its way to being an Ancestor: it lets its leaves go and turns silver, then its roots swell from the trunk
 * outwards, and then they hollow out from the ends back to the trunk, where the door opens last of all. How far it has come
 * is kept with the tree after every step, so it goes on where it stopped. It works in loaded chunks only.
 */
final class Opening {

    static final String KEPT = "ancestor";
    /** The steps, in order. */
    static final int LETTING_GO = 0;
    static final int SWELLING = 1;
    static final int DRAINING = 2;
    static final int HOLLOWING = 3;
    static final int DONE = 4;

    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Direction[] AROUND = Direction.values();
    /** So many places it looks at in one tick, whether or not they change. */
    private static final int LOOKS = 900;
    /** Looking for what somebody may have built near a place counts as so many looks. */
    private static final int LOOKS_ROUND = 12;
    /** After so many nanoseconds the rest waits for the next tick. */
    private static final long LONGEST = 180_000;
    private static final int HUMS_EVERY = 90;

    final HeartBlockEntity tree;
    private final ServerLevel level;
    private final BlockPos heart;
    private final CompoundTag kept;
    private final AncestorStory story;
    private final CompletableFuture<Made> made;
    private final BitSet done;
    private final LongList allowed;
    private int step;
    private int cursor;

    /** The piece in work, or -1. */
    private int piece = -1;
    private @Nullable CompletableFuture<Cut> slice;
    private @Nullable Cut now;
    private boolean wall;
    /** The cells of the tree while it lets its leaves go. */
    private int @Nullable [] order;
    private int looks;

    /** A piece, with its hollow and its walls to look things up in. Made away from the server thread. */
    private record Cut(Roots.Slice slice, IntOpenHashSet rooms, IntOpenHashSet walls) {

        static Cut of(Roots roots, int x, int z) {
            Roots.Slice slice = roots.slice(x, z);
            return new Cut(slice, new IntOpenHashSet(slice.hollow()), new IntOpenHashSet(slice.shell()));
        }
    }

    /** The roots, their pieces from the trunk outwards, and what they look like. */
    private record Made(Roots roots, List<int[]> pieces, RootDress dress) {

        static Made of(AncestorStory story, SpeciesCatalog species, int x0, int z0) {
            Roots roots = new Roots(story.plan());
            List<int[]> pieces = new ArrayList<>(roots.pieces(x0, z0));
            pieces.sort(Comparator.comparingInt((int[] one) -> far(one)).thenComparingInt(one -> one[0])
                    .thenComparingInt(one -> one[1]));
            RootDress dress = new RootDress(story, roots.heart(), species);
            if (!pieces.isEmpty()) {
                // Everything that is asked for the first time takes its time, so that happens here.
                Roots.Slice first = roots.slice(pieces.get(0)[0], pieces.get(0)[1]);
                dress.all(first.shell(), first.shellBits());
                dress.all(first.hollow(), first.hollowBits());
            }
            return new Made(roots, pieces, dress);
        }
    }

    /** The chunks that were somebody's when the tree was asked, and whose people allowed it. */
    private record LongList(long[] all) {
        boolean has(long one) {
            return Arrays.stream(all).anyMatch(at -> at == one);
        }
    }

    private Opening(HeartBlockEntity tree, CompoundTag kept, AncestorStory story) {
        this.tree = tree;
        this.level = (ServerLevel) java.util.Objects.requireNonNull(tree.getLevel());
        this.heart = tree.getBlockPos();
        this.kept = kept;
        this.story = story;
        this.step = Tags.number(kept, "step", 0);
        this.cursor = Tags.number(kept, "cursor", 0);
        this.done = BitSet.valueOf(Tags.bytes(kept, "done"));
        long[] chunks = new long[Tags.bytes(kept, "allowed").length / 2];
        byte[] raw = Tags.bytes(kept, "allowed");
        for (int i = 0; i < chunks.length; i++) {
            chunks[i] = ChunkPos.pack((heart.getX() >> 4) + raw[2 * i], (heart.getZ() >> 4) + raw[2 * i + 1]);
        }
        this.allowed = new LongList(chunks);
        SpeciesCatalog species = SpeciesCatalog.of(level);
        this.made = CompletableFuture.supplyAsync(() -> Made.of(story, species, -(heart.getX() & 15), -(heart.getZ() & 15)),
                Util.backgroundExecutor());
    }

    /** Null when the tree is none, or has finished. */
    static @Nullable Opening of(HeartBlockEntity tree) {
        CompoundTag kept = Tags.part(tree.data().more, KEPT);
        AncestorStory story = kept.isEmpty() ? null : AncestorStory.load(Tags.part(kept, "story"));
        return story == null || Tags.number(kept, "step", 0) >= DONE ? null : new Opening(tree, kept, story);
    }

    /** Writes into the tree what its roots will be. {@link #of} finds it there. */
    static void begin(HeartBlockEntity tree, AncestorStory story, byte[] allowed, int step) {
        CompoundTag kept = new CompoundTag();
        kept.put("story", story.save());
        kept.putInt("step", step);
        kept.putByteArray("allowed", allowed);
        tree.data().more.put(KEPT, kept);
        tree.changed();
    }

    /** One whose roots have been open for ages. */
    static void finished(TreeData tree, AncestorStory story) {
        CompoundTag kept = new CompoundTag();
        kept.put("story", story.save());
        kept.putInt("step", DONE);
        tree.more.put(KEPT, kept);
    }

    static int step(HeartBlockEntity tree) {
        return Tags.number(Tags.part(tree.data().more, KEPT), "step", 0);
    }

    AncestorStory story() {
        return story;
    }

    private void keep() {
        kept.putInt("step", step);
        kept.putInt("cursor", cursor);
        kept.putByteArray("done", done.toByteArray());
        tree.data().more.put(KEPT, kept);
        tree.changed();
    }

    private void next(int to) {
        step = to;
        cursor = 0;
        done.clear();
        piece = -1;
        slice = null;
        now = null;
        order = null;
        keep();
    }

    boolean over() {
        return tree.isRemoved() || tree.lifted() || step >= DONE;
    }

    /** Changes whenever it gets on, also through ground where there is nothing to do. */
    long progress() {
        return ((long) step << 56) + ((long) done.cardinality() << 32) + cursor;
    }

    /** Waits for all that is worked out elsewhere. */
    void await() {
        made.join();
        if (slice != null) {
            slice.join();
        }
    }

    /** @return how many of {@code blocks} it has used */
    int work(int blocks, int looks) {
        if (over() || tree.growing() || !made.isDone()) {
            return 0;
        }
        this.looks = looks;
        long until = looks == Integer.MAX_VALUE ? Long.MAX_VALUE : System.nanoTime() + LONGEST;
        int used = step == LETTING_GO ? letGo(blocks, until) : dig(blocks, until);
        if (used > 0 && step < DONE) {
            keep();
        }
        if (level.getGameTime() % HUMS_EVERY == 0) {
            hum();
        }
        return used;
    }

    /** @param warm how warm the game has become, 0 to 1: a fresh one takes far longer for the same work */
    int work(int blocks, float warm) {
        return work(Math.max(1, Math.round(blocks * warm)), Math.max(LOOKS_ROUND, Math.round(LOOKS * warm)));
    }

    private boolean late(long until) {
        return until != Long.MAX_VALUE && System.nanoTime() - until > 0;
    }

    private int letGo(int blocks, long until) {
        Plan plan = tree.plan();
        Dress stands = tree.standing();
        if (plan == null || stands == null) {
            return 0;
        }
        int[] order = this.order;
        if (order == null) {
            order = plan.order();
            this.order = order;
        }
        if (cursor == 0) {
            farewell(plan);
        }
        int used = 0;
        while (looks-- > 0 && used < blocks && cursor < order.length && !late(until)) {
            BlockPos pos = tree.posOf(order[order.length - 1 - cursor]);
            if (!level.isLoaded(pos)) {
                return used;
            }
            cursor++;
            BlockState state = level.getBlockState(pos);
            if (pos.equals(heart) || state.hasBlockEntity()) {
                continue;
            }
            if (stands.isGreen(state)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                if (level.getRandom().nextInt(3) == 0) {
                    Block.dropResources(state, level, pos);
                }
                if (level.getRandom().nextInt(4) == 0) {
                    level.sendParticles(ParticleTypes.CHERRY_LEAVES, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 2,
                            0.5, 0.2, 0.5, 0);
                    level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.5F, 0.8F);
                }
                used++;
            } else if (stands.isWood(state)) {
                BlockState silver = AncestorContent.SILVER_BARK.get().defaultBlockState();
                if (state.hasProperty(RotatedPillarBlock.AXIS)) {
                    silver = silver.setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS));
                }
                level.setBlock(pos, silver, QUIET);
                if (level.getRandom().nextInt(6) == 0) {
                    level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.6,
                            0.6, 0.6, 0.01);
                }
                used++;
            }
        }
        if (cursor >= order.length) {
            next(SWELLING);
        }
        return used;
    }

    /** It blooms a last time, and gives what it has. */
    private void farewell(Plan plan) {
        int high = Math.max(4, plan.height());
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, heart.getX() + 0.5, heart.getY() + high * 0.8, heart.getZ() + 0.5, 400,
                7, high * 0.25, 7, 0.02);
        level.sendParticles(ParticleTypes.END_ROD, heart.getX() + 0.5, heart.getY() + high * 0.6, heart.getZ() + 0.5, 80, 5,
                high * 0.3, 5, 0.02);
        level.playSound(null, heart, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2, 0.6F);
        level.playSound(null, heart, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 2, 0.6F);
        Species gives = SpeciesCatalog.of(level).get(tree.data().gift);
        BlockPos foot = heart.offset(way().getStepX() * 3, 1, way().getStepZ() * 3);
        SpeciesContent.Set set = SpeciesContent.of(tree.data().species.getPath());
        if (set != null) {
            ItemStack seeds = new ItemStack(set.seed().get(), 2);
            tree.traits().put(seeds);
            Block.popResource(level, foot, seeds);
        }
        if (gives != null) {
            BuiltInRegistries.ITEM.getOptional(gives.gift())
                    .ifPresent(item -> Block.popResource(level, foot, new ItemStack(item, 6)));
        }
    }

    private Direction way() {
        return switch (story.plan().way()) {
            case 0 -> Direction.NORTH;
            case 1 -> Direction.EAST;
            case 2 -> Direction.SOUTH;
            default -> Direction.WEST;
        };
    }

    private void hum() {
        level.playSound(null, heart, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2.5F, 0.5F);
        int x = heart.getX() + level.getRandom().nextInt(33) - 16;
        int z = heart.getZ() + level.getRandom().nextInt(33) - 16;
        BlockPos at = new BlockPos(x, heart.getY(), z);
        if (level.isLoaded(at)) {
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            level.sendParticles(ParticleTypes.WAX_ON, x + 0.5, y + 0.2, z + 0.5, 12, 2.5, 0.1, 2.5, 0.05);
        }
    }

    private int dig(int blocks, long until) {
        Roots roots = made.join().roots();
        List<int[]> all = made.join().pieces();
        int used = 0;
        while (used < blocks && looks > 0 && step < DONE && !late(until)) {
            if (piece < 0 && !choose(all)) {
                return used;
            }
            if (slice == null) {
                int[] first = all.get(piece);
                slice = CompletableFuture.supplyAsync(() -> Cut.of(roots, first[0], first[1]), Util.backgroundExecutor());
            }
            if (!slice.isDone()) {
                return used;
            }
            if (!ready(all.get(piece))) {
                // It comes back to this one when its chunks are there again.
                piece = -1;
                slice = null;
                return used;
            }
            if (now == null) {
                now = slice.join();
                wall = closed(all.get(piece));
            }
            Roots.Slice made = now.slice();
            int[] cells = step == SWELLING ? made.shell() : made.hollow();
            int[] bits = step == SWELLING ? made.shellBits() : made.hollowBits();
            if (wall) {
                cursor = cells.length;
            }
            while (cursor < cells.length && used < blocks && looks > 0 && !late(until)) {
                looks--;
                int cell = cells[cursor];
                int bit = bits[cursor];
                cursor++;
                if (switch (step) {
                    case SWELLING -> swell(cell, bit);
                    case DRAINING -> drain(cell);
                    default -> hollow(cell, bit);
                }) {
                    used++;
                }
            }
            if (cursor >= cells.length) {
                done.set(piece);
                cursor = 0;
                kept.putInt("piece", -1);
                piece = -1;
                slice = null;
                if (done.cardinality() == all.size()) {
                    finished();
                }
            }
        }
        return used;
    }

    private static int far(int[] one) {
        int x = one[0] + 8;
        int z = one[1] + 8;
        return x * x + z * z;
    }

    /** Swelling goes outwards, the rest comes back to the trunk. False when none of what is left is loaded. */
    private boolean choose(List<int[]> all) {
        now = null;
        int before = Tags.number(kept, "piece", -1);
        if (before >= 0 && before < all.size() && !done.get(before) && ready(all.get(before))) {
            piece = before;
            return true;
        }
        for (int i = 0; i < all.size(); i++) {
            int one = step == SWELLING ? i : all.size() - 1 - i;
            if (!done.get(one) && ready(all.get(one))) {
                piece = one;
                cursor = 0;
                kept.putInt("piece", one);
                return true;
            }
        }
        return false;
    }

    /** Whether the chunk of a piece and all round it are loaded. */
    private boolean ready(int[] first) {
        int x = heart.getX() + first[0] >> 4;
        int z = heart.getZ() + first[1] >> 4;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.hasChunk(x + dx, z + dz)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether the piece lies on ground of others, who were not asked. */
    private boolean closed(int[] first) {
        BlockPos middle = heart.offset(first[0] + 8, 0, first[1] + 8);
        return ClaimChecks.isProtected(level, middle)
                && !allowed.has(ChunkPos.pack(middle.getX() >> 4, middle.getZ() >> 4));
    }

    private void finished() {
        if (step < HOLLOWING) {
            next(step + 1);
            return;
        }
        next(DONE);
        BlockPos door = tree.posOf(made.join().roots().doorstep());
        level.playSound(null, door, SoundEvents.CREAKING_HEART_SPAWN, SoundSource.BLOCKS, 2, 0.6F);
        level.playSound(null, door, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 2, 0.8F);
        level.sendParticles(ParticleTypes.END_ROD, door.getX() + 0.5, door.getY() + 1.5, door.getZ() + 0.5, 60, 1, 1.2, 1, 0.06);
        Openings.opened(level, door);
    }

    /** Whether it is a piece of this tree's own trunk. */
    private boolean mine(BlockPos pos, BlockState state) {
        Dress stands = tree.standing();
        return (stands != null && stands.isWood(state) || state.is(AncestorContent.SILVER_BARK.get())) && tree.has(pos);
    }

    private boolean set(BlockPos pos, BlockState now, BlockState to) {
        return now != to && level.setBlock(pos, to, QUIET);
    }

    private boolean nearBuilt(BlockPos pos) {
        looks -= LOOKS_ROUND;
        return RootGround.nearBuilt(level, pos);
    }

    private boolean swell(int cell, int bit) {
        BlockPos pos = tree.posOf(cell);
        BlockState now = level.getBlockState(pos);
        BlockState to = made.join().dress().state(cell, bit);
        if (now == to || level.isOutsideBuildHeight(pos) || !RootGround.passes(now, false)
                || nearBuilt(pos)) {
            return false;
        }
        return set(pos, now, to);
    }

    private boolean drain(int cell) {
        BlockPos pos = tree.posOf(cell);
        BlockState now = level.getBlockState(pos);
        return !now.getFluidState().isEmpty() && now.canBeReplaced() && !nearBuilt(pos)
                && set(pos, now, Blocks.AIR.defaultBlockState());
    }

    private boolean hollow(int cell, int bit) {
        BlockPos pos = tree.posOf(cell);
        BlockState now = level.getBlockState(pos);
        BlockState to = made.join().dress().state(cell, bit);
        if (now == to || level.isOutsideBuildHeight(pos)) {
            return false;
        }
        boolean own = mine(pos, now) && !now.hasBlockEntity();
        if (!own && !RootGround.passes(now, true) || !own && nearBuilt(pos)) {
            return false;
        }
        if (Bit.bit(bit) != Bit.WATER && !sealed(pos, cell)) {
            to = AncestorContent.ROOT_WOOD.get().defaultBlockState();
        }
        if (!set(pos, now, to)) {
            return false;
        }
        settle(pos, to);
        return true;
    }

    /** Whether nothing would run, fall or lead into the room here. */
    private boolean sealed(BlockPos pos, int cell) {
        Cut planned = java.util.Objects.requireNonNull(now);
        for (Direction side : AROUND) {
            int beside = Cells.move(cell, side.getStepX(), side.getStepY(), side.getStepZ());
            if (planned.rooms().contains(beside)) {
                continue;
            }
            BlockState next = level.getBlockState(pos.relative(side));
            if (!next.getFluidState().isEmpty() || planned.walls().contains(beside)
                    && !RootGround.holds(next)) {
                return false;
            }
        }
        return true;
    }

    private void settle(BlockPos pos, BlockState to) {
        if (RootDress.hangsBelowOne(to, level.getBlockState(pos.above()))) {
            level.setBlock(pos.above(), RootDress.further(to), QUIET);
        } else if (to.is(AncestorContent.ANCESTOR_HEART.get())
                && level.getBlockEntity(pos) instanceof AncestorHeartEntity great) {
            great.belongs(story, made.join().roots(), heart);
        } else if (level.getRandom().nextInt(24) == 0 && to.isAir()) {
            level.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.3, 0.3, 0.3,
                    0.02);
        }
    }
}
