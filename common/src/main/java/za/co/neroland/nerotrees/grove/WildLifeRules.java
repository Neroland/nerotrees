package za.co.neroland.nerotrees.grove;

import java.util.Collection;

import za.co.neroland.nerotrees.heart.Mood;

/** What a grove means to the animals round it. Pure. */
public final class WildLifeRules {

    /** So many trees make a grove that is worth all it can be. */
    private static final int WHOLE = 4;

    private WildLifeRules() {
    }

    /** How well a grove is, 0 to 1: how its trees feel, and whether there are a few of them. */
    public static double health(Collection<Mood> trees) {
        double sum = 0;
        for (Mood mood : trees) {
            sum += switch (mood) {
                case THRIVING -> 1;
                case CONTENT, DREAMING -> 0.6;
                case THIRSTY -> 0.2;
                case WOUNDED -> 0;
            };
        }
        return trees.isEmpty() ? 0 : sum / Math.max(WHOLE, trees.size());
    }

    /** A day is over when the clock shows another one, also after somebody has turned it back. */
    public static boolean newDay(long known, long now) {
        return known != now;
    }
}
