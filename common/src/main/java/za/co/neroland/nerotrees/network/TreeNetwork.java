package za.co.neroland.nerotrees.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.platform.Services;

/**
 * NeroTrees' own payload channel, {@code nerotrees:main} (the Forge channel name; NeoForge and Fabric register
 * each payload type as {@code nerotrees:<name>}). Every payload is declared in {@link #init()} (common init step 6),
 * before any loader builds its channel; Core's network is never used.
 */
public final class TreeNetwork {

    public record Clientbound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, Consumer<T> handler) { }

    public record Serverbound<T extends CustomPacketPayload>(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) { }

    public static final String CHANNEL = "main";
    public static final String PROTOCOL_VERSION = "1";
    private static final List<Clientbound<?>> CLIENTBOUND = new ArrayList<>();
    private static final List<Serverbound<?>> SERVERBOUND = new ArrayList<>();
    private static final AtomicBoolean DECLARED = new AtomicBoolean();

    private TreeNetwork() {
    }

    //? if >=1.20.5 {
    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path));
    }
    //?} else {
    /*// Before 1.20.5 a payload type also names its class (a rename adds it at each TYPE).
    static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> payloadType(String path, Class<T> payloadClass) {
        return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path),
                payloadClass);
    }
    *///?}

    private static <T extends CustomPacketPayload> void clientbound(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, Consumer<T> handler) {
        CLIENTBOUND.add(new Clientbound<>(type, codec, handler));
    }

    private static <T extends CustomPacketPayload> void serverbound(CustomPacketPayload.Type<T> type,
            StreamCodec<? super FriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
        SERVERBOUND.add(new Serverbound<>(type, codec, handler));
    }

    public static List<Clientbound<?>> clientbound() {
        return Collections.unmodifiableList(CLIENTBOUND);
    }

    public static List<Serverbound<?>> serverbound() {
        return Collections.unmodifiableList(SERVERBOUND);
    }

    public static boolean hasPayloads() {
        return !CLIENTBOUND.isEmpty() || !SERVERBOUND.isEmpty();
    }

    /** Declares every payload once. Common init step 6. */
    public static void init() {
        if (!DECLARED.compareAndSet(false, true)) {
            return;
        }
        clientbound(SpeciesPayload.TYPE, SpeciesPayload.CODEC, payload -> ClientSink.Holder.get().species(payload));
        clientbound(MovePayload.TYPE, MovePayload.CODEC, payload -> ClientSink.Holder.get().move(payload));
        clientbound(NoticePayload.TYPE, NoticePayload.CODEC, payload -> ClientSink.Holder.get().notice(payload));
        clientbound(ReadingPayload.TYPE, ReadingPayload.CODEC,
                payload -> ClientSink.Holder.get().reading(payload.reading(), true));
    }

    /** Client only: sends to the server. Nothing is sent when the server has no matching channel. Never throws. */
    public static void sendToServer(CustomPacketPayload payload) {
        try {
            Services.NETWORK.sendToServer(payload);
        } catch (RuntimeException e) {
            NeroTreesCommon.LOGGER.debug("[NeroTrees] payload not sent");
        }
    }

    /** Sends to one player; false when the client has no NeroTrees channel. Never throws. */
    public static boolean send(ServerPlayer player, CustomPacketPayload payload) {
        try {
            return Services.NETWORK.sendToPlayer(player, payload);
        } catch (RuntimeException e) {
            return false;
        }
    }
}
