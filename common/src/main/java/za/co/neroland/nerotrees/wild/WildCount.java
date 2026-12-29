package za.co.neroland.nerotrees.wild;

import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.atomic.LongAdder;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

/** What wild trees cost since the game started, for {@code /nerotrees wild} and the tests. World generation is on many threads. */
public final class WildCount {

    private static final LongAdder ASKED = new LongAdder();
    private static final LongAdder GROWN = new LongAdder();
    private static final LongAdder TOOK = new LongAdder();
    private static final ArrayDeque<Tree> LAST = new ArrayDeque<>();
    private static final int KEEPS = 256;

    /** One of the last wild trees. */
    public record Tree(BlockPos heart, Identifier species) {
    }

    private WildCount() {
    }

    static void add(boolean grown, long nanos) {
        ASKED.increment();
        if (grown) {
            GROWN.increment();
        }
        TOOK.add(nanos);
    }

    static void last(BlockPos heart, Identifier species) {
        synchronized (LAST) {
            LAST.add(new Tree(heart, species));
            if (LAST.size() > KEEPS) {
                LAST.poll();
            }
        }
    }

    /** The newest first is at the end. */
    public static List<Tree> trees() {
        synchronized (LAST) {
            return List.copyOf(LAST);
        }
    }

    /** Chunks that were to get a tree. */
    public static long asked() {
        return ASKED.sum();
    }

    public static long grown() {
        return GROWN.sum();
    }

    /** All of it together, in milliseconds. */
    public static double millis() {
        return TOOK.sum() / 1e6;
    }
}
