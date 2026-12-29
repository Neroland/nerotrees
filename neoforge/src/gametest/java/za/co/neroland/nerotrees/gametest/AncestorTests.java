package za.co.neroland.nerotrees.gametest;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.ancestor.AncestorStory;
import za.co.neroland.nerotrees.ancestor.Openings;
import za.co.neroland.nerotrees.ancestor.WildAncestors;
import za.co.neroland.nerotrees.block.SapDoorBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.item.SeedTraits;
import za.co.neroland.nerotrees.registry.ModDataComponents;
import za.co.neroland.nerotrees.registry.content.AncestorContent;
import za.co.neroland.nerotrees.roots.Hall;
import za.co.neroland.nerotrees.roots.RootPlan;
import za.co.neroland.nerotrees.roots.Roots;

/** An elder lets go: its roots open under a plot of stone with somebody's things in it. */
final class AncestorTests {

    private static final int REACH = 72;
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private final GameTestHelper helper;
    private final ServerLevel level;
    private final BlockPos heart;
    private final ServerPlayer player;
    private Roots roots;
    private BlockPos chest;
    private BlockPos wall;
    private int waited;
    private long took;
    private long worst;
    private long coldest;
    private long before;

    /** So many ticks until Java has made fast code of it. */
    private static final int WARM = 130;

    private AncestorTests(GameTestHelper helper) {
        this.helper = helper;
        this.level = helper.getLevel();
        BlockPos at = helper.absolutePos(BlockPos.ZERO);
        this.heart = new BlockPos(at.getX() + 3_000, 90, at.getZ() + 3_000);
        this.player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
    }

    static void elderLetsGo(GameTestHelper helper) {
        new AncestorTests(helper).run();
    }

    private void run() {
        new Steps(helper, () -> {
            player.discard();
            chunks(false);
        }).now(() -> chunks(true)).then(() -> waited++ > 5).now(this::ground).now(this::elder)
                .then(() -> waited++ > 10).now(this::agree).then(this::works).now(this::restart)
                .then(() -> waited++ > 460).now(this::goesOn).now(this::finish).then(() -> waited++ > 640).now(this::open)
                .now(this::reached).start();
    }

    private void chunks(boolean on) {
        int reach = (REACH >> 4) + 2;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                level.setChunkForced((heart.getX() >> 4) + x, (heart.getZ() >> 4) + z, on);
            }
        }
    }

    private void ground() {
        BlockState stone = Blocks.STONE.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(heart.offset(-REACH, -70, -REACH), heart.offset(REACH, -1, REACH))) {
            level.setBlock(pos, pos.getY() == heart.getY() - 1 ? Blocks.GRASS_BLOCK.defaultBlockState() : stone, QUIET);
        }
    }

    private void elder() {
        TreeData data = TreeData.at(Field.species("heartoak"), 42, Stage.ELDER);
        HeartBlockEntity tree = Groves.place(level, heart, data, true);
        check(tree != null && tree.plan() != null, "no elder");
        for (Diary.Event event : List.of(Diary.Event.LIGHTNING, Diary.Event.DROUGHT, Diary.Event.BLOOM)) {
            tree.note(event, "");
        }
        tree.note(Diary.Event.ORE, "minecraft:iron_ore");
        tree.note(Diary.Event.NEIGHBOUR, "nerotrees:veinroot");
        for (int i = 0; i < 4; i++) {
            tree.note(Diary.Event.WATERED, "");
        }
        tree.data().grafts.add(Field.species("lantern_willow"));
        tree.data().lived = Stage.ANCESTOR.day() + 1;
        tree.bodyChanged();
        AncestorStory story = AncestorStory.of(tree.data(), tree.plan().face().way(), RootPlan.RADIUS, RootPlan.DEPTH,
                tree.dress().species().shape().trunk());
        check(story.plan().rooms().size() == 7, "rooms: " + story.plan().rooms());
        roots = new Roots(story.plan());
        long cells = roots.pieces(0, 0).stream().map(at -> roots.slice(at[0], at[1]))
                .mapToLong(slice -> slice.shell().length + slice.hollow().length).sum();
        NeroTreesCommon.LOGGER.info("[NeroTrees] its roots: {} blocks", cells);
        // Somebody's cellar in the way of a burrow, a lake beside a room, and lava beside another.
        int burrow = roots.rooms(Hall.BURROW).getLast();
        chest = heart.offset(Cells.x(burrow), Cells.y(burrow) + 1, Cells.z(burrow));
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        ((ChestBlockEntity) level.getBlockEntity(chest)).setItem(0, new ItemStack(Items.DIAMOND, 7));
        wall = chest.above(4);
        level.setBlockAndUpdate(wall, Blocks.OAK_PLANKS.defaultBlockState());
        fluid(roots.rooms(Hall.SCAR).getFirst(), Blocks.LAVA.defaultBlockState());
        fluid(roots.rooms(Hall.MOSS).getFirst(), Blocks.WATER.defaultBlockState());
    }

    private void fluid(int cell, BlockState fluid) {
        BlockPos at = heart.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-9, -2, 2), at.offset(9, 5, 11))) {
            if (level.getBlockState(pos).is(Blocks.STONE)) {
                level.setBlock(pos, fluid, QUIET);
            }
        }
    }

    private HeartBlockEntity tree() {
        HeartBlockEntity tree = Groves.heartAt(level, heart);
        check(tree != null, "the tree is gone");
        return tree;
    }

    private void agree() {
        player.snapTo(heart.getX() + 2.5, heart.getY(), heart.getZ() + 0.5, 90, 0);
        player.setShiftKeyDown(true);
        BlockPos trunk = heart.above(2);
        use(trunk);
        check(tree().data().stage == Stage.ELDER, "once is not enough");
        use(trunk);
        check(tree().data().stage == Stage.ANCESTOR, "it did not let go");
        player.setShiftKeyDown(false);
        waited = 0;
    }

    private void use(BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.gameMode.useItemOn(player, level, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0.5, 0, 0), Direction.EAST, pos, false));
    }

    private int kept(String key) {
        return tree().data().more.getCompoundOrEmpty("ancestor").getIntOr(key, 0);
    }

    private boolean works() {
        took += Openings.lastTook();
        if (waited % 200 == 0) {
            NeroTreesCommon.LOGGER.info("[NeroTrees] opening: step {}, {} ms a tick until tick {}", kept("step"),
                    "%.3f".formatted((took - before) / 2e8), waited);
            before = took;
        }
        if (waited < WARM) {
            coldest = Math.max(coldest, waited > 20 ? Openings.lastTook() : 0);
        } else {
            worst = Math.max(worst, Openings.lastTook());
        }
        return waited++ >= 1_200;
    }

    /** The server stops in the middle, and the tree is loaded again. */
    private void restart() {
        NeroTreesCommon.LOGGER.info("[NeroTrees] opening: {} ms a tick on average, {} at worst ({} in a server just started), step {} cursor {}",
                "%.3f".formatted(took / 1e6 / waited), "%.3f".formatted(worst / 1e6),
                "%.3f".formatted(coldest / 1e6), kept("step"), kept("cursor"));
        check(kept("step") >= 1, "nothing has happened yet: " + tree().data().more);
        check(Openings.running() == 1, "it is not at work");
        HeartBlockEntity tree = tree();
        CompoundTag saved = tree.saveWithFullMetadata(level.registryAccess());
        BlockState state = tree.getBlockState();
        Openings.stop();
        level.removeBlockEntity(heart);
        level.setBlockEntity(BlockEntity.loadStatic(heart, state, saved, level.registryAccess()));
        waited = 450;
    }

    private void goesOn() {
        check(Openings.running() == 1, "it did not go on after the stop");
        check(kept("step") >= 1, "it began again");
    }

    private void finish() {
        long start = System.nanoTime();
        Openings.now(tree());
        NeroTreesCommon.LOGGER.info("[NeroTrees] all roots at once: {} ms", (System.nanoTime() - start) / 1_000_000);
        check(kept("step") == 4, "not finished: " + kept("step"));
    }

    private void open() {
        check(level.getBlockEntity(chest) instanceof ChestBlockEntity box && box.getItem(0).getCount() == 7, "the chest is gone");
        check(level.getBlockState(wall).is(Blocks.OAK_PLANKS), "the wall is gone");
        check(level.getBlockState(heart.above(3)).is(AncestorContent.SILVER_BARK.get())
                || level.getBlockState(heart.above(8)).is(AncestorContent.SILVER_BARK.get()), "the bark is not silver");
        check(tree().plan() != null, "it forgot its body");
    }

    private void reached() {
        int door = roots.doorstep();
        BlockPos start = heart.offset(Cells.x(door), Cells.y(door), Cells.z(door));
        LongOpenHashSet seen = new LongOpenHashSet();
        ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(start));
        seen.add(start.asLong());
        Set<Hall> halls = EnumSet.noneOf(Hall.class);
        int wet = 0;
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            Hall hall = roots.hallAt(Cells.at(pos.getX() - heart.getX(), pos.getY() - heart.getY(), pos.getZ() - heart.getZ()));
            if (hall != null) {
                halls.add(hall);
                wet += hall != Hall.POOL && hall != Hall.MOSS && !level.getFluidState(pos).isEmpty() ? 1 : 0;
            }
            check(!level.getBlockState(pos).is(Blocks.LAVA),
                    "lava ran in at " + pos.subtract(heart));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up = 1; up >= -3; up--) {
                    BlockPos next = pos.relative(side).above(up);
                    if (Math.abs(next.getX() - heart.getX()) > 66 || Math.abs(next.getZ() - heart.getZ()) > 66) {
                        continue;
                    }
                    if (free(next) && free(next.above()) && !free(next.below()) && (up < 1 || free(pos.above(2)))
                            && (up >= 0 || free(next.above(2)))) {
                        if (seen.add(next.asLong())) {
                            open.add(next);
                        }
                        break;
                    }
                }
            }
        }
        Set<Hall> wanted = EnumSet.copyOf(roots.plan().rooms());
        wanted.add(Hall.HEART);
        NeroTreesCommon.LOGGER.info("[NeroTrees] walked: {} places, rooms {}", seen.size(), halls);
        check(halls.containsAll(wanted), "reached only " + halls + " of " + wanted);
        check(wet == 0, wet + " wet places in rooms that should be dry");
        heart();
    }

    private boolean free(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof SapDoorBlock || state.getCollisionShape(level, pos).max(Direction.Axis.Y) <= 0.5;
    }

    private void heart() {
        int cell = roots.heart();
        BlockPos core = heart.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
        player.snapTo(core.getX() + 0.5, core.getY() - 3, core.getZ() + 0.5, 0, 0);
        BlockPos touch = null;
        for (BlockPos pos : BlockPos.betweenClosed(core.offset(-3, -3, -3), core.offset(3, 3, 3))) {
            if (level.getBlockState(pos).is(AncestorContent.ANCESTOR_HEART.get()) && !pos.equals(core)) {
                touch = pos.immutable();
            }
        }
        check(touch != null, "there is no Heart");
        use(touch);
        use(touch);
        List<ItemEntity> gifts = level.getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(9),
                item -> item.getItem().is(AncestorContent.ANCESTOR_SEED.get()));
        check(gifts.size() == 1 && gifts.getFirst().getItem().getCount() == 1, "seeds: " + gifts.size());
        SeedTraits traits = ModDataComponents.traits(gifts.getFirst().getItem());
        check(traits != null && traits.seed().equals(Optional.of(42L))
                && traits.species().equals(Optional.of(Field.species("heartoak")))
                && traits.gift().equals(Optional.of(Field.species("lantern_willow"))), "the seed forgot: " + traits);
        gifts.forEach(ItemEntity::discard);
    }

    private void check(boolean right, String otherwise) {
        if (!right) {
            throw helper.assertionException(otherwise);
        }
    }

    /** The hint for the way to a wild one leaves out land that was made without it. */
    static void onlyPointsAtLandWithOne(GameTestHelper helper) {
        Field field = new Field(helper);
        java.util.List<java.util.concurrent.CompletableFuture<Boolean>> asked = new java.util.ArrayList<>();
        field.steps().now(() -> {
            asked.add(WildAncestors.stands(field.level, field.heart));
            asked.add(WildAncestors.stands(field.level, field.heart.offset(400_000, 0, 400_000)));
        }).then(() -> asked.stream().allMatch(java.util.concurrent.CompletableFuture::isDone)).now(() -> {
            field.check(!asked.get(0).join(), "it points at bare land");
            field.check(asked.get(1).join(), "it leaves out land nobody has seen");
        }).start();
    }
}
