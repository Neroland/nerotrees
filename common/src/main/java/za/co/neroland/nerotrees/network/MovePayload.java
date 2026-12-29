package za.co.neroland.nerotrees.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * What a client has to know about a moving tree to draw it by itself from now on.
 *
 * @param entity the number of the {@link za.co.neroland.nerotrees.move.MovingTree}
 * @param tree   as {@link za.co.neroland.nerotrees.move.MovingTree} writes it; no player is in it
 */
public record MovePayload(int entity, CompoundTag tree) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<MovePayload> TYPE = TreeNetwork.payloadType("move");
    public static final StreamCodec<FriendlyByteBuf, MovePayload> CODEC =
            StreamCodec.of(MovePayload::write, MovePayload::read);

    private static void write(FriendlyByteBuf buf, MovePayload payload) {
        buf.writeVarInt(payload.entity);
        buf.writeNbt(payload.tree);
    }

    private static MovePayload read(FriendlyByteBuf buf) {
        int entity = buf.readVarInt();
        CompoundTag tree = buf.readNbt();
        return new MovePayload(entity, tree == null ? new CompoundTag() : tree);
    }

    @Override
    public CustomPacketPayload.Type<MovePayload> type() {
        return TYPE;
    }
}
