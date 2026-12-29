package za.co.neroland.nerotrees.grove;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import za.co.neroland.nerotrees.grow.Stage;

/** When the roots of trees touch, and what goes through them. Plain sums. */
public final class RootwebRules {

    /** So many trees are looked at as one web. */
    public static final int MOST = 32;
    /** One tree by the water keeps this many others happy. */
    public static final int SUPPLIES = 5;
    /** What a youngster grows on top of its own when an elder feeds it, as a part of a day in a day. */
    public static final float FEEDS = 0.2F;
    /** Wounds heal by this much more in a day, out of 100, when a healthy tree helps. */
    public static final float HEALS = 50;
    /** The widest two roots can be apart and still touch. */
    public static final int WIDEST = 44;

    /**
     * A web, starting tree first.
     *
     * @param from for each tree, the place in the list of the one it was found from; -1 for the first
     */
    public record Web<T>(List<T> trees, int[] from) {
    }

    private RootwebRules() {
    }

    /** How far the roots of a tree reach from its trunk. */
    public static float reach(int spread, int growth) {
        return 1 + (spread + 2) * Math.max(0, Math.min(Stage.GROWN, growth)) / (float) Stage.GROWN;
    }

    public static boolean touch(int dx, int dz, float reachA, float reachB) {
        float both = reachA + reachB;
        return dx * dx + dz * dz <= both * both;
    }

    /** Everything that hangs together with {@code start}, nearest first, at most {@link #MOST}. */
    public static <T> Web<T> web(T start, Function<T, List<T>> touching) {
        List<T> out = new ArrayList<>();
        Set<T> known = new HashSet<>();
        known.add(start);
        int[] from = new int[MOST];
        out.add(start);
        from[0] = -1;
        for (int i = 0; i < out.size() && out.size() < MOST; i++) {
            for (T next : touching.apply(out.get(i))) {
                if (out.size() < MOST && known.add(next)) {
                    from[out.size()] = i;
                    out.add(next);
                }
            }
        }
        return new Web<>(List.copyOf(out), java.util.Arrays.copyOf(from, out.size()));
    }

    /** Whether the web brings water to the dry tree that is number {@code dry} (from 0) among its dry ones. */
    public static boolean supplied(int wet, int dry) {
        return dry < wet * SUPPLIES;
    }
}
