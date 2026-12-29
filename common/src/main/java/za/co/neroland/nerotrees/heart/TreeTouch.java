package za.co.neroland.nerotrees.heart;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.block.HeartBlock;
import za.co.neroland.nerotrees.block.LivingBlock;

/** Brings what a player does to a living block to the tree it belongs to. The blocks themselves know nothing. */
public final class TreeTouch {

    /** @param tree null for a Heart, which tells itself when it is gone */
    private record Broken(ServerLevel level, @Nullable HeartBlockEntity tree, HeartListener.Cut cut) {
    }

    private static final List<Broken> BROKEN = new ArrayList<>();

    private TreeTouch() {
    }

    /** A player is about to break {@code pos}. The tree hears of it at the end of the tick, if the block really went. */
    public static void broken(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
        boolean heart = state.getBlock() instanceof HeartBlock;
        HeartBlockEntity tree = heart ? null : Groves.treeAt(level, pos, state);
        if (heart || tree != null) {
            BROKEN.add(new Broken(level, tree, new HeartListener.Cut(pos.immutable(), state, player,
                    player.isShiftKeyDown(), player.getMainHandItem().copy())));
        }
    }

    /** Who is breaking this Heart right now. */
    static HeartListener.@Nullable Cut heartCut(ServerLevel level, BlockPos pos) {
        for (Iterator<Broken> it = BROKEN.iterator(); it.hasNext();) {
            Broken broken = it.next();
            if (broken.level() == level && broken.cut().pos().equals(pos)) {
                it.remove();
                return broken.cut();
            }
        }
        return null;
    }

    static void settle(ServerLevel level) {
        if (BROKEN.isEmpty()) {
            return;
        }
        List<Broken> mine = new ArrayList<>();
        BROKEN.removeIf(broken -> broken.level() == level && mine.add(broken));
        for (Broken broken : mine) {
            HeartBlockEntity tree = broken.tree();
            HeartListener.Cut cut = broken.cut();
            if (tree == null || tree.isRemoved() || tree.lifted()
                    || level.getBlockState(cut.pos()).is(cut.state().getBlock())) {
                continue;
            }
            boolean dealt = false;
            for (HeartListener listener : Groves.listeners()) {
                try {
                    if (listener.cut(tree, cut)) {
                        dealt = true;
                        break;
                    }
                } catch (RuntimeException e) {
                    Groves.failed(e, "cut");
                }
            }
            if (!dealt && !tree.lifted()) {
                tree.wasCut(LivingBlock.woody(cut.state()));
            }
        }
    }

    static void forget() {
        BROKEN.clear();
    }

    public static float breakSpeed(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        float out = 1;
        for (Groves.BreakRule rule : Groves.rules()) {
            out *= rule.speed(state, player, level, pos);
        }
        return out;
    }

    /** The same for a block that is not ours: wood or leaves of an ordinary tree, which may be awake. */
    public static InteractionResult useWoken(Level level, BlockPos pos, BlockState state, Player player,
            InteractionHand hand, ItemStack stack) {
        if (state.getBlock() instanceof LivingBlock || !LivingBlock.ofTree(state)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide() && HeartBlockEntity.seen().stream()
                .noneMatch(heart -> heart.woken() && heart.getLevel() == level && heart.has(pos))) {
            return InteractionResult.PASS;
        }
        return use(level, pos, state, player, hand, stack);
    }

    public static InteractionResult use(Level level, BlockPos pos, BlockState state, Player player,
            InteractionHand hand, ItemStack stack) {
        if (!(level instanceof ServerLevel server)) {
            for (HeartListener listener : Groves.listeners()) {
                if (listener.wants(stack)) {
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        }
        HeartBlockEntity tree = player instanceof ServerPlayer ? Groves.treeAt(server, pos, state) : null;
        if (tree == null) {
            return InteractionResult.PASS;
        }
        for (HeartListener listener : Groves.listeners()) {
            try {
                InteractionResult result = listener.use(tree, pos, state, (ServerPlayer) player, hand, stack);
                if (result != InteractionResult.PASS) {
                    return result;
                }
            } catch (RuntimeException e) {
                Groves.failed(e, "use");
            }
        }
        return InteractionResult.PASS;
    }
}
