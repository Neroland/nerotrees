package za.co.neroland.nerotrees.client;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.client.face.FaceMind;
import za.co.neroland.nerotrees.client.face.FaceModel;
import za.co.neroland.nerotrees.client.face.FaceStyle;
import za.co.neroland.nerotrees.client.face.TrunkFront;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.species.Species;

/**
 * The face of one elder on this screen. It is carved anew every frame only when somebody stands before it; further away
 * once a tick or less, and what was carved last is drawn again.
 */
final class TreeFace {

    private static final Identifier PICTURE = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "textures/entity/face.png");
    /** Up to here every frame, then every other tick, then every fourth and without the small things. */
    private static final double CLOSE = 9;
    private static final double FINE = 24;
    private static final double FAR = 56;

    private final Canvas canvas = new Canvas();
    private @Nullable Plan plan;
    private @Nullable TrunkFront front;
    private @Nullable FaceStyle style;
    private FaceMind mind = new FaceMind();
    private boolean young;
    private boolean carved;
    private int felt;
    private double made = -1_000;
    private double looked = -1_000;
    private @Nullable Player sees;
    private float cos = 1;
    private float sin;

    void draw(ClientTree tree, double ticks, Canvas out) {
        Stage stage = tree.stage();
        if (stage != Stage.ELDER && stage != Stage.ANCESTOR) {
            young = true;
            return;
        }
        if (!TreeSettings.faces() || tree.away() > FAR || !(tree.heart().getLevel() instanceof ClientLevel level)) {
            return;
        }
        fit(tree, stage == Stage.ANCESTOR, ticks);
        Plan.Face at = tree.plan().face();
        TrunkFront skin = front;
        FaceStyle looks = style;
        if (skin == null || looks == null) {
            return;
        }
        // Where the camera is, as the face sees it: +x to its right, -z before it.
        Vec3 camera = tree.camera();
        double cx = camera.x - at.x();
        double cy = camera.y - at.y();
        double cz = camera.z - at.z();
        float lx = (float) (cx * cos - cz * sin) - skin.side();
        float lz = (float) (cx * sin + cz * cos);
        if (lz > 0 || !HeartRenderer.Cone.now(Minecraft.getInstance()).sees(-cx, -cy, -cz, skin.size() * 3 + 1.5)) {
            return;
        }
        double every = tree.away() < CLOSE ? 0 : tree.away() < FINE ? 2 : 4;
        // Not all faces in the same frame.
        int turn = tree.heart().getBlockPos().hashCode() & 3;
        if (every == 0 || ticks < made || Math.floor((ticks + turn) / every) != Math.floor((made + turn) / every)) {
            made = ticks;
            if (!carved) {
                live(tree, level, ticks, at, skin, looks);
            }
            carve(tree, looks, skin, at, lx, (float) cy, lz);
        }
        out.also(canvas);
    }

    private void fit(ClientTree tree, boolean silver, double ticks) {
        Plan now = tree.plan();
        if (plan != now) {
            plan = now;
            front = new TrunkFront(now);
            Species species = tree.dress().species();
            style = FaceStyle.of(species.id().getPath(), tree.dress().body().seed());
            double turn = Math.toRadians(-90 * now.face().way());
            cos = Math.round(Math.cos(turn));
            sin = Math.round(Math.sin(turn));
            made = -1_000;
        }
        if (silver && !carved) {
            carved = true;
            mind = FaceMind.carved();
            made = -1_000;
        } else if (!silver && carved) {
            carved = false;
            mind = new FaceMind();
            made = -1_000;
        }
        if (young) {
            // It has just become an elder: the bark parts, and it opens its eyes for the first time.
            young = false;
            mind.opens(ticks);
        }
    }

    private void live(ClientTree tree, ClientLevel level, double ticks, Plan.Face at, TrunkFront skin, FaceStyle looks) {
        HeartBlockEntity heart = tree.heart();
        BlockPos pos = heart.getBlockPos();
        double x = pos.getX() + 0.5 + at.x() + tree.moved().x;
        double y = pos.getY() + 0.5 + at.y() + tree.moved().y;
        double z = pos.getZ() + 0.5 + at.z() + tree.moved().z;
        if (ticks - looked >= 5 || ticks < looked) {
            looked = ticks;
            sees = nearest(level, x, y, z);
        }
        double far = 1_000;
        float side = 0;
        float up = 0;
        Player player = sees;
        if (player != null && !player.isRemoved()) {
            Vec3 eye = player.getEyePosition((float) (ticks - Math.floor(ticks)));
            double dx = eye.x - x;
            double dy = eye.y - y;
            double dz = eye.z - z;
            double right = dx * cos - dz * sin;
            double before = -(dx * sin + dz * cos);
            far = Math.max(0, Math.sqrt(dx * dx + dy * dy + dz * dz) - skin.size());
            side = (float) (-Math.atan2(right, Math.max(0.1, before - skin.size())) / 0.9);
            up = (float) (Math.atan2(dy, Math.max(0.1, before - skin.size())) / 0.7);
        }
        if (felt != heart.feelings()) {
            felt = heart.feelings();
            FaceMind.Feeling what = switch (heart.feeling()) {
                case HeartBlockEntity.FEELS_HURT -> FaceMind.Feeling.HURT;
                case HeartBlockEntity.FEELS_ALARM -> FaceMind.Feeling.ALARM;
                default -> FaceMind.Feeling.JOY;
            };
            mind.feel(what, ticks);
        }
        mind.step(tree.mood(), ticks, far, side, up, TreeSettings.reducedMotion(), looks, pos.hashCode());
    }

    /** Somebody before it, not behind its back. */
    private @Nullable Player nearest(ClientLevel level, double x, double y, double z) {
        Player best = null;
        double least = FaceMind.DOZES * FaceMind.DOZES * 1.5;
        Player own = Minecraft.getInstance().player;
        for (Player player : level.players()) {
            if (player != own && (player.isSpectator() || player.isInvisible())) {
                continue;
            }
            double dx = player.getX() - x;
            double dy = player.getEyeY() - y;
            double dz = player.getZ() - z;
            double far = dx * dx + dy * dy + dz * dz;
            if (far < least && dx * sin + dz * cos < 0) {
                least = far;
                best = player;
            }
        }
        return best;
    }

    private void carve(ClientTree tree, FaceStyle looks, TrunkFront skin, Plan.Face at, float cx, float cy, float cz) {
        canvas.clear();
        float before = skin.at(-1, 1, -0.5F, 0.5F) + 0.6F;
        int light = tree.light(at.x() - sin * before, at.y(), at.z() - cos * before);
        Canvas.Pen bark = canvas.pen(PICTURE, false, light);
        Canvas.Pen bright = canvas.pen(PICTURE, true, Canvas.BRIGHT);
        float turn = (float) Math.toRadians(-90 * at.way());
        for (Canvas.Pen pen : new Canvas.Pen[] {bark, bright}) {
            pen.place.translate(at.x(), at.y(), at.z()).rotateY(turn).translate(skin.side(), 0, 0);
        }
        Species species = tree.dress().species();
        FaceModel.Skin how = new FaceModel.Skin(skin.size(), species.bark(), species.sap(), carved, tree.away() < FINE);
        FaceModel.draw(looks, how, mind, skin, (glows, c, nx, ny, nz, u0, v0, u1, v1, argb) -> {
            // Nobody sees the back of a brow. A little to spare, as the camera moves on before it is carved again.
            if (nx * (cx - c[0]) + ny * (cy - c[1]) + nz * (cz - c[2]) < -0.4F) {
                return;
            }
            Canvas.Pen pen = glows ? bright : bark;
            pen.colour(argb).lit(bright(glows, ny, nz))
                    .corner(c[0], c[1], c[2], u0, v1).corner(c[3], c[4], c[5], u1, v1)
                    .corner(c[6], c[7], c[8], u1, v0).corner(c[9], c[10], c[11], u0, v0);
        });
    }

    /** A little lighter than the bark around it, whichever way the tree looks. */
    private static float bright(boolean glows, float ny, float nz) {
        if (glows || ny > 0.5F) {
            return 1;
        }
        return nz < -0.5F ? 0.96F : ny < -0.5F ? 0.6F : 0.78F;
    }
}
