package za.co.neroland.nerotrees.rings;

import java.util.List;

/** The cut face of a trunk as a square picture. Pure: the same tree always gives the same slice. */
public final class RingPicture {

    /** How much of the radius is bark. */
    private static final double BARK = 0.075;
    private static final double PITH = 0.05;

    private final List<Ring> rings;
    private final int size;
    private final int bark;
    private final double[] waves = new double[6];
    private final double[] cracks = new double[4];
    private final double leanX;
    private final double leanZ;
    private final long seed;
    /** The outer edge of each ring, from 0 to 1. */
    private final double[] edges;

    /** @param bark {@code 0xRRGGBB} */
    public RingPicture(List<Ring> rings, int size, long seed, int bark) {
        this.rings = rings;
        this.size = size;
        this.bark = bark;
        this.seed = seed;
        for (int i = 0; i < waves.length; i++) {
            waves[i] = chance(i + 1, 0) * Math.PI * 2;
        }
        for (int i = 0; i < cracks.length; i++) {
            cracks[i] = chance(i + 11, 0) * Math.PI * 2;
        }
        leanX = (chance(21, 0) - 0.5) * 0.16;
        leanZ = (chance(22, 0) - 0.5) * 0.16;
        edges = new double[rings.size()];
        double sum = 0;
        for (int i = 0; i < edges.length; i++) {
            sum += rings.get(i).width();
            edges[i] = sum;
        }
        for (int i = 0; i < edges.length; i++) {
            edges[i] = PITH + (1 - PITH) * edges[i] / sum;
        }
    }

    public int size() {
        return size;
    }

    /** The ring under a pixel; -1 in the pith, on the bark and outside. */
    public int ringAt(int x, int y) {
        double r = reach(x, y);
        return r < PITH || r >= 1 ? -1 : ring(r);
    }

    /** All pixels row by row, {@code 0xAARRGGBB}. @param bright the ring to lift out, or -1 */
    public int[] paint(int bright) {
        int[] out = new int[size * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                out[y * size + x] = pixel(x, y, bright);
            }
        }
        return out;
    }

    private int pixel(int x, int y, int bright) {
        double r = reach(x, y);
        double grain = chance(x, y);
        if (r >= 1) {
            double rough = 1 + BARK + 0.02 * chance((int) (angle(x, y) * 14), 5);
            if (r >= rough) {
                return 0;
            }
            double light = r < 1.02 ? 0.55 : r > rough - 0.022 ? 0.7 : 0.9 + 0.25 * grain;
            return shade(bark, light);
        }
        int ring = ring(r);
        double from = ring == 0 ? 0 : edges[ring - 1];
        double part = (r - from) / (edges[ring] - from);
        int colour = r < PITH ? 0xC98E56 : rings.get(ring).colour();
        // Early wood is light, late wood dark: that is what makes a ring.
        double light = 1.06 - 0.12 * part + 0.05 * (grain - 0.5);
        double line = 1.2 / (size / 2.0 * (edges[ring] - from));
        if (r >= PITH && part > 1 - line) {
            light = 0.66;
        }
        if (cracked(x, y, r)) {
            light *= 0.72;
        }
        if (bright >= 0) {
            if (ring == bright && r >= PITH) {
                return shade(mix(colour, 0xFFFFFF, 0.22), light * 1.05);
            }
            return shade(mix(colour, 0x6A4B35, 0.45), light * 0.86);
        }
        return shade(colour, light);
    }

    private int ring(double r) {
        int ring = 0;
        while (ring < edges.length - 1 && r >= edges[ring]) {
            ring++;
        }
        return ring;
    }

    /** How far out a pixel lies: 1 at the inner edge of the bark, whatever way the trunk bulges there. */
    private double reach(int x, int y) {
        double px = (x + 0.5) * 2 / size - 1;
        double py = (y + 0.5) * 2 / size - 1;
        double far = Math.sqrt(px * px + py * py) * 1.13;
        // The pith is not quite in the middle.
        double shift = Math.max(0, 1 - far);
        double qx = px * 1.13 - leanX * shift;
        double qy = py * 1.13 - leanZ * shift;
        double way = Math.atan2(qy, qx);
        double bulge = 0.022 * Math.sin(way * 2 + waves[0]) + 0.018 * Math.sin(way * 3 + waves[1])
                + 0.012 * Math.sin(way * 5 + waves[2]) + 0.007 * Math.sin(way * 9 + waves[3]);
        return Math.sqrt(qx * qx + qy * qy) * (1 + bulge);
    }

    private double angle(int x, int y) {
        return Math.atan2(y - size / 2.0, x - size / 2.0) + Math.PI;
    }

    /** Fine cracks that dry wood gets, from the bark inwards. */
    private boolean cracked(int x, int y, double r) {
        double way = angle(x, y);
        for (int i = 0; i < cracks.length; i++) {
            double off = Math.abs(way - cracks[i] - 0.03 * Math.sin(r * 14 + i));
            if (r > 0.45 + 0.12 * i && off * r * size / 2 < 0.5) {
                return true;
            }
        }
        return false;
    }

    private double chance(int x, int y) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 29) * 0x94D049BB133111EBL;
        return (h >>> 40) / (double) (1 << 24);
    }

    private static int shade(int rgb, double light) {
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            out = out << 8 | (int) Math.max(0, Math.min(255, Math.round((rgb >> shift & 0xFF) * light)));
        }
        return out;
    }

    private static int mix(int a, int b, double share) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            out = out << 8 | (int) Math.round((a >> shift & 0xFF) * (1 - share) + (b >> shift & 0xFF) * share);
        }
        return out;
    }
}
