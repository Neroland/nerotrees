package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.List;

/** Places around one, the nearest first. */
final class Spiral {

    private Spiral() {
    }

    /** All places at least {@code from} and at most {@code to} blocks away, those towards {@code tx}, {@code tz} first. */
    static List<int[]> around(int from, int to, double tx, double tz) {
        List<int[]> out = new ArrayList<>();
        double far = Math.max(1e-6, Math.hypot(tx, tz));
        for (int x = -to; x <= to; x++) {
            for (int z = -to; z <= to; z++) {
                int sq = x * x + z * z;
                if (sq >= from * from && sq <= to * to) {
                    out.add(new int[] {x, z});
                }
            }
        }
        out.sort((a, b) -> Double.compare(rank(a, tx / far, tz / far), rank(b, tx / far, tz / far)));
        return out;
    }

    private static double rank(int[] at, double x, double z) {
        return Math.hypot(at[0], at[1]) * 2 - (at[0] * x + at[1] * z);
    }
}
