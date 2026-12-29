package za.co.neroland.nerotrees.job;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.registry.ModTags;

/** Every elder: crops near it grow faster, by the very step they take on their own. */
final class Fields {

    static final int REACH = 10;
    static final int UP = 2;
    /** Vanilla lets three of the 4096 blocks of a section grow each tick, and an elder thinks once in 100. */
    private static final float USUAL = 300F / 4096;

    private Fields() {
    }

    /** How many places to look at in one thought, so that a crop grows {@code percent} faster on average. */
    static int places(int percent) {
        int width = 2 * REACH + 1;
        return Math.round(width * width * (2 * UP + 1) * USUAL * percent / 100);
    }

    static void helps(ServerLevel level, HeartBlockEntity elder) {
        Around.some(level, elder, REACH, UP, places(NeroTreesConfig.cropHelp()), pos -> {
            BlockState crop = level.getBlockState(pos);
            if (crop.is(ModTags.ELDERS_HELP) && crop.isRandomlyTicking()) {
                crop.randomTick(level, pos.immutable(), level.getRandom());
            }
        });
    }
}
