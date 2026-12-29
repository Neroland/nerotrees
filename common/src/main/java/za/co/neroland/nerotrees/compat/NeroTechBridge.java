package za.co.neroland.nerotrees.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerotech.pollution.PollutionManager;

/** The only class that names a NeroTech type. */
final class NeroTechBridge {

    private NeroTechBridge() {
    }

    static int scrub(ServerLevel level, BlockPos pos, int amount) {
        return PollutionManager.scrub(level, pos, amount, 0);
    }
}
