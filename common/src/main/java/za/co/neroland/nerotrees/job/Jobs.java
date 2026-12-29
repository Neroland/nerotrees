package za.co.neroland.nerotrees.job;

import java.util.Map;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.species.Species;

/**
 * Lets every grown tree do the job of its species, which its file names by id. A species of a datapack may name any of
 * these; one nobody knows does nothing. The Veinroot, the Hollowheart and the walkers work elsewhere, and a Lantern
 * Willow and a Voidbloom only have to stand there.
 */
public final class Jobs implements HeartListener {

    private static final Map<String, Job> JOBS = Map.of(
            "nerotrees:heartoak", new Mothers(),
            "nerotrees:larder_tree", new Moonwheel(),
            "nerotrees:thornguard", new Guards(),
            "nerotrees:airbloom", new Breathes(),
            "nerotrees:emberpalm", new DrinksHeat(),
            "nerotrees:frostspire", new Freezes(),
            "nerotrees:chimewood", new Rings());

    private static int tick;

    public Jobs() {
        Groves.ticker(Jobs::tick);
    }

    private static @Nullable Job of(HeartBlockEntity tree) {
        Species species = tree.species();
        return species == null || tree.woken() ? null : JOBS.get(species.job().toString());
    }

    /** Whether it is grown and well enough to work. */
    static boolean works(HeartBlockEntity tree) {
        Stage stage = tree.data().stage;
        return (stage == Stage.MATURE || stage == Stage.ELDER) && tree.data().mood != Mood.WOUNDED && !tree.lifted();
    }

    /** How fast its job lets its gifts ripen. */
    public static float gifts(HeartBlockEntity tree) {
        Job job = of(tree);
        return job == null ? 1 : job.gifts(tree);
    }

    private static void tick(MinecraftServer server) {
        if (++tick % 20 != 0) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (HeartBlockEntity tree : Groves.all(level)) {
                Job job = of(tree);
                if (job != null && works(tree)) {
                    job.second(level, tree, tree.data().stage == Stage.ELDER);
                }
            }
        }
    }

    @Override
    public void thinks(HeartBlockEntity tree, long ticks) {
        Mothers.helps(tree, ticks);
        if (tree.data().stage == Stage.ELDER && works(tree) && tree.getLevel() instanceof ServerLevel level) {
            Fields.helps(level, tree);
        }
        Job job = of(tree);
        if (job != null && tree.getLevel() instanceof ServerLevel level) {
            if (works(tree)) {
                job.thinks(level, tree);
            } else {
                job.ends(level, tree);
            }
        }
    }

    @Override
    public boolean gone(HeartBlockEntity tree, @Nullable Cut cut) {
        Job job = of(tree);
        if (job != null && tree.getLevel() instanceof ServerLevel level) {
            job.ends(level, tree);
        }
        return false;
    }

    @Override
    public boolean waters(HeartBlockEntity tree) {
        Job job = of(tree);
        return job != null && job.waters(tree);
    }

    public static void forget() {
        tick = 0;
    }
}
