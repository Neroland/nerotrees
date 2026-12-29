package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Dress;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.Placing;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.ModTags;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.species.TreeBlocks;

/** Picks the blocks of a tree up and puts them down again. Nothing here loads a chunk or drops anything. */
final class Handling {

    //? if >=1.21.5 {
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
    //?} else {
    /*static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    *///?}
    private static final int LOOKS = 10;
    private static final String GROUND = "ground";

    private Handling() {
    }

    /** Whether everything {@code pieces} would touch around a Heart is there. */
    static boolean loaded(ServerLevel level, BlockPos heart, List<Piece> pieces) {
        int wide = 0;
        for (Piece piece : pieces) {
            wide = Math.max(wide, Math.max(Math.abs(Cells.x(piece.cell())), Math.abs(Cells.z(piece.cell()))));
        }
        for (int x = heart.getX() - wide >> 4; x <= heart.getX() + wide >> 4; x++) {
            for (int z = heart.getZ() - wide >> 4; z <= heart.getZ() + wide >> 4; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The blocks of the tree itself that really stand there. Null when its plan is unknown or a part is not loaded. */
    static @Nullable List<Piece> tree(ServerLevel level, HeartBlockEntity heart, BlockState heartState) {
        Plan plan = heart.plan();
        Dress dress = heart.standing();
        if (plan == null || dress == null) {
            return null;
        }
        List<Piece> out = new ArrayList<>();
        Map<Integer, BlockState> ground = ground(level, heart.data().more);
        BlockPos at = heart.getBlockPos();
        for (int cell : plan.order()) {
            BlockPos pos = Move.at(at, cell);
            if (!level.isLoaded(pos)) {
                return null;
            }
            boolean own = cell == Cells.at(0, 0, 0);
            BlockState state = own ? heartState : level.getBlockState(pos);
            if (own || dress.owns(state)) {
                Part part = Voxel.part(plan.voxel(cell));
                BlockState was = ground.get(cell);
                out.add(new Piece(cell, state, was == null ? under(level, pos, Cells.y(cell), part) : was, null, false));
            }
        }
        return out;
    }

    /** What closes the hole where a root was: the ground around it. */
    private static BlockState under(ServerLevel level, BlockPos pos, int y, Part part) {
        if (!part.wooden() || y > 1) {
            return Blocks.AIR.defaultBlockState();
        }
        BlockState ground = null;
        int count = 0;
        for (Direction way : Direction.Plane.HORIZONTAL) {
            for (int far = 1; far <= LOOKS; far++) {
                BlockPos beside = pos.relative(way, far);
                BlockState state = level.isLoaded(beside) ? level.getBlockState(beside)
                        : Blocks.AIR.defaultBlockState();
                if (state.getBlock() instanceof LivingBlock) {
                    continue;
                }
                if (natural(state)) {
                    count++;
                    // Grass has died under the roots; it is what belongs here where there is any.
                    ground = ground == null || state.is(Blocks.GRASS_BLOCK) ? state : ground;
                }
                break;
            }
        }
        return ground == null || count < (y < 0 ? 2 : 4) ? Blocks.AIR.defaultBlockState() : ground;
    }

    /** What was there before a tree that has walked was put down on it: world data, by cell. */
    private static Map<Integer, BlockState> ground(ServerLevel level, CompoundTag more) {
        Map<Integer, BlockState> out = new LinkedHashMap<>();
        CompoundTag tag = Tags.part(more, GROUND);
        List<BlockState> kinds = new ArrayList<>();
        Tags.each(tag, "kinds", kind -> kinds.add(NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), kind)));
        int[] cells = Tags.ints(tag, "cells");
        int[] states = Tags.ints(tag, "states");
        for (int i = 0; i < Math.min(cells.length, states.length); i++) {
            if (states[i] >= 0 && states[i] < kinds.size()) {
                out.put(cells[i], kinds.get(states[i]));
            }
        }
        return out;
    }

    private static void remember(ServerLevel level, BlockPos at, Map<Integer, BlockState> found) {
        if (found.isEmpty() || !level.isLoaded(at) || !(level.getBlockEntity(at) instanceof HeartBlockEntity heart)) {
            return;
        }
        Map<Integer, BlockState> all = ground(level, heart.data().more);
        all.putAll(found);
        List<BlockState> known = new ArrayList<>();
        int[] cells = new int[all.size()];
        int[] states = new int[all.size()];
        int i = 0;
        for (Map.Entry<Integer, BlockState> one : all.entrySet()) {
            if (!known.contains(one.getValue())) {
                known.add(one.getValue());
            }
            cells[i] = one.getKey();
            states[i++] = known.indexOf(one.getValue());
        }
        ListTag kinds = new ListTag();
        known.forEach(state -> kinds.add(NbtUtils.writeBlockState(state)));
        CompoundTag tag = new CompoundTag();
        tag.put("kinds", kinds);
        tag.putIntArray("cells", cells);
        tag.putIntArray("states", states);
        heart.data().more.put(GROUND, tag);
        heart.setChanged();
    }

    /** Ground that is only earth once something stands on it. */
    private static boolean turf(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM);
    }

    /** Gives bare earth that a tree has left behind the green it had, or that the ground beside it has. */
    static void heal(ServerLevel level, BlockPos heart, CompoundTag tree, List<BlockPos> changed) {
        Map<Integer, BlockState> ground = ground(level, Tags.part(tree, "more"));
        LongSet seen = new LongOpenHashSet();
        for (BlockPos pos : List.copyOf(changed)) {
            for (BlockPos earth : List.of(pos, pos.below())) {
                if (!seen.add(earth.asLong()) || !level.getBlockState(earth).is(Blocks.DIRT)
                        || !level.isLoaded(earth.above()) || !bare(level, earth.above())) {
                    continue;
                }
                BlockState was = ground.get(Cells.at(earth.getX() - heart.getX(), earth.getY() - heart.getY(),
                        earth.getZ() - heart.getZ()));
                BlockState green = was != null && turf(was) ? was : beside(level, earth);
                if (green != null) {
                    level.setBlock(earth, green, QUIET);
                    changed.add(earth);
                }
            }
        }
    }

    private static boolean bare(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && !solid(level, pos, state);
    }

    /** The nearest green ground on about the same height. Null when there is none near. */
    private static @Nullable BlockState beside(ServerLevel level, BlockPos pos) {
        for (int far = 1; far <= LOOKS; far++) {
            for (Direction way : Direction.Plane.HORIZONTAL) {
                for (int y = 1; y >= -1; y--) {
                    BlockPos next = pos.relative(way, far).above(y);
                    if (level.isLoaded(next) && turf(level.getBlockState(next))) {
                        return level.getBlockState(next).getBlock().defaultBlockState();
                    }
                }
            }
        }
        return null;
    }

    /** Ground as the world made it. */
    static boolean natural(BlockState state) {
        return state.is(ModTags.ROOTS_PASS) || state.is(ModTags.GROWS_ON);
    }

    /** Whether it stops somebody who walks: not a flower, and not a carpet either. */
    static boolean solid(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getCollisionShape(level, pos).max(Direction.Axis.Y) > 0.3;
    }

    /** With everything in it. Null for a block that is only a block. */
    static @Nullable CompoundTag more(ServerLevel level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity == null ? null : entity.saveWithFullMetadata(level.registryAccess());
    }

    /** Takes every piece away that still is what it was. @return the places that changed */
    static List<BlockPos> sweep(ServerLevel level, BlockPos heart, List<Piece> pieces, Predicate<BlockPos> where,
            @Nullable Collection<Piece> swept) {
        List<BlockPos> out = new ArrayList<>();
        // What hangs on something goes before it.
        for (int i = pieces.size() - 1; i >= 0; i--) {
            Piece piece = pieces.get(i);
            BlockPos pos = Move.at(heart, piece.cell());
            if (!where.test(pos) || !is(level.getBlockState(pos), piece.state())) {
                continue;
            }
            if (level.getBlockEntity(pos) instanceof HeartBlockEntity tree) {
                tree.lift();
            }
            put(level, pos, piece.under(), null);
            out.add(pos);
            if (swept != null) {
                swept.add(piece);
            }
        }
        return out;
    }

    /** Whether it is that block. How it is turned or lit may have changed a little meanwhile. */
    static boolean is(BlockState now, BlockState was) {
        return now.is(was.getBlock());
    }

    private static void put(ServerLevel level, BlockPos pos, BlockState state, @Nullable CompoundTag more) {
        BlockEntity old = level.getBlockEntity(pos);
        if (old instanceof Clearable full) {
            full.clearContent();
        }
        if (old != null) {
            level.removeBlockEntity(pos);
        }
        level.setBlock(pos, state, QUIET);
        if (more != null) {
            BlockEntity entity = BlockEntity.loadStatic(pos, state, more.copy(), level.registryAccess());
            if (entity != null) {
                level.setBlockEntity(entity);
            }
        }
    }

    /**
     * Puts the tree and everything on it down.
     *
     * @param where the places it may touch now
     * @return the places that changed
     */
    static List<BlockPos> plant(ServerLevel level, Move move, Predicate<BlockPos> where) {
        List<BlockPos> out = new ArrayList<>();
        List<Piece> pieces = move.pieces(level);
        Map<Integer, BlockState> ground = new LinkedHashMap<>();
        for (Piece piece : pieces) {
            BlockPos pos = Move.at(move.to, piece.cell());
            if (piece.load() || piece.cell() == Cells.at(0, 0, 0) || !where.test(pos)) {
                continue;
            }
            BlockState there = level.getBlockState(pos);
            boolean wood = piece.state().getBlock() instanceof LivingBlock living && living.wooden();
            if (Placing.may(there, wood ? Part.WOOD : Part.LEAF, Cells.y(piece.cell()))
                    || wood && Cells.y(piece.cell()) < 0 && natural(there)) {
                if (wood && natural(there)) {
                    ground.put(piece.cell(), there);
                }
                BlockState below = level.getBlockState(pos.below());
                if (wood && turf(below)) {
                    ground.put(Cells.at(Cells.x(piece.cell()), Cells.y(piece.cell()) - 1, Cells.z(piece.cell())), below);
                }
                put(level, pos, piece.state(), null);
                out.add(pos);
            }
        }
        if (where.test(move.to)) {
            heart(level, move);
            out.add(move.to);
        }
        remember(level, move.to, ground);
        for (Piece piece : pieces) {
            BlockPos pos = Move.at(move.to, piece.cell());
            if (!piece.load() || !where.test(pos)) {
                continue;
            }
            BlockState there = level.getBlockState(pos);
            if (Placing.free(there) || there.getBlock() instanceof LivingBlock) {
                put(level, pos, piece.state(), piece.more());
            } else {
                // Somebody built there meanwhile. Nothing is lost.
                aside(level, pos, piece);
            }
            out.add(pos);
        }
        return out;
    }

    private static void heart(ServerLevel level, Move move) {
        TreeData tree = TreeData.load(move.tree);
        Species species = SpeciesCatalog.of(level.getServer()).get(tree.species);
        if (species == null) {
            return;
        }
        BlockState there = level.getBlockState(move.to);
        if (!Placing.free(there) && !(there.getBlock() instanceof LivingBlock) && !natural(there)
                && there.getFluidState().isEmpty()) {
            level.destroyBlock(move.to, true);
        }
        tree.more.remove(GROUND);
        put(level, move.to, TreeBlocks.of(species).heart(tree.shown > 0), null);
        if (level.getBlockEntity(move.to) instanceof HeartBlockEntity heart) {
            heart.take(tree);
        }
    }

    /** Puts a block that has lost its place, with everything in it, into the nearest free one above. */
    private static void aside(ServerLevel level, BlockPos pos, Piece piece) {
        for (int y = 1; y < 128; y++) {
            BlockPos above = pos.above(y);
            if (level.getBlockState(above).isAir()) {
                put(level, above, piece.state(), piece.more());
                return;
            }
        }
        throw new IllegalStateException("no place for a block that was carried");
    }

    /** Tells the blocks beside the places that changed. */
    static void settle(ServerLevel level, List<BlockPos> changed) {
        for (BlockPos pos : changed) {
            level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        }
        LongSet seen = new LongOpenHashSet();
        for (BlockPos pos : changed) {
            for (Direction way : Direction.values()) {
                BlockPos beside = pos.relative(way);
                // Only what is not part of the change looks round: a chest beside a chest, water beside a hole.
                if (seen.add(beside.asLong()) && level.isLoaded(beside)) {
                    BlockState state = level.getBlockState(beside);
                    if (!state.isAir() && !(state.getBlock() instanceof LivingBlock)) {
                        BlockState next = Block.updateFromNeighbourShapes(state, level, beside);
                        Block.updateOrDestroy(state, next, level, beside, Block.UPDATE_ALL);
                        if (!next.getFluidState().isEmpty()) {
                            level.scheduleTick(beside, next.getFluidState().getType(),
                                    next.getFluidState().getType().getTickDelay(level));
                        }
                    }
                }
            }
        }
    }
}
