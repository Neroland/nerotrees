package za.co.neroland.nerotrees.client;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntPredicate;

import com.mojang.blaze3d.vertex.VertexConsumer;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.client.mesh.Detail;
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
    /** Beyond this the leaves only move every other frame. */
    private static final double CALM = 24;
    private static final int CORNER = 6;

    private record Made(Dress dress, int shown, Plan plan, SwayMesh mesh) {
    }

    private final HeartBlockEntity heart;
    private final int offset;
    final Canvas canvas = new Canvas();
    final TreeFace face = new TreeFace();
    private final MoodSigns signs = new MoodSigns();
    private Vec3 camera = Vec3.ZERO;
    /** How far it has walked from its Heart. */
    private Vec3 moved = Vec3.ZERO;
    private @Nullable Made made;
    private @Nullable CompletableFuture<Made> making;
    private float[] swings = new float[0];
    private int[] light = new int[0];
    /** Which quads are drawn at all, and of each corner of those where it is, how far it swings and its picture. */
    private int[] seen = new int[0];
    private int drawn;
    private float[] ready = new float[0];
    private TextureAtlasSprite[] sprites = new TextureAtlasSprite[0];
    private boolean stale;
    private double away;
    private float share;
    /** Which pivots have anything on the screen, and how far what belongs to them reaches. */
    private boolean[] hidden = new boolean[0];
    private float[] reaches = new float[0];
    private int swung;
    private int wants;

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

    void moved(Vec3 by) {
        moved = by;
    }

    Vec3 moved() {
        return moved;
    }

    /** The block its foot is in now: its Heart, but for a tree that walks. */
    BlockPos place() {
        return moved == Vec3.ZERO ? heart.getBlockPos()
                : heart.getBlockPos().offset((int) Math.round(moved.x), (int) Math.round(moved.y), (int) Math.round(moved.z));
    }

    /** Where the camera is this frame, from the middle of the Heart. */
    public Vec3 camera() {
        return camera;
    }

    /** The light at a place around the Heart, or just outside when that is inside a block. */
    public int light(float x, float y, float z) {
        return heart.getLevel() instanceof ClientLevel level
                ? Vertices.light(level, BlockPos.containing(at(x, place().getX()), at(y, place().getY()),
                        at(z, place().getZ()))) : 0;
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
        return made == null ? 0 : Detail.count(share, drawn);
    }

    /** What it would draw if it stood alone. */
    int wants() {
        return wants;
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
                seen = new int[next.mesh.quads()];
                drawn = 0;
                swung = 0;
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
            signs.tick(this, level, level.getRandom());
        }
    }

    /** The textures may have been loaded again, to other places. */
    void pictures() {
        if (made != null) {
            pictures(made.mesh);
        }
    }

    private void pictures(SwayMesh mesh) {
        sprites = mesh.pictures().stream().map(picture -> Leaves.sprite(made().dress, picture))
                .toArray(TextureAtlasSprite[]::new);
        stale = true;
    }

    /** Puts everything a frame needs next to each other, in the order it is drawn in. */
    private void prepare(SwayMesh mesh) {
        stale = false;
        float[] corners = mesh.corners();
        float[] anchors = mesh.anchors();
        ready = new float[drawn * 4 * CORNER];
        float[] pivots = mesh.pivots();
        hidden = new boolean[pivots.length / 3];
        reaches = new float[hidden.length];
        for (int i = 0, to = 0; i < drawn; i++) {
            int quad = seen[i];
            TextureAtlasSprite sprite = sprites[mesh.picture(quad)];
            int pivot = mesh.pivot(quad);
            float px = anchors[quad * 3] - pivots[pivot * 3];
            float py = anchors[quad * 3 + 1] - pivots[pivot * 3 + 1];
            float pz = anchors[quad * 3 + 2] - pivots[pivot * 3 + 2];
            // A strand hangs down up to four blocks from its anchor.
            float size = mesh.pictures().get(mesh.picture(quad)).strand() ? 5 : 1.6F;
            reaches[pivot] = Math.max(reaches[pivot], (float) Math.sqrt(px * px + py * py + pz * pz) + size);
            for (int from = quad * 4 * SwayMesh.CORNER; from < (quad + 1) * 4 * SwayMesh.CORNER; from += SwayMesh.CORNER) {
                ready[to++] = anchors[quad * 3] + corners[from];
                ready[to++] = anchors[quad * 3 + 1] + corners[from + 1];
                ready[to++] = anchors[quad * 3 + 2] + corners[from + 2];
                ready[to++] = corners[from + 5];
                ready[to++] = sprite.getU0() + (sprite.getU1() - sprite.getU0()) * corners[from + 3];
                ready[to++] = sprite.getV0() + (sprite.getV1() - sprite.getV0()) * corners[from + 4];
            }
        }
    }

    private void light(ClientLevel level) {
        float[] pivots = made().mesh.pivots();
        for (int i = 0; i < light.length; i++) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            pos.set(place().getX() + Math.round(pivots[i * 3]),
                    place().getY() + Math.round(pivots[i * 3 + 1]),
                    place().getZ() + Math.round(pivots[i * 3 + 2]));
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
        drawn = 0;
        for (int i = 0; i < now.mesh.quads(); i++) {
            int cell = now.mesh.cell(i);
            if (cell != last) {
                last = cell;
                there = has == null ? now.dress.isGreen(level.getBlockState(heart.posOf(cell))) : has.test(cell);
            }
            if (there) {
                seen[drawn++] = i;
            }
        }
        stale = true;
    }

    /** Works out how much of it is seen from {@code camera}. @return false for nothing */
    boolean frame(Vec3 camera, double ticks, float reach, boolean still, boolean rain) {
        Made now = made;
        if (now == null) {
            return false;
        }
        BlockPos pos = heart.getBlockPos();
        this.camera = new Vec3(camera.x - pos.getX() - 0.5, camera.y - pos.getY() - 0.5, camera.z - pos.getZ() - 0.5);
        double middle = now.plan.height() * 0.6;
        double x = pos.getX() + 0.5 - camera.x;
        double y = pos.getY() + middle - camera.y;
        double z = pos.getZ() + 0.5 - camera.z;
        double radius = radius();
        away = Math.max(0, Math.sqrt(x * x + y * y + z * z) - radius);
        share = Detail.share(away, reach);
        if (share <= 0) {
            return false;
        }
        wants = Detail.count(share, drawn);
        share = Detail.crowded(share, away, ClientTrees.wanted());
        if (!TreeSettings.leaves()) {
            return true;
        }
        if (stale) {
            prepare(now.mesh);
        }
        if (away < CALM) {
            hide(now.mesh.pivots());
        } else {
            Arrays.fill(hidden, false);
        }
        // Trees further away take turns, and nobody can tell from there.
        if (away < CALM || swung == 0 || (swung + offset & 1) == 0) {
            Sway.at(now.mesh.pivots(), pos.getX(), pos.getZ(), ticks, still ? Sway.Manner.STILL : manner(rain), swings);
        }
        swung++;
        return true;
    }

    /** Somebody in or below a crown sees only some of its limbs. */
    private void hide(float[] pivots) {
        HeartRenderer.Cone cone = HeartRenderer.Cone.now(Minecraft.getInstance());
        for (int i = 0; i < hidden.length; i++) {
            hidden[i] = !cone.sees(pivots[i * 3] - camera.x, pivots[i * 3 + 1] - camera.y, pivots[i * 3 + 2] - camera.z,
                    reaches[i]);
        }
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
        return drawn > 0 && TreeSettings.leaves();
    }

    /** Called when the frame is drawn, with the middle of the Heart as the middle of {@code m}. */
    void write(Matrix4f m, float nx, float ny, float nz, VertexConsumer out) {
        SwayMesh mesh = made().mesh;
        float[] corners = mesh.corners();
        float[] from = ready;
        // On most versions the pose only moves the tree; then there is nothing to turn.
        boolean moves = (m.properties() & Matrix4f.PROPERTY_TRANSLATION) != 0;
        float dx = m.m30();
        float dy = m.m31();
        float dz = m.m32();
        int count = Math.min(Detail.count(share, drawn), from.length / (4 * CORNER));
        int whole = Detail.whole(share, drawn);
        float grown = Detail.grown(share) - 1;
        for (int i = 0; i < count; i++) {
            int quad = seen[i];
            int pivot = mesh.pivot(quad);
            if (hidden[pivot]) {
                continue;
            }
            int shade = mesh.shade(quad);
            int lit = light[pivot];
            float sx = swings[pivot * 3];
            float sy = swings[pivot * 3 + 1];
            float sz = swings[pivot * 3 + 2];
            float more = i < whole ? grown : (1 + grown) * (count - i) / (count - whole + 1) - 1;
            int c = quad * 4 * SwayMesh.CORNER;
            for (int at = i * 4 * CORNER, end = at + 4 * CORNER; at < end; at += CORNER, c += SwayMesh.CORNER) {
                float swing = from[at + 3];
                float x = from[at] + sx * swing;
                float y = from[at + 1] + sy * swing;
                float z = from[at + 2] + sz * swing;
                if (more != 0) {
                    x += corners[c] * more;
                    y += corners[c + 1] * more;
                    z += corners[c + 2] * more;
                }
                if (moves) {
                    Vertices.put(out, x + dx, y + dy, z + dz, shade, from[at + 4], from[at + 5], lit,
                            OverlayTexture.NO_OVERLAY, nx, ny, nz);
                } else {
                    Vertices.put(out, m.m00() * x + m.m10() * y + m.m20() * z + dx,
                            m.m01() * x + m.m11() * y + m.m21() * z + dy, m.m02() * x + m.m12() * y + m.m22() * z + dz,
                            shade, from[at + 4], from[at + 5], lit, OverlayTexture.NO_OVERLAY, nx, ny, nz);
                }
            }
        }
    }
}
