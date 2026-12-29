package za.co.neroland.nerotrees.client;

import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntPredicate;

import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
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
import za.co.neroland.nerotrees.client.mesh.Veil;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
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
    /** Its anchor, then its corners from there. */
    private static final int QUAD = 3 + 4 * CORNER;
    private static final int TAGS = 3;

    private record Made(Dress dress, int shown, Plan plan, SwayMesh mesh, int[] veils) {
    }

    private final HeartBlockEntity heart;
    private final int offset;
    final Canvas canvas = new Canvas();
    final TreeFace face = new TreeFace();
    /** The glow of its sap, when it was worked out and for which plan. */
    final Canvas sap = new Canvas();
    double sapped = -1_000;
    @Nullable Plan sappedFor;
    private final MoodSigns signs = new MoodSigns();
    private Vec3 camera = Vec3.ZERO;
    /** How far it has walked from its Heart. */
    private Vec3 moved = Vec3.ZERO;
    private @Nullable Made made;
    private @Nullable CompletableFuture<Made> making;
    private float[] swings = new float[0];
    private int[] light = new int[0];
    /** Which quads are drawn at all, and of those where each is, and of its corners how far they swing and their picture. */
    private int[] seen = new int[0];
    private int drawn;
    private float[] ready = new float[0];
    /** Of each of those: its pivot, its colour and from where it is hidden. */
    private int[] tags = new int[0];
    private TextureAtlasSprite[] sprites = new TextureAtlasSprite[0];
    private boolean stale;
    private double away;
    private float share;
    /** Which pivots have anything on the screen, and how far what belongs to them reaches. */
    private boolean[] hidden = new boolean[0];
    private float[] reaches = new float[0];
    private int swung;
    private boolean turn;
    /** When it was last drawn, and when it looks at its light and its leaves again, in ticks. */
    private long framed;
    private long lights;
    private long looks;
    private int near;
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

    /** From where each quad is hidden behind the rest of the crown. */
    private static int[] veils(Plan plan, SwayMesh mesh) {
        int[] out = new int[mesh.quads()];
        Int2IntOpenHashMap known = new Int2IntOpenHashMap();
        for (int i = 0; i < out.length; i++) {
            out[i] = known.computeIfAbsent(mesh.cell(i), cell -> Veil.of(cell, at -> {
                int voxel = plan.voxel(at);
                if (voxel < 0) {
                    return 0;
                }
                Part part = Voxel.part(voxel);
                return part == Part.LEAF ? 1 : part == Part.LOG ? 2 : 0;
            }));
        }
        return out;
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
                lights = time + 1 + offset % LIGHT_EVERY;
                looks = time + 1 + offset % LOOKS_EVERY;
            }
        }
        Made now = made;
        if (making == null && dress != null && (now == null || now.shown != shown || !dress.same(now.dress))) {
            long seed = dress.body().seed();
            making = CompletableFuture.supplyAsync(() -> {
                Plan plan = dress.plan(shown);
                SwayMesh mesh = SwayMesh.of(plan, seed);
                return new Made(dress, shown, plan, mesh, veils(plan, mesh));
            }, Util.backgroundExecutor());
        }
        if (now != null) {
            // Nobody looks at those behind the player; they are put right as soon as somebody does.
            boolean watched = time - framed < 20;
            if (watched && time >= lights) {
                lights = time + LIGHT_EVERY;
                light(level);
            } else if (watched && time >= looks) {
                looks = time + LOOKS_EVERY;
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
        ready = new float[drawn * QUAD];
        tags = new int[drawn * TAGS];
        int[] veils = made().veils;
        float[] pivots = mesh.pivots();
        hidden = new boolean[pivots.length / 3];
        reaches = new float[hidden.length];
        for (int i = 0, to = 0; i < drawn; i++) {
            int quad = seen[i];
            TextureAtlasSprite sprite = sprites[mesh.picture(quad)];
            int pivot = mesh.pivot(quad);
            tags[i * TAGS] = pivot;
            tags[i * TAGS + 1] = mesh.shade(quad);
            tags[i * TAGS + 2] = veils[quad];
            ready[to++] = anchors[quad * 3];
            ready[to++] = anchors[quad * 3 + 1];
            ready[to++] = anchors[quad * 3 + 2];
            float px = anchors[quad * 3] - pivots[pivot * 3];
            float py = anchors[quad * 3 + 1] - pivots[pivot * 3 + 1];
            float pz = anchors[quad * 3 + 2] - pivots[pivot * 3 + 2];
            // A strand hangs down up to four blocks from its anchor.
            float size = mesh.pictures().get(mesh.picture(quad)).strand() ? 5 : 1.6F;
            reaches[pivot] = Math.max(reaches[pivot], (float) Math.sqrt(px * px + py * py + pz * pz) + size);
            for (int from = quad * 4 * SwayMesh.CORNER; from < (quad + 1) * 4 * SwayMesh.CORNER; from += SwayMesh.CORNER) {
                ready[to++] = corners[from];
                ready[to++] = corners[from + 1];
                ready[to++] = corners[from + 2];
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
        int before = drawn;
        boolean other = false;
        drawn = 0;
        for (int i = 0; i < now.mesh.quads(); i++) {
            int cell = now.mesh.cell(i);
            if (cell != last) {
                last = cell;
                there = has == null ? now.dress.isGreen(level.getBlockState(heart.posOf(cell))) : has.test(cell);
            }
            if (there) {
                other |= seen[drawn] != i;
                seen[drawn++] = i;
            }
        }
        stale |= other || drawn != before;
    }

    /** Works out how much of it is seen from {@code camera}. @return false for nothing */
    boolean frame(Vec3 camera, double ticks, float reach, boolean still, boolean rain) {
        Made now = made;
        if (now == null) {
            return false;
        }
        BlockPos pos = heart.getBlockPos();
        framed = (long) ticks;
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
        // Trees further away take turns, and nobody can tell from there.
        turn = away < CALM || swung == 0 || (swung + offset & 1) == 0;
        swung++;
        if (!TreeSettings.leaves()) {
            return true;
        }
        near = Veil.near(-x, -y, -z, radius);
        if (stale) {
            prepare(now.mesh);
        }
        if (away < CALM) {
            hide(now.mesh.pivots());
        } else {
            Arrays.fill(hidden, false);
        }
        if (turn()) {
            Sway.at(now.mesh.pivots(), pos.getX(), pos.getZ(), ticks, still ? Sway.Manner.STILL : manner(rain), swings);
        }
        return true;
    }

    /** Whether it moves on in this frame; else it is drawn as in the last one. */
    boolean turn() {
        return turn;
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
        float[] from = ready;
        // On most versions the pose only moves the tree; then there is nothing to turn.
        boolean moves = (m.properties() & Matrix4f.PROPERTY_TRANSLATION) != 0;
        float dx = m.m30();
        float dy = m.m31();
        float dz = m.m32();
        int count = Math.min(Detail.count(share, drawn), from.length / QUAD);
        int whole = Detail.whole(share, drawn);
        float grown = Detail.grown(share);
        for (int i = 0; i < count; i++) {
            int pivot = tags[i * TAGS];
            if (hidden[pivot] || Veil.hides(tags[i * TAGS + 2], near)) {
                continue;
            }
            int shade = tags[i * TAGS + 1];
            int lit = light[pivot];
            float sx = swings[pivot * 3];
            float sy = swings[pivot * 3 + 1];
            float sz = swings[pivot * 3 + 2];
            float size = i < whole ? grown : grown * (count - i) / (count - whole + 1);
            int c = i * QUAD;
            float ax = from[c] + dx;
            float ay = from[c + 1] + dy;
            float az = from[c + 2] + dz;
            for (int at = c + 3, end = c + QUAD; at < end; at += CORNER) {
                float swing = from[at + 3];
                float x = from[at] * size + sx * swing;
                float y = from[at + 1] * size + sy * swing;
                float z = from[at + 2] * size + sz * swing;
                if (moves) {
                    Vertices.put(out, ax + x, ay + y, az + z, shade, from[at + 4], from[at + 5], lit,
                            OverlayTexture.NO_OVERLAY, nx, ny, nz);
                } else {
                    x += from[c];
                    y += from[c + 1];
                    z += from[c + 2];
                    Vertices.put(out, m.m00() * x + m.m10() * y + m.m20() * z + dx,
                            m.m01() * x + m.m11() * y + m.m21() * z + dy, m.m02() * x + m.m12() * y + m.m22() * z + dz,
                            shade, from[at + 4], from[at + 5], lit, OverlayTexture.NO_OVERLAY, nx, ny, nz);
                }
            }
        }
    }
}
