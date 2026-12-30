package za.co.neroland.nerotrees.client;

import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.move.Moves;
import za.co.neroland.nerotrees.move.MovingTree;
import za.co.neroland.nerotrees.move.Solid;
import za.co.neroland.nerotrees.move.Walking;
import za.co.neroland.nerotrees.registry.content.MoveContent;

/**
 * DEV ONLY: pictures of falling and walking trees, when the environment has {@code NEROTREES_MOVES}, and what a walking
 * elder costs a frame, in lines that start with {@code speed:}.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MovesClientGameTest implements FabricClientGameTest {

    static boolean asked() {
        return System.getenv("NEROTREES_MOVES") != null;
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!asked()) {
            return;
        }
        try (TestSingleplayerContext world = TreesClientGameTest.open(context, 8)) {
            stops(context, world, "strider_elm", 480);
            stops(context, world, "lantern_willow", 600);
            falls(context, world, "heartoak", Stage.SAPLING, 0, 17);
            falls(context, world, "chimewood", Stage.MATURE, 100, 30);
            walks(context, world, "strider_elm", 200, true);
            walks(context, world, "lantern_willow", 320, false);
        }
    }

    private static void falls(ClientGameTestContext context, TestSingleplayerContext world, String species, Stage stage,
            int x, int away) {
        TreesClientGameTest.look(world, x - 5, -50, -away, 0, 10);
        context.waitTicks(60);
        world.getServer().runOnServer(server -> plant(server, species, x, stage));
        context.waitTicks(100);
        world.getServer().runCommand("gamemode survival @a");
        TreesClientGameTest.look(world, x + 2.5, -60, 0.5, 90, 0);
        context.waitTicks(3);
        world.getServer().runOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            player.gameMode.destroyBlock(new BlockPos(x, -59, 0));
        });
        // It is cut at the end of the tick.
        context.waitTicks(2);
        world.getServer().runCommand("gamemode spectator @a");
        TreesClientGameTest.look(world, x - 5, -54, -away, 0, 0);
        int[] at = {4, 20, 28, 34, 38, 42, 46, 60};
        int now = 0;
        for (int tick : at) {
            context.waitTicks(tick - now);
            now = tick;
            context.takeScreenshot("fall_" + species + "_" + tick);
        }
        TreesClientGameTest.look(world, x + 4, -57, -9, 0, 20);
        context.waitTicks(20);
        context.takeScreenshot("fall_" + species + "_after");
        world.getServer().runCommand("kill @e[type=item]");
    }

    /** Somebody runs at the trunk of a tree that comes towards them, and never gets into its wood. */
    private static void stops(ClientGameTestContext context, TestSingleplayerContext world, String species, int x) {
        TreesClientGameTest.look(world, x + 14, -48, -44, 0, 5);
        context.waitTicks(60);
        world.getServer().runOnServer(server -> plant(server, species, x, Stage.ELDER));
        context.waitTicks(60);
        world.getServer().runCommand("gamemode survival @a");
        TreesClientGameTest.look(world, x + 11.5, -60, 0.5, 90, 0);
        world.getServer().runOnServer(server -> new Walking.Call(server.overworld(),
                Groves.near(server.overworld(), new BlockPos(x, -60, 0), 3).get(0), new BlockPos(x + 34, -60, 0),
                pos -> true).refuses(why -> System.out.println("solid: it refuses: " + why)).go());
        context.waitTicks(60);
        int[] seen = new int[3];
        double[] at = {0, 0};
        context.getInput().holdKey(options -> options.keyUp);
        for (int i = 0; i < 300; i++) {
            context.waitTick();
            if (i == 150) {
                context.takeScreenshot("solid_" + species);
            }
            context.runOnClient(mc -> {
                AABB box = mc.player.getBoundingBox();
                seen[0] += Solid.any(mc.level, box.inflate(0.1)) ? 1 : 0;
                seen[1] += Solid.any(mc.level, box.deflate(0.02)) ? 1 : 0;
                for (var entity : mc.level.entitiesForRendering()) {
                    if (entity instanceof MovingTree) {
                        at[0] = entity.getX();
                    }
                }
                at[1] = mc.player.getX();
            });
        }
        context.getInput().releaseKey(options -> options.keyUp);
        System.out.println("solid: " + species + " touched " + seen[0] + ", inside " + seen[1] + " of 300 ticks, tree at "
                + at[0] + ", player at " + at[1]);
        if (seen[0] < 20 || seen[1] > 0) {
            throw new AssertionError(species + " does not stop a player");
        }
        for (int i = 0; i < 60 && world.getServer().computeOnServer(server -> Moves.running()) > 0; i++) {
            context.waitTicks(20);
        }
        world.getServer().runCommand("gamemode spectator @a");
    }

    private static void walks(ClientGameTestContext context, TestSingleplayerContext world, String species, int x,
            boolean loaded) {
        Plan.Face[] face = new Plan.Face[1];
        TreesClientGameTest.look(world, x + 14, -48, -44, 0, 5);
        context.waitTicks(60);
        world.getServer().runOnServer(server -> {
            HeartBlockEntity tree = plant(server, species, x, Stage.ELDER);
            face[0] = tree.plan().face();
            ServerLevel level = server.overworld();
            // A few steps to climb.
            for (int dx = 14; dx < 40; dx++) {
                for (int dz = -20; dz <= 20; dz++) {
                    for (int y = 0; y < Math.min(3, (dx - 11) / 3); y++) {
                        level.setBlockAndUpdate(new BlockPos(x + dx, -60 + y, dz),
                                (y == Math.min(3, (dx - 11) / 3) - 1 ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState());
                    }
                }
            }
            level.setBlockAndUpdate(new BlockPos(x + 34, -57, 0), MoveContent.WANDER_POST.get().defaultBlockState());
            if (loaded) {
                build(level, tree);
            }
        });
        context.waitTicks(100);
        context.takeScreenshot("walk_" + species + "_before");
        world.getServer().runOnServer(server -> {
            HeartBlockEntity tree = Groves.near(server.overworld(), new BlockPos(x, -60, 0), 3).get(0);
            new Walking.Call(server.overworld(), tree, new BlockPos(x + 34, -57, 0), pos -> true)
                    .refuses(why -> System.out.println("speed: it refuses: " + why)).go();
        });
        for (int i = 0; i < 14; i++) {
            context.waitTicks(i < 4 ? 12 : 40);
            if (i == 6) {
                context.runOnClient(mc -> {
                    MovingTreeRenderer.nanos = 0;
                    MovingTreeRenderer.frames = 0;
                    MovingTreeRenderer.corners = 0;
                });
            }
            boolean near = i % 3 == 2;
            if (near) {
                double heart = context.computeOnClient(mc -> {
                    for (var entity : mc.level.entitiesForRendering()) {
                        if (entity instanceof MovingTree) {
                            return entity.getX();
                        }
                    }
                    return x + 0.0;
                });
                if (i < 5) {
                    TreesClientGameTest.look(world, heart + 3, -57, -13, 10, -8);
                } else {
                    // Before its face.
                    double turn = Math.toRadians(-90 * face[0].way());
                    TreesClientGameTest.look(world, heart + face[0].x() - Math.sin(turn) * 9, -58 + face[0].y(),
                            face[0].z() - Math.cos(turn) * 9, -Math.toDegrees(turn), 0);
                }
                context.waitTicks(3);
            }
            context.takeScreenshot("walk_" + species + "_" + (char) ('a' + i) + (near ? "_near" : ""));
            if (near) {
                TreesClientGameTest.look(world, x + 14, -48, -44, 0, 5);
            }
            context.runOnClient(mc -> System.out.println("speed: " + species + String.format(Locale.ROOT,
                    ": %d frames, %.3f ms a frame, %d corners a frame", MovingTreeRenderer.frames,
                    MovingTreeRenderer.nanos / 1e6 / Math.max(1, MovingTreeRenderer.frames),
                    MovingTreeRenderer.corners / Math.max(1, MovingTreeRenderer.frames))));
        }
        for (int i = 0; i < 40 && world.getServer().computeOnServer(server -> Moves.running()) > 0; i++) {
            context.waitTicks(20);
        }
        context.waitTicks(60);
        context.takeScreenshot("walk_" + species + "_z_there");
        TreesClientGameTest.look(world, x + 34.5, -57, -2.5, 0, 25);
        context.waitTicks(20);
        context.takeScreenshot("walk_" + species + "_z_post");
    }

    /** A cabin, a chest and a lantern on the crown. */
    private static void build(ServerLevel level, HeartBlockEntity tree) {
        BlockPos top = tree.getBlockPos().above(60);
        while (!(level.getBlockState(top.below()).getBlock() instanceof LivingBlock)) {
            top = top.below();
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setBlockAndUpdate(top.offset(x, 0, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
                if ((Math.abs(x) == 2 || Math.abs(z) == 2) && !(x == 0 && z == -2)) {
                    level.setBlockAndUpdate(top.offset(x, 1, z), Blocks.BRICKS.defaultBlockState());
                    level.setBlockAndUpdate(top.offset(x, 2, z), Blocks.GLASS.defaultBlockState());
                }
                level.setBlockAndUpdate(top.offset(x, 3, z), Blocks.SPRUCE_SLAB.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(top.offset(0, 1, 0), Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(top.offset(0, 4, 0), Blocks.LANTERN.defaultBlockState());
    }

    private static HeartBlockEntity plant(MinecraftServer server, String species, int x, Stage stage) {
        HeartBlockEntity heart = Groves.place(server.overworld(), new BlockPos(x, -60, 0), TreeData.at(
                Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, species), 7, stage), true);
        if (heart == null) {
            throw new AssertionError(species + " was not planted");
        }
        return heart;
    }
}
