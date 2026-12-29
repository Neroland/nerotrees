package za.co.neroland.nerotrees.grove;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import za.co.neroland.nerolandcore.data.SavedDataCompat;
import za.co.neroland.nerolandcore.data.SavedDataRecovery;

import za.co.neroland.nerotrees.NeroTreesCommon;

/**
 * NeroTrees' one saved store that names players, {@code nerotrees:grovekeepers}, on the overworld and read through Core's
 * {@link SavedDataRecovery}. Erased and exported through {@code data.TreePlayerData}. Server thread only.
 */
public final class GroveStore extends SavedData {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "grovekeepers");
    public static final String NAME = ID.toString();
    private static final int SCHEMA = 1;

    private static final Codec<GroveTable.Row> ROW = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("stone").forGetter(GroveTable.Row::stone),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(GroveTable.Row::owner),
            Codec.INT.fieldOf("day").forGetter(GroveTable.Row::day))
            .apply(i, GroveTable.Row::new));

    public static final Codec<GroveStore> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("schema", SCHEMA).forGetter(s -> SCHEMA),
            Codec.LONG.optionalFieldOf("next", 1L).forGetter(s -> s.table.next()),
            ROW.listOf().optionalFieldOf("stones", List.of()).forGetter(s -> s.table.rows()))
            .apply(i, (schema, next, rows) -> new GroveStore(new GroveTable(rows, next))));

    private final GroveTable table;

    public GroveStore() {
        this(new GroveTable());
    }

    public GroveStore(GroveTable table) {
        this.table = table;
    }

    static GroveStore get(MinecraftServer server) {
        return SavedDataRecovery.get(server.overworld(), Types.TYPE, GroveStore::new, NAME);
    }

    /** Refreshes Core's copy of the store, so that an erased player is not in that one either. */
    void backupNow(MinecraftServer server) {
        SavedDataRecovery.backupNow(server.overworld(), Types.TYPE, this, NAME);
    }

    /** Apart, so that tests without a game never build it. */
    private static final class Types {
        private static final SavedDataType<GroveStore> TYPE = SavedDataCompat.type(ID, GroveStore::new, CODEC);
    }

    public GroveTable table() {
        return table;
    }
}
