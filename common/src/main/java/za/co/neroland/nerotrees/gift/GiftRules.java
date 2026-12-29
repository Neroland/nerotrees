package za.co.neroland.nerotrees.gift;

import java.util.List;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntCollection;
import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;

/** How many gifts a tree bears, how long they take and where they hang. No Minecraft in here. */
public final class GiftRules {

    /** So many days a gift takes on a content tree. */
    public static final float RIPENS = 1.5F;
    /** So far apart two gifts of a tree hang, at least on one axis. */
    private static final int APART = 3;
    /** Nothing hangs lower than this over the floor of the Heart: a player walks below. */
    private static final int LOWEST = 2;

    private GiftRules() {
    }

    /** How many gifts of its own a tree carries at once. @param pods whether they are geode pods, which hold more trips */
    public static int slots(Stage stage, boolean pods) {
        return switch (stage) {
            case MATURE -> pods ? 6 : 4;
            case ELDER -> pods ? 12 : 8;
            default -> 0;
        };
    }

    /** The same for each graft. */
    public static int graftSlots(Stage stage) {
        return switch (stage) {
            case MATURE -> 2;
            case ELDER -> 3;
            default -> 0;
        };
    }

    /**
     * How much riper a gift is after {@code days}: 1 is ripe.
     *
     * @param mood  how well the tree bears, in percent
     * @param speed 1 for the usual speed
     */
    public static float ripens(float days, int mood, float speed) {
        return days * mood / 100F * speed / RIPENS;
    }

    /** What a tree gives in a day when everything is picked at once. */
    public static float perDay(Stage stage, int mood, float speed, boolean pods) {
        return slots(stage, pods) * ripens(1, mood, speed);
    }

    /**
     * Where new gifts may hang, the best places first: free places right below a leaf, rather low, and not beside another
     * gift. Always the same for the same tree.
     *
     * @param graft 0 for the tree's own limbs, else the number of the graft
     * @param taken where gifts hang already
     * @param most  how many places are wanted
     */
    public static IntArrayList places(Plan plan, int graft, long seed, IntCollection taken, int most) {
        IntArrayList all = new IntArrayList();
        for (int cell : plan.order()) {
            int voxel = plan.voxel(cell);
            Part part = Voxel.part(voxel);
            if (part != Part.LEAF && part != Part.STRAND || Voxel.graft(voxel) != graft || Cells.y(cell) <= LOWEST) {
                continue;
            }
            int below = Cells.move(cell, 0, -1, 0);
            if (!plan.has(below) && !plan.has(Cells.move(below, 0, -1, 0))) {
                all.add(below);
            }
        }
        all.sort((a, b) -> {
            int order = Float.compare(score(a, seed), score(b, seed));
            return order != 0 ? order : Integer.compare(a, b);
        });
        IntArrayList out = new IntArrayList();
        IntArrayList near = new IntArrayList(taken);
        for (int i = 0; i < all.size() && out.size() < most; i++) {
            int cell = all.getInt(i);
            if (alone(cell, near)) {
                out.add(cell);
                near.add(cell);
            }
        }
        return out;
    }

    private static float score(int cell, long seed) {
        return Cells.y(cell) + 9 * Cells.chance(seed, Cells.x(cell), Cells.y(cell), Cells.z(cell));
    }

    private static boolean alone(int cell, IntArrayList near) {
        for (int i = 0; i < near.size(); i++) {
            int other = near.getInt(i);
            if (Math.abs(Cells.x(cell) - Cells.x(other)) < APART && Math.abs(Cells.y(cell) - Cells.y(other)) < APART
                    && Math.abs(Cells.z(cell) - Cells.z(other)) < APART) {
                return false;
            }
        }
        return true;
    }

    /**
     * Which food the Larder branch number {@code nth} of a Larder Tree bears: the first one the tree does not have yet.
     *
     * @param own   the food of the tree itself
     * @param foods every food a Larder branch can bring
     * @return null when there is none left
     */
    public static <T> @Nullable T food(T own, List<T> foods, int nth) {
        int at = 0;
        for (T food : foods) {
            if (!food.equals(own) && at++ == nth) {
                return food;
            }
        }
        return null;
    }
}
