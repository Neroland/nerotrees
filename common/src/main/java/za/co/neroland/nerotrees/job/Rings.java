package za.co.neroland.nerotrees.job;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/** Chimewood: its chimes ring when somebody walks past, and in the wind; always in one key, so that it never jars. */
final class Rings implements Job {

    private static final int HEARS = 10;
    /** Two octaves without a half step, in half tones from the middle of a note block. */
    private static final int[] KEY = {-12, -10, -8, -5, -3, 0, 2, 4, 7, 9, 12};

    @Override
    public void second(ServerLevel level, HeartBlockEntity tree, boolean elder) {
        BlockPos heart = tree.getBlockPos();
        boolean somebody = false;
        boolean walks = false;
        for (ServerPlayer player : level.players()) {
            double x = player.getX() - heart.getX();
            double z = player.getZ() - heart.getZ();
            double far = x * x + z * z;
            somebody |= far < 48 * 48;
            walks |= far < HEARS * HEARS && !player.isSpectator() && !player.isShiftKeyDown()
                    && player.getKnownMovement().horizontalDistanceSqr() > 0.002;
        }
        int wind = level.isThundering() ? 2 : level.isRaining() ? 5 : 14;
        if (!somebody || !walks && level.getRandom().nextInt(wind) != 0) {
            return;
        }
        List<BlockPos> chimes = Gifts.places(tree);
        if (chimes.isEmpty()) {
            return;
        }
        BlockPos pos = chimes.get(level.getRandom().nextInt(chimes.size()));
        // A chime keeps its note: it follows from where it hangs.
        int note = KEY[Math.floorMod(tree.cellOf(pos) * 31, KEY.length)];
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, walks ? 0.8F : 0.4F, pitch(note));
        level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 0,
                (note + 12) / 24.0, 0, 0, 1);
    }

    static float pitch(int halfTones) {
        return (float) Math.pow(2, halfTones / 12.0);
    }
}
