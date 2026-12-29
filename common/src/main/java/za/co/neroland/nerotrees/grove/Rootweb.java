package za.co.neroland.nerotrees.grove;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.Growth;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.species.Species;

/**
 * Living trees whose roots touch share water, food and warnings. Which trees touch is kept until one of them comes, goes or
 * grows, and so is every web that was asked for; it only knows loaded trees and saves nothing.
 */
public final class Rootweb implements HeartListener {

    private static final float DAY = 24_000;
    /** Everything is worked out again after about so many ticks, whatever happens. */
    private static final int KEPT = 6_000;
    /** Roots that have grown by this much may touch others: a sixteenth of a tree. */
    private static final int GROWN = Stage.GROWN / 16;
    private static final int FORGETS = 100;
    /** The same tree warns the others once in this many ticks. */
    private static final int WARNS_AFTER = 40;
    /** Sap runs this many blocks a tick. */
    private static final float SPEED = 1.5F;
    private static final int MOST_SPARKS = 96;

    /** Sap on its way from one tree to the next. */
    private static final class Spark {
        private final ServerLevel level;
        private final SimpleParticleType look;
        private final BlockPos from;
        private final BlockPos to;
        private final float far;
        private final HeartBlockEntity hurt;
        private final HeartBlockEntity arrives;
        private float gone;

        /** @param hurt the tree that warns, or null when this is only water */
        private Spark(ServerLevel level, SimpleParticleType look, HeartBlockEntity from, HeartBlockEntity to,
                float wait, HeartBlockEntity hurt) {
            this.level = level;
            this.look = look;
            this.from = from.getBlockPos();
            this.to = to.getBlockPos();
            this.far = far(from, to);
            this.gone = -wait;
            this.hurt = hurt;
            this.arrives = to;
        }
    }

    /** The trees whose roots touch those of one tree, nearest first. */
    private record Beside(List<HeartBlockEntity> trees, int growth, int age) {
    }

    private static final Map<HeartBlockEntity, Beside> BESIDE = new IdentityHashMap<>();
    private static final Map<HeartBlockEntity, RootwebRules.Web<HeartBlockEntity>> WEBS = new IdentityHashMap<>();
    private static final Map<HeartBlockEntity, Long> WARNED = new IdentityHashMap<>();
    private static final List<Spark> SPARKS = new ArrayList<>();
    private static final List<BiConsumer<HeartBlockEntity, HeartBlockEntity>> WARNINGS = new CopyOnWriteArrayList<>();
    private static int age;

    /** Every loaded tree whose roots hang together with this one's, itself first, then the nearest. */
    public static List<HeartBlockEntity> of(HeartBlockEntity tree) {
        return web(tree).trees().stream().filter(one -> !one.isRemoved() && !one.lifted()).toList();
    }

    /**
     * During common init: hears when the warning of a hurt tree arrives at another tree of its web.
     *
     * @param listener the tree that is hurt, and the one that now knows
     */
    public static void onWarning(BiConsumer<HeartBlockEntity, HeartBlockEntity> listener) {
        WARNINGS.add(listener);
    }

    private static RootwebRules.Web<HeartBlockEntity> web(HeartBlockEntity tree) {
        if (tree.getLevel() instanceof ServerLevel level) {
            // It may have grown since: then the webs round it are other ones.
            beside(level, tree);
        }
        RootwebRules.Web<HeartBlockEntity> known = WEBS.get(tree);
        if (known == null) {
            known = tree.getLevel() instanceof ServerLevel level
                    ? RootwebRules.web(tree, one -> beside(level, one))
                    : new RootwebRules.Web<>(List.of(tree), new int[] {-1});
            WEBS.put(tree, known);
        }
        return known;
    }

    private static List<HeartBlockEntity> beside(ServerLevel level, HeartBlockEntity tree) {
        int growth = tree.data().growth;
        Beside known = BESIDE.get(tree);
        if (known != null && Math.abs(known.growth() - growth) >= GROWN) {
            changed(tree);
            known = null;
        }
        if (known == null || age - known.age() > KEPT + (tree.getBlockPos().hashCode() & 1023)) {
            known = new Beside(touching(level, tree), growth, age);
            BESIDE.put(tree, known);
        }
        return known.trees();
    }

    /** Whoever may touch this tree looks again. */
    private static void changed(HeartBlockEntity tree) {
        BESIDE.remove(tree);
        if (tree.getLevel() instanceof ServerLevel level) {
            Groves.near(level, tree.getBlockPos(), RootwebRules.WIDEST).forEach(BESIDE::remove);
        }
        WEBS.clear();
    }

    @Override
    public void joined(HeartBlockEntity tree) {
        changed(tree);
    }

    @Override
    public void left(HeartBlockEntity tree) {
        changed(tree);
        WARNED.remove(tree);
    }

    private static List<HeartBlockEntity> touching(ServerLevel level, HeartBlockEntity tree) {
        BlockPos pos = tree.getBlockPos();
        float reach = reach(tree);
        List<HeartBlockEntity> out = new ArrayList<>();
        for (HeartBlockEntity other : Groves.near(level, pos, RootwebRules.WIDEST)) {
            BlockPos at = other.getBlockPos();
            if (other != tree && Math.abs(at.getY() - pos.getY()) <= 24
                    && RootwebRules.touch(at.getX() - pos.getX(), at.getZ() - pos.getZ(), reach, reach(other))) {
                out.add(other);
            }
        }
        out.sort(Comparator.comparingDouble(one -> one.getBlockPos().distSqr(pos)));
        return out;
    }

    private static float reach(HeartBlockEntity tree) {
        Species species = tree.species();
        return species == null ? 0 : RootwebRules.reach(species.shape().spread(), tree.data().growth);
    }

    // What goes through the roots.

    private static boolean wet(HeartBlockEntity tree) {
        return tree.data().site.water() >= 0;
    }

    /** Asked only for trees without water of their own. The answer is the same for every tree of the web. */
    @Override
    public boolean waters(HeartBlockEntity tree) {
        if (wet(tree) || tree.getLevel() == null) {
            return false;
        }
        int wet = 0;
        int before = 0;
        long me = tree.getBlockPos().asLong();
        HeartBlockEntity gives = null;
        for (HeartBlockEntity one : of(tree)) {
            if (wet(one)) {
                gives = gives == null ? one : gives;
                wet++;
            } else if (one != tree && one.getBlockPos().asLong() < me) {
                before++;
            }
        }
        if (!RootwebRules.supplied(wet, before)) {
            return false;
        }
        if (tree.getLevel() instanceof ServerLevel level && level.getRandom().nextInt(4) == 0) {
            send(new Spark(level, ParticleTypes.SPLASH, gives, tree, 0, null));
        }
        return true;
    }

    @Override
    public void thinks(HeartBlockEntity tree, long ticks) {
        boolean wounded = tree.data().hurt > 0;
        boolean young = tree.data().stage.ordinal() < Stage.MATURE.ordinal();
        if (ticks <= 0 || !wounded && !young) {
            return;
        }
        HeartBlockEntity helps = null;
        for (HeartBlockEntity one : of(tree)) {
            if (one != tree && (wounded ? one.data().mood == Mood.THRIVING || one.data().mood == Mood.CONTENT
                    || one.data().mood == Mood.DREAMING : one.data().stage == Stage.ELDER)) {
                helps = one;
                break;
            }
        }
        if (helps == null) {
            return;
        }
        if (wounded) {
            tree.heal(RootwebRules.HEALS * ticks / DAY);
        } else if (tree.data().mood.grows()) {
            tree.data().age = Growth.fed(tree.data().age, RootwebRules.FEEDS * ticks / DAY, tree.data().stage);
        }
        if (tree.getLevel() instanceof ServerLevel level && level.getRandom().nextInt(6) == 0) {
            send(new Spark(level, ParticleTypes.HAPPY_VILLAGER, helps, tree, 0, null));
        }
    }

    @Override
    public void hurt(HeartBlockEntity tree, Diary.Event why) {
        if (!(tree.getLevel() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        Long last = WARNED.get(tree);
        if (last != null && now - last >= 0 && now - last < WARNS_AFTER) {
            return;
        }
        WARNED.put(tree, now);
        RootwebRules.Web<HeartBlockEntity> web = web(tree);
        float[] when = new float[web.trees().size()];
        for (int i = 1; i < when.length; i++) {
            HeartBlockEntity from = web.trees().get(web.from()[i]);
            HeartBlockEntity to = web.trees().get(i);
            when[i] = when[web.from()[i]] + far(from, to);
            send(new Spark(level, ParticleTypes.WAX_ON, from, to, when[web.from()[i]], tree));
        }
    }

    private static float far(HeartBlockEntity from, HeartBlockEntity to) {
        return Math.max(1, (float) Math.sqrt(from.getBlockPos().distSqr(to.getBlockPos())));
    }

    private static void send(Spark spark) {
        if (SPARKS.size() < MOST_SPARKS) {
            SPARKS.add(spark);
        } else if (spark.hurt != null) {
            arrive(spark);
        }
    }

    public static void tick(MinecraftServer server) {
        if (++age % FORGETS == 0) {
            WARNED.clear();
        }
        if (age % KEPT == 0) {
            WEBS.clear();
        }
        for (int i = SPARKS.size() - 1; i >= 0; i--) {
            if (run(SPARKS.get(i))) {
                SPARKS.remove(i);
            }
        }
    }

    /** @return whether it is there */
    private static boolean run(Spark spark) {
        float before = spark.gone;
        spark.gone += SPEED;
        if (before >= 0) {
            float part = Math.min(1, before / spark.far);
            double x = spark.from.getX() + 0.5 + (spark.to.getX() - spark.from.getX()) * part;
            double y = spark.from.getY() + 0.7 + (spark.to.getY() - spark.from.getY()) * part;
            double z = spark.from.getZ() + 0.5 + (spark.to.getZ() - spark.from.getZ()) * part;
            // The Heart is inside its trunk: show the sap on the ground around it.
            spark.level.sendParticles(spark.look, x, y, z, spark.hurt == null ? 2 : 5, 0.35, 0.25, 0.35, 0.4);
        }
        if (spark.gone < spark.far) {
            return false;
        }
        arrive(spark);
        return true;
    }

    private static void arrive(Spark spark) {
        HeartBlockEntity tree = spark.arrives;
        if (spark.hurt == null || tree.isRemoved() || tree.lifted()) {
            return;
        }
        // Up the trunk.
        for (int y = 0; y < 8; y++) {
            spark.level.sendParticles(spark.look, spark.to.getX() + 0.5, spark.to.getY() + y + 0.5, spark.to.getZ() + 0.5,
                    4, 1.1, 0.4, 1.1, 0.6);
        }
        spark.level.playSound(null, spark.to, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7F, 0.6F);
        WARNINGS.forEach(listener -> listener.accept(spark.hurt, tree));
    }

    public static void forget() {
        BESIDE.clear();
        WEBS.clear();
        WARNED.clear();
        SPARKS.clear();
    }
}
