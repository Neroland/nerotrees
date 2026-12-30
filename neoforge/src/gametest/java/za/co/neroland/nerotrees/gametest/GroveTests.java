package za.co.neroland.nerotrees.gametest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerotrees.block.LivingLeavesBlock;
import za.co.neroland.nerotrees.gift.GiftBlock;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.grove.GrovekeepersStoneBlock;
import za.co.neroland.nerotrees.grove.Rootweb;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.content.GiftContent;
import za.co.neroland.nerotrees.registry.content.GroveContent;
import za.co.neroland.nerotrees.registry.content.RingContent;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;
import za.co.neroland.nerotrees.rings.Reading;
import za.co.neroland.nerotrees.tender.GroveTenderBlockEntity;
import za.co.neroland.nerotrees.tender.TenderRules;
import za.co.neroland.nerotrees.wild.WildTreeFeature;

/** Trees of the wild, trees woken by hand, and what looks after a grove. */
final class GroveTests {

    private GroveTests() {
    }

    private static HeartBlockEntity place(Field field, String species, BlockPos at, Stage stage) {
        HeartBlockEntity tree = Groves.place(field.level, at, TreeData.at(Field.species(species), 5, stage), true);
        field.check(tree != null, species + " cannot be placed");
        return tree;
    }

    /** What the world generator puts down is a whole tree that lives like any other. */
    static void aWildTreeJoins(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos middle = field.heart;
        field.steps().now(() -> {
            WildTreeFeature feature = new WildTreeFeature(List.of(new WildTreeFeature.Kind(Field.species("heartoak"),
                    HolderSet.direct(field.level.getBiome(middle)), 1, false)));
            RandomSource random = RandomSource.create(4);
            boolean grown = false;
            for (int i = 0; i < 200 && !grown; i++) {
                grown = feature.place(field.level, field.level.getChunkSource().getGenerator(), random, middle);
            }
            field.check(grown, "no tree grew in two hundred tries");
        }).then(() -> !Groves.near(field.level, middle, 24).isEmpty()).now(() -> {
            HeartBlockEntity tree = Groves.near(field.level, middle, 24).get(0);
            field.heart = tree.getBlockPos();
            field.whole("the wild tree");
            field.sleep(1);
        }).then(() -> field.tree().data().thought > field.level.getGameTime() - 100).then(() -> !field.tree().growing())
                .now(() -> field.whole("a day later")).start();
    }

    /** Heartsap on an ordinary oak: it stays the oak it was, and feels, ages, gives, falls and dies like a tree. */
    static void anOakWakes(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos foot = field.heart;
        Map<BlockPos, BlockState> before = new HashMap<>();
        field.steps().now(() -> {
            BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState();
            for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-2, 3, -2), foot.offset(2, 6, 2))) {
                int far = pos.distManhattan(foot.atY(Math.min(pos.getY(), foot.getY() + 4)));
                if (far > 0 && far < 4) {
                    field.level.setBlockAndUpdate(pos, leaf.setValue(LeavesBlock.DISTANCE, far));
                }
            }
            for (int y = 0; y < 5; y++) {
                field.level.setBlockAndUpdate(foot.above(y), Blocks.OAK_LOG.defaultBlockState());
            }
            field.each((pos, y) -> {
                BlockState state = field.level.getBlockState(pos);
                if (state.is(Blocks.OAK_LOG) || state.is(Blocks.OAK_LEAVES)) {
                    before.put(pos.immutable(), state);
                }
            });
            field.check(before.size() > 40, "there is no oak to wake");
            ItemStack sap = new ItemStack(BuiltInRegistries.ITEM.getValue(
                    Identifier.fromNamespaceAndPath("nerolandcore", "heartsap")), 2);
            field.use(sap, foot.above(1));
            field.check(sap.getCount() == 1, "it takes " + (2 - sap.getCount()) + " Heartsap");
            field.heart = foot.below();
            HeartBlockEntity tree = field.tree();
            field.check(tree.woken() && tree.data().species.getPath().equals("heartoak"), "it did not wake");
            field.check(tree.plan() != null && tree.plan().face() != null, "it has no place for a face");
            same(field, before, "just after waking");
            for (BlockPos pos : before.keySet()) {
                field.check(Groves.treeAt(field.level, pos) == tree, "a block of it is not known at " + pos);
            }
            field.use(new ItemStack(RingContent.RING_LENS.get()), foot.above(1));
            field.check(Reading.of(tree).stage() == Stage.MATURE, "its rings say " + Reading.of(tree).stage());
            tree.data().age = Stage.ELDER.day() - 0.5F;
            field.sleep(3);
        }).then(() -> {
            // It has looked around once before it lives through days, or it counts them as dark and dry.
            if (field.tree().data().stage != Stage.ELDER && field.tree().data().thought > field.level.getGameTime() - 2) {
                field.tree().data().water = 90;
                field.sleep(1);
            }
            return field.tree().data().stage == Stage.ELDER;
        }).now(() -> {
            HeartBlockEntity tree = field.tree();
            same(field, before, "as an elder");
            field.check(tree.data().stage.hasFace(), "an elder without a face");
            field.sleep(6);
        }).then(() -> field.tree().data().thought > field.level.getGameTime() - 100).then(() -> !field.level.getEntitiesOfClass(ItemEntity.class, new AABB(foot).inflate(8),
                item -> item.getItem().is(Items.APPLE)).isEmpty()).now(() -> {
            same(field, before, "after a gift");
            // One log, cut by a player who only wants that one: it hurts.
            field.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            field.player.setShiftKeyDown(true);
            field.player.snapTo(foot.getX() + 1.5, foot.getY(), foot.getZ() + 0.5, 90, 0);
            field.check(field.player.gameMode.destroyBlock(foot.above(2)), "the log does not break");
        }).then(() -> field.tree().data().hurt > 0).now(() -> {
            field.player.setShiftKeyDown(false);
            field.level.setBlockAndUpdate(foot.above(2), Blocks.OAK_LOG.defaultBlockState());
            // An elder never falls; a younger one does.
            field.tree().data().age = Stage.MATURE.day();
            field.tree().setStage(Stage.MATURE);
            field.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
            field.check(field.player.gameMode.destroyBlock(foot), "the foot does not break");
        }).then(() -> Groves.heartAt(field.level, foot.below()) == null).then(() -> logs(field, foot) >= 6).now(() -> {
            field.check(logs(field, foot) == 6, "it gives " + logs(field, foot) + " logs: one was cut alone, and five fell");
            field.check(field.level.getBlockState(foot.below()).is(Blocks.GRASS_BLOCK),
                    "the ground is " + field.level.getBlockState(foot.below()));
            int[] left = new int[1];
            field.each((pos, y) -> left[0] += field.level.getBlockState(pos).is(Blocks.OAK_LOG)
                    || field.level.getBlockState(pos).is(Blocks.OAK_LEAVES) ? 1 : 0);
            field.check(left[0] == 0, left[0] + " blocks of the oak are left");
        }).start();
    }

    private static int logs(Field field, BlockPos foot) {
        return field.level.getEntitiesOfClass(ItemEntity.class, new AABB(foot).inflate(14),
                item -> item.getItem().is(Items.OAK_LOG)).stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    private static void same(Field field, Map<BlockPos, BlockState> before, String when) {
        before.forEach((pos, state) -> field.check(field.level.getBlockState(pos).getBlock() == state.getBlock(),
                when + ": " + field.level.getBlockState(pos) + " instead of " + state + " at " + pos));
    }

    /** It waters, mends and feeds; it leaves a tree with a ribbon alone, and fells and plants again without one. */
    static void theTenderTends(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos at = field.heart.offset(9, 0, 0);
        field.steps().now(() -> {
            // Without the water beside it only the Tender gives it any.
            field.level.setBlockAndUpdate(field.heart.offset(5, -1, 0), Blocks.GRASS_BLOCK.defaultBlockState());
            HeartBlockEntity tree = place(field, "heartoak", field.heart, Stage.MATURE);
            tree.data().water = 5;
            tree.data().hurt = 30;
            field.use(new ItemStack(GroveContent.RIBBON.get()), field.heart);
            field.level.setBlockAndUpdate(at, GroveContent.TENDER_BLOCK.get().defaultBlockState());
            GroveTenderBlockEntity tender = tender(field, at);
            tender.setTimber(true);
            tender.water().fill(net.minecraft.world.level.material.Fluids.WATER, 2_000, false);
            tender.setItem(GroveTenderBlockEntity.SAP, new ItemStack(BuiltInRegistries.ITEM.getValue(
                    Identifier.fromNamespaceAndPath("nerolandcore", "heartsap")), 3));
            tender.setItem(GroveTenderBlockEntity.FEED, new ItemStack(Items.BONE_MEAL, 5));
            tender.setItem(GroveTenderBlockEntity.AXE, new ItemStack(Items.IRON_AXE));
            tender.setItem(GroveTenderBlockEntity.SEEDS,
                    new ItemStack(SpeciesContent.of("strider_elm").seed().get(), 2));
        }).then(() -> tender(field, at).getItem(GroveTenderBlockEntity.FEED).getCount() < 5).now(() -> {
            TreeData known = field.tree().data();
            field.check(known.water > 40, "it is still thirsty: " + known.water);
            field.check(known.hurt == 0, "it still hurts: " + known.hurt);
            field.check(tender(field, at).water().getAmount() == 2_000 - TenderRules.DRINK, "it took "
                    + (2_000 - tender(field, at).water().getAmount()) + " mB");
        }).then(new java.util.function.BooleanSupplier() {
            private int ticks;

            @Override
            public boolean getAsBoolean() {
                return ++ticks > 3 * TenderRules.EVERY;
            }
        }).now(() -> {
            field.check(field.tree().data().stage == Stage.MATURE, "the ribbon does not keep it");
            field.use(ItemStack.EMPTY, field.heart);
            field.use(new ItemStack(GroveContent.RIBBON.get()), field.heart);
        }).then(() -> tender(field, at).getItem(GroveTenderBlockEntity.OUT).getCount() > 0).now(() -> {
            GroveTenderBlockEntity tender = tender(field, at);
            field.check(field.tree().data().species.getPath().equals("strider_elm"), "the next tree is not from its seed");
            field.check(field.tree().data().stage == Stage.SEED, "the next tree is no seed");
            field.check(tender.getItem(GroveTenderBlockEntity.SEEDS).getCount() == 1, "the seed was not used once");
            field.check(tender.getItem(GroveTenderBlockEntity.AXE).getDamageValue() > 0, "the axe is like new");
            field.check(field.count("heartoak_leaves") + field.count("heartoak_log") == 0, "part of the old tree stands");
        }).start();
    }

    /** A hopper below takes what the Tender gathered, and leaves what it works with. */
    static void hoppersLeaveTheTendersStock(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos at = field.heart.above();
        field.steps().now(() -> {
            field.level.setBlockAndUpdate(field.heart, Blocks.HOPPER.defaultBlockState());
            field.level.setBlockAndUpdate(at, GroveContent.TENDER_BLOCK.get().defaultBlockState());
            GroveTenderBlockEntity tender = tender(field, at);
            tender.setItem(GroveTenderBlockEntity.FEED, new ItemStack(Items.BONE_MEAL, 5));
            tender.setItem(GroveTenderBlockEntity.AXE, new ItemStack(Items.IRON_AXE));
            tender.setItem(GroveTenderBlockEntity.OUT, new ItemStack(Items.OAK_LOG, 3));
        }).then(new java.util.function.BooleanSupplier() {
            private int ticks;

            @Override
            public boolean getAsBoolean() {
                return ++ticks > 80;
            }
        }).now(() -> {
            GroveTenderBlockEntity tender = tender(field, at);
            field.check(tender.getItem(GroveTenderBlockEntity.OUT).isEmpty(), "the wood is still in it");
            field.check(tender.getItem(GroveTenderBlockEntity.FEED).getCount() == 5, "the fertiliser is gone");
            field.check(!tender.getItem(GroveTenderBlockEntity.AXE).isEmpty(), "the axe is gone");
        }).start();
    }

    private static GroveTenderBlockEntity tender(Field field, BlockPos at) {
        field.check(field.level.getBlockEntity(at) instanceof GroveTenderBlockEntity, "the Tender is gone");
        return (GroveTenderBlockEntity) field.level.getBlockEntity(at);
    }

    /** Whose stone it is may do everything; a stranger may look, and pick only while the stone is open. */
    static void aStoneKeepsStrangersOut(GameTestHelper helper) {
        Field field = new Field(helper);
        ServerPlayer stranger = helper.makeMockServerPlayerInLevel();
        BlockPos at = field.heart.offset(6, 0, 3);
        field.steps().now(() -> {
            stranger.setGameMode(GameType.SURVIVAL);
            stranger.snapTo(field.heart.getX() + 1.5, field.heart.getY(), field.heart.getZ() + 0.5, 90, 0);
            place(field, "heartoak", field.heart, Stage.MATURE);
            field.check(!stranger.getUUID().equals(field.player.getUUID()), "both are the same player");
            field.use(new ItemStack(GroveContent.STONE_BLOCK.get()), at.below());
            field.check(field.level.getBlockState(at).is(GroveContent.STONE_BLOCK.get()), "it cannot be placed");
            BlockPos trunk = field.heart.above(1);
            field.check(progress(field, field.player, trunk) > 0, "the owner cannot cut");
            field.check(progress(field, stranger, trunk) == 0, "a stranger cuts");
            field.check(progress(field, stranger, at) == 0, "a stranger breaks the stone");
            field.check(field.player.getUUID().equals(GroveGuard.ownerOf(field.level, field.heart)), "it is nobody's");

            ItemStack ribbon = new ItemStack(GroveContent.RIBBON.get(), 2);
            use(field, stranger, ribbon, field.heart);
            field.check(ribbon.getCount() == 2, "a stranger ties a ribbon");
            use(field, stranger, new ItemStack(GroveContent.STONE_BLOCK.get()), field.heart.offset(-9, -1, 0));
            field.check(!(field.level.getBlockState(field.heart.offset(-9, 0, 0)).getBlock() instanceof GrovekeepersStoneBlock),
                    "a stranger places a stone beside it");
            use(field, stranger, ItemStack.EMPTY, at);
            field.check(!field.level.getBlockState(at).getValue(GrovekeepersStoneBlock.OPEN), "a stranger opens it");

            BlockPos fruit = ripe(field, field.heart);
            use(field, stranger, ItemStack.EMPTY, fruit);
            field.check(field.level.getBlockState(fruit).getValue(GiftBlock.RIPE), "a stranger picks fruit");
            field.check(progress(field, stranger, fruit) == 0, "a stranger breaks fruit off");

            field.use(ItemStack.EMPTY, at);
            field.check(field.level.getBlockState(at).getValue(GrovekeepersStoneBlock.OPEN), "the owner cannot open it");
            use(field, stranger, ItemStack.EMPTY, fruit);
            field.check(!field.level.getBlockState(fruit).getValue(GiftBlock.RIPE), "a guest may not pick");
            use(field, stranger, ribbon, field.heart);
            field.check(ribbon.getCount() == 1, "a guest is refused");
            field.check(progress(field, stranger, trunk) == 0, "a guest cuts");

            field.check(field.player.gameMode.destroyBlock(at), "the owner cannot break it");
            field.check(GroveGuard.ownerOf(field.level, field.heart) == null, "the grove still has an owner");
            field.check(progress(field, stranger, trunk) > 0, "the tree is still guarded");
            stranger.discard();
        }).start();
    }

    /** Hangs a ripe gift under some leaf of the tree. */
    static BlockPos ripe(Field field, BlockPos heart) {
        // The crown of an elder can begin a long way up.
        for (int up = 5; up <= 45; up += 8) {
            for (BlockPos pos : BlockPos.withinManhattan(heart.above(up), 8)) {
                if (field.level.getBlockState(pos).isAir()
                        && field.level.getBlockState(pos.above()).getBlock() instanceof LivingLeavesBlock) {
                    field.level.setBlockAndUpdate(pos, GiftContent.gift("heartsap_bead").defaultBlockState()
                            .setValue(GiftBlock.RIPE, true));
                    return pos.immutable();
                }
            }
        }
        throw new IllegalStateException("no leaf with room below it");
    }

    private static float progress(Field field, ServerPlayer player, BlockPos pos) {
        return field.level.getBlockState(pos).getDestroyProgress(player, field.level, pos);
    }

    private static void use(Field field, ServerPlayer player, ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, field.level, stack, InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0, 0.5, 0),
                        net.minecraft.core.Direction.UP, pos, false));
    }

    /** Three of the small gifts of ordinary leaves: petals, more flowers, and fuel. */
    static void leavesGive(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos furnace = field.heart.offset(3, 0, 0);
        field.steps().now(() -> {
            field.level.setBlockAndUpdate(field.heart, Blocks.CHERRY_LEAVES.defaultBlockState());
            ItemStack brush = new ItemStack(Items.BRUSH);
            field.use(brush, field.heart);
            field.check(brush.getDamageValue() == 1, "the brush does nothing");
            field.check(!field.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(field.heart).inflate(2),
                    item -> item.getItem().is(Items.PINK_PETALS)).isEmpty(), "no petals");

            field.level.setBlockAndUpdate(field.heart, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState());
            field.level.setBlockAndUpdate(field.heart.above(), Blocks.AZALEA_LEAVES.defaultBlockState());
            field.use(new ItemStack(Items.BONE_MEAL), field.heart);
            field.check(field.level.getBlockState(field.heart.above()).is(Blocks.FLOWERING_AZALEA_LEAVES), "no flowers");

            field.level.setBlockAndUpdate(furnace, Blocks.FURNACE.defaultBlockState());
            net.minecraft.world.Container slots = (net.minecraft.world.Container) field.level.getBlockEntity(furnace);
            slots.setItem(0, new ItemStack(Items.RAW_IRON));
            slots.setItem(1, new ItemStack(Items.ACACIA_LEAVES, 2));
        }).then(() -> field.level.getBlockState(furnace).getValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT))
                .start();
    }

    /** The tree beside the water shares it, and one that is hurt warns the others. */
    static void rootsTouch(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos dry = field.heart.offset(-15, 0, 0);
        boolean[] warned = new boolean[1];
        field.steps().now(() -> {
            place(field, "heartoak", field.heart, Stage.MATURE);
            place(field, "larder_tree", dry, Stage.MATURE);
            field.check(Rootweb.of(field.tree()).size() == 2, "their roots do not touch");
            Rootweb.onWarning((hurt, other) -> warned[0] |= hurt.getBlockPos().equals(field.heart)
                    && other.getBlockPos().equals(dry));
            field.sleep(0.1F);
            Groves.heartAt(field.level, dry).data().thought = field.level.getGameTime() - 2_400;
        }).then(() -> field.tree().data().thought != 0 && field.tree().data().site.water() >= 0).now(() -> {
            HeartBlockEntity other = Groves.heartAt(field.level, dry);
            other.data().water = 10;
            other.data().thought = field.level.getGameTime() - 6_000;
        }).then(() -> Groves.heartAt(field.level, dry).data().water > 10).now(() -> {
            field.check(Groves.heartAt(field.level, dry).data().site.water() < 0, "it has water of its own");
            BlockPos log = field.heart.above(1);
            field.check(field.player.gameMode.destroyBlock(log), "the log does not break");
        }).then(() -> warned[0]).start();
    }
}
