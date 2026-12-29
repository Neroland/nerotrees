package za.co.neroland.nerotrees.move;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.objects.ObjectIterator;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/**
 * All trees that fall or walk. At most {@link #MOST} do at the same time; the others wait their turn. After the game has
 * stopped at a bad moment it puts right what the {@link Journal} still knows. Server thread only.
 */
public final class Moves {

    public static final int MOST = 4;

    /** A tree on its way, or about to be. */
    interface Running {
        /** Whether it wants to begin now. Asked every tick while it waits; it may think about its way meanwhile. */
        boolean ready();

        /** False when it has given up. */
        boolean begin();

        /** @return whether there is more to do */
        boolean tick();

        /** Comes to its end at once: the server stops. Also for one that still waits. */
        void finish();
    }

    private static final List<Running> RUNNING = new ArrayList<>();
    private static final ArrayDeque<Running> WAITING = new ArrayDeque<>();

    private Moves() {
    }

    /** Common init. */
    public static void init() {
        Groves.listen(new Falling());
        Groves.breakRule(Falling::speed);
        Groves.ticker(Moves::tick);
    }

    /** How many trees fall or walk right now. */
    public static int running() {
        return RUNNING.size();
    }

    /** Whether nothing moves, waits or has to be put right any more. */
    public static boolean calm(MinecraftServer server) {
        return RUNNING.isEmpty() && WAITING.isEmpty() && Journal.of(server).moves().isEmpty();
    }

    /** Whether that tree has been called already. */
    static boolean goes(HeartBlockEntity tree) {
        return java.util.stream.Stream.concat(RUNNING.stream(), WAITING.stream())
                .anyMatch(one -> one instanceof Walking walks && walks.tree() == tree);
    }

    static void add(Running move) {
        WAITING.add(move);
    }

    /** Whether the journal still needs the last move of the tree whose Heart is here. */
    static boolean written(ServerLevel level, BlockPos heart) {
        String name = Move.name(level);
        for (Move move : Journal.of(level.getServer()).moves()) {
            if (move.walk && move.to.equals(heart) && move.dimension.equals(name)) {
                return true;
            }
        }
        return false;
    }

    private static void tick(MinecraftServer server) {
        for (int left = WAITING.size(); left > 0; left--) {
            Running next = WAITING.poll();
            try {
                if (!next.ready() || RUNNING.size() >= MOST) {
                    WAITING.add(next);
                } else if (next.begin()) {
                    RUNNING.add(next);
                }
            } catch (RuntimeException e) {
                failed(e, "begin");
                next.finish();
            }
        }
        for (Running move : List.copyOf(RUNNING)) {
            boolean more;
            try {
                more = move.tick();
            } catch (RuntimeException e) {
                failed(e, "tick");
                more = false;
                move.finish();
            }
            if (!more) {
                RUNNING.remove(move);
            }
        }
        Journal journal = Journal.of(server);
        if (!journal.moves().isEmpty()) {
            for (Move move : List.copyOf(journal.moves())) {
                try {
                    settle(server, journal, move);
                } catch (RuntimeException e) {
                    failed(e, "journal");
                }
            }
        }
    }

    static void failed(RuntimeException e, String what) {
        // What it was, never where.
        NeroTreesCommon.LOGGER.warn("[NeroTrees] A tree that moves had a problem ({}): {}", what, e.getClass().getName());
        NeroTreesTelemetry.captureHandledException(e, "moves", what);
    }

    /** The server is going: every tree comes to its end now. */
    public static void stop(MinecraftServer server) {
        List<Running> all = new ArrayList<>(RUNNING);
        all.addAll(WAITING);
        forget();
        for (Running move : all) {
            try {
                move.finish();
            } catch (RuntimeException e) {
                // The journal has it; it is put right the next time.
                failed(e, "stop");
            }
        }
    }

    /** For tests: as if the game had been killed. The journal goes on from what is on the disk. */
    public static void crash(MinecraftServer server) {
        forget();
        Journal.of(server).again();
    }

    /** For tests: how far the journal is with every tree it knows. */
    public static List<Phase> phases(MinecraftServer server) {
        return Journal.of(server).moves().stream().map(move -> move.phase).toList();
    }

    /** The world has just been saved, with everything that lies on the ground. */
    public static void saved(ServerLevel level) {
        Journal journal = Journal.of(level.getServer());
        String name = Move.name(level);
        boolean any = false;
        for (Move move : journal.moves()) {
            if (move.unsaved != null && move.dimension.equals(name)) {
                move.unsaved = null;
                any = true;
            }
        }
        if (any) {
            journal.saveNow(level.getServer());
        }
    }

    private static void forget() {
        RUNNING.clear();
        WAITING.clear();
    }

    // The journal.

    static @Nullable LevelChunk chunk(ServerLevel level, long chunk) {
        return level.getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk));
    }

    /** From now on every chunk it touches only has to be saved. */
    static void watch(ServerLevel level, Move move) {
        Long2BooleanOpenHashMap open = new Long2BooleanOpenHashMap();
        for (LongIterator it = move.chunks(level).iterator(); it.hasNext();) {
            open.put(it.nextLong(), true);
        }
        move.open = open;
    }

    private static void settle(MinecraftServer server, Journal journal, Move move) {
        ServerLevel level = move.level(server);
        if (level == null) {
            return;
        }
        Long2BooleanOpenHashMap open = move.open;
        if (open == null) {
            if (move.live) {
                return;
            }
            // The game has been away. Back to where it surely had room.
            if (move.phase != Phase.DONE) {
                move.to = move.from;
            }
            open = new Long2BooleanOpenHashMap();
            for (LongIterator it = move.chunks(level).iterator(); it.hasNext();) {
                open.put(it.nextLong(), false);
            }
            move.open = open;
        }
        if (!move.live && move.phase != Phase.DONE) {
            for (long chunk : open.keySet()) {
                if (chunk(level, chunk) == null || !level.areEntitiesLoaded(chunk)) {
                    return;
                }
            }
            recover(server, level, journal, move);
            return;
        }
        for (ObjectIterator<Long2BooleanMap.Entry> it = open.long2BooleanEntrySet().iterator(); it.hasNext();) {
            Long2BooleanMap.Entry entry = it.next();
            LevelChunk chunk = chunk(level, entry.getLongKey());
            if (entry.getBooleanValue()) {
                if (chunk == null || !chunk.isUnsaved()) {
                    it.remove();
                }
            } else if (chunk != null) {
                check(level, move, entry.getLongKey());
                entry.setValue(true);
            }
        }
        if (open.isEmpty()) {
            if (move.phase == Phase.DONE) {
                if (move.unsaved == null) {
                    journal.remove(move);
                }
            } else if (move.phase == Phase.PREPARED) {
                journal.phase(move, Phase.MOVING);
                journal.saveNow(server);
            }
        }
    }

    /** The tree is nowhere, or half there: puts it back, or lets it lie where it fell. */
    private static void recover(MinecraftServer server, ServerLevel level, Journal journal, Move move) {
        List<Piece> pieces = move.pieces(level);
        List<BlockPos> changed = new ArrayList<>();
        Phase was = move.phase;
        if (was == Phase.PREPARED) {
            changed.addAll(Handling.sweep(level, move.from, pieces, pos -> true, null));
            Handling.heal(level, move.from, move.tree, changed);
        }
        journal.phase(move, Phase.DONE);
        if (move.walk) {
            journal.saveNow(server);
            changed.addAll(Handling.plant(level, move, pos -> true));
        } else {
            // A woken tree that had not fallen yet when the game crashed: its Heart is still in the ground.
            if (level.getBlockEntity(move.from.below()) instanceof HeartBlockEntity heart && heart.woken()) {
                Groves.sleep(level, heart);
            }
            move.unsaved = was;
            Falling.takeBack(level, move);
            Falling.drop(level, move.from, pieces, move);
        }
        Handling.settle(level, changed);
        watch(level, move);
    }

    /** Looks which moment a chunk is from, and brings it up to date. */
    private static void check(ServerLevel level, Move move, long chunk) {
        List<Piece> pieces = move.pieces(level);
        Map<BlockPos, BlockState> was = new HashMap<>();
        Map<BlockPos, BlockState> now = new HashMap<>();
        for (Piece piece : pieces) {
            BlockPos from = Move.at(move.from, piece.cell());
            if (Move.chunk(from) == chunk) {
                was.put(from, piece.state());
            }
            BlockPos to = Move.at(move.to, piece.cell());
            if (move.walk && Move.chunk(to) == chunk) {
                now.put(to, piece.state());
            }
        }
        int[] before = here(level, was, now);
        int[] after = here(level, now, was);
        Phase.Deed deed = move.phase.deed(before[0], before[1], after[0], after[1]);
        // A chunk from while it was away has none of its blocks.
        boolean empty = !now.isEmpty() && now.entrySet().stream().noneMatch(one ->
                Handling.is(level.getBlockState(one.getKey()), one.getValue()));
        if (deed == Phase.Deed.NOTHING && !empty) {
            return;
        }
        List<Piece> swept = new ArrayList<>();
        List<BlockPos> changed = Handling.sweep(level, move.from, pieces, pos -> Move.chunk(pos) == chunk, swept);
        Handling.heal(level, move.from, move.tree, changed);
        if (move.walk) {
            // Also when it only has blocks here that stood here before as well.
            changed.addAll(Handling.plant(level, move, pos -> Move.chunk(pos) == chunk));
        } else {
            Falling.drop(level, move.from, swept, move);
        }
        Handling.settle(level, changed);
    }

    /** How many of these blocks are here, and how many there are. What the other picture has as well tells nothing. */
    private static int[] here(ServerLevel level, Map<BlockPos, BlockState> one, Map<BlockPos, BlockState> other) {
        int[] out = new int[2];
        one.forEach((pos, state) -> {
            BlockState too = other.get(pos);
            if (too == null || !Handling.is(too, state)) {
                out[1]++;
                out[0] += Handling.is(level.getBlockState(pos), state) ? 1 : 0;
            }
        });
        return out;
    }
}
