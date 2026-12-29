package za.co.neroland.nerotrees.job;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerolandcore.oxygen.BreathableAir;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.compat.Siblings;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/**
 * Airbloom: a bubble of air you can breathe, on worlds that have none, and with Nerospace the first steps of a garden in
 * it. Where NeroTech's machines foul the air, it cleans it.
 */
final class Breathes implements Job {

    /** Three thoughts, so that a slow server does not let anybody choke. */
    private static final int LASTS = 300;

    @Override
    public void thinks(ServerLevel level, HeartBlockEntity tree) {
        boolean elder = tree.data().stage == Stage.ELDER;
        int scrubs = BreathRules.scrubs(NeroTreesConfig.airbloomScrubs(), elder);
        if (scrubs > 0) {
            Siblings.scrub(level, tree.getBlockPos(), scrubs);
        }
        boolean airless = BreathableAir.active() && BreathableAir.airless(level);
        int stage = BreathRules.terraforms(airless, NeroTreesConfig.airbloomTerraforms(), elder);
        if (stage > 0) {
            Siblings.terraform(level, source(tree), tree.getBlockPos(), BreathRules.reach(elder), stage);
        }
        if (airless) {
            BreathableAir.supply(level, source(tree), tree.getBlockPos().above(2),
                    BreathRules.reach(elder), BreathableAir.MAX_PRESSURE, LASTS);
        }
    }

    @Override
    public void ends(ServerLevel level, HeartBlockEntity tree) {
        if (BreathableAir.active()) {
            BreathableAir.withdraw(level, source(tree));
        }
        Siblings.barren(level, source(tree));
    }

    private static Identifier source(HeartBlockEntity tree) {
        BlockPos pos = tree.getBlockPos();
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "airbloom/" + Long.toHexString(pos.asLong()));
    }
}
