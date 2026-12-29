package za.co.neroland.nerotrees.data;

import za.co.neroland.nerolandcore.data.PlayerDataErasure;
import za.co.neroland.nerolandcore.data.PlayerDataExport;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.grove.GroveRecords;

/** NeroTrees' part of Core's player-data erasure and export: who owns which Grovekeeper's Stone, and nothing else. */
public final class TreePlayerData {

    private TreePlayerData() {
    }

    public static void init() {
        PlayerDataErasure.register(GroveRecords::erase);
        PlayerDataExport.register(NeroTreesCommon.MOD_ID, GroveRecords::export);
    }
}
