package za.co.neroland.nerotrees.client;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.species.Species;

/**
 * DEV ONLY: measures what five hundred trees cost, when the environment has {@code NEROTREES_SPEED}, and writes lines that
 * start with {@code speed:} to the log.
 */
@SuppressWarnings("UnstableApiUsage")
public final class SpeedClientGameTest implements FabricClientGameTest {

    private static final int ROWS = 20;
    private static final int COLUMNS = 25;
    private static final int APART = 13;
    private static final int TICKS = 600;
    private static final int FRAMES = 600;

    static boolean asked() {
        return System.getenv("NEROTREES_SPEED") != null;
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!asked()) {
            return;
        }
        try (TestSingleplayerContext world = TreesClientGameTest.open(context, 12)) {
            TreesClientGameTest.look(world, 0, -40, 0, 0, 10);
            context.waitTicks(300);
            world.getServer().runOnServer(server -> idle(server, "no trees"));
            for (int row = 0; row < ROWS; row++) {
                int now = row;
                world.getServer().runOnServer(server -> plant(server, now));
                context.waitTicks(5);
            }
            context.waitTicks(400);
            world.getServer().runOnServer(server -> {
                say("%d trees are loaded", Groves.count(server.overworld()));
                idle(server, "with the trees");
                ticks(server);
            });
            context.takeScreenshot("speed");
            for (int i = 0; i < 5; i++) {
                context.waitTicks(40);
                context.runOnClient(mc -> say("client, counted while playing: %s, %.3f ms a frame", ClientTrees.timing(),
                        ClientTrees.timing().millis()));
            }
            context.runOnClient(SpeedClientGameTest::frames);
        }
    }

    private static void plant(MinecraftServer server, int row) {
        List<Species> all = TreesClientGameTest.species(server);
        for (int column = 0; column < COLUMNS; column++) {
            int number = row * COLUMNS + column;
            BlockPos pos = new BlockPos((column - COLUMNS / 2) * APART, -60, (row - ROWS / 2) * APART + APART / 2);
            // The middle ones, which move on the screen, are elders; further away every third is.
            boolean elder = Math.abs(pos.getX()) < 60 && Math.abs(pos.getZ()) < 60 || number % 3 == 0;
            HeartBlockEntity heart = Groves.place(server.overworld(), pos, TreeData.at(all.get(number % all.size()).id(),
                    number, elder ? Stage.ELDER : number % 3 == 1 ? Stage.MATURE : Stage.SAPLING), true);
            if (heart == null) {
                throw new AssertionError("no tree at " + pos);
            }
        }
    }

    private static void idle(MinecraftServer server, String what) {
        say("%s: a whole server tick takes %.3f ms", what, server.getAverageTickTimeNanos() / 1e6);
    }

    /** The trees alone, tick after tick, while the world's own time goes on as well. */
    private static void ticks(MinecraftServer server) {
        long[] took = new long[TICKS];
        long time = server.overworld().getGameTime();
        for (int i = -TICKS; i < TICKS; i++) {
            setTime(server, time + i + TICKS);
            Groves.tick(server);
            took[Math.max(0, i)] = Groves.lastTook();
        }
        report("server, the trees' tick", took);
    }

    private static void setTime(MinecraftServer server, long time) {
        ((net.minecraft.world.level.storage.ServerLevelData) server.overworld().getLevelData()).setGameTime(time);
    }

    /** What a frame costs before the graphics card gets it, looking all round. */
    private static void frames(Minecraft minecraft) {
        blank();
        frames(minecraft, false);
        frames(minecraft, true);
    }

    /** What this machine takes for 40,000 corners alone: compare the other numbers with it, as it differs a lot. */
    private static void blank() {
        long[] took = new long[FRAMES];
        try (ByteBufferBuilder memory = new ByteBufferBuilder(1 << 24)) {
            for (int i = -FRAMES; i < FRAMES; i++) {
                BufferBuilder out = new BufferBuilder(memory,
                        RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS).primitiveTopology(),
                        DefaultVertexFormat.ENTITY);
                long from = System.nanoTime();
                for (int j = 0; j < 40_000; j++) {
                    Vertices.put(out, j, i, 1, -1, 0.5F, 0.5F, 0, 0, 0, 1, 0);
                }
                took[Math.max(0, i)] = System.nanoTime() - from;
                out.buildOrThrow().close();
            }
        }
        report("client, 40000 corners of nothing", took);
    }

    private static void frames(Minecraft minecraft, boolean faces) {
        HeartRenderer renderer = new HeartRenderer();
        long[] took = new long[FRAMES];
        Vec3 camera = minecraft.gameRenderer.mainCamera().position();
        Matrix4f pose = new Matrix4f();
        Matrix3f turn = new Matrix3f();
        int corners = 0;
        int trees = 0;
        try (ByteBufferBuilder memory = new ByteBufferBuilder(1 << 24)) {
            for (int i = -FRAMES; i < FRAMES; i++) {
                trees = 0;
                BufferBuilder out = new BufferBuilder(memory,
                        RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS).primitiveTopology(),
                        DefaultVertexFormat.ENTITY);
                long from = System.nanoTime();
                ClientTrees.frame();
                for (HeartBlockEntity heart : HeartBlockEntity.seen()) {
                    if (renderer.shouldRender(heart, camera)) {
                        ClientTree tree = ClientTrees.get(heart);
                        if (tree.frame(camera, i, 1, false, false)) {
                            ClientTrees.want(tree.wants());
                            tree.write(pose, 0, 1, 0, out);
                            trees++;
                            if (faces) {
                                tree.canvas.clear();
                                tree.face.draw(tree, i, tree.canvas);
                                tree.canvas.each(pen -> pen.write(pose, turn, out));
                            }
                        }
                    }
                }
                took[Math.max(0, i)] = System.nanoTime() - from;
                try (MeshData mesh = out.build()) {
                    corners = mesh == null ? 0 : mesh.drawState().vertexCount();
                }
            }
        }
        say("client%s: %d trees with %d corners in sight", faces ? " with faces" : "", trees, corners);
        report(faces ? "client, a frame with faces" : "client, a frame", took);
    }

    private static void report(String what, long[] took) {
        double mean = Arrays.stream(took).average().orElse(0) / 1e6;
        Arrays.sort(took);
        say("%s: mean %.3f ms, middle %.3f ms, 99%% %.3f ms, most %.3f ms", what, mean, took[took.length / 2] / 1e6,
                took[took.length * 99 / 100] / 1e6, took[took.length - 1] / 1e6);
    }

    private static void say(String line, Object... args) {
        System.out.println("speed: " + String.format(Locale.ROOT, line, args));
    }
}
