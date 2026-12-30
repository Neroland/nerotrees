package za.co.neroland.nerotrees.client;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.move.MovingTree;
import za.co.neroland.nerotrees.move.Solid;
import za.co.neroland.nerotrees.network.MovePayload;

/** What this client knows about the trees that fall or walk. */
final class MovingTrees {

    private static final int WAITS = 100;

    private record Early(MovePayload payload, int until) {
    }

    private static final Map<Integer, MovingLook> LOOKS = new HashMap<>();
    /** Told before the entity itself was there. */
    private static final Map<Integer, Early> EARLY = new HashMap<>();
    private static @Nullable ClientLevel level;
    private static int ticks;

    private MovingTrees() {
    }

    static @Nullable MovingLook get(MovingTree tree) {
        return LOOKS.get(tree.getId());
    }

    static void told(MovePayload payload) {
        ClientLevel in = Minecraft.getInstance().level;
        if (in == null || !(in.getEntity(payload.entity()) instanceof MovingTree tree)) {
            EARLY.put(payload.entity(), new Early(payload, ticks + WAITS));
            return;
        }
        CompoundTag told = payload.tree();
        MovingLook look = LOOKS.get(tree.getId());
        if (look == null || !look.same(told)) {
            LOOKS.put(tree.getId(), new MovingLook(in, told));
        }
        Map<Integer, Vec3> riders = new HashMap<>();
        Tags.each(told, "riders", one -> riders.put(Tags.number(one, "id", -1),
                new Vec3(Tags.real(one, "x", 0), Tags.real(one, "y", 0), Tags.real(one, "z", 0))));
        tree.started(Tags.number(told, "age", 0), riders);
    }

    /** Every tick of a tree that is on its way. */
    static void tick(MovingTree tree) {
        MovingLook look = LOOKS.get(tree.getId());
        if (look != null) {
            Vec3 at = look.at(tree.clock(1));
            if (at != null) {
                tree.goesTo(at);
                step(tree, look);
            }
        }
    }

    /** Only for the player here; the server does it for all others. */
    private static void step(MovingTree tree, MovingLook look) {
        Solid solid = look.solid();
        LocalPlayer player = Minecraft.getInstance().player;
        if (solid == null || player == null) {
            return;
        }
        if (tree.solid() != solid) {
            tree.solid(solid);
        }
        solid.step(look.time(tree.clock(1)),
                box -> player.getBoundingBox().intersects(box) ? List.of(player) : List.of());
    }

    static void tick(Minecraft minecraft) {
        ticks++;
        ClientLevel in = minecraft.level;
        if (in != level) {
            if (level != null) {
                Solid.leave(level);
            }
            level = in;
            LOOKS.clear();
            EARLY.clear();
        }
        if (in == null || LOOKS.isEmpty() && EARLY.isEmpty()) {
            return;
        }
        for (Early early : Map.copyOf(EARLY).values()) {
            if (early.until < ticks || in.getEntity(early.payload.entity()) instanceof MovingTree) {
                EARLY.remove(early.payload.entity());
                if (early.until >= ticks) {
                    told(early.payload);
                }
            }
        }
        for (Iterator<Map.Entry<Integer, MovingLook>> it = LOOKS.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Integer, MovingLook> entry = it.next();
            Entity entity = in.getEntity(entry.getKey());
            if (entity instanceof MovingTree) {
                entry.getValue().tick(in, ticks);
            } else {
                it.remove();
            }
        }
    }
}
