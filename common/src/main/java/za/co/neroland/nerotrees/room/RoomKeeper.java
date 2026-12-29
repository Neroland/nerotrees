package za.co.neroland.nerotrees.room;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Room;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.heart.Dress;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.heart.Rooms;
import za.co.neroland.nerotrees.registry.ModTags;

/**
 * Hollowheart: use a door, a piece of glass, a ladder or planks on its trunk and it grows a door, a window, a stair or a
 * new floor. It opens its own wood for that and is not hurt. Sneak to place the block as usual.
 */
public final class RoomKeeper implements HeartListener {

    @Override
    public void stage(HeartBlockEntity tree, Stage before, Stage now) {
        Dress dress = tree.dress();
        if (dress != null && now.ordinal() >= Stage.MATURE.ordinal()
                && !Rooms.of(dress.species(), tree.data()).equals(dress.room())) {
            tree.bodyChanged();
        }
    }

    /** The trunk grows thicker and the room in it wider: its doors go outwards with the wall they stand in. */
    @Override
    public void grew(HeartBlockEntity tree, int from, int to) {
        Dress dress = tree.dress();
        if (dress == null || dress.room().openings().length == 0 || !(tree.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Plan plan = tree.plan();
        Room room = dress.room();
        for (int way = 0; plan != null && way < dress.room().openings().length; way += 3) {
            for (int out = 0; out < Room.THICKEST; out++) {
                int cell = dress.room().along(way, out);
                if (dress.room().covering(cell) == way && isDoor(level, tree.posOf(cell))) {
                    room = follow(level, tree, plan, room, cell);
                    break;
                }
            }
        }
        if (!room.equals(dress.room())) {
            Rooms.set(tree, room);
            closeFrames(level, tree, plan, room);
        }
    }

    private static boolean isDoor(ServerLevel level, BlockPos at) {
        BlockState low = level.getBlockState(at);
        return low.getBlock() instanceof DoorBlock && low.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                && level.getBlockState(at.above()).is(low.getBlock());
    }

    /** The door goes outwards with its wall, if there is room for it. */
    private static Room follow(ServerLevel level, HeartBlockEntity tree, Plan plan, Room room, int door) {
        int way = room.covering(door);
        int step = room.moved(plan, door);
        BlockPos at = tree.posOf(door);
        if (step > 0) {
            BlockPos there = tree.posOf(Cells.move(door, room.openings()[way + 1] * step, 0, room.openings()[way + 2] * step));
            if (!level.getBlockState(there).canBeReplaced() || !level.getBlockState(there.above()).canBeReplaced()) {
                return room;
            }
            int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
            BlockState low = level.getBlockState(at);
            BlockState high = level.getBlockState(at.above());
            level.setBlock(at.above(), Blocks.AIR.defaultBlockState(), quiet);
            level.setBlock(at, Blocks.AIR.defaultBlockState(), quiet);
            level.setBlock(there, low, quiet);
            level.setBlock(there.above(), high, quiet);
        }
        return room.follow(plan, door, step);
    }

    /** The wall beside a door that has moved, at once: nobody should see it stand free. */
    private static void closeFrames(ServerLevel level, HeartBlockEntity tree, Plan plan, Room room) {
        Dress dress = tree.dress();
        for (int cell : room.frames().toIntArray()) {
            BlockPos at = tree.posOf(cell);
            BlockState wood = dress == null ? null : dress.state(plan, cell);
            if (wood != null && level.getBlockState(at).canBeReplaced()) {
                level.setBlockAndUpdate(at, wood);
            }
        }
    }

    @Override
    public InteractionResult use(HeartBlockEntity tree, BlockPos pos, BlockState state, ServerPlayer player,
            InteractionHand hand, ItemStack stack) {
        Dress dress = tree.dress();
        if (dress == null || dress.room().floors() == 0 || !(stack.getItem() instanceof BlockItem item)
                || !(state.getBlock() instanceof LivingBlock living) || !living.wooden()
                || !(tree.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.PASS;
        }
        Block block = item.getBlock();
        boolean door = block instanceof DoorBlock;
        boolean window = stack.is(ModTags.WINDOWS);
        boolean ladder = stack.is(Items.LADDER);
        boolean floor = stack.is(ItemTags.PLANKS);
        if (!door && !window && !ladder && !floor || floor && dress.room().floors() >= Room.MOST_FLOORS) {
            return InteractionResult.PASS;
        }
        if (!GroveGuard.mayTouch(player, level, tree.getBlockPos())) {
            GroveGuard.tell(player, "nerotrees.stone.refused");
            return InteractionResult.FAIL;
        }
        Plan plan = tree.plan();
        String refused;
        if (!ClaimChecks.mayInteract(player, level, pos)) {
            refused = "land";
        } else if (tree.data().mood == Mood.WOUNDED) {
            refused = "graft.wounded";
        } else if (plan == null || !tree.has(pos)) {
            return InteractionResult.PASS;
        } else if (floor) {
            refused = floor(tree, plan, dress.room());
        } else if (ladder) {
            refused = ladder(level, tree, plan, dress.room(), pos);
        } else {
            refused = wall(level, tree, plan, dress.room(), pos, player.getDirection(), block, door);
        }
        if (refused != null) {
            player.sendOverlayMessage(Component.translatable("message.nerotrees." + refused));
            return InteractionResult.FAIL;
        }
        if (floor) {
            player.sendOverlayMessage(Component.translatable("message.nerotrees.room.floor"));
        }
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.AXE_STRIP.value(), SoundSource.BLOCKS, 1, 0.7F);
        return InteractionResult.SUCCESS;
    }

    private static @Nullable String floor(HeartBlockEntity tree, Plan plan, Room room) {
        if (Room.storey(plan, room.floors()).isEmpty()) {
            return "room.high";
        }
        Rooms.set(tree, room.withFloor());
        return null;
    }

    private static @Nullable String ladder(ServerLevel level, HeartBlockEntity tree, Plan plan, Room room, BlockPos pos) {
        int near = tree.cellOf(pos);
        int storey = Math.max(0, Room.storey(Cells.y(near)));
        if (storey + 1 >= room.floors()) {
            return "room.ladder";
        }
        int foot = Room.shaft(plan, storey, near);
        int[] wall = foot == Integer.MIN_VALUE ? null
                : Room.wall(Room.storey(plan, storey), Room.storey(plan, storey + 1), foot);
        if (wall == null) {
            return "room.thin";
        }
        Direction out = towards(-wall[0], -wall[1]);
        int ceiling = Cells.move(foot, 0, Room.STOREY - 1, 0);
        open(level, tree, new int[] {ceiling});
        Dress dress = tree.dress();
        int post = Cells.move(foot, wall[0], 0, wall[1]);
        for (int up = 0; up < Room.STOREY - 1 && dress != null; up++) {
            BlockPos at = tree.posOf(Cells.move(post, 0, up, 0));
            BlockState wood = dress.state(plan, Cells.move(post, 0, up, 0));
            if (wood != null && level.getBlockState(at).canBeReplaced()) {
                level.setBlockAndUpdate(at, wood);
            }
        }
        for (int up = 0; up <= Room.STOREY; up++) {
            BlockPos at = tree.posOf(Cells.move(foot, 0, up, 0));
            if (level.getBlockState(at).canBeReplaced()) {
                level.setBlockAndUpdate(at, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, out));
            }
        }
        Rooms.set(tree, room.with(new int[] {ceiling}, 0, 0).withPost(post));
        return null;
    }

    private static @Nullable String wall(ServerLevel level, HeartBlockEntity tree, Plan plan, Room room, BlockPos pos,
            Direction in, Block block, boolean door) {
        int dx = in.getStepX();
        int dz = in.getStepZ();
        int clicked = tree.cellOf(pos);
        int storey = Math.max(0, Room.storey(Cells.y(clicked)));
        if (storey >= room.floors()) {
            return "room.thin";
        }
        int y = Room.floor(storey) + (door ? 0 : Math.max(0, Math.min(2, Cells.y(clicked) - Room.floor(storey))));
        int[] low = way(plan, room, Cells.at(Cells.x(clicked), y, Cells.z(clicked)), dx, dz);
        int[] high = door ? way(plan, room, Cells.at(Cells.x(clicked), y + 1, Cells.z(clicked)), dx, dz) : low;
        if (low == null || high == null) {
            return "room.thin";
        }
        open(level, tree, low);
        Room now = room.with(low, dx, dz);
        if (door) {
            open(level, tree, high);
            now = now.with(high, dx, dz);
            // At the inner end, where both halves have the wall beside them.
            BlockPos at = tree.posOf(Room.door(low, high));
            level.removeBlock(at.above(), false);
            BlockState half = block.defaultBlockState().setValue(DoorBlock.FACING, in);
            level.setBlock(at, half.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(at.above(), half.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        } else {
            BlockPos at = tree.posOf(low[0]);
            level.setBlockAndUpdate(at, Block.updateFromNeighbourShapes(block.defaultBlockState(), level, at));
        }
        Rooms.set(tree, now);
        return null;
    }

    /** Through the wall at this height, from its outer face, wherever along the way the player clicked. */
    private static int @Nullable [] way(Plan plan, Room room, int cell, int dx, int dz) {
        for (int step = 0; step < 6; step++) {
            int before = Cells.move(cell, -dx, 0, -dz);
            if (!plan.has(before)) {
                break;
            }
            cell = before;
        }
        // A root may stand out further down than the wall does higher up.
        for (int step = 0; step < 6 && !plan.has(cell); step++) {
            cell = Cells.move(cell, dx, 0, dz);
        }
        return room.through(plan, cell, dx, dz);
    }

    private static void open(ServerLevel level, HeartBlockEntity tree, int[] cells) {
        Dress dress = tree.dress();
        for (int cell : cells) {
            BlockPos at = tree.posOf(cell);
            if (dress != null && dress.isWood(level.getBlockState(at))) {
                level.removeBlock(at, false);
            }
        }
    }

    private static Direction towards(int x, int z) {
        for (Direction way : Direction.Plane.HORIZONTAL) {
            if (way.getStepX() == x && way.getStepZ() == z) {
                return way;
            }
        }
        return Direction.NORTH;
    }
}
