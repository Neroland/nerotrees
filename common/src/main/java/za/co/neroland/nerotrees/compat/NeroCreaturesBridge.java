package za.co.neroland.nerotrees.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerocreatures.api.WildGroves;

/** The only class that names a NeroCreatures type. */
final class NeroCreaturesBridge {

    private NeroCreaturesBridge() {
    }

    static void goodDay(ServerLevel level, BlockPos grove, double health) {
        WildGroves.goodDay(level, grove, health);
    }

    static boolean offerBough(ServerLevel level, BlockPos site) {
        return WildGroves.offerBough(level, site);
    }
}
