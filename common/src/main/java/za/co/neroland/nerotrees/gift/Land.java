package za.co.neroland.nerotrees.gift;

import java.util.Arrays;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/**
 * Where a tree may change blocks that are not its own. On claimed land that is only where the one who planted it was
 * allowed to; the tree remembers those chunks, not the player.
 */
public final class Land {

    private static final String KEY = "land";
    /** As far as the roots of an elder go, in chunks. */
    private static final int REACH = 3;

    private Land() {
    }

    /** Remembers where {@code by} may build around a tree they have just planted. */
    public static void planted(ServerLevel level, HeartBlockEntity tree, ServerPlayer by) {
        if (!ClaimChecks.active()) {
            return;
        }
        BlockPos heart = tree.getBlockPos();
        int[] out = new int[(2 * REACH + 1) * (2 * REACH + 1)];
        int count = 0;
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                BlockPos there = heart.offset(x * 16, 0, z * 16);
                if (ClaimChecks.isProtected(level, there) && ClaimChecks.mayInteract(by, level, there)) {
                    out[count++] = number(x, z);
                }
            }
        }
        tree.data().more.putIntArray(KEY, Arrays.copyOf(out, count));
        tree.changed();
    }

    /** Whether {@code tree} may change the block at {@code pos}. */
    public static boolean may(ServerLevel level, HeartBlockEntity tree, BlockPos pos) {
        if (!ClaimChecks.active() || !ClaimChecks.isProtected(level, pos)) {
            return true;
        }
        BlockPos heart = tree.getBlockPos();
        int there = number((pos.getX() >> 4) - (heart.getX() >> 4), (pos.getZ() >> 4) - (heart.getZ() >> 4));
        if (tree.data().more.get(KEY) instanceof net.minecraft.nbt.IntArrayTag chunks) {
            for (int chunk : chunks.getAsIntArray()) {
                if (chunk == there) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int number(int x, int z) {
        return (x + REACH) * 64 + z + REACH;
    }
}
