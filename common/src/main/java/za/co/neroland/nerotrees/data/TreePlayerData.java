package za.co.neroland.nerotrees.data;

import za.co.neroland.nerolandcore.data.PlayerDataErasure;
import za.co.neroland.nerolandcore.data.PlayerDataExport;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.ancestor.Openings;
import za.co.neroland.nerotrees.forest.ForestTies;
import za.co.neroland.nerotrees.grove.GroveRecords;

/** NeroTrees' part of Core's player-data erasure and export: who owns which Grovekeeper's Stone, and nothing else. */
public final class TreePlayerData {

    private TreePlayerData() {
    }

    public static void init() {
        PlayerDataErasure.register((server, player) -> {
            // What only the running game remembers goes too: rooms visited, groves watched, a question to an elder.
            ForestTies.forget(player);
            Openings.forget(player);
            GroveRecords.erase(server, player);
        });
        PlayerDataExport.register(NeroTreesCommon.MOD_ID, GroveRecords::export);
    }
}
