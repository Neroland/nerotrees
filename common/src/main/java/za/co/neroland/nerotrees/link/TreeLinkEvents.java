package za.co.neroland.nerotrees.link;

import java.util.UUID;

import com.google.gson.JsonObject;

import net.minecraft.server.MinecraftServer;

import za.co.neroland.nerolandcore.link.LinkAlert;
import za.co.neroland.nerolandcore.link.LinkAlerts;
import za.co.neroland.nerolandcore.link.LinkEvent;
import za.co.neroland.nerolandcore.link.NeroLinkRegistry;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.forest.GroveHandles;
import za.co.neroland.nerotrees.forest.GroveWatch;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/**
 * Tells the owner of a grove, and nobody else, that a tree in it is hurt: an event with the grove's handle and a count,
 * and one alert for as long as any tree of theirs is wounded. The alert is saved by Core, so it names no grove: handles
 * do not outlive a restart, and its words may reach a lock screen.
 */
public final class TreeLinkEvents implements GroveWatch.News {

    static final String ALERT = "tree_hurt";
    static final String ALERT_TEXT = "A tree in your grove is hurt.";

    private final MinecraftServer server;

    public TreeLinkEvents(MinecraftServer server) {
        this.server = server;
    }

    @Override
    public void hurt(UUID owner, long grove, int hurt) {
        if (NeroTreesConfig.linkModuleEnabled()) {
            safely(() -> NeroLinkRegistry.eventBus().publish(LinkEvent.forPlayer(TreeLinkModule.MODULE_ID,
                    TreeLinkModule.TOPIC_HURT, owner, payload(grove, hurt))));
            safely(() -> LinkAlerts.get(server).raise(server, owner, LinkAlert.raise(ALERT, TreeLinkModule.MODULE_ID,
                    LinkAlert.Severity.WARN, ALERT_TEXT)));
        }
    }

    @Override
    public void allWell(UUID owner) {
        safely(() -> LinkAlerts.get(server).dismiss(owner, ALERT));
    }

    static JsonObject payload(long grove, int hurt) {
        JsonObject out = new JsonObject();
        out.addProperty("grove", GroveHandles.of(grove));
        out.addProperty("count", hurt);
        return out;
    }

    private static void safely(Runnable work) {
        try {
            work.run();
        } catch (RuntimeException | LinkageError e) {
            NeroTreesTelemetry.captureHandledException(e, "link-module", "publish");
        }
    }
}
