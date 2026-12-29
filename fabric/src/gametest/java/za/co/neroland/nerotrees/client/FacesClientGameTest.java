package za.co.neroland.nerotrees.client;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.species.Species;

/** DEV ONLY: stands before the face of every elder, and of one elder in every mood. Runs with {@code NEROTREES_FACES}. */
@SuppressWarnings("UnstableApiUsage")
public final class FacesClientGameTest implements FabricClientGameTest {

    private static final int APART = 48;

    static boolean asked() {
        return System.getenv("NEROTREES_FACES") != null;
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!asked()) {
            return;
        }
        String only = System.getenv("NEROTREES_ONLY");
        try (TestSingleplayerContext world = TreesClientGameTest.open(context, 6)) {
            List<Species> all = world.getServer().computeOnServer(TreesClientGameTest::species).stream()
                    .filter(species -> only == null || List.of(only.split(",")).contains(species.id().getPath())).toList();
            for (int i = 0; i < all.size(); i++) {
                Species species = all.get(i);
                String name = species.id().getPath();
                int x = i * APART;
                TreesClientGameTest.look(world, x, -52, -20, 0, 0);
                context.waitTicks(40);
                Plan.Face face = world.getServer().computeOnServer(server -> plant(server, species, x));
                before(world, face, x, 4.2, 0);
                context.waitTicks(150);
                context.takeScreenshot("face_" + name);
                context.runOnClient(mc -> {
                    if (ClientTrees.timing().trees() < 1) {
                        throw new AssertionError(name + " has no face");
                    }
                });
                before(world, face, x, 9, 35);
                context.waitTicks(30);
                context.takeScreenshot("face_side_" + name);
                if (name.equals("heartoak")) {
                    moods(context, world, face, x);
                }
            }
        }
    }

    private static void moods(ClientGameTestContext context, TestSingleplayerContext world, Plan.Face face, int x) {
        before(world, face, x, 4.2, 0);
        with(world, x, heart -> heart.water(100));
        context.waitTicks(22);
        context.takeScreenshot("mood_delighted");
        with(world, x, heart -> {
            heart.data().water = 0;
            heart.feel();
        });
        context.waitTicks(50);
        context.takeScreenshot("mood_thirsty");
        with(world, x, heart -> {
            heart.data().water = 30;
            heart.feel();
        });
        context.waitTicks(50);
        context.takeScreenshot("mood_content");
        with(world, x, heart -> heart.hurt(30, Diary.Event.CUT));
        context.waitTicks(8);
        context.takeScreenshot("mood_hurt");
        context.waitTicks(60);
        context.takeScreenshot("mood_wounded");
        with(world, x, heart -> heart.heal(100));
        with(world, x, heart -> heart.show(HeartBlockEntity.FEELS_ALARM));
        context.waitTicks(25);
        context.takeScreenshot("mood_alarmed");
        world.getServer().runCommand("time set 18000");
        context.waitTicks(20);
        with(world, x, HeartBlockEntity::feel);
        context.waitTicks(80);
        context.takeScreenshot("mood_dreaming");
        world.getServer().runCommand("time set 4000");
        context.waitTicks(20);
        with(world, x, heart -> {
            heart.feel();
            heart.setStage(Stage.ANCESTOR);
        });
        context.waitTicks(200);
        context.takeScreenshot("mood_ancestor");
    }

    private static void with(TestSingleplayerContext world, int x, java.util.function.Consumer<HeartBlockEntity> what) {
        world.getServer().runOnServer(server -> {
            HeartBlockEntity heart = Groves.heartAt(server.overworld(), new BlockPos(x, -60, 0));
            if (heart == null) {
                throw new AssertionError("no tree");
            }
            what.accept(heart);
        });
    }

    /** Puts the camera {@code far} times its radius before the face, {@code aside} degrees to its left. */
    private static void before(TestSingleplayerContext world, Plan.Face face, int x, double far, double aside) {
        double angle = Math.toRadians(face.way() * 90 + aside);
        double out = face.radius() * far;
        double high = -59.5 + face.y() - face.radius() * 0.3;
        double cx = x + 0.5 + face.x() + Math.sin(angle) * out;
        double cz = 0.5 + face.z() - Math.cos(angle) * out;
        TreesClientGameTest.look(world, cx, Math.max(-59.9, high - 1.62), cz, face.way() * 90 + aside,
                high - 1.62 < -59.9 ? Math.toDegrees(Math.atan2(-58.28 - high, out)) : 0);
    }

    private static Plan.Face plant(MinecraftServer server, Species species, int x) {
        HeartBlockEntity heart = Groves.place(server.overworld(), new BlockPos(x, -60, 0),
                TreeData.at(species.id(), 7, Stage.ELDER), true);
        if (heart == null) {
            throw new AssertionError(species.id() + " was not planted");
        }
        return heart.plan().face();
    }
}
