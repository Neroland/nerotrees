package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grow.Cells;

/**
 * A page of the journal: a tree on its way from one place to another, or falling, with every one of its blocks. No
 * player is in it.
 */
final class Move {

    final int id;
    final boolean walk;
    final String dimension;
    final BlockPos from;
    /** The same as {@link #from} for a tree that falls. */
    BlockPos to;
    Phase phase;
    /** The tree as {@link za.co.neroland.nerotrees.heart.TreeData#save} writes it. */
    final CompoundTag tree;
    private final CompoundTag blocks;
    private @Nullable List<Piece> pieces;

    // Only while the game runs.

    /** The chunks this page is still about. True: it has been looked at and only waits to be saved. */
    @Nullable Long2BooleanOpenHashMap open;
    /**
     * What the disk still says of a tree that has fallen: its drops lie there, but the world has not been saved since.
     * After a crash they would be gone, so it falls once more. Null when they are saved.
     */
    @Nullable Phase unsaved;
    /** It is moving right now, and whoever moves it looks after it. */
    boolean live;

    Move(int id, boolean walk, String dimension, BlockPos from, BlockPos to, CompoundTag tree, List<Piece> pieces) {
        this.id = id;
        this.walk = walk;
        this.dimension = dimension;
        this.from = from;
        this.to = to;
        this.tree = tree;
        this.phase = Phase.PREPARED;
        this.pieces = List.copyOf(pieces);
        this.blocks = write(pieces);
    }

    private Move(CompoundTag tag) {
        id = Tags.number(tag, "id", 0);
        walk = Tags.number(tag, "walk", 0) != 0;
        dimension = Tags.text(tag, "dimension", "");
        from = BlockPos.of(Tags.large(tag, "from", 0));
        to = BlockPos.of(Tags.large(tag, "to", 0));
        phase = Phase.byNumber(Tags.number(tag, "phase", 0));
        tree = Tags.part(tag, "tree");
        blocks = Tags.part(tag, "blocks");
    }

    static Move load(CompoundTag tag) {
        return new Move(tag);
    }

    CompoundTag save() {
        CompoundTag out = new CompoundTag();
        out.putInt("id", id);
        out.putInt("walk", walk ? 1 : 0);
        out.putString("dimension", dimension);
        out.putLong("from", from.asLong());
        out.putLong("to", to.asLong());
        out.putInt("phase", (unsaved == null ? phase : unsaved).ordinal());
        out.put("tree", tree);
        out.put("blocks", blocks);
        return out;
    }

    private static CompoundTag write(List<Piece> pieces) {
        Map<BlockState, Integer> known = new LinkedHashMap<>();
        int[] cells = new int[pieces.size()];
        int[] states = new int[pieces.size()];
        int[] unders = new int[pieces.size()];
        byte[] load = new byte[pieces.size()];
        ListTag more = new ListTag();
        for (int i = 0; i < cells.length; i++) {
            Piece piece = pieces.get(i);
            cells[i] = piece.cell();
            states[i] = known.computeIfAbsent(piece.state(), state -> known.size());
            unders[i] = known.computeIfAbsent(piece.under(), state -> known.size());
            load[i] = (byte) (piece.load() ? 1 : 0);
            if (piece.more() != null) {
                CompoundTag one = new CompoundTag();
                one.putInt("piece", i);
                one.put("block", piece.more());
                more.add(one);
            }
        }
        ListTag kinds = new ListTag();
        known.keySet().forEach(state -> kinds.add(NbtUtils.writeBlockState(state)));
        CompoundTag out = new CompoundTag();
        out.put("kinds", kinds);
        out.putIntArray("cells", cells);
        out.putIntArray("states", states);
        out.putIntArray("unders", unders);
        out.putByteArray("load", load);
        out.put("more", more);
        return out;
    }

    /** Every block, the wood of the tree first. */
    List<Piece> pieces(ServerLevel level) {
        if (pieces == null) {
            List<BlockState> kinds = new ArrayList<>();
            Tags.each(blocks, "kinds",
                    kind -> kinds.add(NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), kind)));
            int[] cells = Tags.ints(blocks, "cells");
            int[] states = Tags.ints(blocks, "states");
            int[] unders = Tags.ints(blocks, "unders");
            byte[] load = Tags.bytes(blocks, "load");
            CompoundTag[] more = new CompoundTag[cells.length];
            Tags.each(blocks, "more", one -> {
                int at = Tags.number(one, "piece", -1);
                if (at >= 0 && at < more.length) {
                    more[at] = Tags.part(one, "block");
                }
            });
            List<Piece> out = new ArrayList<>(cells.length);
            for (int i = 0; i < cells.length; i++) {
                out.add(new Piece(cells[i], kinds.get(states[i]), kinds.get(unders[i]), more[i], load[i] != 0));
            }
            pieces = List.copyOf(out);
        }
        return pieces;
    }

    @Nullable ServerLevel level(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            if (name(level).equals(dimension)) {
                return level;
            }
        }
        return null;
    }

    static String name(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    static BlockPos at(BlockPos heart, int cell) {
        return heart.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
    }

    static long chunk(BlockPos pos) {
        return ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
    }

    /** The chunks that have, had or get a block of it. */
    LongOpenHashSet chunks(ServerLevel level) {
        LongOpenHashSet out = new LongOpenHashSet();
        for (Piece piece : pieces(level)) {
            out.add(chunk(at(from, piece.cell())));
            out.add(chunk(at(to, piece.cell())));
        }
        return out;
    }
}
