package za.co.neroland.nerotrees.job;

import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.Growth;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.species.Species;

/** Heartoak: an elder mothers its grove. Whatever is not grown yet near it lives every day twice. */
final class Mothers implements Job {

    static final int REACH = 16;

    /** Asked for every young tree when it thinks. */
    static void helps(HeartBlockEntity young, long ticks) {
        TreeData data = young.data();
        if (ticks <= 0 || data.stage.ordinal() >= Stage.MATURE.ordinal() || !data.mood.grows()
                || !(young.getLevel() instanceof ServerLevel level)) {
            return;
        }
        for (HeartBlockEntity mother : Groves.near(level, young.getBlockPos(), REACH)) {
            Species species = mother.species();
            if (mother.data().stage == Stage.ELDER && Jobs.works(mother) && species != null
                    && species.job().toString().equals("nerotrees:heartoak")) {
                data.age = Growth.fed(data.age, ticks / 24_000F * NeroTreesConfig.growthSpeed(), data.stage);
                data.growth = Math.max(data.growth, Growth.at(data.age, data.stage));
                return;
            }
        }
    }
}
