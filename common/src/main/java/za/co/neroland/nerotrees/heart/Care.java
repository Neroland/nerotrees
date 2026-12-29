package za.co.neroland.nerotrees.heart;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.registry.ModTags;
import za.co.neroland.nerotrees.registry.content.GiftContent;

/** The plain care every tree takes from a player's hand: bone meal and other fertilisers, a bucket of water and a sun melon. */
final class Care implements HeartListener {

    /** How many days one helping makes up for. */
    private static final float MEAL = 0.25F;
    /** How much water is in a sun melon, out of 100. */
    private static final float MELON = 50;

    @Override
    public boolean wants(ItemStack stack) {
        return stack.is(ModTags.FERTILISER) || stack.is(Items.WATER_BUCKET) || melon(stack);
    }

    private static boolean melon(ItemStack stack) {
        return stack.is(GiftContent.gift("sun_melon").asItem());
    }

    @Override
    public InteractionResult use(HeartBlockEntity tree, BlockPos pos, BlockState state, ServerPlayer player,
            InteractionHand hand, ItemStack stack) {
        if (stack.is(ModTags.FERTILISER) && tree.feed(MEAL)) {
            if (!player.hasInfiniteMaterials()) {
                stack.shrink(1);
            }
            player.level().levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
            return InteractionResult.SUCCESS_SERVER;
        }
        if (stack.is(Items.WATER_BUCKET) && tree.water(100)) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            player.level().playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 1);
            return InteractionResult.SUCCESS_SERVER;
        }
        if (melon(stack) && tree.water(MELON)) {
            stack.consume(1, player);
            player.level().playSound(null, pos, SoundEvents.HONEY_DRINK.value(), SoundSource.BLOCKS, 1, 1);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }
}
