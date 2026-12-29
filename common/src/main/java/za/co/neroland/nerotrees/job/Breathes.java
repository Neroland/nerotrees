package za.co.neroland.nerotrees.job;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerolandcore.oxygen.BreathableAir;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/** Airbloom: a bubble of air you can breathe, on worlds that have none. */
final class Breathes implements Job {

    static final int REACH = 8;
    static final int ELDER_REACH = 16;
    /** Three thoughts, so that a slow server does not let anybody choke. */
    private static final int LASTS = 300;

    @Override
    public void thinks(ServerLevel level, HeartBlockEntity tree) {
        if (BreathableAir.active() && BreathableAir.airless(level)) {
            BreathableAir.supply(level, source(tree), tree.getBlockPos().above(2),
                    tree.data().stage == Stage.ELDER ? ELDER_REACH : REACH, BreathableAir.MAX_PRESSURE, LASTS);
        }
    }

    @Override
    public void ends(ServerLevel level, HeartBlockEntity tree) {
        if (BreathableAir.active()) {
            BreathableAir.withdraw(level, source(tree));
        }
    }

    private static Identifier source(HeartBlockEntity tree) {
        BlockPos pos = tree.getBlockPos();
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "airbloom/" + Long.toHexString(pos.asLong()));
    }
}
