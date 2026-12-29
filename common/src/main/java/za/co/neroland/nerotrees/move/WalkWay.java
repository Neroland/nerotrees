package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.List;

/** The way of a walking tree: a line of points about a block apart, each the place of its Heart. Never changes. */
public final class WalkWay {

    private final float[] points;
    private final double[] far;

    private WalkWay(float[] points) {
        this.points = points;
        this.far = new double[points.length / 3];
        for (int i = 1; i < far.length; i++) {
            double x = points[i * 3] - points[i * 3 - 3];
            double z = points[i * 3 + 2] - points[i * 3 - 1];
            // Uphill it is not faster.
            double y = points[i * 3 + 1] - points[i * 3 - 2];
            far[i] = far[i - 1] + Math.sqrt(x * x + y * y + z * z);
        }
    }

    /** From saved or sent numbers; anything broken is a tree that stays where it is. */
    public static WalkWay of(float[] points) {
        return new WalkWay(points.length >= 3 && points.length % 3 == 0 ? points : new float[3]);
    }

    /** Straight from place to place, then rounded off. The ends stay where they are. */
    public static WalkWay through(List<int[]> places, Route.Ground ground) {
        List<double[]> line = new ArrayList<>();
        for (int i = 1; i < places.size(); i++) {
            int[] a = places.get(i - 1);
            int[] b = places.get(i);
            int steps = Math.max(1, (int) Math.round(Math.hypot(b[0] - a[0], b[2] - a[2])));
            for (int s = 0; s < steps; s++) {
                double part = s / (double) steps;
                double x = a[0] + (b[0] - a[0]) * part;
                double z = a[2] + (b[2] - a[2]) * part;
                double y = a[1] + (b[1] - a[1]) * part;
                if (s > 0) {
                    int floor = ground.floor((int) Math.round(x), (int) Math.round(z), (int) Math.round(y));
                    y = floor == Route.NO ? y : floor;
                }
                line.add(new double[] {x, y, z});
            }
        }
        int[] last = places.get(places.size() - 1);
        line.add(new double[] {last[0], last[1], last[2]});
        for (int round = 0; round < 3; round++) {
            List<double[]> next = new ArrayList<>(line);
            for (int i = 1; i < line.size() - 1; i++) {
                double[] out = new double[3];
                for (int axis = 0; axis < 3; axis++) {
                    out[axis] = (line.get(i - 1)[axis] + 2 * line.get(i)[axis] + line.get(i + 1)[axis]) / 4;
                }
                next.set(i, out);
            }
            line = next;
        }
        float[] points = new float[line.size() * 3];
        for (int i = 0; i < points.length; i++) {
            points[i] = (float) line.get(i / 3)[i % 3];
        }
        return new WalkWay(points);
    }

    public float[] points() {
        return points;
    }

    public double length() {
        return far[far.length - 1];
    }

    /** The place {@code gone} blocks along the way: x, y, z. */
    public double[] at(double gone) {
        int i = piece(gone);
        double part = far.length < 2 || far[i + 1] == far[i] ? 0
                : Math.max(0, Math.min(1, (gone - far[i]) / (far[i + 1] - far[i])));
        double[] out = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            double a = points[i * 3 + axis];
            out[axis] = far.length < 2 ? a : a + (points[i * 3 + 3 + axis] - a) * part;
        }
        return out;
    }

    /** Where it is heading there, x and z, one block long. */
    public double[] heads(double gone) {
        double[] a = at(Math.max(0, gone - 1.5));
        double[] b = at(Math.min(length(), gone + 1.5));
        double far = Math.hypot(b[0] - a[0], b[2] - a[2]);
        return far < 1e-4 ? new double[] {0, 0} : new double[] {(b[0] - a[0]) / far, (b[2] - a[2]) / far};
    }

    private int piece(double gone) {
        int low = 0;
        int high = Math.max(0, far.length - 2);
        while (low < high) {
            int middle = (low + high + 1) / 2;
            if (far[middle] <= gone) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        return low;
    }
}
