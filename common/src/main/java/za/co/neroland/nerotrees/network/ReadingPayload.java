package za.co.neroland.nerotrees.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import za.co.neroland.nerotrees.rings.Reading;

/** What a player reads in a tree with a Ring Lens. */
public record ReadingPayload(Reading reading) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ReadingPayload> TYPE = TreeNetwork.payloadType("reading");
    public static final StreamCodec<FriendlyByteBuf, ReadingPayload> CODEC =
            StreamCodec.of((buf, payload) -> buf.writeNbt(payload.reading.save()), ReadingPayload::read);

    private static ReadingPayload read(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return new ReadingPayload(Reading.load(tag == null ? new CompoundTag() : tag));
    }

    @Override
    public CustomPacketPayload.Type<ReadingPayload> type() {
        return TYPE;
    }
}
