package za.co.neroland.nerotrees.roots;

import java.util.List;

/**
 * All that decides what the roots of one Ancestor look like. The same plan always gives the same roots.
 *
 * @param way    where the door is: 0 to 3, from north clockwise, under the face
 * @param radius how far the roots reach
 * @param depth  how deep they go below the Heart of the tree
 * @param trunk  how thick the foot of the trunk is
 * @param rooms  what its life left behind, in the order a visitor meets it
 */
public record RootPlan(long seed, int way, int radius, int depth, float trunk, List<Hall> rooms) {

    public static final int RADIUS = 64;
    public static final int DEPTH = 64;
    public static final int WILD_RADIUS = 100;
    /** With less ground than this below it, a tree cannot become an Ancestor. */
    public static final int LEAST_DEPTH = 40;
    public static final int LEAST_RADIUS = 48;
    public static final int MOST_ROOMS = 11;

    public RootPlan {
        way &= 3;
        radius = Math.max(LEAST_RADIUS, Math.min(WILD_RADIUS, radius));
        depth = Math.max(LEAST_DEPTH, Math.min(DEPTH, depth));
        trunk = Math.max(1.5F, Math.min(5, trunk));
        rooms = List.copyOf(rooms.subList(0, Math.min(rooms.size(), MOST_ROOMS)));
    }
}
