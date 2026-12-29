package za.co.neroland.nerotrees.rings;

import net.minecraft.core.BlockPos;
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
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.item.RingSliceItem;
import za.co.neroland.nerotrees.network.ReadingPayload;
import za.co.neroland.nerotrees.network.TreeNetwork;
import za.co.neroland.nerotrees.progression.TreeMilestones;
import za.co.neroland.nerotrees.registry.content.RingContent;

/** Reads trees: a Ring Lens on one that stands, a Ring Slice from one that is cut. */
public final class Slices implements HeartListener {

    private static final String KEY = "slice";

    /**
     * Leaves a Ring Slice of {@code tree} at {@code pos}, unless it gave one this season already or is too young to
     * have rings. For whoever cuts, fells or takes down a tree; call it while the tree still knows everything.
     */
    public static boolean leave(ServerLevel level, BlockPos pos, HeartBlockEntity tree) {
        int season = tree.data().day() / Rings.SEASON;
        if (tree.data().stage.ordinal() < Stage.MATURE.ordinal()
                || Tags.number(tree.data().more, KEY, -1) == season) {
            return false;
        }
        tree.data().more.putInt(KEY, season);
        tree.changed();
        Block.popResource(level, pos, RingSliceItem.of(Reading.of(tree)));
        return true;
    }

    @Override
    public boolean cut(HeartBlockEntity tree, Cut cut) {
        Plan plan = tree.plan();
        int cell = tree.cellOf(cut.pos());
        if (plan != null && plan.has(cell) && Voxel.part(plan.voxel(cell)) == Part.LOG
                && Voxel.limb(plan.voxel(cell)) == 0) {
            leave(tree, cut);
        }
        return false;
    }

    @Override
    public boolean gone(HeartBlockEntity tree, @Nullable Cut cut) {
        if (cut != null) {
            leave(tree, cut);
        }
        return false;
    }

    private static void leave(HeartBlockEntity tree, Cut cut) {
        if (!cut.player().hasInfiniteMaterials() && cut.player().level() instanceof ServerLevel level) {
            leave(level, cut.pos(), tree);
        }
    }

    @Override
    public boolean wants(ItemStack stack) {
        return stack.is(RingContent.RING_LENS.get());
    }

    @Override
    public InteractionResult use(HeartBlockEntity tree, BlockPos pos, BlockState state, ServerPlayer player,
            InteractionHand hand, ItemStack stack) {
        if (!wants(stack)) {
            return InteractionResult.PASS;
        }
        TreeNetwork.send(player, new ReadingPayload(Reading.of(tree)));
        TreeMilestones.record(player, TreeMilestones.READ_RINGS);
        TreeMilestones.met(player, tree);
        player.level().playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.7F, 0.9F);
        return InteractionResult.SUCCESS_SERVER;
    }
}
