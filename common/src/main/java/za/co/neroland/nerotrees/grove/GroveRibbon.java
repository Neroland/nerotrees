package za.co.neroland.nerotrees.grove;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.registry.content.GroveContent;

/** A ribbon around a tree tells every Grove Tender to leave it standing. */
public final class GroveRibbon implements HeartListener {

    private static final String KEY = "ribbon";

    public static boolean tied(HeartBlockEntity tree) {
        return Tags.number(tree.data().more, KEY, 0) != 0;
    }

    @Override
    public boolean wants(ItemStack stack) {
        return stack.is(GroveContent.RIBBON.get());
    }

    @Override
    public InteractionResult use(HeartBlockEntity tree, BlockPos pos, BlockState state, ServerPlayer player,
            InteractionHand hand, ItemStack stack) {
        if (!wants(stack) || !(tree.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.PASS;
        }
        boolean off = tied(tree);
        if (off) {
            tree.data().more.remove(KEY);
            if (!player.getAbilities().instabuild) {
                stack.grow(1);
            }
        } else {
            tree.data().more.putInt(KEY, 1);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        tree.changed();
        level.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, off ? 1 : 5, 0.8,
                0.4, 0.8, 0);
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 1, off ? 0.9F : 1.3F);
        player.sendOverlayMessage(Component.translatable("nerotrees.ribbon." + (off ? "off" : "on")));
        return InteractionResult.SUCCESS;
    }

    /** The ribbon falls down with the tree. */
    @Override
    public boolean gone(HeartBlockEntity tree, @Nullable Cut cut) {
        if (tied(tree) && tree.getLevel() instanceof ServerLevel level) {
            tree.data().more.remove(KEY);
            Block.popResource(level, tree.getBlockPos(), new ItemStack(GroveContent.RIBBON.get()));
        }
        return false;
    }
}
