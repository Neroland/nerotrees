package za.co.neroland.nerotrees.forest;

import java.util.UUID;

import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.link.TreeLinkEvents;
import za.co.neroland.nerotrees.map.TreeMapLayers;
import za.co.neroland.nerotrees.progression.TreeMilestones;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/** Ties the trees to the map, the companion app and the milestones. Nothing that goes wrong here reaches a tree. */
public final class ForestTies {

    /** How often it looks which rooms players stand in, and how the groves are, in ticks. */
    private static final int ROOMS_EVERY = 20;
    private static final int GROVES_EVERY = 100;

    private static final GroveWatch WATCH = new GroveWatch();

    private ForestTies() {
    }

    /** Common init step 5. */
    public static void init() {
        TreeMilestones.init();
        TreeMapLayers.register();
    }

    public static void started(MinecraftServer server) {
        WATCH.reset();
        ServerForest.INSTANCE.started(server);
    }

    public static void tick(MinecraftServer server) {
        try {
            if (server.getTickCount() % ROOMS_EVERY == 0) {
                ServerForest.INSTANCE.walk(server);
            }
            if (server.getTickCount() % GROVES_EVERY == 0) {
                WATCH.look(ServerForest.INSTANCE.groves(), (grove, owner) -> GroveGuard.keeps(server, grove, owner),
                        new TreeLinkEvents(server));
            }
        } catch (RuntimeException | LinkageError e) {
            NeroTreesTelemetry.captureHandledException(e, "forest", "tick");
        }
    }

    public static void stopping() {
        WATCH.reset();
        ServerForest.INSTANCE.stopped();
    }

    /** Forgets what it remembers of {@code player}. */
    public static void forget(UUID player) {
        WATCH.forget(player);
        ServerForest.INSTANCE.forget(player);
    }
}
