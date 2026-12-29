package za.co.neroland.nerotrees.command;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.ancestor.RoomModel;
import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.roots.Hall;
import za.co.neroland.nerotrees.move.Footprint;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * {@code /nerotrees gallery} and {@code gallery clear}, for operators in creative mode: the twelve elders, the ages of a
 * tree, grafts, a woken oak, rooms of an Ancestor and every block and item. It is built through air only and takes away
 * only its own blocks. Nothing about its builder is kept: invisible labels in the world say where it stands.
 */
final class TreeGallery {

    private static final String TAG = "nerotrees_gallery";
    private static final String BASE = "nerotrees_gallery_base";
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private TreeGallery() {
    }

    static int build(CommandContext<CommandSourceStack> c) {
        ServerPlayer player = creativePlayer(c.getSource());
        if (player == null) {
            return 0;
        }
        ServerLevel level = c.getSource().getLevel();
        BlockPos base = player.blockPosition();
        clear(level);
        Map<Hall, Map<BlockPos, BlockState>> rooms = new EnumMap<>(Hall.class);
        GalleryLayout.ROOMS.forEach(room -> rooms.put(room.kind(), RoomModel.of(level, room.kind())));
        if (!free(level, base, rooms)) {
            c.getSource().sendFailure(Component.translatable("nerotrees.gallery.no_room"));
            return 0;
        }
        Exhibits.label(level, base.above(3), Component.translatable("nerotrees.gallery.title"), TAG);
        level.getEntities((Entity) null, box(base), one -> entityTagged(one, TAG)).forEach(one -> one.addTag(BASE));
        for (GalleryLayout.Tree of : GalleryLayout.TREES) {
            BlockPos heart = base.offset(of.x(), 0, of.z());
            Map<Integer, BlockState> ground = Footprint.of(level, heart, plan(level, of));
            HeartBlockEntity tree = Exhibits.tree(level, heart, of);
            if (tree != null) {
                Footprint.keep(level, tree, ground);
            }
            boolean grafted = !of.grafts().isEmpty();
            int front = grafted ? 9 : of.stage().ordinal() < Stage.MATURE.ordinal() ? 1 : of.z() == GalleryLayout.SECOND_ROW ? 10
                    : of.z() > 0 ? -10 : 7;
            Exhibits.label(level, base.offset(of.x(), 3, of.z() + front), grafted
                    ? Component.translatable("nerotrees.gallery.grafts") : of.z() > 0 ? Exhibits.species(of.species())
                    : Component.translatable("nerotrees.stage." + of.stage().id()), TAG);
            if (tree != null && of.species().equals("heartoak") && of.stage() == Stage.ELDER) {
                Exhibits.knots(level, tree, Direction.NORTH);
            }
        }
        BlockPos oak = base.offset(GalleryLayout.OAK_X, 0, GalleryLayout.OAK_Z);
        Exhibits.wokenOak(level, oak, Direction.SOUTH);
        Exhibits.label(level, oak.offset(0, 1, 5), Component.translatable("nerotrees.gallery.woken"), TAG);
        for (GalleryLayout.Room room : GalleryLayout.ROOMS) {
            BlockPos middle = base.offset(room.x(), 0, room.z());
            Map<BlockPos, BlockState> blocks = rooms.get(room.kind());
            Exhibits.lowestFirst(blocks).forEach(at -> level.setBlock(middle.offset(at), blocks.get(at), QUIET));
            Exhibits.label(level, middle.offset(0, 3, 9),
                    Component.translatable("nerotrees.gallery.room." + room.kind().id()), TAG);
        }
        for (GalleryLayout.Spot spot : GalleryLayout.SPOTS) {
            level.setBlock(at(base, spot), Exhibits.state(spot.block(), spot.state()), QUIET);
        }
        for (int i = 0; i < GalleryLayout.ITEMS.size(); i++) {
            Exhibits.frame(level, base.offset(GalleryLayout.WALL_X + GalleryLayout.WALL_WIDE - 1
                    - i % GalleryLayout.WALL_WIDE, GalleryLayout.WALL_HIGH - 1 - i / GalleryLayout.WALL_WIDE,
                    GalleryLayout.WALL_Z - 1), Direction.NORTH, GalleryLayout.ITEMS.get(i), TAG);
        }
        c.getSource().sendSuccess(() -> Component.translatable("nerotrees.gallery.built"), false);
        return 1;
    }

    static int clear(CommandContext<CommandSourceStack> c) {
        if (creativePlayer(c.getSource()) == null) {
            return 0;
        }
        if (!clear(c.getSource().getLevel())) {
            c.getSource().sendFailure(Component.translatable("nerotrees.gallery.none"));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.translatable("nerotrees.gallery.cleared"), false);
        return 1;
    }

    /** Takes away every gallery whose title is in loaded chunks. */
    private static boolean clear(ServerLevel level) {
        List<Entity> ours = new ArrayList<>();
        level.getAllEntities().forEach(one -> {
            if (entityTagged(one, TAG)) {
                ours.add(one);
            }
        });
        boolean any = false;
        for (Entity one : ours) {
            if (entityTagged(one, BASE)) {
                any = true;
                clear(level, BlockPos.containing(one.getX(), one.getY() + 0.1, one.getZ()));
            }
        }
        if (any) {
            ours.forEach(Entity::discard);
        }
        return any;
    }

    private static void clear(ServerLevel level, BlockPos base) {
        for (GalleryLayout.Tree of : GalleryLayout.TREES) {
            HeartBlockEntity tree = Groves.heartAt(level, base.offset(of.x(), 0, of.z()));
            if (tree != null && tree.data().seed == of.seed() && tree.data().more.contains(TreeData.STILL)) {
                Map<Integer, BlockState> ground = Footprint.kept(level, tree);
                Groves.clear(level, tree);
                Footprint.giveBack(level, tree.getBlockPos(), ground);
            }
        }
        BlockPos oak = base.offset(GalleryLayout.OAK_X, 0, GalleryLayout.OAK_Z);
        HeartBlockEntity woken = Groves.heartAt(level, oak.below());
        if (woken != null && woken.woken() && woken.data().more.contains(TreeData.STILL)) {
            Groves.clear(level, woken);
        }
        Exhibits.oak().forEach((at, state) -> takeAway(level, oak.offset(at), state));
        for (GalleryLayout.Room room : GalleryLayout.ROOMS) {
            BlockPos middle = base.offset(room.x(), 0, room.z());
            Map<BlockPos, BlockState> blocks = RoomModel.of(level, room.kind());
            blocks.forEach((at, state) -> takeAway(level, middle.offset(at), state));
        }
        for (GalleryLayout.Spot spot : GalleryLayout.SPOTS) {
            takeAway(level, at(base, spot), Exhibits.state(spot.block(), spot.state()));
        }
    }

    private static void takeAway(ServerLevel level, BlockPos pos, BlockState ours) {
        if (level.isLoaded(pos) && level.getBlockState(pos).is(ours.getBlock())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
        }
    }

    /** Whether everything has room: only air and what gives way, in loaded chunks. */
    private static boolean free(ServerLevel level, BlockPos base, Map<Hall, Map<BlockPos, BlockState>> rooms) {
        SpeciesCatalog catalog = SpeciesCatalog.of(level.getServer());
        for (GalleryLayout.Tree of : GalleryLayout.TREES) {
            Species species = catalog.get(Exhibits.id(of.species()));
            BlockPos heart = base.offset(of.x(), 0, of.z());
            if (species == null || !free(level, heart)) {
                return false;
            }
            for (int cell : plan(level, of).order()) {
                if (Cells.y(cell) >= 0 && !free(level, heart.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell)))) {
                    return false;
                }
            }
        }
        BlockPos oak = base.offset(GalleryLayout.OAK_X, 0, GalleryLayout.OAK_Z);
        return Exhibits.oak().keySet().stream().allMatch(at -> free(level, oak.offset(at)))
                && GalleryLayout.SPOTS.stream().allMatch(spot -> free(level, at(base, spot)))
                && GalleryLayout.ROOMS.stream().allMatch(room -> rooms.get(room.kind()).keySet().stream()
                        .allMatch(at -> free(level, base.offset(room.x(), 0, room.z()).offset(at))));
    }

    private static Plan plan(ServerLevel level, GalleryLayout.Tree of) {
        Species species = SpeciesCatalog.of(level.getServer()).get(Exhibits.id(of.species()));
        return Grower.plan(Body.of(of.seed(), species.shape()), of.stage().growth());
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.isInWorldBounds(pos) && level.isLoaded(pos) && level.getBlockState(pos).canBeReplaced()
                && level.getFluidState(pos).isEmpty();
    }

    private static BlockPos at(BlockPos base, GalleryLayout.Spot spot) {
        return base.offset(spot.x(), spot.y(), spot.z());
    }

    private static net.minecraft.world.phys.AABB box(BlockPos base) {
        return new net.minecraft.world.phys.AABB(base).inflate(2);
    }

    private static boolean entityTagged(Entity one, String tag) {
        //? if >=26.1 {
        return one.entityTags().contains(tag);
        //?} else {
        /*return one.getTags().contains(tag);
        *///?}
    }

    /** The player running the command when they are in creative mode, else null after telling them why. */
    private static ServerPlayer creativePlayer(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null || !player.isCreative()) {
            source.sendFailure(Component.translatable("nerotrees.gallery.creative_only"));
            return null;
        }
        return player;
    }
}
