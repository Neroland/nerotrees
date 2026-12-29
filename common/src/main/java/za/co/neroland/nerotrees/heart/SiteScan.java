package za.co.neroland.nerotrees.heart;

import java.util.Arrays;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Shape;
import za.co.neroland.nerotrees.grow.Site;

/** Looks at the place a tree stands at: water, wind, walls and other trees. Reads loaded chunks only. */
public final class SiteScan {

    /** To the north first, then clockwise. */
    public static final int[][] WAYS = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};
    private static final int WATER_REACH = 10;
    /** Wind is felt from this far above the sea, and is strongest that much further up. */
    private static final int WINDY = 60;
    private static final int STORMY = 160;

    private SiteScan() {
    }

    public static Site look(WorldGenLevel level, BlockPos heart, Shape shape, long seed) {
        int above = heart.getY() - level.getSeaLevel();
        float wind = Math.max(0, Math.min(1, (above - WINDY) / (float) (STORMY - WINDY)));
        double from = Cells.chance(level.getSeed(), 11, 0, 11) * Math.PI * 2 + Cells.chance(seed, 12, 0, 12) - 0.5;
        byte[] room = new byte[Site.WAYS];
        Arrays.fill(room, (byte) Shape.WIDEST);
        for (int way = 0; way < Site.WAYS; way++) {
            room[way] = (byte) room(level, heart, shape, way);
        }
        if (level instanceof ServerLevel server) {
            neighbours(server, heart, shape, room);
        }
        return new Site((float) Math.sin(from) * wind * 2.2F, (float) Math.cos(from) * wind * 2.2F, 1 - 0.4F * wind,
                water(level, heart), room);
    }

    /** How far a limb gets that way before something is in its way, seen at two heights of the crown. */
    private static int room(WorldGenLevel level, BlockPos heart, Shape shape, int way) {
        int free = shape.spread();
        // While a world is made nobody knows its trees yet, so another crown is like a wall.
        boolean known = level instanceof ServerLevel;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int part = 1; part <= 2; part++) {
            int y = heart.getY() + Math.round(shape.height() * (0.3F + 0.25F * part));
            for (int step = 2; step <= free; step++) {
                at.set(heart.getX() + WAYS[way][0] * step, y, heart.getZ() + WAYS[way][1] * step);
                if (!level.hasChunk(at.getX() >> 4, at.getZ() >> 4)) {
                    break;
                }
                BlockState state = level.getBlockState(at);
                if (!Placing.free(state) && !(known && state.getBlock() instanceof LivingBlock)) {
                    free = Math.max(2, step - 1);
                }
            }
        }
        // A diagonal step is longer than a straight one.
        return way % 2 == 1 ? Math.max(2, Math.round(free * 1.3F)) : free;
    }

    /** Two crowns leave a gap between them instead of growing into each other. */
    private static void neighbours(ServerLevel level, BlockPos heart, Shape shape, byte[] room) {
        for (HeartBlockEntity other : Groves.near(level, heart, Shape.WIDEST * 2)) {
            Dress dress = other.dress();
            if (other.getBlockPos().equals(heart) || dress == null) {
                continue;
            }
            int dx = other.getBlockPos().getX() - heart.getX();
            int dz = other.getBlockPos().getZ() - heart.getZ();
            double far = Math.sqrt(dx * dx + dz * dz);
            double share = shape.spread() / (double) (shape.spread() + dress.species().shape().spread());
            int most = (int) Math.max(2, far * share - 1);
            double angle = Math.atan2(dx, -dz);
            for (int way = 0; way < Site.WAYS; way++) {
                double off = Math.cos(angle - way * Math.PI / 4);
                if (off > 0.6) {
                    room[way] = (byte) Math.min(room[way], Math.max(2, most));
                }
            }
        }
    }

    /** The way to the nearest water, or -1. */
    public static int water(WorldGenLevel level, BlockPos heart) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int step = 1; step <= WATER_REACH; step++) {
            for (int way = 0; way < Site.WAYS; way++) {
                for (int side = -1; side <= 1; side++) {
                    for (int y = 0; y >= -3; y--) {
                        // Three rays for each way, so that a single block of water is not missed so easily.
                        int spread = side * step / 3;
                        at.set(heart.getX() + WAYS[way][0] * step - WAYS[way][1] * spread, heart.getY() + y,
                                heart.getZ() + WAYS[way][1] * step + WAYS[way][0] * spread);
                        if (level.hasChunk(at.getX() >> 4, at.getZ() >> 4) && level.getFluidState(at).is(FluidTags.WATER)) {
                            return way;
                        }
                    }
                }
            }
        }
        return -1;
    }
}
