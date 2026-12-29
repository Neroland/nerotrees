package za.co.neroland.nerotrees.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.species.SpeciesParser;

/** Every species of the server, as the texts of their files. */
public record SpeciesPayload(List<SpeciesCatalog.Source> species) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SpeciesPayload> TYPE = TreeNetwork.payloadType("species");
    public static final StreamCodec<FriendlyByteBuf, SpeciesPayload> CODEC =
            StreamCodec.of(SpeciesPayload::write, SpeciesPayload::read);

    private static void write(FriendlyByteBuf buf, SpeciesPayload payload) {
        buf.writeVarInt(payload.species.size());
        for (SpeciesCatalog.Source source : payload.species) {
            buf.writeUtf(source.id().toString());
            buf.writeUtf(source.text(), SpeciesParser.LONGEST);
        }
    }

    private static SpeciesPayload read(FriendlyByteBuf buf) {
        int count = Math.min(buf.readVarInt(), SpeciesCatalog.MOST);
        List<SpeciesCatalog.Source> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Identifier id = Identifier.tryParse(buf.readUtf());
            String text = buf.readUtf(SpeciesParser.LONGEST);
            if (id != null) {
                out.add(new SpeciesCatalog.Source(id, text));
            }
        }
        return new SpeciesPayload(out);
    }

    @Override
    public CustomPacketPayload.Type<SpeciesPayload> type() {
        return TYPE;
    }
}
