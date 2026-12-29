package za.co.neroland.nerotrees.client;

import java.util.concurrent.CompletableFuture;
import java.util.function.IntPredicate;

import com.mojang.blaze3d.vertex.VertexConsumer;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.client.mesh.Sway;
import za.co.neroland.nerotrees.client.mesh.SwayMesh;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Dress;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.Mood;

/** One of the nearest trees: its plan, what moves on it, and the light on that. */
public final class ClientTree {

    private static final int LIGHT_EVERY = 60;
    private static final int LOOKS_EVERY = 200;

    private record Made(Dress dress, int shown, Plan plan, SwayMesh mesh) {
    }

    private final HeartBlockEntity heart;
    private final int offset;
    final Canvas canvas = new Canvas();
    private @Nullable Made made;
    private @Nullable CompletableFuture<Made> making;
    private float[] places = new float[0];
    private float[] swings = new float[0];
    private int[] light = new int[0];
    private boolean[] gone = new boolean[0];
    private double away;
    private float near;
    private float far;

    /** For a tree on its way: which of its leaves it has. Null while its blocks stand in the world. */
    private final @Nullable IntPredicate has;

    ClientTree(HeartBlockEntity heart) {
        this(heart, null);
    }

    ClientTree(HeartBlockEntity heart, @Nullable IntPredicate has) {
        this.heart = heart;
        this.has = has;
        this.offset = heart.getBlockPos().hashCode() & 0xFFFF;
    }

    public HeartBlockEntity heart() {
        return heart;
    }

    /** What stands in the world. Never null while the tree is drawn. */
    public Plan plan() {
        return made().plan;
    }

    public Dress dress() {
        return made().dress;
    }

    public Stage stage() {
        return heart.data().stage;
    }

    public Mood mood() {
        return heart.data().mood;
    }

    /** How far the camera is from the edge of the crown or trunk, in blocks; 0 inside it. */
    public double away() {
        return away;
    }

    /** The light at a place around the Heart, or just outside when that is inside a block. */
    public int light(float x, float y, float z) {
        return heart.getLevel() instanceof ClientLevel level
                ? Vertices.light(level, BlockPos.containing(at(x, heart.getBlockPos().getX()), at(y, heart.getBlockPos().getY()),
                        at(z, heart.getBlockPos().getZ()))) : 0;
    }

    private static double at(float offset, int block) {
        return block + 0.5 + offset;
    }

    private Made made() {
        Made now = made;
        if (now == null) {
            throw new IllegalStateException("not made yet");
        }
        return now;
    }

    boolean ready() {
        return made != null;
    }

    int quads() {
        return made == null ? 0 : (int) (made.mesh.quads() * (near > 0 ? 1 : 0.5F));
    }

    /** Once a tick. */
    void tick(ClientLevel level, long time) {
        Dress dress = heart.standing();
        int shown = heart.data().shown;
        if (making != null && making.isDone()) {
            Made next = making.isCompletedExceptionally() ? null : making.join();
            making = null;
            if (next != null) {
                made = next;
                swings = new float[next.mesh.pivots().length];
                light = new int[next.mesh.pivots().length / 3];
                gone = new boolean[next.mesh.quads()];
                pictures(next.mesh);
                light(level);
                look(level);
            }
        }
        Made now = made;
        if (making == null && dress != null && (now == null || now.shown != shown || !dress.same(now.dress))) {
            long seed = dress.body().seed();
            making = CompletableFuture.supplyAsync(() -> {
                Plan plan = Grower.plan(dress.body(), shown);
                return new Made(dress, shown, plan, SwayMesh.of(plan, seed));
            }, Util.backgroundExecutor());
        }
        if (now != null) {
            if ((time + offset) % LIGHT_EVERY == 0) {
                light(level);
            }
            if ((time + offset) % LOOKS_EVERY == 0) {
                look(level);
            }
        }
    }

    /** The textures may have been loaded again, to other places. */
    void pictures() {
        if (made != null) {
            pictures(made.mesh);
        }
    }

    private void pictures(SwayMesh mesh) {
        TextureAtlasSprite[] sprites = mesh.pictures().stream().map(picture -> Leaves.sprite(made().dress, picture))
                .toArray(TextureAtlasSprite[]::new);
        float[] corners = mesh.corners();
        places = new float[mesh.quads() * 8];
        for (int i = 0; i < mesh.quads() * 4; i++) {
            TextureAtlasSprite sprite = sprites[mesh.picture(i / 4)];
            float u = corners[i * SwayMesh.CORNER + 3];
            float v = corners[i * SwayMesh.CORNER + 4];
            places[i * 2] = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * u;
            places[i * 2 + 1] = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * v;
        }
    }

    private void light(ClientLevel level) {
        float[] pivots = made().mesh.pivots();
        for (int i = 0; i < light.length; i++) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            pos.set(heart.getBlockPos().getX() + Math.round(pivots[i * 3]),
                    heart.getBlockPos().getY() + Math.round(pivots[i * 3 + 1]),
                    heart.getBlockPos().getZ() + Math.round(pivots[i * 3 + 2]));
            int block = 0;
            int sky = 0;
            // The end of a limb is inside its leaves: the brightest place above it is what the leaves around it get.
            for (int up = 0; up < 3; up++) {
                int here = Vertices.light(level, pos);
                block = Math.max(block, here & 0xFFFF);
                sky = Math.max(sky, here >>> 16);
                pos.move(0, 2, 0);
            }
            light[i] = sky << 16 | block;
        }
    }

    /** Leaves out what grows from a leaf that is not there: it was cut, or there was no room for it. */
    private void look(ClientLevel level) {
        Made now = made();
        int last = Integer.MIN_VALUE;
        boolean there = false;
        for (int i = 0; i < gone.length; i++) {
            int cell = now.mesh.cell(i);
            if (cell != last) {
                last = cell;
                there = has == null ? now.dress.isGreen(level.getBlockState(heart.posOf(cell))) : has.test(cell);
            }
            gone[i] = !there;
        }
    }

    /** Works out how much of it is seen from {@code camera}. @return false for nothing */
    boolean frame(Vec3 camera, double ticks, float reach, boolean still, boolean rain) {
        Made now = made;
        if (now == null) {
            return false;
        }
        BlockPos pos = heart.getBlockPos();
        double middle = now.plan.height() * 0.6;
        double x = pos.getX() + 0.5 - camera.x;
        double y = pos.getY() + middle - camera.y;
        double z = pos.getZ() + 0.5 - camera.z;
        double radius = radius();
        away = Math.max(0, Math.sqrt(x * x + y * y + z * z) - radius);
        far = fade(away, ClientTrees.FAR * reach, 10);
        near = fade(away, ClientTrees.NEAR * reach, 6);
        if (far <= 0) {
            return false;
        }
        Sway.at(now.mesh.pivots(), pos.getX(), pos.getZ(), ticks, still ? Sway.Manner.STILL : manner(rain), swings);
        return true;
    }

    /** Of a ball around the crown. */
    double radius() {
        Made now = made;
        return now == null ? 0 : Math.max(now.plan.width(), now.plan.height() * 0.45) + 1;
    }

    double middle() {
        Made now = made;
        return now == null ? 0 : now.plan.height() * 0.6;
    }

    private static float fade(double away, float most, float over) {
        return (float) Math.max(0, Math.min(1, (most - away) / over));
    }

    private Sway.Manner manner(boolean rain) {
        float wind = rain ? 1.7F : 1;
        if (!stage().alive()) {
            return new Sway.Manner(0.5F * wind, 0.6F, 0);
        }
        return switch (mood()) {
            case THRIVING -> new Sway.Manner(1.3F * wind, 1.15F, 0);
            case CONTENT -> new Sway.Manner(wind, 1, 0);
            case THIRSTY -> new Sway.Manner(0.6F * wind, 0.7F, 0.1F);
            case WOUNDED -> new Sway.Manner(0.35F * wind, 0.5F, 0.16F);
            case DREAMING -> new Sway.Manner(0.8F * wind, 0.5F, 0.03F);
        };
    }

    boolean sways() {
        return made != null && made.mesh.quads() > 0;
    }

    /** Called when the frame is drawn, with the middle of the Heart as the middle of {@code m}. */
    void write(Matrix4f m, float nx, float ny, float nz, VertexConsumer out) {
        SwayMesh mesh = made().mesh;
        float[] anchors = mesh.anchors();
        float[] corners = mesh.corners();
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
        int half = mesh.quads() / 2;
        int count = near > 0 ? mesh.quads() : half;
        for (int quad = 0; quad < count; quad++) {
            if (gone[quad]) {
                continue;
            }
            float size = quad < half ? far : near;
            int pivot = mesh.pivot(quad);
            int shade = mesh.shade(quad);
            float sx = swings[pivot * 3];
            float sy = swings[pivot * 3 + 1];
            float sz = swings[pivot * 3 + 2];
            float ax = anchors[quad * 3];
            float ay = anchors[quad * 3 + 1];
            float az = anchors[quad * 3 + 2];
            for (int i = quad * 4, c = i * SwayMesh.CORNER; i < quad * 4 + 4; i++, c += SwayMesh.CORNER) {
                float swings = corners[c + 5];
                float x = ax + corners[c] * size + sx * swings;
                float y = ay + corners[c + 1] * size + sy * swings;
                float z = az + corners[c + 2] * size + sz * swings;
                Vertices.put(out, m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31,
                        m02 * x + m12 * y + m22 * z + m32, shade, places[i * 2], places[i * 2 + 1], light[pivot],
                        OverlayTexture.NO_OVERLAY, nx, ny, nz);
            }
        }
    }
}
