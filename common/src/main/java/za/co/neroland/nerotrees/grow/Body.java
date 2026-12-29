package za.co.neroland.nerotrees.grow;

import java.util.List;

/**
 * All a plan is made from. Two trees with the same body and growth are the same block for block, on a server, on a
 * client and while the world is generated.
 *
 * @param leaves the shape whose leaves and colours it has; the same as {@code shape} unless the tree is a cross
 * @param grafts the shapes of its grafts, at most {@link #MOST_GRAFTS}
 */
public record Body(long seed, Shape shape, Shape leaves, List<Shape> grafts, Site site) {

    public static final int MOST_GRAFTS = 4;

    public Body {
        grafts = List.copyOf(grafts.size() > MOST_GRAFTS ? grafts.subList(0, MOST_GRAFTS) : grafts);
    }

    public static Body of(long seed, Shape shape) {
        return new Body(seed, shape, shape, List.of(), Site.OPEN);
    }

    public Body at(Site place) {
        return new Body(seed, shape, leaves, grafts, place);
    }
}
