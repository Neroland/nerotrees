package za.co.neroland.nerotrees.grove;

import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.config.NeroTreesConfig;

/** The one way to the store of the Grovekeeper's Stones. Nothing here logs a player. */
public final class GroveRecords {

    private static @Nullable GroveStore detached;

    private GroveRecords() {
    }

    /** For tests: erasure and export without a server use {@code store}. */
    public static void useDetachedForTest(@Nullable GroveStore store) {
        detached = store;
    }

    private static @Nullable GroveStore store(@Nullable MinecraftServer server) {
        return server == null ? detached : GroveStore.get(server);
    }

    private static int today() {
        return (int) (System.currentTimeMillis() / 86_400_000L);
    }

    static long claim(ServerPlayer owner) {
        GroveStore store = GroveStore.get(owner.level().getServer());
        long stone = store.table().claim(owner.getUUID(), today());
        store.setDirty();
        return stone;
    }

    static @Nullable UUID owner(MinecraftServer server, long stone) {
        return stone == 0 ? null : GroveStore.get(server).table().owner(stone);
    }

    static void remove(MinecraftServer server, long stone) {
        GroveStore store = GroveStore.get(server);
        if (store.table().remove(stone)) {
            store.setDirty();
        }
    }

    /** Now and then: owners who are online keep their stones, and those long gone are forgotten. */
    static void sweep(MinecraftServer server) {
        GroveStore store = GroveStore.get(server);
        int today = today();
        boolean changed = false;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            changed |= store.table().seen(player.getUUID(), today);
        }
        boolean gone = store.table().sweep(today, NeroTreesConfig.groveRetentionDays());
        if (changed || gone) {
            store.setDirty();
        }
        if (gone) {
            store.backupNow(server);
        }
    }

    /** Every stone of this player becomes nobody's; then Core's copy is refreshed. */
    public static void erase(@Nullable MinecraftServer server, UUID player) {
        GroveStore store = store(server);
        if (store != null && store.table().erase(player)) {
            store.setDirty();
            if (server != null) {
                store.backupNow(server);
            }
        }
    }

    /** The player's own rows, or null when there are none. */
    public static @Nullable JsonObject export(@Nullable MinecraftServer server, UUID player) {
        GroveStore store = store(server);
        if (store == null || !store.table().mentions(player)) {
            return null;
        }
        JsonArray stones = new JsonArray();
        for (GroveTable.Row row : store.table().of(player)) {
            JsonObject one = new JsonObject();
            one.addProperty("stone", row.stone());
            one.addProperty("last_online", java.time.LocalDate.ofEpochDay(row.day()).toString());
            stones.add(one);
        }
        JsonObject out = new JsonObject();
        out.add("grovekeepers_stones", stones);
        return out;
    }
}
