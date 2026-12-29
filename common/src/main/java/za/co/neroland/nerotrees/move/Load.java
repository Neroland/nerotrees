package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.heart.Placing;
import za.co.neroland.nerotrees.registry.ModTags;

/**
 * What players built on a tree, and what grows on it.
 *
 * @param pieces everything that goes where the tree goes
 * @param built  whether a player built any of it
 * @param why    why the tree cannot go; null when it can
 */
record Load(List<Piece> pieces, boolean built, @Nullable Refusal why) {

    /** What touches the tree only this low stands beside it, not on it. */
    private static final int LOW = 3;

    /** @param most how many blocks it can carry */
    static Load of(ServerLevel level, BlockPos heart, List<Piece> tree, int most) {
        IntOpenHashSet own = new IntOpenHashSet(tree.size());
        AABB box = new AABB(heart);
        for (Piece piece : tree) {
            own.add(piece.cell());
            box = box.minmax(new AABB(Move.at(heart, piece.cell())));
        }
        List<Piece> out = new ArrayList<>();
        IntOpenHashSet seen = new IntOpenHashSet();
        int built = 0;
        for (Piece piece : tree) {
            for (Direction way : Direction.values()) {
                int beside = Cells.move(piece.cell(), way.getStepX(), way.getStepY(), way.getStepZ());
                if (Cells.y(beside) < 1 || own.contains(beside) || seen.contains(beside)) {
                    continue;
                }
                BlockState state = level.getBlockState(Move.at(heart, beside));
                if (state.is(ModTags.HOLDS_STILL)) {
                    return new Load(out, true, Refusal.NEST);
                }
                if (state.is(ModTags.GOES_ALONG)) {
                    seen.add(beside);
                    out.add(piece(level, heart, beside, state));
                    continue;
                }
                if (!counts(state)) {
                    continue;
                }
                List<Piece> part = new ArrayList<>();
                boolean stands = part(level, heart, own, seen, beside, part, most + 1);
                boolean only = part.stream().allMatch(one -> one.state().is(BlockTags.LOGS));
                if (stands && (only || low(own, part))) {
                    // A hut beside it, or the tree next to it.
                    continue;
                }
                if (stands) {
                    return new Load(out, true, Refusal.TIED);
                }
                built += part.size();
                if (built > most) {
                    return new Load(out, true, most == 0 ? Refusal.BUILT_ON : Refusal.TOO_HEAVY);
                }
                out.addAll(part);
            }
        }
        for (HangingEntity picture : level.getEntitiesOfClass(HangingEntity.class, box.inflate(1.5))) {
            BlockPos behind = picture.blockPosition().relative(picture.getDirection().getOpposite());
            int cell = cell(heart, behind);
            if (own.contains(cell) || out.stream().anyMatch(piece -> piece.cell() == cell)) {
                return new Load(out, true, Refusal.PICTURES);
            }
        }
        return new Load(out, built > 0, null);
    }

    private static int cell(BlockPos heart, BlockPos pos) {
        return Cells.at(pos.getX() - heart.getX(), pos.getY() - heart.getY(), pos.getZ() - heart.getZ());
    }

    private static Piece piece(ServerLevel level, BlockPos heart, int cell, BlockState state) {
        return new Piece(cell, state, state.getFluidState().createLegacyBlock(), Handling.more(level, Move.at(heart, cell)), true);
    }

    /** Whether somebody put it there, going by what it is. Leaves and living wood of others are not anybody's. */
    private static boolean counts(BlockState state) {
        return !Placing.free(state) && !(state.getBlock() instanceof LivingBlock)
                && (state.getFluidState().isEmpty() || !state.canBeReplaced())
                && !(state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT)
                        && !state.getValue(LeavesBlock.PERSISTENT));
    }

    /** Collects what holds together. @return whether it stands on the ground */
    private static boolean part(ServerLevel level, BlockPos heart, IntOpenHashSet own, IntOpenHashSet seen, int first,
            List<Piece> to, int most) {
        IntArrayList next = new IntArrayList();
        next.add(first);
        seen.add(first);
        boolean stands = false;
        while (!next.isEmpty() && to.size() < Math.max(most, 64)) {
            int cell = next.popInt();
            BlockState state = level.getBlockState(Move.at(heart, cell));
            if (Handling.natural(state) && ground(level, heart, own, cell)) {
                stands = true;
                continue;
            }
            to.add(piece(level, heart, cell, state));
            for (Direction way : Direction.values()) {
                int beside = Cells.move(cell, way.getStepX(), way.getStepY(), way.getStepZ());
                BlockPos pos = Move.at(heart, beside);
                if (!own.contains(beside) && !seen.contains(beside) && level.isLoaded(pos)
                        && counts(level.getBlockState(pos))) {
                    seen.add(beside);
                    next.add(beside);
                }
            }
        }
        return stands;
    }

    /** Earth on earth on earth: nobody carried that up. */
    private static boolean ground(ServerLevel level, BlockPos heart, IntOpenHashSet own, int cell) {
        for (int y = 1; y <= 3; y++) {
            int below = Cells.move(cell, 0, -y, 0);
            if (!own.contains(below) && !Handling.natural(level.getBlockState(Move.at(heart, below)))) {
                return false;
            }
            if (own.contains(below) && Cells.y(below) > 1) {
                return false;
            }
        }
        return true;
    }

    private static boolean low(IntOpenHashSet own, List<Piece> part) {
        for (Piece piece : part) {
            for (Direction way : Direction.values()) {
                if (Cells.y(piece.cell()) > LOW
                        && own.contains(Cells.move(piece.cell(), way.getStepX(), way.getStepY(), way.getStepZ()))) {
                    return false;
                }
            }
        }
        return true;
    }
}
