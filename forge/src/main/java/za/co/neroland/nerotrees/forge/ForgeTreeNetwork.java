package za.co.neroland.nerotrees.forge;

//? if >=1.20.5 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.payload.PayloadFlow;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.network.TreeNetwork;
import za.co.neroland.nerotrees.platform.NetworkPlatform;

// Forge registration of NeroTrees' payloads on one optional bidirectional channel, nerotrees:main, and the
// NetworkPlatform seam. Built right after common init (Forge seals a channel at build()).
public final class ForgeTreeNetwork implements NetworkPlatform {

    private static Channel<CustomPacketPayload> channel;

    public static void register() {
        if (!TreeNetwork.hasPayloads()) {
            return;
        }
        PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> play =
                ChannelBuilder.named(Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, TreeNetwork.CHANNEL))
                        .optional()
                        .payloadChannel()
                        .play()
                        .bidirectional();
        for (TreeNetwork.Clientbound<?> cb : TreeNetwork.clientbound()) {
            registerClientbound(play, cb);
        }
        for (TreeNetwork.Serverbound<?> sb : TreeNetwork.serverbound()) {
            registerServerbound(play, sb);
        }
        channel = play.build();
    }

    private static <T extends CustomPacketPayload> void registerClientbound(
            PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> play, TreeNetwork.Clientbound<T> cb) {
        // One bidirectional flow: a clientbound payload is only accepted from the server (no sender).
        play.addMain(cb.type(), registryCodec(cb.codec()), (payload, context) -> {
            if (context.getSender() == null) {
                cb.handler().accept(payload);
            }
        });
    }

    private static <T extends CustomPacketPayload> void registerServerbound(
            PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> play, TreeNetwork.Serverbound<T> sb) {
        play.addMain(sb.type(), registryCodec(sb.codec()), (payload, context) -> {
            if (context.getSender() instanceof ServerPlayer serverPlayer) {
                sb.handler().accept(payload, serverPlayer);
            }
        });
    }

    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayload> StreamCodec<RegistryFriendlyByteBuf, T> registryCodec(
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        return (StreamCodec<RegistryFriendlyByteBuf, T>) codec;
    }

    @Override
    public boolean sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (channel == null || !channel.isRemotePresent(player.connection.getConnection())) {
            return false;
        }
        channel.send(payload, PacketDistributor.PLAYER.with(player));
        return true;
    }

    @Override
    public void sendToServer(CustomPacketPayload payload) {
        if (channel != null) {
            channel.send(payload, PacketDistributor.SERVER.noArg());
        }
    }
}
//?} else if >=1.20.2 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.SimpleChannel;

import za.co.neroland.nerolandcore.network.legacy.LegacyPayload;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.network.TreeNetwork;
import za.co.neroland.nerotrees.platform.NetworkPlatform;

// Before 1.20.5 Forge's channels carry message classes: one optional simple channel, nerotrees:main, with each payload
// numbered by its place in the declared lists (clientbound first) and written through its declared codec. Two whole
// variants rather than nested blocks: Stonecutter does not open a branch that holds a nested condition.
public final class ForgeTreeNetwork implements NetworkPlatform {

    private static final int PROTOCOL_VERSION = Integer.parseInt(TreeNetwork.PROTOCOL_VERSION);
    private static SimpleChannel channel;

    public static void register() {
        if (!TreeNetwork.hasPayloads()) {
            return;
        }
        ResourceLocation name = new ResourceLocation(NeroTreesCommon.MOD_ID, TreeNetwork.CHANNEL);
        channel = ChannelBuilder.named(name).networkProtocolVersion(PROTOCOL_VERSION).optional().simpleChannel();
        int id = 0;
        for (TreeNetwork.Clientbound<?> cb : TreeNetwork.clientbound()) {
            registerClientbound(cb, id++);
        }
        for (TreeNetwork.Serverbound<?> sb : TreeNetwork.serverbound()) {
            registerServerbound(sb, id++);
        }
    }

    private static <T extends LegacyPayload> void registerClientbound(TreeNetwork.Clientbound<T> cb, int id) {
        channel.messageBuilder(cb.type().payloadClass(), id, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((payload, buffer) -> cb.codec().encode(buffer, payload))
                .decoder(cb.codec()::decode)
                .consumerMainThread((payload, context) -> cb.handler().accept(payload))
                .add();
    }

    private static <T extends LegacyPayload> void registerServerbound(TreeNetwork.Serverbound<T> sb, int id) {
        channel.messageBuilder(sb.type().payloadClass(), id, NetworkDirection.PLAY_TO_SERVER)
                .encoder((payload, buffer) -> sb.codec().encode(buffer, payload))
                .decoder(sb.codec()::decode)
                .consumerMainThread((payload, context) -> {
                    ServerPlayer player = context.getSender();
                    if (player != null) {
                        sb.handler().accept(payload, player);
                    }
                })
                .add();
    }

    @Override
    public boolean sendToPlayer(ServerPlayer player, LegacyPayload payload) {
        var connection = player.connection.getConnection();
        if (channel == null || !channel.isRemotePresent(connection)) {
            return false;
        }
        channel.send(payload, connection);
        return true;
    }

    @Override
    public void sendToServer(LegacyPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (channel != null && connection != null && channel.isRemotePresent(connection.getConnection())) {
            channel.send(payload, connection.getConnection());
        }
    }
}
*///?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import za.co.neroland.nerolandcore.network.legacy.LegacyPayload;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.network.TreeNetwork;
import za.co.neroland.nerotrees.platform.NetworkPlatform;

// Before 1.20.2 the channel comes from NetworkRegistry, and the context and connection are reached the older way.
public final class ForgeTreeNetwork implements NetworkPlatform {

    private static final int PROTOCOL_VERSION = Integer.parseInt(TreeNetwork.PROTOCOL_VERSION);
    private static SimpleChannel channel;

    public static void register() {
        if (!TreeNetwork.hasPayloads()) {
            return;
        }
        ResourceLocation name = new ResourceLocation(NeroTreesCommon.MOD_ID, TreeNetwork.CHANNEL);
        channel = NetworkRegistry.newSimpleChannel(name, () -> Integer.toString(PROTOCOL_VERSION),
                ForgeTreeNetwork::acceptVersion, ForgeTreeNetwork::acceptVersion);
        int id = 0;
        for (TreeNetwork.Clientbound<?> cb : TreeNetwork.clientbound()) {
            registerClientbound(cb, id++);
        }
        for (TreeNetwork.Serverbound<?> sb : TreeNetwork.serverbound()) {
            registerServerbound(sb, id++);
        }
    }

    private static boolean acceptVersion(String version) {
        return Integer.toString(PROTOCOL_VERSION).equals(version) || NetworkRegistry.ABSENT.version().equals(version)
                || NetworkRegistry.ACCEPTVANILLA.equals(version);
    }

    private static <T extends LegacyPayload> void registerClientbound(TreeNetwork.Clientbound<T> cb, int id) {
        channel.messageBuilder(cb.type().payloadClass(), id, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((payload, buffer) -> cb.codec().encode(buffer, payload))
                .decoder(cb.codec()::decode)
                .consumerMainThread((payload, context) -> cb.handler().accept(payload))
                .add();
    }

    private static <T extends LegacyPayload> void registerServerbound(TreeNetwork.Serverbound<T> sb, int id) {
        channel.messageBuilder(sb.type().payloadClass(), id, NetworkDirection.PLAY_TO_SERVER)
                .encoder((payload, buffer) -> sb.codec().encode(buffer, payload))
                .decoder(sb.codec()::decode)
                .consumerMainThread((payload, context) -> {
                    ServerPlayer player = context.get().getSender();
                    if (player != null) {
                        sb.handler().accept(payload, player);
                    }
                })
                .add();
    }

    @Override
    public boolean sendToPlayer(ServerPlayer player, LegacyPayload payload) {
        var connection = player.connection.connection;
        if (channel == null || !channel.isRemotePresent(connection)) {
            return false;
        }
        channel.send(PacketDistributor.PLAYER.with(() -> player), payload);
        return true;
    }

    @Override
    public void sendToServer(LegacyPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (channel != null && connection != null && channel.isRemotePresent(connection.getConnection())) {
            channel.sendToServer(payload);
        }
    }
}
*///?}
