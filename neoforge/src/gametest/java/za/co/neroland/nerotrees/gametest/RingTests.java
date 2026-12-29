package za.co.neroland.nerotrees.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.knot.Whisper;
import za.co.neroland.nerotrees.knot.WhisperKnotBlock;
import za.co.neroland.nerotrees.registry.ModDataComponents;
import za.co.neroland.nerotrees.registry.content.RingContent;
import za.co.neroland.nerotrees.rings.Reading;

/** Ring Slices, the Ring Lens and the Whisper Knot. */
final class RingTests {

    private RingTests() {
    }

    private static HeartBlockEntity elder(Field field) {
        return Groves.place(field.level, field.heart, TreeData.at(Field.species("heartoak"), 5, Stage.ELDER), true);
    }

    /** Logs of the trunk above the Heart, from below. */
    private static List<BlockPos> trunk(HeartBlockEntity tree) {
        return Arrays.stream(tree.plan().order())
                .filter(cell -> Voxel.part(tree.plan().voxel(cell)) == Part.LOG && Voxel.limb(tree.plan().voxel(cell)) == 0)
                .mapToObj(tree::posOf).filter(pos -> pos.getY() > tree.getBlockPos().getY()).toList();
    }

    private static List<ItemStack> slices(Field field) {
        return field.level.getEntitiesOfClass(ItemEntity.class, new AABB(field.heart).inflate(24)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(RingContent.RING_SLICE.get())).toList();
    }

    /** A cut trunk leaves one slice a season, and it tells what the tree went through. */
    static void aTrunkLeavesASlice(GameTestHelper helper) {
        Field field = new Field(helper);
        List<BlockPos> trunk = new ArrayList<>();
        field.steps().now(() -> {
            HeartBlockEntity tree = elder(field);
            tree.hurt(8, Diary.Event.FIRE);
            trunk.addAll(trunk(tree));
            field.check(trunk.size() > 6, "no trunk to cut");
            ItemStack lens = new ItemStack(RingContent.RING_LENS.get());
            field.use(lens, trunk.get(0));
            field.check(lens.getCount() == 1 && tree.data().hurt == 8, "the lens does more than look");
            field.check(slices(field).isEmpty(), "a slice before the cut");
            field.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            field.check(field.player.gameMode.destroyBlock(trunk.get(2)), "the trunk cannot be cut");
            field.player.gameMode.destroyBlock(trunk.get(4));
        }).then(() -> !slices(field).isEmpty()).now(() -> {
            List<ItemStack> found = slices(field);
            field.check(found.size() == 1, found.size() + " slices after two cuts");
            Reading reading = ModDataComponents.reading(found.get(0));
            field.check(reading != null && reading.species().equals(Field.species("heartoak"))
                    && reading.stage() == Stage.ELDER, "the slice is of another tree");
            field.check(reading.diary().stream().anyMatch(entry -> entry.event() == Diary.Event.FIRE),
                    "the slice does not remember the fire");
            field.check(Reading.load(reading.save()).equals(reading), "the slice changes when it is saved");
            field.tree().data().lived += 8;
            field.player.gameMode.destroyBlock(trunk.get(5));
        }).then(() -> slices(field).size() == 2).start();
    }

    private static BlockState knot(Field field, BlockPos at) {
        BlockState state = field.level.getBlockState(at);
        field.check(state.is(RingContent.WHISPER_KNOT.get()), "the knot is gone");
        return state;
    }

    private static void press(Field field, BlockPos at, Predicate<Whisper> until) {
        field.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (int i = 0; i < Whisper.values().length && !until.test(knot(field, at).getValue(WhisperKnotBlock.WHISPER)); i++) {
            field.player.gameMode.useItemOn(field.player, field.level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        }
        field.check(until.test(knot(field, at).getValue(WhisperKnotBlock.WHISPER)), "the knot cannot be set");
    }

    private static boolean says(Field field, BlockPos at) {
        boolean on = knot(field, at).getValue(WhisperKnotBlock.POWERED);
        field.check(on == field.level.hasNeighborSignal(at.above()), "the signal is not what the knot shows");
        return on;
    }

    /** A knot on a trunk gives a signal for the one thing it listens for, and for nothing else. */
    static void aKnotWhispers(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos[] on = new BlockPos[1];
        BlockPos[] at = new BlockPos[1];
        int[] waited = new int[1];
        HeartBlockEntity[] small = new HeartBlockEntity[1];
        field.steps().now(() -> {
            HeartBlockEntity tree = elder(field);
            Direction[] way = new Direction[1];
            for (BlockPos log : trunk(tree)) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos out = log.relative(side);
                    if (on[0] == null && field.level.getBlockState(out).isAir() && field.level.getBlockState(out.above()).isAir()) {
                        on[0] = log;
                        at[0] = out;
                        way[0] = side;
                    }
                }
            }
            field.check(on[0] != null, "no place on the trunk");
            ItemStack stack = new ItemStack(RingContent.WHISPER_KNOT.get());
            field.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            field.player.gameMode.useItemOn(field.player, field.level, stack, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(on[0]).relative(way[0], 0.5), way[0], on[0], false));
            field.check(stack.isEmpty(), "the knot is still in the hand");
            field.check(WhisperKnotBlock.tree(field.level, at[0], knot(field, at[0])) == tree, "it does not know its tree");
            press(field, at[0], whisper -> whisper == Whisper.ELDER);
        }).then(() -> says(field, at[0])).now(() -> press(field, at[0], whisper -> whisper == Whisper.THIRSTY))
                .then(() -> !says(field, at[0])).then(() -> {
                    field.tree().data().water = 5;
                    return says(field, at[0]);
                }).now(() -> {
                    field.tree().data().water = 100;
                    press(field, at[0], whisper -> whisper == Whisper.HURT);
                }).then(() -> !says(field, at[0])).now(() -> field.tree().hurt(12, Diary.Event.FIRE))
                .then(() -> says(field, at[0])).now(() -> {
                    press(field, at[0], whisper -> whisper == Whisper.WARNING);
                    small[0] = Groves.place(field.level, field.heart.offset(12, 0, 0),
                            TreeData.at(Field.species("airbloom"), 3, Stage.SPROUT), true);
                    field.check(small[0] != null, "no neighbour");
                }).then(() -> ++waited[0] > 80 && !says(field, at[0])).now(() -> {
                    small[0].hurt(8, Diary.Event.FIRE);
                    waited[0] = 0;
                }).then(() -> says(field, at[0])).then(() -> {
                    waited[0]++;
                    return !says(field, at[0]);
                }).now(() -> {
                    field.check(waited[0] > 30 && waited[0] < 90, "a warning of " + waited[0] + " ticks");
                    // Without its log the knot falls off, and its signal goes with it.
                    press(field, at[0], whisper -> whisper == Whisper.ELDER);
                }).then(() -> says(field, at[0])).now(() -> field.player.gameMode.destroyBlock(on[0]))
                .then(() -> field.level.getBlockState(at[0]).isAir()).now(() ->
                        field.check(!field.level.hasNeighborSignal(at[0].above()), "a signal without a knot")).start();
    }
}
