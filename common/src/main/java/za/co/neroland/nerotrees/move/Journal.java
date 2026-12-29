package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.compat.Tags;

/**
 * Every tree that is not in the world as blocks right now, or was not a moment ago. A page is written, and saved to disk,
 * before the first block moves, and torn out once the chunks around it have been saved as they are now. World data: no
 * player is in it.
 */
public final class Journal extends SavedData {

    static final Identifier ID = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "moving");

    private static final Codec<Journal> CODEC = CompoundTag.CODEC.xmap(Journal::load, Journal::save);

    private final Map<Integer, Move> moves = new TreeMap<>();
    private int next = 1;

    Journal() {
    }

    static Journal of(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), Types.TYPE, Journal::new, ID.toString());
    }

    /** In a class of its own, so that tests without a game never make it. */
    private static final class Types {
        private static final SavedDataType<Journal> TYPE = SavedDataCompat.type(ID, Journal::new, CODEC);
    }

    int nextId() {
        return next++;
    }

    Collection<Move> moves() {
        return moves.values();
    }

    void add(Move move) {
        moves.put(move.id, move);
        setDirty();
    }

    void remove(Move move) {
        moves.remove(move.id);
        setDirty();
    }

    void phase(Move move, Phase phase) {
        move.phase = phase;
        setDirty();
    }

    /** To disk, now. */
    void saveNow(MinecraftServer server) {
        setDirty();
        SavedDataCompat.saveNow(server.overworld());
    }

    /** Reads again what it would have written. */
    void again() {
        Journal read = load(save());
        moves.clear();
        moves.putAll(read.moves);
    }

    private static Journal load(CompoundTag tag) {
        Journal out = new Journal();
        out.next = Math.max(1, Tags.number(tag, "next", 1));
        Tags.each(tag, "moves", one -> {
            Move move = Move.load(one);
            out.moves.put(move.id, move);
        });
        return out;
    }

    private CompoundTag save() {
        CompoundTag out = new CompoundTag();
        out.putInt("next", next);
        ListTag all = new ListTag();
        for (Move move : new ArrayList<>(moves.values())) {
            all.add(move.save());
        }
        out.put("moves", all);
        return out;
    }
}
