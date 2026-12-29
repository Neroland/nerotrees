package za.co.neroland.nerotrees.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerosecurity.api.SecurityAccess;

/** The only class that names a NeroSecurity type. */
final class NeroSecurityBridge {

    private NeroSecurityBridge() {
    }

    static boolean mayOpen(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return SecurityAccess.mayOpen(player, level, pos);
    }
}
