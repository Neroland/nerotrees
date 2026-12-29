package za.co.neroland.nerotrees.heart;

import java.util.concurrent.CompletableFuture;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.gift.GiftBlock;
import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Room;
import za.co.neroland.nerotrees.grow.Voxel;

/**
 * Brings the blocks of one tree in line with a new plan, a few at a time: adds what is missing from the foot outwards,
 * always beside what already is there, then takes away leaves that do not belong any more. It also mends what was
 * broken, because it looks at every place.
 */
final class GrowthPass {

    /** How much all trees together may do in one tick. */
    static final class Budget {
        private int blocks;
        private int looks;

        Budget(int blocks, int looks) {
            this.blocks = blocks;
            this.looks = looks;
        }

        int left() {
            return Math.max(0, blocks);
        }

        boolean spent() {
            return blocks <= 0 || looks <= 0;
        }
    }

    enum Result { GOING_ON, DONE, NOT_LOADED }

    private record Plans(Plan before, Plan after, int[] order, int[] leaving, IntOpenHashSet open) {
    }

    private final Dress dress;
    private final Dress before;
    private final int to;
    private final CompletableFuture<Plans> plans;
    /** The places that hold a block of the tree, as far as this pass has looked. */
    private final IntOpenHashSet standing = new IntOpenHashSet();
    /** What was not beside the rest when its turn came. It gets another one for as long as that helps. */
    private final IntArrayList waiting = new IntArrayList();
    private int @org.jetbrains.annotations.Nullable [] round;
    private int standingBefore;
    private int at;
    private int left;

    /** @param before what stands now, which may differ in more than its growth */
    GrowthPass(Dress dress, Dress before, int from, int to) {
        this.dress = dress;
        this.before = before;
        this.to = to;
        this.plans = CompletableFuture.supplyAsync(() -> plan(before.body(), from, dress.body(), to, dress.room()),
                Util.backgroundExecutor());
    }

    private static Plans plan(Body old, int from, Body body, int to, Room room) {
        Plan after = Grower.plan(body, to);
        Plan before = from == to && old.equals(body) ? after : Grower.plan(old, from);
        IntOpenHashSet leaving = new IntOpenHashSet();
        if (before != after) {
            for (int cell : before.order()) {
                if (!after.has(cell)) {
                    leaving.add(cell);
                }
            }
        }
        return new Plans(before, after, after.order(), leaving.toIntArray(), room.open(after));
    }

    int to() {
        return to;
    }

    Dress dress() {
        return dress;
    }

    /** Null until {@link #work} has said that it is done. */
    @org.jetbrains.annotations.Nullable Plan plan() {
        return plans.isDone() && !plans.isCompletedExceptionally() ? plans.join().after() : null;
    }

    boolean failed() {
        return plans.isCompletedExceptionally();
    }

    /** Waits for the plan. Only for commands, tests and worlds that are being made. */
    void await() {
        plans.join();
    }

    Result work(ServerLevel level, BlockPos heart, Budget budget) {
        if (!plans.isDone()) {
            return Result.GOING_ON;
        }
        Plans all = plans.join();
        if (round == null) {
            if (!loaded(level, heart, all)) {
                return Result.NOT_LOADED;
            }
            round = all.order();
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (at < round.length || again()) {
            if (budget.spent()) {
                return Result.GOING_ON;
            }
            int cell = round[at];
            pos.set(heart.getX() + Cells.x(cell), heart.getY() + Cells.y(cell), heart.getZ() + Cells.z(cell));
            if (at % 64 == 0 && !level.isLoaded(pos)) {
                return Result.NOT_LOADED;
            }
            at++;
            budget.looks--;
            if (level.isOutsideBuildHeight(pos)) {
                continue;
            }
            place(level, all, cell, pos, budget);
        }
        while (left < all.leaving().length) {
            if (budget.spent()) {
                return Result.GOING_ON;
            }
            int cell = all.leaving()[left++];
            budget.looks--;
            pos.set(heart.getX() + Cells.x(cell), heart.getY() + Cells.y(cell), heart.getZ() + Cells.z(cell));
            if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos)) {
                continue;
            }
            BlockState now = level.getBlockState(pos);
            boolean wood = Voxel.part(all.before().voxel(cell)).wooden();
            // Roots stay in the ground, or a tree that grows would leave holes.
            if (wood ? before.isWood(now) && Cells.y(cell) >= 0 : before.isGreen(now)) {
                level.removeBlock(pos, false);
                budget.blocks--;
            }
        }
        return Result.DONE;
    }

    /** Starts another round with what is waiting, if the last one got anywhere. */
    private boolean again() {
        if (waiting.isEmpty() || standing.size() == standingBefore) {
            return false;
        }
        standingBefore = standing.size();
        round = waiting.toIntArray();
        waiting.clear();
        at = 0;
        return true;
    }

    private void place(ServerLevel level, Plans all, int cell, BlockPos pos, Budget budget) {
        BlockState wanted = dress.state(all.after(), cell);
        BlockState now = level.getBlockState(pos);
        if (all.open().contains(cell)) {
            // A room in the trunk. What somebody has put into it stays.
            if (dress.isWood(now) && all.before().has(cell)) {
                level.removeBlock(pos, false);
                budget.blocks--;
            }
            standing.add(cell);
            return;
        }
        if (wanted == null || wanted.isAir()) {
            return;
        }
        if (now == wanted) {
            standing.add(cell);
            return;
        }
        Part part = Voxel.part(all.after().voxel(cell));
        if (part == Part.HEART) {
            if (now.is(wanted.getBlock())) {
                level.setBlock(pos, wanted, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                budget.blocks--;
            }
            standing.add(cell);
            return;
        }
        boolean mine = all.before().has(cell);
        if (dress.isWood(now) || before.isWood(now)) {
            if (!mine) {
                if (Cells.y(cell) < 0 && dress.isWood(now)) {
                    // A root from when the tree was younger does as well.
                    standing.add(cell);
                }
                // Another tree's, or somebody's house.
                return;
            }
        } else if (dress.isGreen(now) || before.isGreen(now)) {
            if (!part.wooden() && !mine) {
                return;
            }
        } else if (!hangs(all, cell, now) && !Placing.may(now, part, Cells.y(cell))) {
            return;
        }
        if (!beside(cell)) {
            waiting.add(cell);
            return;
        }
        if (now.getBlock() instanceof GiftBlock gift) {
            Block.popResource(level, pos, gift.take(level, pos, now));
        }
        // Tall grass goes with its other half; nothing else around a tree needs to hear of it.
        level.setBlock(pos, wanted, now.isAir() || now.getBlock() instanceof GiftBlock || dress.owns(now) || before.owns(now) ? Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                : Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
        standing.add(cell);
        budget.blocks--;
    }

    /** Whether a gift of this very tree hangs here. The crown grows over it; what is ripe falls. */
    private static boolean hangs(Plans all, int cell, BlockState now) {
        int above = Cells.move(cell, 0, 1, 0);
        return now.getBlock() instanceof GiftBlock && (all.before().has(above) || all.after().has(above));
    }

    /** Whether a block of the tree touches this place, corners included: thin branches climb diagonally. */
    private boolean beside(int cell) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (standing.contains(Cells.move(cell, dx, dy, dz))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean loaded(ServerLevel level, BlockPos heart, Plans all) {
        int reach = (int) Math.ceil(Math.max(all.after().width(), all.before().width()));
        for (int x = heart.getX() - reach >> 4; x <= heart.getX() + reach >> 4; x++) {
            for (int z = heart.getZ() - reach >> 4; z <= heart.getZ() + reach >> 4; z++) {
                if (!level.hasChunk(x, z)) {
                    return false;
                }
            }
        }
        return true;
    }
}
