package za.co.neroland.nerotrees.heart;

import za.co.neroland.nerotrees.grow.Stage;

/** How large a tree of an age is, and when it gets to its next stage. Plain sums. */
public final class Growth {

    /** The body changes in steps of this much, out of {@link Stage#GROWN}. */
    public static final int STEP = 10;
    /** From this day on a mature tree blooms now and then; it takes {@link #BLOOMS} to become an elder. */
    public static final int FIRST_BLOOM = 10;
    public static final int BLOOM_EVERY = 7;
    public static final int BLOOMS = 3;
    /** A seed waits this part of a day before anything is seen of it. */
    private static final float WAITS = 0.5F;

    private Growth() {
    }

    /** How grown a tree is at {@code age} days, in steps of {@link #STEP}, never more than its stage allows. */
    public static int at(float age, Stage stage) {
        if (stage.ordinal() >= Stage.ELDER.ordinal()) {
            return Stage.GROWN;
        }
        if (stage == Stage.SEED) {
            return age < WAITS ? 0 : 40;
        }
        Stage next = Stage.byNumber(stage.ordinal() + 1);
        float part = Math.max(0, Math.min(1, (age - stage.day()) / (next.day() - stage.day())));
        // An elder has reached its size a little before its eyes open.
        int most = next == Stage.ELDER ? Stage.GROWN - STEP : next.growth() - STEP;
        int out = Math.round(stage.growth() + (most - stage.growth()) * part);
        return out / STEP * STEP;
    }

    /** The stage after {@code stage}, once the tree is old enough for it; never an Ancestor. */
    public static Stage stage(float age, int blooms, Stage stage) {
        Stage out = stage;
        while (out.ordinal() < Stage.ELDER.ordinal()) {
            Stage next = Stage.byNumber(out.ordinal() + 1);
            if (age < next.day() || next == Stage.ELDER && blooms < BLOOMS) {
                break;
            }
            out = next;
        }
        return out;
    }

    /** The most a tree can be fed to: right up to its next stage, never into it. */
    public static float fed(float age, float days, Stage stage) {
        if (stage.ordinal() >= Stage.ELDER.ordinal()) {
            return age;
        }
        float end = Stage.byNumber(stage.ordinal() + 1).day() - 0.02F;
        return Math.max(age, Math.min(age + days, end));
    }

    /** Whether it is time for bloom number {@code blooms + 1}. */
    public static boolean blooms(float age, int blooms, Stage stage) {
        return stage.ordinal() >= Stage.MATURE.ordinal() && stage.alive() && age >= FIRST_BLOOM + blooms * BLOOM_EVERY;
    }
}
