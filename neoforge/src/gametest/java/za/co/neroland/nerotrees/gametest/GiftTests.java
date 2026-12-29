package za.co.neroland.nerotrees.gametest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.block.LivingLeavesBlock;
import za.co.neroland.nerotrees.gift.GeodePodBlockEntity;
import za.co.neroland.nerotrees.gift.GiftBlock;
import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.graft.Crossing;
import za.co.neroland.nerotrees.graft.GraftItem;
import za.co.neroland.nerotrees.graft.Grafting;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Shape;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.item.SeedTraits;
import za.co.neroland.nerotrees.registry.content.GiftContent;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;

/** Gifts, ore, the Root Hollow, grafts, crossed seeds and rooms, with real trees. */
final class GiftTests {

    private GiftTests() {
    }

    private static HeartBlockEntity plant(Field field, BlockPos pos, String species, Stage stage) {
        HeartBlockEntity tree = Groves.place(field.level, pos, TreeData.at(Field.species(species), 77, stage), true);
        field.check(tree != null, species + " cannot be placed");
        tree.data().water = 100;
        return tree;
    }

    /** Every raw iron there is: in pods, on the ground and in the player's pockets. */
    private static int iron(Field field) {
        int out = field.player.getInventory().countItem(Items.RAW_IRON);
        for (BlockPos pos : Gifts.places(field.tree())) {
            if (field.level.getBlockEntity(pos) instanceof GeodePodBlockEntity pod && pod.content().is(Items.RAW_IRON)) {
                out += pod.content().getCount();
            }
        }
        return out + dropped(field, Items.RAW_IRON);
    }

    private static int dropped(Field field, Item item) {
        return field.level.getEntitiesOfClass(ItemEntity.class, new AABB(field.heart).inflate(23, 45, 23),
                one -> one.getItem().is(item)).stream().mapToInt(one -> one.getItem().getCount()).sum();
    }

    private static int ripe(Field field) {
        return Gifts.count(field.level, field.tree())[0];
    }

    /** Saves a block entity and puts the one that is read back in its place, as when its chunk is loaded again. */
    private static void reload(Field field, BlockPos pos) {
        BlockEntity old = field.level.getBlockEntity(pos);
        field.check(old != null, "nothing to save");
        BlockState state = field.level.getBlockState(pos);
        BlockEntity again = BlockEntity.loadStatic(pos, state, old.saveWithFullMetadata(field.level.registryAccess()),
                field.level.registryAccess());
        field.check(again != null, "it does not come back from a save");
        old.setRemoved();
        field.level.setBlockEntity(again);
    }

    /** Lets time go by until {@code done} says so: some days, a look at the tree, some days more. */
    private static boolean wait(Field field, float days, int[] nap, java.util.function.BooleanSupplier done) {
        if (done.getAsBoolean()) {
            nap[0] = 0;
            return true;
        }
        field.check(nap[0] < 4000, "it takes too long: " + java.util.Arrays.toString(Gifts.count(field.level, field.tree()))
                + " gifts, stage " + field.tree().data().stage + inside(field) + field.tree().data().mood + ", " + Gifts.places(field.tree()));
        if (field.tree().data().thought != 0 && nap[0]++ % 110 == 0) {
            field.sleep(days);
        }
        return false;
    }

    /** Picks every pod, with a hand that is free each time. */
    private static void pick(Field field) {
        for (BlockPos pos : Gifts.places(field.tree())) {
            int iron = field.player.getInventory().countItem(Items.RAW_IRON);
            field.player.getInventory().clearContent();
            field.use(ItemStack.EMPTY, pos);
            field.player.getInventory().add(new ItemStack(Items.RAW_IRON, iron));
        }
    }

    static void veinrootDrinksOre(GameTestHelper helper) {
        Field field = new Field(helper);
        int[] nap = new int[1];
        BlockPos ore = field.heart.offset(9, -14, 5);
        field.steps().now(() -> {
            field.level.setBlockAndUpdate(ore, Blocks.IRON_ORE.defaultBlockState());
            // A cellar somebody built, right in the way.
            for (BlockPos pos : BlockPos.betweenClosed(field.heart.offset(3, -11, 1), field.heart.offset(7, -8, 5))) {
                field.level.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
            }
            plant(field, field.heart, "veinroot", Stage.MATURE);
        }).then(() -> wait(field, 0.4F, nap, () -> field.level.getBlockState(ore).is(GiftContent.SPENT_STONE.get())))
                .now(() -> {
            field.check(iron(field) == 2, "one ore gave " + iron(field) + " raw iron");
            field.check(ripe(field) == 1, ripe(field) + " pods are full");
            field.check(field.count("vein_root") > 5, "no root leads to the ore");
            for (BlockPos pos : BlockPos.betweenClosed(field.heart.offset(3, -11, 1), field.heart.offset(7, -8, 5))) {
                field.check(field.level.getBlockState(pos).is(Blocks.STONE_BRICKS), "a root went through the cellar");
            }
            field.check(field.tree().data().spent.size() == 1, "it forgot the spent stone");
            Gifts.places(field.tree()).forEach(pos -> reload(field, pos));
            reload(field, field.heart);
            field.check(iron(field) == 2, "after a load there are " + iron(field));
            field.check(field.tree().data().spent.size() == 1, "the spent stone is not saved");
            field.sleep(1);
        }).then(() -> ++nap[0] > 120).now(() -> {
            nap[0] = 0;
            field.check(iron(field) == 2, "it drank more than there was: " + iron(field));
            pick(field);
            field.check(field.player.getInventory().countItem(Items.RAW_IRON) == 2, "the pod was not picked: " + iron(field) + ", ripe " + ripe(field) + ", " + dropped(field, Items.RAW_IRON) + " on the ground");
            field.check(ripe(field) == 0 && iron(field) == 2, "the pod is still full");
            pick(field);
            field.check(iron(field) == 2, "picked twice");
            // Now the stone fills again, and only once in three days.
            field.sleep(3);
        }).then(() -> ++nap[0] > 230).now(() -> field.check(iron(field) == 4 || iron(field) == 2
                && field.level.getBlockState(ore).is(Blocks.IRON_ORE), "after the refill there are " + iron(field)))
                .start();
    }

    private static String inside(Field field) {
        StringBuilder out = new StringBuilder();
        for (int up = -1; up <= 0; up++) {
            if (field.level.getBlockEntity(field.heart.offset(4, up, -4)) instanceof Container in) {
                out.append(", in ").append(in.getClass().getSimpleName()).append(' ');
                for (int slot = 0; slot < Math.min(5, in.getContainerSize()); slot++) {
                    out.append(in.getItem(slot)).append(' ');
                }
            }
        }
        return out + ", ";
    }

    static void rootHollowGathers(GameTestHelper helper) {
        Field field = new Field(helper);
        int[] nap = new int[1];
        BlockPos hollow = field.heart.offset(4, 0, -4);
        BlockPos hopper = hollow.below();
        field.steps().now(() -> {
            plant(field, field.heart, "larder_tree", Stage.MATURE);
            field.level.setBlockAndUpdate(hopper, Blocks.HOPPER.defaultBlockState());
            field.level.setBlockAndUpdate(hollow, GiftContent.ROOT_HOLLOW.get().defaultBlockState());
        }).then(() -> wait(field, 1.6F, nap, () -> field.level.getBlockEntity(hopper) instanceof Container in
                && in.countItem(GiftContent.gift("applebread").asItem()) >= 4)).now(() -> {
            field.check(ripe(field) == 0, "ripe gifts still hang");
            field.check(dropped(field, GiftContent.gift("applebread").asItem()) == 0, "some fell to the ground");
            field.level.setBlockAndUpdate(hopper, Blocks.DIRT.defaultBlockState());
            // Full: the rest stays on the tree.
            Container in = (Container) field.level.getBlockEntity(hollow);
            for (int slot = 0; slot < in.getContainerSize(); slot++) {
                in.setItem(slot, new ItemStack(Items.STONE, 64));
            }
        }).then(() -> wait(field, 2, nap, () -> ripe(field) >= 4)).now(() -> {
            BlockState state = field.level.getBlockState(hollow);
            field.check(state.getAnalogOutputSignal(field.level, hollow, Direction.NORTH) == 15, "no full signal");
        }).start();
    }

    static void graftBearsTheOther(GameTestHelper helper) {
        Field field = new Field(helper);
        int[] nap = new int[1];
        field.steps().now(() -> {
            HeartBlockEntity tree = plant(field, field.heart, "heartoak", Stage.ELDER);
            GraftItem graft = (GraftItem) GiftContent.graftOf(Field.species("emberpalm"));
            field.check(Grafting.tie(tree, graft) == null, "the graft does not hold");
            field.check("graft.same".equals(Grafting.tie(tree, graft)), "the same graft twice");
        }).then(() -> !field.tree().growing()).then(() -> wait(field, 1.6F, nap, () -> {
            for (BlockPos pos : Gifts.places(field.tree())) {
                BlockState state = field.level.getBlockState(pos);
                if (state.is(GiftContent.gift("ember_nut")) && state.getValue(GiftBlock.RIPE)) {
                    return true;
                }
            }
            return false;
        })).now(() -> {
            field.whole("the grafted tree");
            field.check(field.count("emberpalm_leaves") > 20, "the limb has only " + field.count("emberpalm_leaves"));
            field.check(field.count("heartsap_bead") > 0, "its own gift is gone");
        }).start();
    }

    /** Four grafts on a Larder Tree bring four foods, each among leaves of its own green, and no fifth one holds. */
    static void larderBranchesDiffer(GameTestHelper helper) {
        Field field = new Field(helper);
        int[] tied = new int[1];
        field.steps().now(() -> {
            HeartBlockEntity tree = plant(field, field.heart, "larder_tree", Stage.ELDER);
            GraftItem graft = (GraftItem) GiftContent.graftOf(Field.species("larder_tree"));
            while (tied[0] < 5 && Grafting.tie(tree, graft) == null) {
                tied[0]++;
            }
            field.check(tied[0] >= 3, "only " + tied[0] + " Larder grafts hold");
        }).then(() -> !field.tree().growing()).now(() -> {
            Block leaves = BuiltInRegistries.BLOCK.getValue(Field.species("larder_tree_leaves"));
            int[] shades = new int[Shape.MOST_TONES];
            field.each((pos, y) -> {
                BlockState state = field.level.getBlockState(pos);
                if (state.is(leaves)) {
                    shades[state.getValue(LivingLeavesBlock.TONE)]++;
                }
            });
            for (int branch = 1; branch <= 3; branch++) {
                int shade = Gifts.LIGHT - 4 + branch;
                field.check(shades[shade] > 5, "branch " + branch + " has " + shades[shade] + " leaves of its own");
            }
            field.whole("the Larder Tree");
        }).start();
    }

    static void crossedSeed(GameTestHelper helper) {
        Field field = new Field(helper);
        field.steps().now(() -> {
            BlockPos beside = field.heart.offset(-14, 0, 0);
            HeartBlockEntity one = plant(field, field.heart, "heartoak", Stage.MATURE);
            HeartBlockEntity two = plant(field, beside, "veinroot", Stage.MATURE);
            one.data().mood = Mood.THRIVING;
            two.data().mood = Mood.THRIVING;
            int seeds = 0;
            for (int bloom = 1; bloom <= 30; bloom++) {
                one.data().blooms = bloom;
                new Crossing().bloomed(one);
            }
            for (ItemEntity item : field.level.getEntitiesOfClass(ItemEntity.class, new AABB(field.heart).inflate(20))) {
                for (String name : List.of("heartoak", "veinroot")) {
                    if (item.getItem().is(SpeciesContent.of(name).seed().get())) {
                        SeedTraits traits = SeedTraits.of(item.getItem());
                        field.check(traits.leaves().isPresent() || traits.gift().isPresent(), "a plain seed");
                        seeds += item.getItem().getCount();
                    }
                }
                item.discard();
            }
            field.check(seeds >= 5 && seeds <= 16, "thirty blooms left " + seeds + " seeds");
        }).start();
    }

    static void hollowheartRoom(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos[] door = new BlockPos[1];
        field.steps().now(() -> plant(field, field.heart, "hollowheart", Stage.ELDER)).now(() -> {
            HeartBlockEntity tree = field.tree();
            field.whole("the hollow one");
            field.check(field.level.getBlockState(field.heart.above(2)).isAir(), "no room inside");
            // From the east, where the player stands.
            for (int x = 9; door[0] == null && x > 0; x--) {
                BlockPos pos = field.heart.offset(x, 1, 0);
                door[0] = tree.plan().has(Cells.at(x, 1, 0)) ? pos : null;
            }
            field.player.snapTo(door[0].getX() + 2.5, door[0].getY(), door[0].getZ() + 0.5, 90, 0);
            field.use(new ItemStack(Items.OAK_DOOR), door[0]);
        }).then(() -> !field.tree().growing()).now(() -> {
            List<BlockPos> doors = new ArrayList<>();
            field.each((pos, y) -> {
                if (field.level.getBlockState(pos).getBlock() instanceof DoorBlock) {
                    doors.add(pos);
                }
            });
            field.check(doors.size() == 2, doors.size() + " halves of a door");
            for (int x = door[0].getX(); x > field.heart.getX() + 1; x--) {
                BlockState state = field.level.getBlockState(new BlockPos(x, door[0].getY(), door[0].getZ()));
                field.check(state.isAir() || state.getBlock() instanceof DoorBlock, "the way in is blocked by " + state);
            }
            // From the ground floor to the next.
            field.use(new ItemStack(Items.LADDER), post(field));
        }).then(() -> !field.tree().growing()).now(() -> {
            field.whole("the furnished one");
            int[] rungs = new int[1];
            field.each((pos, y) -> rungs[0] += field.level.getBlockState(pos).is(Blocks.LADDER) ? 1 : 0);
            field.check(rungs[0] == 5, "a ladder of " + rungs[0]);
            Groves.clear(field.level, field.tree());
            field.check(field.living() == 0, field.living() + " blocks left behind");
        }).start();
    }

    /** A door in a young trunk is still in the wall when the tree is an elder. */
    static void aDoorGoesWithItsWall(GameTestHelper helper) {
        Field field = new Field(helper);
        field.steps().now(() -> plant(field, field.heart, "hollowheart", Stage.MATURE)).now(() -> {
            BlockPos outside = null;
            for (int x = 9; outside == null && x > 0; x--) {
                outside = field.tree().plan().has(Cells.at(x, 1, 0)) ? field.heart.offset(x, 1, 0) : null;
            }
            field.player.snapTo(outside.getX() + 2.5, outside.getY(), outside.getZ() + 0.5, 90, 0);
            field.use(new ItemStack(Items.OAK_DOOR), outside);
            field.check(door(field) != null, "no door grew");
        }).then(() -> !field.tree().growing()).now(() -> {
            field.tree().data().age = Stage.ELDER.day() - 0.5F;
            field.sleep(3);
        }).then(() -> field.tree().data().stage == Stage.ELDER && !field.tree().growing()
                && field.tree().data().shown == Stage.ELDER.growth()).now(() -> {
            BlockPos door = door(field);
            field.check(door != null, "the door is gone");
            for (BlockPos beside : List.of(door.north(), door.south(), door.above().north(), door.above().south(),
                    door.above(2))) {
                field.check(field.level.getBlockState(beside).getBlock() instanceof LivingBlock,
                        "the door at " + door.subtract(field.heart) + " has no wall at " + beside.subtract(door)
                                + ", openings " + java.util.Arrays.toString(field.tree().dress().room().openings())
                                + ", planned " + field.tree().has(beside));
            }
            field.check(field.level.getBlockState(door.west()).isAir(), "it leads nowhere");
            for (int x = door.getX() + 1; x < field.heart.getX() + 10; x++) {
                BlockPos at = new BlockPos(x, door.getY(), door.getZ());
                field.check(!(field.level.getBlockState(at).getBlock() instanceof LivingBlock), "the way in is shut");
            }
            Groves.clear(field.level, field.tree());
        }).start();
    }

    private static @org.jetbrains.annotations.Nullable BlockPos door(Field field) {
        BlockPos[] out = new BlockPos[1];
        field.each((pos, y) -> out[0] = out[0] == null && field.level.getBlockState(pos).getBlock() instanceof DoorBlock
                ? pos : out[0]);
        return out[0];
    }

    /** Some wood of the trunk at eye level, seen from the east. */
    private static BlockPos post(Field field) {
        for (int x = 9; x > 0; x--) {
            if (field.level.getBlockState(field.heart.offset(x, 2, 2)).getBlock() instanceof LivingBlock) {
                return field.heart.offset(x, 2, 2);
            }
        }
        return field.heart;
    }

    static void sunMelonQuenches(GameTestHelper helper) {
        Field field = new Field(helper);
        field.steps().now(() -> {
            HeartBlockEntity tree = plant(field, field.heart, "heartoak", Stage.MATURE);
            tree.data().water = 10;
            field.use(ItemStack.EMPTY, field.heart);
            field.check(tree.data().water == 10, "an empty hand watered it");
            ItemStack melon = new ItemStack((Item) GiftContent.gift("sun_melon").asItem(), 5);
            field.use(melon, field.heart);
            field.check(tree.data().water == 60 && melon.getCount() == 4, "it holds " + tree.data().water + ", left " + melon);
            Block own = field.level.getBlockState(field.heart).getBlock();
            field.check(own == tree.getBlockState().getBlock() && own == SpeciesContent.of("heartoak").heart().get(), "the Heart changed");
        }).start();
    }
}
