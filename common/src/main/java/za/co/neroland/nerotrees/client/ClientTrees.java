package za.co.neroland.nerotrees.client;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * Which trees move on this screen: the nearest {@link #MOST}, up to {@link #FAR} blocks away, with less and less
 * of what they have the further away they are. Also keeps the time it all takes.
 */
public final class ClientTrees {

    public static final int MOST = 24;
    public static final int FAR = 64;
    private static final int CHOOSES_EVERY = 10;
    /** A crown can be this much nearer than its Heart. */
    private static final int WIDE = 20;

    private static final Map<HeartBlockEntity, ClientTree> TREES = new IdentityHashMap<>();
    private static final List<TreeLayer> LAYERS = new ArrayList<>();
    private static @Nullable ClientLevel level;
    private static @Nullable TextureAtlasSprite missing;
    private static long ticks;

    /** Of the last whole second: nanoseconds spent, how many of them on ticks, trees and quads drawn, frames. */
    record Timing(long nanos, long ticking, int trees, int quads, int frames) {
        double millis() {
            return frames == 0 ? 0 : nanos / 1e6 / frames;
        }
    }

    private static Timing timing = new Timing(0, 0, 0, 0, 0);
    private static long nanos;
    private static long ticking;
    private static int trees;
    private static int quads;
    private static int frames;
    /** What all trees in sight wanted to draw in the last frame, and so far in this one. */
    private static int wanted;
    private static int wanting;

    private ClientTrees() {
    }

    /** During client init. */
    public static void layer(TreeLayer layer) {
        LAYERS.add(layer);
    }

    static List<TreeLayer> layers() {
        return LAYERS;
    }

    static Timing timing() {
        return timing;
    }

    static float reach() {
        return TreeSettings.distance() / 100F;
    }

    static @Nullable ClientTree get(HeartBlockEntity heart) {
        return TREES.get(heart);
    }

    /** The time, standing still while the game does. */
    static double now(float partial) {
        return ticks + partial;
    }

    static void tick(Minecraft minecraft) {
        long start = System.nanoTime();
        ticks++;
        ClientLevel in = minecraft.level;
        if (in != level) {
            level = in;
            TREES.clear();
            HeartBlockEntity.seen().removeIf(heart -> heart.getLevel() != in);
            if (in == null) {
                // The next server tells about its own species.
                SpeciesCatalog.setClient(null);
            }
        }
        if (in == null || minecraft.player == null) {
            return;
        }
        if (ticks % CHOOSES_EVERY == 0) {
            choose(minecraft.player.getEyePosition());
            // New textures: every picture may be somewhere else now.
            TextureAtlasSprite now = Leaves.atlas().getSprite(net.minecraft.resources.Identifier.withDefaultNamespace("block/stone"));
            if (now != missing) {
                missing = now;
                TREES.values().forEach(ClientTree::pictures);
            }
        }
        for (ClientTree tree : TREES.values()) {
            tree.tick(in, ticks);
        }
        long took = System.nanoTime() - start;
        nanos += took;
        ticking += took;
        if (ticks % 20 == 0) {
            timing = new Timing(nanos, ticking, frames == 0 ? 0 : trees / frames, frames == 0 ? 0 : quads / frames, frames);
            nanos = 0;
            ticking = 0;
            trees = 0;
            quads = 0;
            frames = 0;
        }
    }

    private static void choose(Vec3 eye) {
        double most = FAR * reach() + WIDE;
        record Near(HeartBlockEntity heart, double far) {
        }
        List<Near> near = new ArrayList<>();
        for (HeartBlockEntity heart : HeartBlockEntity.seen()) {
            double x = heart.getBlockPos().getX() + 0.5 - eye.x;
            double z = heart.getBlockPos().getZ() + 0.5 - eye.z;
            // Up and down does not count: a tree is tall.
            double far = x * x + z * z;
            if (far < most * most && heart.data().shown > 0 && reach() > 0) {
                near.add(new Near(heart, far));
            }
        }
        near.sort((a, b) -> Double.compare(a.far, b.far));
        List<Near> chosen = near.size() > MOST ? near.subList(0, MOST) : near;
        Map<HeartBlockEntity, ClientTree> next = new IdentityHashMap<>();
        for (Near of : chosen) {
            ClientTree tree = TREES.get(of.heart);
            next.put(of.heart, tree == null ? new ClientTree(of.heart) : tree);
        }
        TREES.clear();
        TREES.putAll(next);
    }

    static int wanted() {
        return wanted;
    }

    static void want(int more) {
        wanting += more;
    }

    static void spent(long since, int drawn, int more) {
        nanos += System.nanoTime() - since;
        trees += drawn;
        quads += more;
    }

    /** Once for every frame that is drawn. */
    static void frame() {
        frames++;
        wanted = wanting;
        wanting = 0;
    }
}
