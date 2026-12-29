package za.co.neroland.nerotrees.move;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/** The ground a tree is put on, for whoever takes the tree away again and wants the place as it was. */
public final class Footprint {

    private Footprint() {
    }

    /** What lies where the roots of a tree at {@code heart} will be, and under everything that stands on the ground. */
    public static Map<Integer, BlockState> of(ServerLevel level, BlockPos heart, Plan plan) {
        Map<Integer, BlockState> out = new LinkedHashMap<>();
        for (int cell : plan.order()) {
            for (int y = Cells.y(cell) - 1; y <= Math.min(Cells.y(cell), -1); y++) {
                BlockPos pos = heart.offset(Cells.x(cell), y, Cells.z(cell));
                if (level.isLoaded(pos) && !level.getBlockState(pos).isAir()) {
                    out.put(Cells.at(Cells.x(cell), y, Cells.z(cell)), level.getBlockState(pos));
                }
            }
        }
        return out;
    }

    public static void keep(ServerLevel level, HeartBlockEntity tree, Map<Integer, BlockState> ground) {
        Handling.remember(level, tree.getBlockPos(), ground);
    }

    /** What {@link #keep} kept. Ask before the tree is taken away. */
    public static Map<Integer, BlockState> kept(ServerLevel level, HeartBlockEntity tree) {
        return Handling.ground(level, tree.data().more);
    }

    /** Puts the ground back where the tree has left a hole or bare earth. */
    public static void giveBack(ServerLevel level, BlockPos heart, Map<Integer, BlockState> ground) {
        ground.forEach((cell, was) -> {
            BlockPos pos = heart.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
            if (level.isLoaded(pos) && (level.getBlockState(pos).isAir() || level.getBlockState(pos).is(Blocks.DIRT))) {
                level.setBlock(pos, was, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        });
    }
}
