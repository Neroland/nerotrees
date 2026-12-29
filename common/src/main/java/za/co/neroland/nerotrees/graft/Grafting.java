package za.co.neroland.nerotrees.graft;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.gift.GiftRules;
import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.progression.TreeMilestones;
import za.co.neroland.nerotrees.registry.content.GiftContent;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/** The Grafting Knife cuts a branch from the leaves of a grown tree, and a graft is tied to any part of another one. */
public final class Grafting implements HeartListener {

    /** What a cut costs the tree. Three in a row leave it wounded. */
    private static final float CUT = 2;

    @Override
    public boolean wants(ItemStack stack) {
        return stack.is(GiftContent.KNIFE.get()) || stack.getItem() instanceof GraftItem;
    }

    @Override
    public InteractionResult use(HeartBlockEntity tree, BlockPos pos, BlockState state, ServerPlayer player,
            InteractionHand hand, ItemStack stack) {
        if (!wants(stack) || !(tree.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.PASS;
        }
        if (!GroveGuard.mayTouch(player, level, tree.getBlockPos())) {
            GroveGuard.tell(player, "nerotrees.stone.refused");
            return InteractionResult.FAIL;
        }
        String refused = !ClaimChecks.mayInteract(player, level, pos) ? "land" : tree.woken() ? "graft.woken"
                : tree.data().stage.ordinal() < Stage.MATURE.ordinal() || tree.data().stage == Stage.ANCESTOR ? "graft.young"
                : tree.data().mood == Mood.WOUNDED ? "graft.wounded" : null;
        if (refused == null) {
            refused = stack.getItem() instanceof GraftItem graft ? tie(tree, graft) : cut(level, tree, pos, state, player);
        }
        if (refused != null) {
            player.sendOverlayMessage(Component.translatable("message.nerotrees." + refused));
            return InteractionResult.FAIL;
        }
        if (stack.getItem() instanceof GraftItem) {
            if (!player.hasInfiniteMaterials()) {
                stack.shrink(1);
            }
            level.playSound(null, pos, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1, 0.9F);
            player.sendOverlayMessage(Component.translatable("message.nerotrees.graft.done"));
            TreeMilestones.record(player, TreeMilestones.FIRST_GRAFT);
        } else {
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1, 1.1F);
        }
        return InteractionResult.SUCCESS;
    }

    private static @Nullable String cut(ServerLevel level, HeartBlockEntity tree, BlockPos pos, BlockState state,
            ServerPlayer player) {
        Plan plan = tree.plan();
        if (plan == null || !(state.getBlock() instanceof LivingBlock block) || block.wooden()) {
            return "graft.none";
        }
        int voxel = plan.voxel(tree.cellOf(pos));
        int limb = voxel < 0 ? 0 : Voxel.graft(voxel);
        TreeData data = tree.data();
        Item graft = GiftContent.graftOf(limb > 0 && limb <= data.grafts.size() ? data.grafts.get(limb - 1) : data.leaves);
        if (graft == null) {
            return "graft.none";
        }
        tree.hurt(CUT, Diary.Event.CUT);
        Gifts.give(player, new ItemStack(graft));
        return null;
    }

    /** Ties a graft on, whoever does it. The reason why not, or null when it holds. */
    public static @Nullable String tie(HeartBlockEntity tree, GraftItem graft) {
        TreeData data = tree.data();
        if (tree.woken()) {
            return "graft.woken";
        }
        if (data.grafts.size() >= Body.MOST_GRAFTS) {
            return "graft.full";
        }
        Identifier kind = graft.species();
        if (tree.getLevel() == null) {
            return "graft.young";
        }
        Species own = SpeciesCatalog.of(tree.getLevel()).get(data.gift);
        boolean larder = graft.larder() && own != null && Gifts.larder(own.gift());
        if (larder) {
            int there = 0;
            for (Identifier on : data.grafts) {
                there += on.equals(kind) ? 1 : 0;
            }
            if (GiftRules.food(own.gift(), Gifts.FOODS, there) == null) {
                return "graft.foods";
            }
        } else if (kind.equals(data.species) || data.grafts.contains(kind)) {
            return "graft.same";
        }
        return tree.addGraft(kind) ? null : "graft.young";
    }
}
