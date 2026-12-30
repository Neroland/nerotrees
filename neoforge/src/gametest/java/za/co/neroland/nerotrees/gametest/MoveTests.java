package za.co.neroland.nerotrees.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.gift.GiftBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.move.Moves;
import za.co.neroland.nerotrees.move.MovingTree;
import za.co.neroland.nerotrees.move.Phase;
import za.co.neroland.nerotrees.move.Solid;
import za.co.neroland.nerotrees.move.Walking;
import za.co.neroland.nerotrees.registry.content.MoveContent;

/** Trees that fall and trees that walk. Each test is alone in its batch, because they stop everything that moves. */
final class MoveTests {

    private MoveTests() {
    }

    // Falling.

    static void aSaplingFalls(GameTestHelper helper) {
        Field field = new Field(helper);
        Map<String, Integer> gives = new TreeMap<>();
        ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
        int[] logs = new int[1];
        field.steps().now(() -> {
            plant(field, "heartoak", field.heart, Stage.SAPLING);
            logs[0] = logs(field, gives, axe);
            field.check(logs[0] > 5, "a sapling of only " + logs[0] + " logs");
            field.player.setItemInHand(InteractionHand.MAIN_HAND, axe);
            // Sneaking takes one log.
            field.player.setShiftKeyDown(true);
            field.player.gameMode.destroyBlock(field.heart.above(2));
            field.player.setShiftKeyDown(false);
            field.check(Moves.running() == 0 && !living(field, field.heart.above(2)), "sneaking does not cut one log");
        }).then(wait(5)).now(() -> {
            field.check(!field.tree().lifted(), "it falls although only one log was cut");
            items(field).forEach(ItemEntity::discard);
            gives.clear();
            axe.setDamageValue(0);
            logs[0] = logs(field, gives, axe);
            field.player.gameMode.destroyBlock(field.heart.above());
        }).then(wait(12)).now(() -> {
            field.check(Moves.running() == 1, "it does not fall");
            field.check(above(field) == 0, "its blocks are still there while it falls");
        }).then(() -> Moves.calm(field.level.getServer()) || save(field)).now(() -> {
            Map<String, Integer> lies = new TreeMap<>();
            double x = 0;
            int count = 0;
            double furthest = 0;
            for (ItemEntity item : items(field)) {
                String id = id(item.getItem());
                if (gives.containsKey(id)) {
                    lies.merge(id, item.getItem().getCount(), Integer::sum);
                    x += item.getX() - field.heart.getX() - 0.5;
                    furthest = Math.min(furthest, item.getX() - field.heart.getX() - 0.5);
                    count++;
                }
            }
            field.check(lies.equals(gives), "it gave " + lies + " and not " + gives);
            field.check(x / count < -2 && furthest < -5, "it does not lie in a line away from the player: " + x / count
                    + ", " + furthest);
            field.check(above(field) == 0 && Groves.heartAt(field.level, field.heart) == null, "something still stands");
            field.check(axe.getDamageValue() == logs[0], "the axe wore " + axe.getDamageValue() + ", not " + logs[0]);
        }).now(() -> {
            items(field).forEach(ItemEntity::discard);
            // Built on it stays, and an elder never falls.
            plant(field, "heartoak", field.heart, Stage.SAPLING);
            BlockPos top = top(field, field.tree());
            field.level.setBlockAndUpdate(top, Blocks.COBBLESTONE.defaultBlockState());
            field.player.gameMode.destroyBlock(field.heart.above());
            field.check(!field.tree().lifted(), "it falls with a player's blocks on it");
            field.level.setBlockAndUpdate(top, Blocks.AIR.defaultBlockState());
            Groves.clear(field.level, field.tree());
            plant(field, "heartoak", field.heart, Stage.ELDER);
            field.player.gameMode.destroyBlock(field.heart.above(2));
            field.check(!field.tree().lifted(), "an elder falls");
            Groves.clear(field.level, field.tree());
        }).start();
    }

    /** A hut stands where the tree comes down: it stays as it is, and so does the bed of flowers beside it. */
    static void aFallSparesAHouse(GameTestHelper helper) {
        Field field = new Field(helper);
        Map<BlockPos, BlockState> hut = new HashMap<>();
        field.steps().then(() -> Moves.calm(server(field)) || save(field)).now(() -> {
            plant(field, "heartoak", field.heart, Stage.SAPLING);
            for (BlockPos pos : BlockPos.betweenClosed(field.heart.offset(-10, 0, -3), field.heart.offset(-6, 3, 3))) {
                boolean wall = Math.abs(pos.getX() - field.heart.getX() + 8) == 2 || pos.getY() - field.heart.getY() == 3
                        || Math.abs(pos.getZ() - field.heart.getZ()) == 3;
                if (field.level.getBlockState(pos).isAir()) {
                    BlockState state = (wall ? Blocks.GLASS : Blocks.TORCH).defaultBlockState();
                    if (wall || pos.getY() == field.heart.getY()) {
                        field.level.setBlockAndUpdate(pos, state);
                        hut.put(pos.immutable(), state);
                    }
                }
            }
            field.check(hut.size() > 60, "a hut of only " + hut.size() + " blocks");
            field.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_AXE));
            field.player.gameMode.destroyBlock(field.heart.above());
        }).then(wait(12)).now(() -> field.check(Moves.running() == 1, "the hut holds it up"))
                .then(() -> Moves.calm(server(field)) || save(field)).now(() -> {
            field.check(Groves.heartAt(field.level, field.heart) == null, "it did not fall");
            hut.forEach((pos, state) -> field.check(field.level.getBlockState(pos) == state,
                    "the tree broke " + state + " at " + pos.subtract(field.heart)));
        }).start();
    }

    /** What the wood of the tree gives, log by log. @return how many blocks of wood */
    private static int logs(Field field, Map<String, Integer> gives, ItemStack axe) {
        HeartBlockEntity tree = field.tree();
        int out = 0;
        for (int cell : tree.plan().order()) {
            BlockPos pos = tree.posOf(cell);
            BlockState state = field.level.getBlockState(pos);
            if (state.getBlock() instanceof LivingBlock living && living.wooden()) {
                out++;
                if (cell != Cells.at(0, 0, 0)) {
                    for (ItemStack stack : Block.getDrops(state, field.level, pos, null, field.player, axe)) {
                        gives.merge(id(stack), stack.getCount(), Integer::sum);
                    }
                }
            }
        }
        for (ItemStack stack : Block.getDrops(tree.getBlockState(), field.level, field.heart, tree, field.player, axe)) {
            if (gives.containsKey(id(stack))) {
                gives.merge(id(stack), stack.getCount(), Integer::sum);
            }
        }
        return out;
    }

    // Walking.

    /** A route of two posts, a chest full of different things on the tree, a pig that rides, and stones to deliver. */
    static void anElmWalksToAPost(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos from = field.heart.offset(-7, 0, 0);
        BlockPos first = from.offset(0, 0, -10);
        BlockPos second = field.heart.offset(10, 0, 0);
        BlockPos[] at = new BlockPos[3];
        CompoundTag[] chest = new CompoundTag[1];
        Pig[] pig = new Pig[1];
        int[] cells = new int[3];
        int[] lasted = new int[1];
        ItemStack bell = new ItemStack(MoveContent.WANDER_BELL.get());
        field.steps().now(() -> {
            HeartBlockEntity elm = plant(field, "strider_elm", from, Stage.ELDER);
            at[0] = top(field, elm);
            field.level.setBlockAndUpdate(at[0], Blocks.CHEST.defaultBlockState());
            fill(field, at[0]);
            chest[0] = field.level.getBlockEntity(at[0]).saveWithoutMetadata(field.level.registryAccess());
            at[1] = at[0].above();
            field.level.setBlockAndUpdate(at[1], Blocks.BARREL.defaultBlockState());
            for (int i = 0; i < 25; i++) {
                if (i != 12) {
                    field.level.setBlockAndUpdate(at[0].offset(i % 5 - 2, 0, i / 5 - 2), Blocks.SPRUCE_PLANKS.defaultBlockState());
                }
            }
            cells[0] = elm.cellOf(at[0]);
            cells[1] = elm.cellOf(at[1]);
            cells[2] = elm.cellOf(GroveTests.ripe(field, from));
            pig[0] = EntityTypes.PIG.create(field.level, EntitySpawnReason.COMMAND);
            pig[0].setNoAi(true);
            pig[0].snapTo(at[1].getX() + 0.5, at[1].getY() + 1, at[1].getZ() + 0.5);
            field.level.addFreshEntity(pig[0]);
            field.level.setBlockAndUpdate(first, MoveContent.WANDER_POST.get().defaultBlockState());
            field.level.setBlockAndUpdate(second, MoveContent.WANDER_POST.get().defaultBlockState());
            field.level.setBlockAndUpdate(first.west(), Blocks.BARREL.defaultBlockState());
            field.level.setBlockAndUpdate(second.south(), Blocks.BARREL.defaultBlockState());
            Container store = (Container) field.level.getBlockEntity(first.west());
            for (int i = 0; i < 3; i++) {
                store.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            }
            field.use(bell, first);
        }).then(wait(2)).now(() -> {
            // Nothing ticks this player.
            for (int i = 0; i < 45; i++) {
                field.player.getCooldowns().tick();
            }
            field.use(bell, second);
        }).then(() -> {
            lasted[0]++;
            return Moves.running() == 1;
        }).now(() -> {
            field.check(lasted[0] >= 5900, "it went after only " + lasted[0] + " ticks");
            field.check(((Container) field.level.getBlockEntity(first.west())).isEmpty(), "it did not load the stones");
        }).then(() -> Groves.heartAt(field.level, from) == null).now(() -> {
            field.check(field.level.getBlockState(at[0]).isAir() && field.level.getBlockState(at[1]).isAir(),
                    "the chests stayed where the tree was");
            int[] brown = new int[1];
            field.each((pos, y) -> brown[0] += field.level.getBlockState(pos).is(Blocks.DIRT)
                    && field.level.getBlockState(pos.above()).isAir() && pos.closerThan(from, 12) ? 1 : 0);
            field.check(brown[0] == 0, brown[0] + " brown patches where it stood");
            field.check(items(field).isEmpty(), "it lost " + items(field));
            field.check(pig[0].getVehicle() instanceof MovingTree, "the pig does not ride");
        }).then(() -> Moves.running() == 0).now(() -> {
            HeartBlockEntity elm = Groves.near(field.level, second, 14).stream().findFirst().orElse(null);
            field.check(elm != null, "it is not at the second post");
            at[2] = elm.getBlockPos();
            BlockEntity now = field.level.getBlockEntity(elm.posOf(cells[0]));
            field.check(now != null, "there is no chest on it");
            // What was put into it on the way in is stones, and they are counted below.
            field.check(field.level.getBlockState(elm.posOf(cells[1])).is(Blocks.BARREL), "there is no barrel on it");
            BlockState gift = field.level.getBlockState(elm.posOf(cells[2]));
            field.check(gift.hasProperty(GiftBlock.RIPE) && gift.getValue(GiftBlock.RIPE), "the ripe gift is not on it");
            int[] planks = new int[1];
            field.each((pos, y) -> planks[0] += field.level.getBlockState(pos).is(Blocks.SPRUCE_PLANKS) ? 1 : 0);
            field.check(planks[0] == 24, planks[0] + " of 24 planks");
            field.check(pig[0].isAlive() && !pig[0].isPassenger() && pig[0].distanceToSqr(
                    Vec3.atCenterOf(elm.posOf(cells[1]))) < 9, "the pig is at " + pig[0].blockPosition());
            field.check(alone(field, elm), "a part of it stayed behind");
            field.check(!field.level.getBlockState(from.below()).isAir(), "it left a hole");
        }).then(() -> count(field, second.south(), "minecraft:cobblestone") == 192).now(() -> {
            HeartBlockEntity elm = Groves.heartAt(field.level, at[2]);
            // The second post takes what is in the crates; it must all be somewhere, once.
            String now = contents(tag(field, elm.posOf(cells[0])), tag(field, elm.posOf(cells[1])),
                    tag(field, second.south()));
            field.check(contents(chest[0]).equals(now), "the chest had " + contents(chest[0]) + " and there is " + now);
            field.check(items(field).isEmpty(), "it lost " + items(field));
            pig[0].discard();
        }).then(() -> Moves.calm(field.level.getServer()) || save(field)).now(() -> {
            Groves.clear(field.level, Groves.heartAt(field.level, at[2]));
            field.level.setBlockAndUpdate(first, Blocks.AIR.defaultBlockState());
            field.level.setBlockAndUpdate(second, Blocks.AIR.defaultBlockState());
        }).start();
    }

    /**
     * The bell is rung by somebody who flies high over a floor of sandstone. The elm finds room there, and on its way
     * nobody is ever in its wood: not who stands in its way, and not who runs against it.
     */
    static void aWalkingTreeIsSolid(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos from = field.heart.offset(-7, 0, 0);
        BlockPos to = field.heart.offset(9, 0, 0);
        List<Pig> pigs = new ArrayList<>();
        int[] seen = new int[3];
        double[] been = new double[8];
        field.steps().then(() -> Moves.calm(server(field)) || save(field)).now(() -> {
            field.each((pos, y) -> {
                if (y < 20 && y > 13 && pos.getX() > from.getX() + 4) {
                    field.level.setBlock(pos, Blocks.SANDSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            });
            plant(field, "strider_elm", from, Stage.ELDER);
            for (int i = 0; i < been.length; i++) {
                Pig pig = EntityTypes.PIG.create(field.level, EntitySpawnReason.COMMAND);
                pig.setNoAi(true);
                pig.snapTo(from.getX() + 8.5 + i % 4 * 3, from.getY(), from.getZ() + 0.5 + (i < 4 ? 0 : 2.3));
                field.level.addFreshEntity(pig);
                pigs.add(pig);
                been[i] = pig.getX();
            }
            field.player.snapTo(to.getX() + 0.5, to.getY() + 14, to.getZ() + 0.5, 90, 0);
            ItemStack bell = new ItemStack(MoveContent.WANDER_BELL.get());
            field.player.setItemInHand(InteractionHand.MAIN_HAND, bell);
            field.player.gameMode.useItem(field.player, field.level, bell, InteractionHand.MAIN_HAND);
        }).then(wait(25)).now(() -> field.check(Moves.running() == 1, "it finds no room on sandstone or takes too long")).then(() -> {
            for (Pig pig : pigs) {
                AABB box = pig.getBoundingBox();
                if (Solid.any(field.level, box.inflate(0.1))) {
                    seen[0]++;
                    // Right through the tree, if nothing stopped it.
                    pig.move(MoverType.SELF, new Vec3(-0.3, 0, 0));
                }
                seen[1]++;
                if (Solid.any(field.level, pig.getBoundingBox().deflate(0.02))) {
                    seen[2]++;
                }
            }
            return Moves.running() == 0;
        }).now(() -> {
            field.check(seen[0] > 40, "the elm touched them only " + seen[0] + " times");
            field.check(seen[2] == 0, "in its wood " + seen[2] + " of " + seen[1] + " times");
            HeartBlockEntity elm = Groves.near(field.level, to, 8).stream().findFirst().orElse(null);
            field.check(elm != null, "it did not come to the bell");
            for (Pig pig : pigs) {
                field.check(pig.isAlive() && field.level.noCollision(pig, pig.getBoundingBox().deflate(0.05)),
                        "a pig is stuck at " + pig.blockPosition().subtract(field.heart));
                pig.discard();
            }
            Groves.clear(field.level, elm);
        }).then(() -> Moves.calm(server(field)) || save(field)).start();
    }

    /** Nobody wants a tree on a roof: a floor with a room below it is refused. */
    static void aRoofIsNoPlaceForATree(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos from = field.heart.offset(-7, 0, 0);
        String[] why = new String[1];
        field.steps().then(() -> Moves.calm(server(field)) || save(field)).now(() -> {
            field.each((pos, y) -> {
                if (y < 20 && y > 13 && (Math.abs(pos.getX() - from.getX()) > 3
                        || Math.abs(pos.getZ() - from.getZ()) > 3)) {
                    field.level.setBlock(pos, (y == 19 ? Blocks.OAK_PLANKS : Blocks.AIR).defaultBlockState(),
                            Block.UPDATE_CLIENTS);
                }
            });
            HeartBlockEntity elm = plant(field, "strider_elm", from, Stage.ELDER);
            new Walking.Call(field.level, elm, field.heart.offset(12, 0, 0), pos -> true)
                    .refuses(reason -> why[0] = String.valueOf(reason)).go();
        }).then(() -> why[0] != null || Moves.running() > 0).now(() -> {
            field.check(why[0] != null && Moves.running() == 0, "it goes onto a roof");
            Groves.clear(field.level, Groves.heartAt(field.level, from));
        }).start();
    }

    /** Everything in these but the stones, which are counted by themselves, without its slots. */
    private static String contents(CompoundTag... chests) {
        TreeMap<String, Integer> out = new TreeMap<>();
        for (CompoundTag chest : chests) {
            chest.getListOrEmpty("Items").forEach(item -> {
                String text = item.toString().replaceAll("Slot:\\d+b", "");
                if (!text.contains("\"minecraft:cobblestone\"")) {
                    out.merge(text, 1, Integer::sum);
                }
            });
        }
        return out.toString();
    }

    private static CompoundTag tag(Field field, BlockPos pos) {
        return field.level.getBlockEntity(pos).saveWithoutMetadata(field.level.registryAccess());
    }

    // The game stops at a bad moment.

    private enum Old { NONE, HALF, ALL, LOST }

    private record Stop(Phase phase, Old old) {
    }

    /** Stopped at every phase, with all, half or none of the chunks from before, the tree is there once with its goods. */
    static void aWalkIsPutRight(GameTestHelper helper) {
        Field field = new Field(helper);
        Steps steps = field.steps();
        // Trees of the tests before may still wait for the world to be saved.
        steps.then(() -> Moves.calm(server(field)) || save(field));
        for (Phase phase : Phase.values()) {
            for (Old old : Old.values()) {
                // While it moves, all chunks have been saved without it.
                if (old != Old.LOST && (phase != Phase.MOVING || old == Old.NONE)) {
                    walk(field, steps, new Stop(phase, old));
                }
            }
        }
        steps.start();
    }

    private static void walk(Field field, Steps steps, Stop stop) {
        BlockPos from = field.heart.offset(-7, 0, 0);
        BlockPos[] at = new BlockPos[2];
        int[] cell = new int[1];
        String[] goods = new String[1];
        @SuppressWarnings("unchecked")
        Map<BlockPos, Object[]>[] before = new Map[1];
        steps.now(() -> {
            HeartBlockEntity elm = plant(field, "strider_elm", from, Stage.ELDER);
            BlockPos chest = top(field, elm);
            field.level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
            fill(field, chest);
            cell[0] = elm.cellOf(chest);
            goods[0] = contents(field.level.getBlockEntity(chest).saveWithoutMetadata(field.level.registryAccess()));
            before[0] = photograph(field);
            new Walking.Call(field.level, elm, field.heart.offset(10, 0, 0), pos -> true).arrives(to -> at[0] = to).go();
        }).then(() -> phase(field, stop.phase()) || stop.phase() == Phase.MOVING && Moves.phases(server(field)).size() == 1
                && save(field)).now(() -> {
            field.check(items(field).isEmpty(), stop + ": it dropped something");
            field.check(Groves.heartAt(field.level, from) == null, stop + ": it has not gone");
            Moves.crash(server(field));
            field.level.getEntitiesOfClass(MovingTree.class, around(field)).forEach(MovingTree::discard);
            int border = (from.getX() >> 4) + 1 << 4;
            if (stop.old() != Old.NONE) {
                goBack(field, before[0], pos -> stop.old() == Old.ALL || pos.getX() < border);
            }
        }).then(wait(3)).now(() -> {
            HeartBlockEntity tree = null;
            for (HeartBlockEntity one : Groves.near(field.level, field.heart, 40)) {
                field.check(tree == null, stop + ": there are two of them");
                tree = one;
            }
            field.check(tree != null, stop + ": it is gone");
            field.check(tree.getBlockPos().equals(stop.phase() == Phase.DONE ? at[0] : from), stop + ": it is at "
                    + tree.getBlockPos().subtract(from));
            field.check(alone(field, tree), stop + ": some of it is somewhere else");
            BlockEntity chest = field.level.getBlockEntity(tree.posOf(cell[0]));
            field.check(chest != null && contents(chest.saveWithoutMetadata(field.level.registryAccess()))
                    .equals(goods[0]), stop + ": the chest has changed");
            int[] chests = new int[1];
            field.each((pos, y) -> chests[0] += field.level.getBlockState(pos).is(Blocks.CHEST) ? 1 : 0);
            field.check(chests[0] == 1, stop + ": " + chests[0] + " chests");
            field.check(items(field).isEmpty(), stop + ": something lies there: " + items(field));
        }).then(() -> Moves.calm(server(field)) || save(field)).now(() -> {
            HeartBlockEntity tree = Groves.near(field.level, field.heart, 40).get(0);
            set(field, tree.posOf(cell[0]), Blocks.AIR.defaultBlockState(), null);
            Groves.clear(field.level, tree);
        });
    }

    static void aFallIsPutRight(GameTestHelper helper) {
        Field field = new Field(helper);
        Steps steps = field.steps();
        // Trees of the tests before may still wait for the world to be saved.
        steps.then(() -> Moves.calm(server(field)) || save(field));
        // Only this test says what is on the disk: a chunk the game saves by itself in between cannot be from before the fall.
        boolean off = field.level.noSave;
        steps.now(() -> field.level.noSave = true);
        for (Stop stop : List.of(new Stop(Phase.PREPARED, Old.NONE), new Stop(Phase.PREPARED, Old.ALL),
                new Stop(Phase.MOVING, Old.NONE), new Stop(Phase.DONE, Old.NONE), new Stop(Phase.DONE, Old.LOST),
                new Stop(Phase.DONE, Old.ALL))) {
            Map<String, Integer> gives = new TreeMap<>();
            @SuppressWarnings("unchecked")
            Map<BlockPos, Object[]>[] before = new Map[1];
            steps.now(() -> {
                plant(field, "chimewood", field.heart, Stage.SAPLING);
                ItemStack axe = new ItemStack(Items.DIAMOND_AXE);
                logs(field, gives, axe);
                field.player.setItemInHand(InteractionHand.MAIN_HAND, axe);
                field.player.gameMode.destroyBlock(field.heart.above());
                // The log that was cut has dropped as always.
                List<ItemEntity> cut = items(field);
                field.check(cut.size() == 1, "the cut gave " + cut);
                gives.merge(id(cut.get(0).getItem()), -1, Integer::sum);
                cut.get(0).discard();
                before[0] = photograph(field);
            }).then(() -> phase(field, stop.phase()) || stop.phase() == Phase.MOVING
                    && Moves.phases(server(field)).size() == 1 && save(field)).now(() -> {
                Moves.crash(server(field));
                field.level.getEntitiesOfClass(MovingTree.class, around(field)).forEach(MovingTree::discard);
                if (stop.old() == Old.LOST) {
                    items(field).forEach(ItemEntity::discard);
                }
                if (stop.old() == Old.ALL) {
                    // What lay there had not been saved either.
                    items(field).forEach(ItemEntity::discard);
                    goBack(field, before[0], pos -> true);
                }
            }).then(wait(3)).now(() -> {
                Map<String, Integer> lies = new TreeMap<>();
                items(field).stream().filter(item -> gives.containsKey(id(item.getItem())))
                        .forEach(item -> lies.merge(id(item.getItem()), item.getItem().getCount(), Integer::sum));
                field.check(lies.equals(gives), stop + ": it gave " + lies + " and not " + gives);
                field.check(above(field) == 0, stop + ": some of it still stands: " + standing(field)
                        + ", journal " + Moves.phases(server(field)));
            }).then(() -> Moves.calm(server(field)) || save(field)).now(() ->
                    items(field).forEach(ItemEntity::discard));
        }
        steps.now(() -> field.level.noSave = off);
        steps.start();
    }

    // Helpers.

    private static MinecraftServer server(Field field) {
        return field.level.getServer();
    }

    private static boolean phase(Field field, Phase phase) {
        return Moves.phases(server(field)).equals(List.of(phase));
    }

    /** Brings the world to the disk, as the game does every few minutes. Always false. */
    private static boolean save(Field field) {
        if (field.level.getGameTime() % 10 == 0) {
            boolean off = field.level.noSave;
            field.level.noSave = false;
            // All of it: otherwise a chunk that was saved a moment ago waits ten seconds, which are many ticks here.
            field.level.save(null, true, false);
            field.level.noSave = off;
        }
        return false;
    }

    private static java.util.function.BooleanSupplier wait(int ticks) {
        int[] left = {ticks};
        return () -> left[0]-- <= 0;
    }

    private static HeartBlockEntity plant(Field field, String species, BlockPos at, Stage stage) {
        HeartBlockEntity tree = Groves.place(field.level, at, TreeData.at(Field.species(species), 7, stage), true);
        field.check(tree != null, species + " cannot be placed");
        return tree;
    }

    private static boolean living(Field field, BlockPos pos) {
        return field.level.getBlockState(pos).getBlock() instanceof LivingBlock;
    }

    /** Blocks of living trees over the ground. */
    private static String standing(Field field) {
        StringBuilder out = new StringBuilder();
        field.each((pos, y) -> out.append(pos.getY() >= field.heart.getY() && living(field, pos)
                ? pos.subtract(field.heart).toShortString() + " " + id(new ItemStack(field.level.getBlockState(pos).getBlock())) + "; " : ""));
        return out.toString();
    }

    private static int above(Field field) {
        int[] out = new int[1];
        field.each((pos, y) -> out[0] += pos.getY() >= field.heart.getY() && living(field, pos) ? 1 : 0);
        return out[0];
    }

    /** Whether every living block over the ground is one of this tree. */
    private static boolean alone(Field field, HeartBlockEntity tree) {
        int[] other = new int[1];
        int[] own = new int[1];
        field.each((pos, y) -> {
            if (pos.getY() >= field.heart.getY() && living(field, pos)) {
                boolean its = tree.plan().has(tree.cellOf(pos));
                own[0] += its ? 1 : 0;
                other[0] += its ? 0 : 1;
            }
        });
        int belong = 0;
        for (int cell : tree.plan().order()) {
            // Leaves in the wall around the field have no room, and those behind it are not counted.
            BlockPos off = tree.posOf(cell).subtract(field.heart);
            belong += off.getY() >= 0 && Math.max(Math.abs(off.getX()), Math.abs(off.getZ())) <= 23 ? 1 : 0;
        }
        field.check(other[0] == 0, other[0] + " blocks are not of it");
        field.check(own[0] == belong, own[0] + " of " + belong + " blocks are there");
        return true;
    }

    /** The first free block over the crown, near the trunk. */
    private static BlockPos top(Field field, HeartBlockEntity tree) {
        BlockPos out = tree.getBlockPos().above(60);
        while (!living(field, out.below())) {
            out = out.below();
            field.check(out.getY() > tree.getBlockPos().getY(), "there is no crown over the trunk");
        }
        return out;
    }

    private static void fill(Field field, BlockPos chest) {
        Container in = (Container) field.level.getBlockEntity(chest);
        for (int i = 0; i < in.getContainerSize() - 3; i++) {
            in.setItem(i, new ItemStack(BuiltInRegistries.ITEM.byId(20 + i * 7), 1 + i % 3));
        }
        ItemStack named = new ItemStack(Items.DIAMOND_PICKAXE);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("Digger"));
        named.setDamageValue(33);
        in.setItem(5, named);
    }

    private static int count(Field field, BlockPos pos, String item) {
        int out = 0;
        if (field.level.getBlockEntity(pos) instanceof Container in) {
            for (int i = 0; i < in.getContainerSize(); i++) {
                out += id(in.getItem(i)).equals(item) ? in.getItem(i).getCount() : 0;
            }
        }
        return out;
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static AABB around(Field field) {
        return new AABB(field.heart).inflate(40);
    }

    private static List<ItemEntity> items(Field field) {
        return field.level.getEntitiesOfClass(ItemEntity.class, around(field));
    }

    private static Map<BlockPos, Object[]> photograph(Field field) {
        Map<BlockPos, Object[]> out = new HashMap<>();
        field.each((pos, y) -> {
            BlockEntity entity = field.level.getBlockEntity(pos);
            out.put(pos.immutable(), new Object[] {field.level.getBlockState(pos),
                    entity == null ? null : entity.saveWithFullMetadata(field.level.registryAccess())});
        });
        return out;
    }

    /** The chunks are again as they were on the disk. */
    private static void goBack(Field field, Map<BlockPos, Object[]> to, Predicate<BlockPos> where) {
        to.forEach((pos, was) -> {
            if (where.test(pos) && (field.level.getBlockState(pos) != was[0] || was[1] != null)) {
                set(field, pos, (BlockState) was[0], (CompoundTag) was[1]);
            }
        });
    }

    private static void set(Field field, BlockPos pos, BlockState state, CompoundTag more) {
        BlockEntity old = field.level.getBlockEntity(pos);
        if (old instanceof HeartBlockEntity heart) {
            heart.lift();
        }
        if (old instanceof Clearable full) {
            full.clearContent();
        }
        if (old != null) {
            field.level.removeBlockEntity(pos);
        }
        field.level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
        if (more != null) {
            field.level.setBlockEntity(BlockEntity.loadStatic(pos, state, more, field.level.registryAccess()));
        }
    }
}
