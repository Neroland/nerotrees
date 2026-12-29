package za.co.neroland.nerotrees.ancestor;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.roots.Hall;
import za.co.neroland.nerotrees.roots.RootPlan;
import za.co.neroland.nerotrees.roots.Roots;
import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.species.SpeciesNames;

/** One room of an Ancestor above the ground, cut open to the south, to look into without digging. */
public final class RoomModel {

    /** How much of the root around a room is shown. */
    private static final float SHELL = 2.4F;
    /** Everything further south than this from the middle is left out. */
    private static final int CUT = 3;

    private RoomModel() {
    }

    /** @return the blocks by where they stand from the middle of the room, its lowest layer at 0; empty without that room */
    public static Map<BlockPos, BlockState> of(ServerLevel level, Hall kind) {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        AncestorStory story = AncestorStory.of(remembers(), 2, RootPlan.RADIUS, RootPlan.DEPTH, 3);
        Roots roots = new Roots(story.plan());
        Roots.Place room = room(roots, kind);
        if (room == null) {
            return out;
        }
        RootDress dress = new RootDress(story, roots.heart(), SpeciesCatalog.of(level.getServer()));
        int x = Math.round(room.x());
        int z = Math.round(room.z());
        int low = room.floor() - 3;
        for (int[] piece : roots.pieces(0, 0)) {
            if (Math.abs(piece[0] + 8 - x) > room.radius() + 12 || Math.abs(piece[1] + 8 - z) > room.radius() + 12) {
                continue;
            }
            Roots.Slice slice = roots.slice(piece[0], piece[1]);
            add(out, slice.shell(), slice.shellBits(), dress, room, x, low, z);
            add(out, slice.hollow(), slice.hollowBits(), dress, room, x, low, z);
        }
        out.values().removeIf(BlockState::isAir);
        return out;
    }

    private static void add(Map<BlockPos, BlockState> out, int[] cells, int[] bits, RootDress dress, Roots.Place room,
            int x, int low, int z) {
        for (int i = 0; i < cells.length; i++) {
            int dx = Cells.x(cells[i]) - x;
            int dy = Cells.y(cells[i]) - low;
            int dz = Cells.z(cells[i]) - z;
            float far = room.radius() + SHELL;
            if (dy >= 0 && dy <= room.height() + 5 && dz <= CUT && dx * dx + dz * dz <= far * far) {
                out.put(new BlockPos(dx, dy, dz), dress.state(cells[i], bits[i]));
            }
        }
    }

    private static @Nullable Roots.Place room(Roots roots, Hall kind) {
        return roots.places().stream().filter(place -> place.kind() == kind).findFirst().orElse(null);
    }

    /** A tree that has seen a lot, so that its Ancestor has every kind of room. */
    private static TreeData remembers() {
        TreeData tree = TreeData.at(id(SpeciesNames.ALL.get(0)), 7, Stage.ELDER);
        tree.diary.add(Diary.Event.ORE, 9, "nerotrees:diamond");
        tree.diary.add(Diary.Event.ORE, 12, "nerotrees:gold");
        tree.diary.add(Diary.Event.ORE, 14, "nerotrees:emerald");
        tree.diary.add(Diary.Event.NEIGHBOUR, 20, "nerotrees:lantern_willow");
        tree.diary.add(Diary.Event.BLOOM, 25, "");
        return tree;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(za.co.neroland.nerotrees.NeroTreesCommon.MOD_ID, path);
    }
}
