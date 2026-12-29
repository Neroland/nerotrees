package za.co.neroland.nerotrees.move;

import java.util.List;

import it.unimi.dsi.fastutil.ints.IntArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

/** What a client is told about the blocks of a moving tree: which of its own are missing, and what else it carries. */
final class Told {

    private Told() {
    }

    static void pieces(ServerLevel level, CompoundTag out, List<Piece> pieces) {
        IntArrayList own = new IntArrayList();
        ListTag load = new ListTag();
        for (Piece piece : pieces) {
            if (!piece.load()) {
                own.add(piece.cell());
                continue;
            }
            CompoundTag one = new CompoundTag();
            one.putInt("cell", piece.cell());
            one.putInt("state", Block.getId(piece.state()));
            if (piece.more() != null) {
                BlockEntity entity = BlockEntity.loadStatic(BlockPos.ZERO, piece.state(), piece.more().copy(),
                        level.registryAccess());
                if (entity != null) {
                    // Only what a client may see of it anyway: never what is in a chest.
                    one.put("block", entity.getUpdateTag(level.registryAccess()));
                }
            }
            load.add(one);
        }
        own.sort(null);
        out.putIntArray("own", own.toIntArray());
        out.put("load", load);
    }
}
