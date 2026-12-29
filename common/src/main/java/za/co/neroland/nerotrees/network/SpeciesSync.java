package za.co.neroland.nerotrees.network;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerotrees.species.SpeciesCatalog;

/** Sends every player the species once after they join, and again after the data packs were reloaded. */
public final class SpeciesSync {

    /** Which catalog each connection has had. */
    private static final Map<Object, SpeciesCatalog> SENT = new WeakHashMap<>();

    private SpeciesSync() {
    }

    public static void tick(MinecraftServer server) {
        SpeciesCatalog now = SpeciesCatalog.of(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.connection != null && SENT.get(player.connection) != now) {
                SENT.put(player.connection, now);
                TreeNetwork.send(player, new SpeciesPayload(now.sources()));
            }
        }
    }
}
