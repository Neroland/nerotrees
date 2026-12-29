package za.co.neroland.nerotrees.heart;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.grow.Stage;

/** What touches a tree besides water, light and room: company, fire, lightning, and a neighbour that is hurt. */
public final class Moods implements HeartListener {

    /** Trees this near keep each other company, and hear when one of them is hurt. */
    public static final int COMPANY = 16;
    /** With company, wounds heal by this much more in a day. */
    private static final float HEALS = 50;
    private static final float DAY = 24_000;
    private static final float BURNS = 4;
    private static final float STRUCK = 15;
    /** A tree is alarmed at most this often, in ticks. */
    private static final int ALARM_EVERY = 40;

    /** Lightning that has struck already, for the few ticks it stays in the world. */
    private static final Set<UUID> SPENT = new HashSet<>();

    Moods() {
    }

    /** The living trees near {@code tree}, without itself. An Ancestor is good company as well. */
    public static int company(HeartBlockEntity tree) {
        return tree.getLevel() instanceof ServerLevel level
                ? Math.max(0, Groves.near(level, tree.getBlockPos(), COMPANY).size() - 1) : 0;
    }

    /** Lets every elder within {@code reach} of {@code tree} open its eyes and look round. */
    public static void alarm(HeartBlockEntity tree, int reach) {
        if (tree.getLevel() instanceof ServerLevel level) {
            for (HeartBlockEntity near : Groves.near(level, tree.getBlockPos(), reach)) {
                if (near != tree) {
                    near.alarm(ALARM_EVERY);
                }
            }
        }
    }

    /** The same for one tree, however far away the trouble is: its roots told it. */
    public static void warned(HeartBlockEntity tree) {
        tree.alarm(ALARM_EVERY);
    }

    @Override
    public void mood(HeartBlockEntity tree, Mood before, Mood now) {
        if (now == Mood.THRIVING) {
            tree.note(Diary.Event.HAPPY, "");
        }
    }

    @Override
    public void hurt(HeartBlockEntity tree, Diary.Event event) {
        alarm(tree, COMPANY);
    }

    @Override
    public boolean gone(HeartBlockEntity tree, @Nullable Cut cut) {
        alarm(tree, COMPANY);
        return false;
    }

    /** A seed has come up: the trees round it remember each other. */
    @Override
    public void stage(HeartBlockEntity tree, Stage before, Stage now) {
        if (before == Stage.SEED && tree.getLevel() instanceof ServerLevel level) {
            for (HeartBlockEntity near : Groves.near(level, tree.getBlockPos(), COMPANY)) {
                if (near != tree && near.data().shown > 0) {
                    tree.note(Diary.Event.NEIGHBOUR, near.data().species.toString());
                    near.note(Diary.Event.NEIGHBOUR, tree.data().species.toString());
                }
            }
        }
    }

    @Override
    public void thinks(HeartBlockEntity tree, long ticks) {
        TreeData data = tree.data();
        if (!data.stage.alive() || !(tree.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (data.hurt > 0 && company(tree) > 0) {
            tree.heal(ticks / DAY * HEALS);
        }
        if (!likesHeat(data) && burning(level, tree.getBlockPos())) {
            tree.hurt(BURNS, Diary.Event.FIRE);
        }
    }

    private static boolean likesHeat(TreeData data) {
        return data.species.getNamespace().equals(NeroTreesCommon.MOD_ID) && data.species.getPath().equals("emberpalm");
    }

    /** Fire or lava at the foot of a trunk. */
    private static boolean burning(ServerLevel level, BlockPos heart) {
        for (BlockPos pos : BlockPos.betweenClosed(heart.offset(-2, 0, -2), heart.offset(2, 3, 2))) {
            if (level.isLoaded(pos)) {
                BlockState state = level.getBlockState(pos);
                if (state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Looks for lightning that struck a tree. Bolts stay for a few ticks, so every other tick is enough. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 2 != 0) {
            return;
        }
        boolean any = false;
        for (ServerLevel level : server.getAllLevels()) {
            if (Groves.count(level) == 0) {
                continue;
            }
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof LightningBolt bolt) {
                    any = true;
                    if (SPENT.add(bolt.getUUID())) {
                        struck(level, bolt.blockPosition());
                    }
                }
            }
        }
        if (!any && !SPENT.isEmpty()) {
            SPENT.clear();
        }
    }

    private static void struck(ServerLevel level, BlockPos at) {
        // It ends on top of what it struck.
        for (int down = 0; down < 3; down++) {
            HeartBlockEntity tree = Groves.treeAt(level, at.below(down));
            if (tree != null) {
                if (tree.data().stage.alive()) {
                    tree.hurt(STRUCK, Diary.Event.LIGHTNING);
                }
                return;
            }
        }
    }
}
