package za.co.neroland.nerotrees.platform;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Loader seam for NeroTrees' own payloads ({@code nerotrees:main}). One implementation per loader. */
public interface NetworkPlatform {

    /** Sends to one player; false when that client has no NeroTrees channel (nothing is sent). */
    boolean sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /** Client only: sends to the server; nothing is sent when the server has no NeroTrees channel. */
    void sendToServer(CustomPacketPayload payload);
}
