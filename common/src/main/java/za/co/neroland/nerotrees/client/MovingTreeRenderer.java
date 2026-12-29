package za.co.neroland.nerotrees.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.Minecraft;
//? if >=1.21.9 {
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
//?} else {
/*import za.co.neroland.nerotrees.client.compat.CameraRenderState;
import za.co.neroland.nerotrees.client.compat.LegacyEntityRenderer;
import za.co.neroland.nerotrees.client.compat.SubmitNodeCollector;
*///?}
//? if >=1.21.2 {
import net.minecraft.client.renderer.entity.state.EntityRenderState;
//?} else {
/*import za.co.neroland.nerotrees.client.compat.EntityRenderState;
*///?}
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.client.mesh.BlockMesh;
import za.co.neroland.nerotrees.client.mesh.Detail;
import za.co.neroland.nerotrees.client.mesh.Veil;
import za.co.neroland.nerotrees.move.FallRules;
import za.co.neroland.nerotrees.move.Gait;
import za.co.neroland.nerotrees.move.MovingTree;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/** Draws a tree that falls or walks. */
//? if >=1.21.9 {
public final class MovingTreeRenderer extends EntityRenderer<MovingTree, MovingTreeRenderer.State> {
//?} else {
/*public final class MovingTreeRenderer extends LegacyEntityRenderer<MovingTree, MovingTreeRenderer.State> {
*///?}

    /** One thing it carries, drawn by its own renderer. */
    //? if >=1.21.9 {
    private record Carried(BlockEntityRenderState state, BlockPos at) {
    }
    //?} else {
    /*private record Carried(BlockEntity one, BlockPos at, float partial) {
    }
    *///?}

    /** What is drawn this frame. */
    public static final class State extends EntityRenderState {
        private @Nullable MovingLook look;
        private Map<MovingLook.Layer, BlockMesh> mesh = Map.of();
        private boolean sways;
        private float broken;
        private final Quaternionf turn = new Quaternionf();
        private float hingeX;
        private float hingeZ;
        /** How far each foot is from where it grew. */
        private final float[] feet = new float[Gait.LEGS * 3];
        private final List<Carried> load = new ArrayList<>();
    }

    /** For measuring: time spent on moving trees, frames with one, and corners drawn. */
    static long nanos;
    static int frames;
    static long corners;

    public MovingTreeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    //? if >=26.3 {
    public boolean shouldRender(MovingTree tree, Frustum frustum, double x, double y, double z, float partial) {
    //?} else {
    /*public boolean shouldRender(MovingTree tree, Frustum frustum, double x, double y, double z) {
        float partial = 1;
    *///?}
        MovingLook look = MovingTrees.get(tree);
        if (look == null || !look.seen(look.time(tree.clock(partial)))) {
            return false;
        }
        double wide = look.walks ? look.radius() + 1 : look.radius() + look.height();
        return frustum.isVisible(new AABB(tree.getX() - wide, tree.getY() - (look.walks ? 6 : look.radius()),
                tree.getZ() - wide, tree.getX() + wide, tree.getY() + look.height() + 2, tree.getZ() + wide));
    }

    @Override
    public void extractRenderState(MovingTree tree, State state, float partial) {
        long start = System.nanoTime();
        super.extractRenderState(tree, state, partial);
        state.load.clear();
        state.look = MovingTrees.get(tree);
        MovingLook look = state.look;
        Map<MovingLook.Layer, BlockMesh> mesh = look == null ? null : look.mesh();
        if (look == null || mesh == null) {
            state.look = null;
            return;
        }
        state.mesh = mesh;
        double time = look.time(tree.clock(partial));
        state.broken = look.broken(time);
        boolean still = TreeSettings.reducedMotion();
        if (look.walks) {
            walk(look, state, time, still);
        } else {
            double x = FallRules.x(look.falls);
            double z = FallRules.z(look.falls);
            state.hingeX = (float) (x * look.hinge);
            state.hingeZ = (float) (z * look.hinge);
            state.turn.rotationAxis((float) Math.toRadians(FallRules.angle(time, look.ticks, look.lands)), (float) z, 0,
                    (float) -x);
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        BlockPos from = look.from();
        Vec3 near = new Vec3(camera.x - state.x + from.getX() + 0.5, camera.y - state.y + from.getY(),
                camera.z - state.z + from.getZ() + 0.5);
        sway(look, state, near, partial, still, tree.level().isRaining());
        for (BlockEntity one : look.load) {
            carried(one, state, partial, near, from);
        }
        nanos += System.nanoTime() - start;
        frames++;
        ClientTrees.spent(start, 0, 0);
    }

    private static void walk(MovingLook look, State state, double time, boolean still) {
        double gone = look.gone(time);
        double high = look.high(time);
        double[] heads = look.heads(gone);
        double sway = still ? 0 : (look.carries ? 0.4 : 1) * high / Gait.HIGH;
        state.hingeX = 0;
        state.hingeZ = 0;
        // Forwards over the way it goes, and from side to side around it.
        state.turn.rotationAxis((float) Math.toRadians(Gait.nods(gone) * sway), (float) heads[1], 0, (float) -heads[0])
                .rotateAxis((float) Math.toRadians(Gait.rolls(gone) * sway), (float) heads[0], 0, (float) heads[1]);
        for (int leg = 0; leg < Gait.LEGS; leg++) {
            double ahead = Gait.ahead(leg, gone, high);
            state.feet[leg * 3] = (float) (heads[0] * ahead);
            // Its trunk is up, its feet are on the ground.
            state.feet[leg * 3 + 1] = (float) (Gait.lifted(leg, gone, high) - high);
            state.feet[leg * 3 + 2] = (float) (heads[1] * ahead);
        }
    }

    private static void sway(MovingLook look, State state, Vec3 near, float partial, boolean still, boolean rain) {
        ClientTree sway = look.sway;
        double now = ClientTrees.now(partial);
        if (sway != null) {
            BlockPos from = look.from();
            sway.moved(new Vec3(state.x - from.getX() - 0.5, state.y - from.getY(), state.z - from.getZ() - 0.5));
        }
        state.sways = sway != null && state.broken <= 0 && sway.frame(near, now, ClientTrees.reach(), still, rain);
        if (!state.sways || sway == null) {
            return;
        }
        sway.canvas.clear();
        for (TreeLayer layer : ClientTrees.layers()) {
            try {
                layer.draw(sway, now, sway.canvas);
            } catch (RuntimeException e) {
                NeroTreesTelemetry.captureHandledException(e, "client", "layer");
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void carried(BlockEntity one, State state, float partial, Vec3 near, BlockPos from) {
        BlockEntityRenderer renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(one);
        if (renderer != null && one.getType().isValid(one.getBlockState()) && renderer.shouldRender(one, near)) {
            //? if >=1.21.9 {
            BlockEntityRenderState drawn = (BlockEntityRenderState) renderer.createRenderState();
            renderer.extractRenderState(one, drawn, partial, near, null);
            state.load.add(new Carried(drawn, one.getBlockPos().subtract(from)));
            //?} else {
            /*state.load.add(new Carried(one, one.getBlockPos().subtract(from), partial));
            *///?}
        }
    }

    //? if <1.21.9 {
    /*@SuppressWarnings({"unchecked", "rawtypes"})
    private static void carried(Carried load, PoseStack pose, SubmitNodeCollector collector, State state) {
        BlockEntity one = load.one;
        BlockEntityRenderer renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(one);
        var level = Minecraft.getInstance().level;
        if (renderer == null || level == null) {
            return;
        }
        int light = Vertices.light(level, BlockPos.containing(state.x, state.y + 1, state.z).offset(load.at));
        draw(renderer, one, load.partial, pose, collector, light);
    }
    *///?}

    //? if >=1.21.5 <1.21.9 {
    /*@SuppressWarnings({"unchecked", "rawtypes"})
    private static void draw(BlockEntityRenderer renderer, BlockEntity one, float partial, PoseStack pose,
            SubmitNodeCollector collector, int light) {
        renderer.render(one, partial, pose, collector.buffers(), light, OverlayTexture.NO_OVERLAY,
                Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
    }
    *///?} else if <1.21.5 {
    /*@SuppressWarnings({"unchecked", "rawtypes"})
    private static void draw(BlockEntityRenderer renderer, BlockEntity one, float partial, PoseStack pose,
            SubmitNodeCollector collector, int light) {
        renderer.render(one, partial, pose, collector.buffers(), light, OverlayTexture.NO_OVERLAY);
    }
    *///?}

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        MovingLook look = state.look;
        if (look == null) {
            return;
        }
        pose.pushPose();
        pose.translate(state.hingeX, 0, state.hingeZ);
        //? if >=26.3 {
        pose.rotate(state.turn);
        //?} else {
        /*pose.mulPose(state.turn);
        *///?}
        pose.translate(-state.hingeX, 0, -state.hingeZ);
        state.mesh.forEach((layer, mesh) -> collector.submitCustomGeometry(pose, layer.type(), (at, out) -> {
            long start = System.nanoTime();
            corners += write(mesh, look, state, at.pose(), at.normal(), out);
            nanos += System.nanoTime() - start;
            ClientTrees.spent(start, 0, 0);
        }));
        for (Carried one : state.load) {
            pose.pushPose();
            pose.translate(one.at.getX() - 0.5F, one.at.getY(), one.at.getZ() - 0.5F);
            //? if >=1.21.9 {
            Minecraft.getInstance().getBlockEntityRenderDispatcher().submit(one.state, pose, collector, camera);
            //?} else {
            /*carried(one, pose, collector, state);
            *///?}
            pose.popPose();
        }
        ClientTree sway = look.sway;
        if (state.sways && sway != null) {
            pose.translate(0, 0.5F, 0);
            if (sway.sways()) {
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (at, out) -> {
                    long start = System.nanoTime();
                    Vector3f up = at.normal().transform(new Vector3f(0, 1, 0));
                    sway.write(at.pose(), up.x, up.y, up.z, out);
                    nanos += System.nanoTime() - start;
                    ClientTrees.spent(start, 0, 0);
                });
            }
            sway.canvas.each(pen -> collector.submitCustomGeometry(pose, pen.type(), (at, out) -> {
                long start = System.nanoTime();
                pen.write(at.pose(), at.normal(), out);
                nanos += System.nanoTime() - start;
                ClientTrees.spent(start, 0, 0);
            }));
        }
        pose.popPose();
    }

    private static int write(BlockMesh mesh, MovingLook look, State state, Matrix4f m, Matrix3f n, VertexConsumer out) {
        float[] feet = state.feet;
        float broken = state.broken;
        float m00 = m.m00();
        float m01 = m.m01();
        float m02 = m.m02();
        float m10 = m.m10();
        float m11 = m.m11();
        float m12 = m.m12();
        float m20 = m.m20();
        float m21 = m.m21();
        float m22 = m.m22();
        float m30 = m.m30();
        float m31 = m.m31();
        float m32 = m.m32();
        float[] floats = mesh.floats();
        int[] ints = mesh.ints();
        Vector3f normal = new Vector3f();
        int gone = (int) (broken * 1024);
        // The eye is at 0, 0, 0 of the frame.
        Vector3f eye = m.invertAffine(new Matrix4f()).transformPosition(new Vector3f());
        // One that breaks into pieces hides nothing any more.
        int near = gone > 0 ? 0 : Veil.near(eye.x, eye.y - look.height() * 0.6, eye.z,
                Math.max(look.radius(), look.height() * 0.45));
        double away = Math.sqrt(eye.x * eye.x + (eye.y - look.height() * 0.6) * (eye.y - look.height() * 0.6)
                + eye.z * eye.z) - Math.max(look.radius(), look.height() * 0.45);
        // From further away less and less of what only shows through the holes of the outermost leaves.
        int inner = (int) (1024 * Detail.crowded(Detail.share(Math.max(0, away), ClientTrees.reach()), Math.max(0, away),
                mesh.count() / 8));
        int drawn = 0;
        for (int quad = 0; quad < mesh.count() / 4; quad++) {
            // Always the same ones first.
            int number = quad * 0x9E3779B9 >>> 22;
            int veil = mesh.covered(quad);
            if (gone > 0 && number < gone || (veil & BlockMesh.INNER) != 0 && number >= inner || Veil.hides(veil, near)
                    || mesh.away(quad, eye.x, eye.y, eye.z)) {
                continue;
            }
            drawn += 4;
            int f = quad * 4 * BlockMesh.FLOATS;
            int i = quad * 4 * BlockMesh.INTS;
            n.transform(normal.set(floats[f + 5], floats[f + 6], floats[f + 7]));
            for (int corner = 0; corner < 4; corner++, f += BlockMesh.FLOATS, i += BlockMesh.INTS) {
                float x = floats[f];
                float y = floats[f + 1];
                float z = floats[f + 2];
                int leg = ints[i + 2];
                if (leg >= 0) {
                    float part = floats[f + 8];
                    x += feet[leg * 3] * part;
                    y += feet[leg * 3 + 1] * part;
                    z += feet[leg * 3 + 2] * part;
                }
                Vertices.put(out, m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31,
                        m02 * x + m12 * y + m22 * z + m32, ints[i], floats[f + 3], floats[f + 4], ints[i + 1],
                        OverlayTexture.NO_OVERLAY, normal.x, normal.y, normal.z);
            }
        }
        return drawn;
    }

    //? if >=26.4 {
    /** For the client registries, which want the type spelled out. */
    public static EntityRendererProvider<?> provider() {
        EntityRendererProvider<MovingTree> provider = MovingTreeRenderer::new;
        return provider;
    }
    //?}
}
