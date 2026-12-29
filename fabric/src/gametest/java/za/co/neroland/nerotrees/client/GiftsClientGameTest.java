package za.co.neroland.nerotrees.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.gift.GiftBlock;
import za.co.neroland.nerotrees.gift.GiftRules;
import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.graft.GraftItem;
import za.co.neroland.nerotrees.graft.Grafting;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.content.GiftContent;
import za.co.neroland.nerotrees.species.Species;

/**
 * DEV ONLY: pictures of ripe gifts, ore trees with their roots laid bare, a grafted Larder Tree, the Root Hollow and the
 * items. Runs only with {@code NEROTREES_GIFTS=1}; {@code NEROTREES_ONLY=gifts,ore,larder,hollow,items} picks some.
 */
@SuppressWarnings("UnstableApiUsage")
public final class GiftsClientGameTest implements FabricClientGameTest {

    private static final int APART = 60;
    private static final int GROUND = -40;

    static boolean asked() {
        return "1".equals(System.getenv("NEROTREES_GIFTS"));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("nerotrees", path);
    }

    private static boolean on(String part) {
        String only = System.getenv("NEROTREES_ONLY");
        return only == null || List.of(only.split(",")).contains(part);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!asked()) {
            return;
        }
        try (TestSingleplayerContext world = TreesClientGameTest.open(context, 6)) {
            if (on("items")) {
                items(context, world);
            }
            if (on("hollow")) {
                hollow(context, world);
            }
            if (on("gifts")) {
                List<Species> all = world.getServer().computeOnServer(TreesClientGameTest::species);
                for (int i = 0; i < all.size(); i++) {
                    if (!all.get(i).id().getPath().equals("veinroot")) {
                        gift(context, world, all.get(i).id().getPath(), new BlockPos(i * APART, -60, 0));
                    }
                }
            }
            if (on("larder")) {
                larder(context, world);
            }
            if (on("ore")) {
                ore(context, world, "iron", Blocks.IRON_ORE, 0);
                ore(context, world, "gold", Blocks.GOLD_ORE, 1);
            }
        }
    }

    private static void go(TestSingleplayerContext world, BlockPos pos) {
        TreesClientGameTest.look(world, pos.getX(), pos.getY() + 8, pos.getZ() - 26, 0, 0);
    }

    private static HeartBlockEntity plant(ServerLevel level, BlockPos pos, String species, Stage stage) {
        HeartBlockEntity tree = Groves.place(level, pos,
                TreeData.at(id(species), 7, stage), true);
        if (tree == null) {
            throw new AssertionError(species + " was not planted");
        }
        tree.data().water = 100;
        return tree;
    }

    private static HeartBlockEntity tree(MinecraftServer server, BlockPos pos) {
        return (HeartBlockEntity) server.overworld().getBlockEntity(pos);
    }

    /** Days go by, a day and a half at a time. */
    private static void days(ClientGameTestContext context, TestSingleplayerContext world, BlockPos pos, int times,
            float days) {
        for (int i = 0; i < times; i++) {
            world.getServer().runOnServer(server -> {
                TreeData data = tree(server, pos).data();
                data.water = 100;
                data.thought = server.overworld().getGameTime() - (long) (days * 24_000);
            });
            context.waitTicks(110);
        }
    }

    /** Where gifts would hang on a tree that is well. */
    private static List<Integer> hung(HeartBlockEntity tree) {
        List<Integer> out = new ArrayList<>();
        for (int cell : GiftRules.places(tree.plan(), 0, tree.data().seed, new IntArrayList(), 6)) {
            out.add(cell);
        }
        return out;
    }

    private static List<BlockPos> where(HeartBlockEntity tree) {
        List<BlockPos> out = new ArrayList<>(Gifts.places(tree));
        hung(tree).forEach(cell -> out.add(tree.posOf(cell)));
        return out;
    }

    /** Stands where a ripe gift can be seen best, and looks at it. */
    private static void close(TestSingleplayerContext world, BlockPos heart, String name, double away) {
        double[] eye = world.getServer().computeOnServer(server -> {
            ServerLevel level = server.overworld();
            double[] best = null;
            int least = Integer.MAX_VALUE;
            for (BlockPos pos : where(tree(server, heart))) {
                BlockState state = level.getBlockState(pos);
                if (!(state.getBlock() instanceof GiftBlock) || !state.getValue(GiftBlock.RIPE)) {
                    continue;
                }
                for (int turn = 0; turn < 360; turn += 30) {
                    Vec3 to = Vec3.atCenterOf(pos);
                    double x = -Math.sin(Math.toRadians(turn)) * away;
                    double z = Math.cos(Math.toRadians(turn)) * away;
                    int blocked = 0;
                    for (double t = 0.15; t <= 1.1; t += 0.05) {
                        blocked += level.getBlockState(BlockPos.containing(to.x - x * t, to.y - away * 0.25 * t,
                                to.z - z * t)).isAir() ? 0 : 1;
                    }
                    if (blocked < least) {
                        least = blocked;
                        best = new double[] {to.x - x, to.y - away * 0.25 - 1.62, to.z - z, turn, -14};
                    }
                }
            }
            return best;
        });
        if (eye == null) {
            throw new AssertionError("no ripe gift on " + name);
        }
        TreesClientGameTest.look(world, eye[0], eye[1], eye[2], eye[3], eye[4]);
    }

    private static void gift(ClientGameTestContext context, TestSingleplayerContext world, String species, BlockPos pos) {
        go(world, pos);
        context.waitTicks(40);
        world.getServer().runOnServer(server -> plant(server.overworld(), pos, species, Stage.MATURE));
        days(context, world, pos, 2, 1.4F);
        // Not every tree is happy on this plain, and a sulking one bears nothing.
        world.getServer().runOnServer(server -> {
            HeartBlockEntity tree = tree(server, pos);
            for (int cell : hung(tree)) {
                BlockPos one = tree.posOf(cell);
                if (server.overworld().getBlockState(one).isAir()) {
                    server.overworld().setBlockAndUpdate(one, Gifts.wanted(tree, 0).hung(0));
                }
                BlockState state = server.overworld().getBlockState(one);
                if (state.getBlock() instanceof GiftBlock) {
                    server.overworld().setBlockAndUpdate(one, state.setValue(GiftBlock.RIPE, true));
                }
            }
        });
        close(world, pos, species, 3);
        context.waitTicks(60);
        context.takeScreenshot("gift_" + species);
    }

    private static void larder(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos pos = new BlockPos(0, -60, 200);
        go(world, pos);
        context.waitTicks(60);
        world.getServer().runOnServer(server -> {
            HeartBlockEntity tree = plant(server.overworld(), pos, "larder_tree", Stage.ELDER);
            for (String graft : List.of("larder_tree", "larder_tree", "larder_tree", "voidbloom")) {
                String no = Grafting.tie(tree, (GraftItem) GiftContent.graftOf(id(graft)));
                if (no != null) {
                    throw new AssertionError(no);
                }
            }
        });
        days(context, world, pos, 14, 1.4F);
        TreesClientGameTest.look(world, 0, -54, 200 - 28, 0, -14);
        context.waitTicks(60);
        context.takeScreenshot("larder_grafted");
        TreesClientGameTest.look(world, 7, -58, 200 - 9, 35, -30);
        context.waitTicks(60);
        context.takeScreenshot("larder_below");
    }

    private static void ore(ClientGameTestContext context, TestSingleplayerContext world, String name, Block ore, int at) {
        BlockPos pos = new BlockPos(at * APART, GROUND, 400);
        go(world, pos);
        context.waitTicks(60);
        String box = (pos.getX() - 20) + " -60 385 " + (pos.getX() + 20) + " " + (GROUND - 2) + " 415 ";
        String top = (pos.getX() - 20) + " " + (GROUND - 1) + " 385 " + (pos.getX() + 20) + " " + (GROUND - 1) + " 415 ";
        world.getServer().runCommand("fill " + box + "minecraft:stone");
        world.getServer().runCommand("fill " + top + "minecraft:grass_block");
        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            for (BlockPos one : List.of(pos.offset(8, -10, -5), pos.offset(9, -10, -5), pos.offset(9, -11, -5),
                    pos.offset(-9, -13, 3), pos.offset(-9, -12, 3), pos.offset(-4, -16, -8))) {
                level.setBlockAndUpdate(one, ore.defaultBlockState());
            }
            plant(level, pos, "veinroot", Stage.ELDER);
        });
        days(context, world, pos, 4, 0.1F);
        TreesClientGameTest.look(world, pos.getX() + 4, GROUND, 400 - 7, 30, -8);
        context.waitTicks(40);
        context.takeScreenshot("ore_bark_" + name);
        days(context, world, pos, 12, 0.2F);
        TreesClientGameTest.look(world, pos.getX() + 0.5, GROUND + 5, 400 - 26, 0, -10);
        context.waitTicks(60);
        context.takeScreenshot("ore_tree_" + name);
        close(world, pos, name, 3);
        context.waitTicks(40);
        context.takeScreenshot("ore_pod_" + name);
        // The ground goes, what the tree made of it stays.
        world.getServer().runCommand("fill " + box + "minecraft:air replace minecraft:stone");
        TreesClientGameTest.look(world, pos.getX() + 0.5, GROUND - 10, 400 - 24, 0, 0);
        context.waitTicks(60);
        context.takeScreenshot("ore_roots_" + name);
        TreesClientGameTest.look(world, pos.getX() + 8, GROUND - 9, 400 - 11, 0, 10);
        context.waitTicks(40);
        context.takeScreenshot("ore_near_" + name);
    }

    private static void hollow(ClientGameTestContext context, TestSingleplayerContext world) {
        BlockPos pos = new BlockPos(0, -60, -200);
        BlockPos hollow = pos.offset(3, 0, -5);
        go(world, pos);
        context.waitTicks(60);
        world.getServer().runOnServer(server -> {
            plant(server.overworld(), pos, "larder_tree", Stage.MATURE);
            server.overworld().setBlockAndUpdate(hollow, GiftContent.ROOT_HOLLOW.get().defaultBlockState());
        });
        days(context, world, pos, 5, 1.4F);
        TreesClientGameTest.look(world, 5.5, -59.6, -200 - 8, 30, 12);
        context.waitTicks(60);
        context.takeScreenshot("hollow_block");
        world.getServer().runCommand("gamemode creative @a");
        world.getServer().runOnServer(server -> {
            Container in = (Container) server.overworld().getBlockEntity(hollow);
            in.setItem(3, new ItemStack(BuiltInRegistries.ITEM.getOptional(id("sun_melon")).orElseThrow(), 12));
            use(server, hollow);
        });
        context.waitTicks(30);
        context.takeScreenshot("hollow_screen");
        context.setScreen(() -> null);
        world.getServer().runCommand("gamemode spectator @a");
    }

    private static void use(MinecraftServer server, BlockPos pos) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        player.gameMode.useItemOn(player, server.overworld(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    private static void items(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode survival @a");
        Consumer<List<Item>> page = list -> world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().clearContent();
            for (int i = 0; i < Math.min(36, list.size()); i++) {
                player.getInventory().setItem(i, new ItemStack(list.get(i)));
            }
        });
        page.accept(BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace()
                .equals("nerotrees") && !(item instanceof BlockItem)).toList());
        context.waitTicks(10);
        context.setScreen(() -> new InventoryScreen(net.minecraft.client.Minecraft.getInstance().player));
        context.waitTicks(20);
        context.takeScreenshot("items");
        context.setScreen(() -> null);
        world.getServer().runCommand("clear @a");
        world.getServer().runCommand("gamemode spectator @a");
    }
}
