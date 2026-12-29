package za.co.neroland.nerotrees.client;

import java.util.Comparator;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * DEV ONLY: puts all living trees into a real client as elders, looks at each, and fails when one does not move there. The
 * pictures go to the run directory's {@code screenshots}. {@code NEROTREES_ONLY=heartoak,airbloom} picks some of them.
 */
@SuppressWarnings("UnstableApiUsage")
public final class TreesClientGameTest implements FabricClientGameTest {

    private static final int APART = 80;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (Boolean.getBoolean("neroland.gallery.capture") || Boolean.getBoolean("neroland.demo.capture")) {
            return;
        }
        if (SpeedClientGameTest.asked() || GiftsClientGameTest.asked() || MovesClientGameTest.asked() || FacesClientGameTest.asked()
                || ScreensClientGameTest.asked() || System.getenv("NEROTREES_WILD") != null) {
            return;
        }
        String only = System.getenv("NEROTREES_ONLY");
        try (TestSingleplayerContext world = open(context, 8)) {
            List<Species> all = world.getServer().computeOnServer(TreesClientGameTest::species).stream()
                    .filter(species -> only == null || List.of(only.split(",")).contains(species.id().getPath())).toList();
            for (int i = 0; i < all.size(); i++) {
                Species species = all.get(i);
                String name = species.id().getPath();
                int x = i * APART;
                look(world, x, -52, -46, 0, -12);
                context.waitTicks(60);
                int height = world.getServer().computeOnServer(server -> plant(server, species, x, Stage.ELDER));
                look(world, x - 0.5, -58, -(height * 0.9 + 16), 0, -17);
                context.waitTicks(140);
                context.takeScreenshot("elder_" + name);
                context.runOnClient(mc -> {
                    if (ClientTrees.timing().trees() < 1) {
                        throw new AssertionError(name + " does not move: " + ClientTrees.timing());
                    }
                });
                look(world, x + 9, -57, -11, 35, -25);
                context.waitTicks(40);
                context.takeScreenshot("near_" + name);
                if (i == 0) {
                    ages(context, world, species);
                }
            }
        }
    }

    /** One tree of every age, side by side. */
    private static void ages(ClientGameTestContext context, TestSingleplayerContext world, Species species) {
        world.getServer().runOnServer(server -> {
            plant(server, species, -60, Stage.SEED);
            plant(server, species, -55, Stage.SPROUT);
            plant(server, species, -46, Stage.SAPLING);
            plant(server, species, -32, Stage.MATURE);
        });
        look(world, -46, -56, -24, 0, -8);
        context.waitTicks(140);
        context.takeScreenshot("ages");
    }

    static TestSingleplayerContext open(ClientGameTestContext context, int chunks) {
        TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setAllowCommands(true);
        }).create();
        context.getInput().resizeWindow(1280, 720);
        context.runOnClient(mc -> {
            mc.options.bobView().set(false);
            mc.options.renderDistance().set(chunks);
            if (!mc.gui.hud.isHidden()) {
                mc.gui.hud.toggle();
            }
        });
        world.getServer().runCommand("time set 4000");
        world.getServer().runCommand("gamerule minecraft:advance_time false");
        world.getServer().runCommand("gamerule minecraft:advance_weather false");
        world.getServer().runCommand("gamemode spectator @a");
        return world;
    }

    static void look(TestSingleplayerContext world, double x, double y, double z, double yaw, double pitch) {
        world.getServer().runCommand("execute as @a run tp @s " + x + " " + y + " " + z + " " + yaw + " " + pitch);
    }

    static List<Species> species(MinecraftServer server) {
        return SpeciesCatalog.of(server).all().stream().sorted(Comparator.comparing(species -> species.id().toString()))
                .toList();
    }

    /** @return how high it is */
    private static int plant(MinecraftServer server, Species species, int x, Stage stage) {
        HeartBlockEntity heart = Groves.place(server.overworld(), new BlockPos(x, -60, 0),
                TreeData.at(species.id(), 7, stage), true);
        if (heart == null) {
            throw new AssertionError(species.id() + " was not planted");
        }
        return heart.plan().height();
    }
}
