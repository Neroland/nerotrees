package za.co.neroland.nerotrees.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerospace.api.NerospaceTerraforming;
import za.co.neroland.nerospace.api.TerraformRequest;

/** The only class that names a Nerospace type. */
final class NerospaceBridge {

    private NerospaceBridge() {
    }

    static boolean terraform(ServerLevel level, Identifier id, BlockPos center, int radius, int stage) {
        return NerospaceTerraforming.applyTrusted(level, new TerraformRequest(id, center, radius, stage, 1));
    }

    static boolean barren(ServerLevel level, Identifier id) {
        return NerospaceTerraforming.rollbackTrusted(level, id);
    }
}
