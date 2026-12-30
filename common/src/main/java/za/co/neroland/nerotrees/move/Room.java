package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.heart.Placing;
import za.co.neroland.nerotrees.registry.ModTags;

/** Whether a tree has room to stand at a place, or to walk over it. Knows only loaded chunks. */
final class Room implements Route.Ground {

    /** So high it steps up or down between two places. */
    private static final int STEP = 3;
    /** So many blocks of its crown are held against the world on the way. */
    private static final int SAMPLES = 72;
    private static final int WADES = 2;
    /** So thick a floor has to be that is not of earth. */
    private static final int FIRM = 3;

    private final ServerLevel level;
    private final BlockPos from;
    private final List<Piece> pieces;
    private final IntOpenHashSet own = new IntOpenHashSet();
    private final int[] sample;
    private final Predicate<BlockPos> allowed;
    private final Long2BooleanOpenHashMap asked = new Long2BooleanOpenHashMap();
    private final int radius;
    private boolean claimed;
    private boolean left;

    Room(ServerLevel level, BlockPos from, List<Piece> pieces, int radius, Predicate<BlockPos> allowed) {
        this.level = level;
        this.from = from;
        this.pieces = pieces;
        this.radius = radius;
        this.allowed = allowed;
        List<Integer> high = new ArrayList<>();
        for (Piece piece : pieces) {
            own.add(piece.cell());
            if (Cells.y(piece.cell()) > 2 && (piece.load() || wood(piece))) {
                high.add(piece.cell());
            }
        }
        int step = Math.max(1, high.size() / SAMPLES);
        sample = new int[high.size() / step];
        for (int i = 0; i < sample.length; i++) {
            sample[i] = high.get(i * step);
        }
    }

    private static boolean wood(Piece piece) {
        return piece.state().getBlock() instanceof LivingBlock living && living.wooden();
    }

    /** Its blocks have gone from where it stood: what is there now is something else. */
    void left() {
        left = true;
    }

    /** Whether a claim was in the way at any time. */
    boolean claimed() {
        return claimed;
    }

    /** What is there without the tree itself. */
    private BlockState at(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!left && own.contains(Cells.at(pos.getX() - from.getX(),
                pos.getY() - from.getY(), pos.getZ() - from.getZ()))) {
            return pos.getY() < from.getY() ? Blocks.DIRT.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    private boolean mine(int x, int y, int z) {
        boolean out = asked.computeIfAbsent(BlockPos.asLong(x >> 2, 0, z >> 2),
                key -> allowed.test(new BlockPos(x, y, z)));
        claimed |= !out;
        return out;
    }

    /** Whether it may be there, trunk and most of its crown. */
    private boolean mine(int x, int y, int z, int wide) {
        return mine(x, y, z) && mine(x - wide, y, z) && mine(x + wide, y, z) && mine(x, y, z - wide)
                && mine(x, y, z + wide);
    }

    /** The height for its Heart at a place, or {@link Route#NO}. */
    private int stand(int x, int z, int y, int step) {
        if (!level.isLoaded(new BlockPos(x, y, z))) {
            return Route.NO;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int water = 0;
        for (int h = y + step; h >= y - step - WADES; h--) {
            BlockState state = at(pos.set(x, h - 1, z));
            if (!state.getFluidState().isEmpty() && state.canBeReplaced()) {
                if (!state.getFluidState().is(FluidTags.WATER) || ++water > WADES) {
                    return Route.NO;
                }
            } else if (blocks(pos, state)) {
                if (h < y - step || h == y + step && blocks(pos.set(x, h, z), at(pos))) {
                    return Route.NO;
                }
                // Not over fences, walls and roofs somebody built, where there is a way around.
                return h;
            }
        }
        return Route.NO;
    }

    private boolean blocks(BlockPos pos, BlockState state) {
        return Handling.solid(level, pos, state) && !state.is(BlockTags.LEAVES);
    }

    @Override
    public int floor(int x, int z, int from) {
        int y = stand(x, z, from, STEP);
        if (y == Route.NO || !mine(x, y, z, radius)) {
            return Route.NO;
        }
        int up = (int) Gait.HIGH;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int h = up + 1; h < up + 5; h++) {
                    if (dx * dx + dz * dz <= radius * radius && blocks(pos.set(x + dx, y + h, z + dz), at(pos))) {
                        return Route.NO;
                    }
                }
            }
        }
        for (int cell : sample) {
            pos.set(x + Cells.x(cell), y + up + Cells.y(cell), z + Cells.z(cell));
            if (!level.isLoaded(pos) || blocks(pos, at(pos))) {
                return Route.NO;
            }
        }
        return y;
    }

    /** A place near {@code near} where it can stand, as the place of its Heart; null when there is none in this column. */
    @org.jetbrains.annotations.Nullable BlockPos spot(int x, int z, int near, int step) {
        int y = stand(x, z, near, step);
        if (y == Route.NO) {
            return null;
        }
        BlockPos heart = new BlockPos(x, y, z);
        return (soft(heart) || firm(heart)) && fits(heart) ? heart : null;
    }

    /** Whether the ground under it is some that trees grow on. */
    boolean soft(BlockPos heart) {
        BlockPos below = heart.below();
        // Not where only its own roots are: they go with it.
        return level.getBlockState(below).is(ModTags.GROWS_ON) && at(below).is(ModTags.GROWS_ON);
    }

    /** Whether it can stand there although nothing grows there: on rock, or on a floor with ground under it, never on a roof. */
    private boolean firm(BlockPos heart) {
        BlockPos below = heart.below();
        BlockState ground = at(below);
        if (ground.is(BlockTags.LOGS) || ground.getBlock() instanceof LivingBlock || ground.hasBlockEntity()
                || !Handling.natural(ground) && !ground.isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        for (int deep = 2; deep <= FIRM; deep++) {
            BlockPos pos = heart.below(deep);
            if (!level.isOutsideBuildHeight(pos.getY()) && !blocks(pos, at(pos))) {
                return false;
            }
        }
        return true;
    }

    /** Whether all of its wood, everything it carries and nearly all of its leaves have room. */
    boolean fits(BlockPos heart) {
        if (!mine(heart.getX(), heart.getY(), heart.getZ(), radius + 2)) {
            return false;
        }
        int leaves = 0;
        int blocked = 0;
        for (Piece piece : pieces) {
            int y = Cells.y(piece.cell());
            if (y < 0) {
                continue;
            }
            BlockPos pos = Move.at(heart, piece.cell());
            if (!level.isLoaded(pos)) {
                return false;
            }
            BlockState there = at(pos);
            if (!piece.load() && Placing.may(there, za.co.neroland.nerotrees.grow.Part.WOOD, y)
                    || Placing.free(there)) {
                leaves += piece.load() || wood(piece) ? 0 : 1;
            } else if (piece.load() || wood(piece)) {
                return false;
            } else {
                leaves++;
                blocked++;
            }
        }
        return blocked * 10 <= leaves;
    }
}
