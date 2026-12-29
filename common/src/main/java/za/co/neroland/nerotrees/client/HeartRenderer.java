package za.co.neroland.nerotrees.client;

import com.mojang.blaze3d.vertex.PoseStack;

import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?} else {
/*import za.co.neroland.nerotrees.client.compat.BlockEntityRenderState;
import za.co.neroland.nerotrees.client.compat.CameraRenderState;
import za.co.neroland.nerotrees.client.compat.LegacyBlockEntityRenderer;
import za.co.neroland.nerotrees.client.compat.ModelFeatureRenderer;
import za.co.neroland.nerotrees.client.compat.SubmitNodeCollector;
*///?}
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/**
 * Draws what moves on a tree on top of its blocks: swaying leaves and strands, and whatever {@link TreeLayer}s add. A tree
 * is much larger than its Heart, so the game is asked to draw it always, and it is culled here.
 */
//? if >=1.21.9 {
public final class HeartRenderer implements BlockEntityRenderer<HeartBlockEntity, HeartRenderer.State> {
//?} else {
/*public final class HeartRenderer implements LegacyBlockEntityRenderer<HeartBlockEntity, HeartRenderer.State> {
*///?}

    private static double lastFrame;

    /** What is drawn this frame. */
    public static final class State extends BlockEntityRenderState {
        private @Nullable ClientTree tree;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    //? if >=1.21.6 {
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
    //?} else {
    /*@Override
    public boolean shouldRenderOffScreen(HeartBlockEntity heart) {
        return true;
    }
    *///?}

    @Override
    public int getViewDistance() {
        return ClientTrees.FAR * 2 + 64;
    }

    /** NeoForge asks for this (inert elsewhere, so no {@code @Override}). */
    public AABB getRenderBoundingBox(HeartBlockEntity heart) {
        ClientTree tree = ClientTrees.get(heart);
        BlockPos pos = heart.getBlockPos();
        double radius = tree == null ? 0.5 : tree.radius();
        double middle = tree == null ? 0 : tree.middle();
        return new AABB(pos.getX() + 0.5 - radius, pos.getY() + middle - radius, pos.getZ() + 0.5 - radius,
                pos.getX() + 0.5 + radius, pos.getY() + middle + radius, pos.getZ() + 0.5 + radius);
    }

    @Override
    public boolean shouldRender(HeartBlockEntity heart, Vec3 camera) {
        ClientTree tree = ClientTrees.get(heart);
        return tree != null && tree.ready() && inView(heart, tree, camera);
    }

    /** Whether any of the ball around its crown can be on the screen. */
    private static boolean inView(HeartBlockEntity heart, ClientTree tree, Vec3 camera) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
            return true;
        }
        double x = heart.getBlockPos().getX() + 0.5 - camera.x;
        double y = heart.getBlockPos().getY() + tree.middle() - camera.y;
        double z = heart.getBlockPos().getZ() + 0.5 - camera.z;
        double far = Math.sqrt(x * x + y * y + z * z);
        double radius = tree.radius();
        if (far <= radius) {
            return true;
        }
        return Cone.now(mc).sees(x, y, z, radius);
    }

    /** What the screen shows, out to its corners and a little further, as a cone around where the player looks. */
    record Cone(Vec3 look, double cos, double sin) {

        /** Sees everything: from outside the player, nobody knows where the camera looks. */
        private static final Cone ALL = new Cone(Vec3.ZERO, 0, 1);

        static Cone now(Minecraft mc) {
            if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) {
                return ALL;
            }
            double half = Math.toRadians(mc.options.fov().get() / 2.0 + 6);
            double wide = (double) mc.getWindow().getWidth() / Math.max(1, mc.getWindow().getHeight());
            double tan = Math.tan(half) * Math.sqrt(1 + wide * wide);
            double cos = 1 / Math.sqrt(1 + tan * tan);
            return new Cone(mc.player.getViewVector(1), cos, tan * cos);
        }

        /** Whether any of a ball can be seen; its middle as the camera sees it. */
        boolean sees(double x, double y, double z, double radius) {
            double along = look.x * x + look.y * y + look.z * z;
            double beside = Math.sqrt(Math.max(0, x * x + y * y + z * z - along * along));
            return beside * cos - along * sin <= radius;
        }
    }

    @Override
    public void extractRenderState(HeartBlockEntity heart, State state, float partial, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        long start = System.nanoTime();
        //? if >=1.21.9 {
        BlockEntityRenderer.super.extractRenderState(heart, state, partial, camera, breaking);
        //?}
        double now = ClientTrees.now(partial);
        if (now != lastFrame) {
            lastFrame = now;
            ClientTrees.frame();
        }
        ClientTree tree = ClientTrees.get(heart);
        boolean rain = heart.getLevel() != null && heart.getLevel().isRaining();
        state.tree = null;
        if (tree != null && tree.frame(camera, now, ClientTrees.reach(), TreeSettings.reducedMotion(), rain)) {
            state.tree = tree;
            ClientTrees.want(tree.wants());
            if (tree.turn()) {
                tree.canvas.clear();
                for (TreeLayer layer : ClientTrees.layers()) {
                    try {
                        layer.draw(tree, now, tree.canvas);
                    } catch (RuntimeException e) {
                        NeroTreesTelemetry.captureHandledException(e, "client", "layer");
                    }
                }
            }
            ClientTrees.spent(start, 1, tree.quads());
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        ClientTree tree = state.tree;
        if (tree == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (tree.sways()) {
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (at, out) -> {
                long start = System.nanoTime();
                // Every leaf is lit from above, like the blocks around it.
                Vector3f up = at.normal().transform(new Vector3f(0, 1, 0));
                tree.write(at.pose(), up.x, up.y, up.z, out);
                ClientTrees.spent(start, 0, 0);
            });
        }
        tree.canvas.each(pen -> collector.submitCustomGeometry(pose, pen.type(), (at, out) -> {
            long start = System.nanoTime();
            pen.write(at.pose(), at.normal(), out);
            ClientTrees.spent(start, 0, 0);
        }));
        pose.popPose();
    }

    //? if >=26.4 {
    /** For the client registries, which want the type spelled out. */
    public static net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?> provider() {
        net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<HeartBlockEntity, State> provider =
                context -> new HeartRenderer();
        return provider;
    }
    //?}
}
