package za.co.neroland.nerotrees.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * A line about a tree, shown for a moment through Core's notifications.
 *
 * @param title a translation key; empty for the name of the mod
 * @param text  a translation key
 */
public record NoticePayload(String title, String text) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<NoticePayload> TYPE = TreeNetwork.payloadType("notice");
    public static final StreamCodec<FriendlyByteBuf, NoticePayload> CODEC =
            StreamCodec.of(NoticePayload::write, NoticePayload::read);

    private static void write(FriendlyByteBuf buf, NoticePayload payload) {
        buf.writeUtf(payload.title);
        buf.writeUtf(payload.text);
    }

    private static NoticePayload read(FriendlyByteBuf buf) {
        return new NoticePayload(buf.readUtf(), buf.readUtf());
    }

    @Override
    public CustomPacketPayload.Type<NoticePayload> type() {
        return TYPE;
    }
}
