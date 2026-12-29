package za.co.neroland.nerotrees.grove;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerotrees.compat.Siblings;
import za.co.neroland.nerotrees.grow.Boughs;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.compat.Tags;

/** Groves are good for the animals round them, and elders have boughs to nest on. Asked once a day, for NeroCreatures. */
public final class WildLife implements HeartListener {

    private static final long DAY = 24_000;
    private static final String KNOWN = "wild_day";
    /** So many places of an elder are offered a day. */
    private static final int OFFERS = 3;

    @Override
    public void thinks(HeartBlockEntity tree, long ticks) {
        if (!Siblings.wild() || !(tree.getLevel() instanceof ServerLevel level)) {
            return;
        }
        long day = level.getGameTime() / DAY;
        if (!WildLifeRules.newDay(Tags.large(tree.data().more, KNOWN, -1), day)) {
            return;
        }
        tree.data().more.putLong(KNOWN, day);
        tree.setChanged();
        List<HeartBlockEntity> web = Rootweb.of(tree);
        if (web.stream().allMatch(other -> tree.getBlockPos().asLong() <= other.getBlockPos().asLong())) {
            Siblings.goodDay(level, tree.getBlockPos(),
                    WildLifeRules.health(web.stream().map(one -> one.data().mood).toList()));
        }
        if (tree.data().stage == Stage.ELDER) {
            offer(level, tree);
        }
    }

    /** Whether something moved in on one of its boughs. */
    public static boolean offer(ServerLevel level, HeartBlockEntity tree) {
        Plan plan = tree.woken() || tree.lifted() || tree.growing() ? null : tree.plan();
        if (plan == null) {
            return false;
        }
        int[] boughs = Boughs.of(plan);
        for (int i = 0; i < OFFERS && boughs.length > 0; i++) {
            BlockPos site = tree.posOf(boughs[level.getRandom().nextInt(boughs.length)]);
            if (level.isLoaded(site) && level.getBlockState(site).isAir() && Siblings.offerBough(level, site)) {
                return true;
            }
        }
        return false;
    }
}
