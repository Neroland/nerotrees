package za.co.neroland.nerotrees.client;

import java.util.List;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.Mood;

/**
 * What else tells the mood of a tree: now and then a mote, a drop or a falling leaf, and close to an elder a soft sound.
 * Only on this screen, and rare on purpose.
 */
final class MoodSigns {

    private static final double SEEN = 32;
    private static final double HEARD = 16;
    /** On average, in ticks. */
    private static final int BREATHES = 300;

    private int felt = -1;
    private int quiet = 100;

    void tick(ClientTree tree, ClientLevel level, RandomSource random) {
        HeartBlockEntity heart = tree.heart();
        boolean news = felt >= 0 && felt != heart.feelings();
        felt = heart.feelings();
        if (tree.away() > SEEN) {
            return;
        }
        if (news) {
            feels(tree, level, random);
        }
        Mood mood = tree.mood();
        if (tree.stage().alive() && !TreeSettings.reducedMotion()) {
            motes(tree, level, mood, random);
        }
        if (tree.stage() == Stage.ELDER && tree.away() < HEARD && --quiet <= 0) {
            quiet = BREATHES + random.nextInt(BREATHES);
            breathes(tree, level, mood, random);
        }
    }

    /** Something has just happened to it. */
    private static void feels(ClientTree tree, ClientLevel level, RandomSource random) {
        switch (tree.heart().feeling()) {
            case HeartBlockEntity.FEELS_JOY -> {
                sound(tree, level, "block.amethyst_block.chime", 0.6F, 1.2F + random.nextFloat() * 0.3F);
                for (int i = 0; i < 8; i++) {
                    atLeaves(tree, level, ParticleTypes.HAPPY_VILLAGER, 0, random);
                }
            }
            case HeartBlockEntity.FEELS_HURT -> {
                sound(tree, level, "block.wood.hit", 0.8F, 0.5F + random.nextFloat() * 0.1F);
                for (int i = 0; i < 6; i++) {
                    atLeaves(tree, level, leaf(tree), 0, random);
                }
            }
            default -> {
                sound(tree, level, "block.azalea_leaves.break", 0.5F, 0.8F + random.nextFloat() * 0.2F);
                for (int i = 0; i < 4; i++) {
                    atLeaves(tree, level, leaf(tree), 0, random);
                }
            }
        }
    }

    private static void motes(ClientTree tree, ClientLevel level, Mood mood, RandomSource random) {
        switch (mood) {
            case THRIVING -> {
                if (random.nextInt(30) == 0) {
                    atLeaves(tree, level, ParticleTypes.HAPPY_VILLAGER, 0, random);
                }
            }
            case DREAMING -> {
                if (random.nextInt(8) == 0) {
                    atLeaves(tree, level, dust(tree.dress().species().sap()), 0.03, random);
                }
            }
            case THIRSTY -> {
                if (random.nextInt(14) == 0) {
                    atLeaves(tree, level, leaf(tree), 0, random);
                }
            }
            case WOUNDED -> {
                if (random.nextInt(10) == 0) {
                    atTrunk(tree, level, random);
                }
            }
            case CONTENT -> { }
        }
    }

    private static void breathes(ClientTree tree, ClientLevel level, Mood mood, RandomSource random) {
        float by = random.nextFloat() * 0.1F;
        switch (mood) {
            case DREAMING -> sound(tree, level, "entity.fox.sleep", 0.35F, 0.5F + by);
            case THIRSTY -> sound(tree, level, "block.wood.step", 0.5F, 0.5F + by);
            case WOUNDED -> sound(tree, level, "block.wood.step", 0.7F, 0.4F + by);
            case THRIVING -> sound(tree, level, "block.azalea_leaves.step", 0.6F, 1.1F + by);
            case CONTENT -> sound(tree, level, "block.azalea_leaves.step", 0.35F, 0.8F + by);
        }
    }

    private static ParticleOptions leaf(ClientTree tree) {
        return new BlockParticleOption(ParticleTypes.BLOCK, tree.dress().leaf(0, 1));
    }

    private static ParticleOptions dust(int colour) {
        //? if >=1.21.2 {
        return new DustParticleOptions(colour, 1);
        //?} else {
        /*return new DustParticleOptions(new org.joml.Vector3f((colour >> 16 & 255) / 255F, (colour >> 8 & 255) / 255F,
                (colour & 255) / 255F), 1);
        *///?}
    }

    /** Somewhere on the outside of the crown. */
    private static void atLeaves(ClientTree tree, ClientLevel level, ParticleOptions what, double up, RandomSource random) {
        List<Plan.Tip> tips = tree.plan().tips();
        BlockPos pos = tree.heart().getBlockPos();
        double x = 0;
        double y = 1;
        double z = 0;
        double size = 1;
        if (!tips.isEmpty()) {
            Plan.Tip tip = tips.get(random.nextInt(tips.size()));
            x = tip.x();
            y = tip.y();
            z = tip.z();
            size = tip.size() + 0.4;
        }
        double angle = random.nextDouble() * Math.PI * 2;
        level.addParticle(what, pos.getX() + 0.5 + x + Math.cos(angle) * size,
                pos.getY() + 0.5 + y + (random.nextDouble() - 0.5) * size,
                pos.getZ() + 0.5 + z + Math.sin(angle) * size, 0, up, 0);
    }

    /** A drop of sap that runs down the bark. */
    private static void atTrunk(ClientTree tree, ClientLevel level, RandomSource random) {
        Plan.Face face = tree.plan().face();
        BlockPos pos = tree.heart().getBlockPos();
        double angle = random.nextDouble() * Math.PI * 2;
        double out = Math.max(0.5, face.radius()) + 0.12;
        double y = random.nextDouble() * Math.max(1, face.y());
        double along = y / Math.max(1, face.y());
        level.addParticle(ParticleTypes.DRIPPING_HONEY, pos.getX() + 0.5 + face.x() * along + Math.cos(angle) * out,
                pos.getY() + 0.5 + y, pos.getZ() + 0.5 + face.z() * along + Math.sin(angle) * out, 0, 0, 0);
    }

    private static void sound(ClientTree tree, ClientLevel level, String id, float loud, float pitch) {
        BlockPos pos = tree.heart().getBlockPos();
        Plan.Face face = tree.plan().face();
        level.playLocalSound(pos.getX() + 0.5 + face.x(), pos.getY() + 0.5 + face.y(), pos.getZ() + 0.5 + face.z(),
                SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id)), SoundSource.BLOCKS, loud, pitch,
                false);
    }
}
