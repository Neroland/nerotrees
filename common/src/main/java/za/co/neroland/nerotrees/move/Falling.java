package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.rings.Slices;

/** Lets a tree without a face fall as one when a player cuts through its trunk. An elder never falls. */
final class Falling implements HeartListener {

    @Override
    public boolean cut(HeartBlockEntity tree, Cut cut) {
        Plan plan = tree.plan();
        return plan != null && trunk(plan, tree.cellOf(cut.pos())) && begin(tree, cut, false);
    }

    @Override
    public boolean gone(HeartBlockEntity tree, @Nullable Cut cut) {
        return cut != null && begin(tree, cut, true);
    }

    /** Whether a cut there goes through the foot of the trunk. */
    private static boolean trunk(Plan plan, int cell) {
        int voxel = plan.voxel(cell);
        return voxel >= 0 && Voxel.part(voxel).wooden() && Voxel.limb(voxel) == 0 && Cells.y(cell) >= 0
                && Cells.y(cell) <= FallRules.foot(plan.height());
    }

    private static boolean begin(HeartBlockEntity tree, Cut cut, boolean heart) {
        if (cut.sneaking() || !tree.data().stage.falls() || tree.lifted() || !NeroTreesConfig.treesFall()
                || !(cut.player().level() instanceof ServerLevel level) || tree.getLevel() != level
                || !GroveGuard.mayTouch(cut.player(), level, tree.getBlockPos())) {
            return false;
        }
        List<Piece> pieces = Handling.tree(level, tree, tree.getBlockState());
        if (pieces == null) {
            return false;
        }
        BlockPos at = Fall.foot(tree);
        if (heart || tree.woken()) {
            // It is in the ground, or has dropped what it drops already.
            pieces.removeIf(piece -> piece.cell() == Cells.at(0, 0, 0));
        }
        if (tree.woken()) {
            pieces.replaceAll(piece -> new Piece(Cells.move(piece.cell(), 0, -1, 0), piece.state(), piece.under(),
                    piece.more(), piece.load()));
        }
        Load load = Load.of(level, at, pieces, 0);
        if (load.built() || pieces.isEmpty()) {
            return false;
        }
        ServerPlayer player = cut.player();
        if (ClaimChecks.active()) {
            for (Piece piece : pieces) {
                if (Cells.y(piece.cell()) >= 0 && !ClaimChecks.mayInteract(player, level, Move.at(at, piece.cell()))) {
                    return false;
                }
            }
        }
        pieces.addAll(load.pieces());
        Fall fall = Fall.of(level, tree, pieces, player, cut.tool());
        if (fall == null) {
            return false;
        }
        if (!player.hasInfiniteMaterials()) {
            Slices.leave(level, cut.pos(), tree);
        }
        Groves.felled(tree);
        if (tree.woken()) {
            Groves.sleep(level, tree);
        }
        tree.lift();
        fall.write();
        Moves.add(fall);
        return true;
    }

    /** A cut that brings down a whole tree takes longer. Both sides. */
    static float speed(BlockState state, Player player, BlockGetter in, BlockPos pos) {
        if (player.isShiftKeyDown() || !LivingBlock.woody(state)
                || !NeroTreesConfig.treesFall()) {
            return 1;
        }
        HeartBlockEntity tree = null;
        if (player.level() instanceof ServerLevel level) {
            tree = Groves.treeAt(level, pos, state);
        } else {
            for (HeartBlockEntity heart : HeartBlockEntity.seen()) {
                if (heart.getLevel() == player.level() && Math.abs(heart.getBlockPos().getX() - pos.getX()) < 6
                        && Math.abs(heart.getBlockPos().getZ() - pos.getZ()) < 6 && heart.has(pos)) {
                    tree = heart;
                }
            }
        }
        Plan plan = tree == null || !tree.data().stage.falls() ? null : tree.plan();
        if (plan == null || !trunk(plan, tree.cellOf(pos))) {
            return 1;
        }
        int wood = 0;
        for (int cell : plan.order()) {
            if (!Voxel.part(plan.voxel(cell)).wooden()) {
                break;
            }
            wood++;
        }
        return FallRules.cut(wood);
    }

    /** What a piece drops when {@code tool} cuts it. */
    static List<ItemStack> loot(ServerLevel level, BlockPos heart, Piece piece, @Nullable ServerPlayer player, ItemStack tool) {
        BlockPos pos = Move.at(heart, piece.cell());
        BlockEntity entity = piece.more() == null ? null
                : BlockEntity.loadStatic(pos, piece.state(), piece.more().copy(), level.registryAccess());
        return Block.getDrops(piece.state(), level, pos, entity, player, tool);
    }

    /** Adds {@code stack} to those that already lie there. */
    static void add(List<ItemStack> to, ItemStack stack) {
        for (ItemStack lies : to) {
            //? if >=1.20.5 {
            boolean same = ItemStack.isSameItemSameComponents(lies, stack);
            //?} else {
            /*boolean same = ItemStack.isSameItemSameTags(lies, stack);
            *///?}
            int more = same ? Math.min(stack.getCount(), lies.getMaxStackSize() - lies.getCount()) : 0;
            lies.grow(more);
            stack.shrink(more);
            if (stack.isEmpty()) {
                return;
            }
        }
        to.add(stack);
    }

    /** Which drops are from that tree. */
    private static String mark(Move move) {
        return "nerotrees.fall." + move.id;
    }

    /** Takes back the drops of a tree that is about to fall once more: some may have been saved before the game crashed. */
    static void takeBack(ServerLevel level, Move move) {
        String mark = mark(move);
        level.getEntitiesOfClass(ItemEntity.class, new AABB(move.from).inflate(64), item -> item.entityTags().contains(mark))
                .forEach(ItemEntity::discard);
    }

    /** Lets everything lie where the tree stood: nobody saw which way it fell. */
    static void drop(ServerLevel level, BlockPos heart, List<Piece> pieces, Move move) {
        Map<Integer, List<ItemStack>> out = new HashMap<>();
        for (Piece piece : pieces) {
            for (ItemStack stack : loot(level, heart, piece, null, ItemStack.EMPTY)) {
                add(out.computeIfAbsent(0, key -> new ArrayList<>()), stack);
            }
        }
        out.values().forEach(all -> all.forEach(stack -> spawn(level, heart.getX() + 0.5, heart.getY() + 1,
                heart.getZ() + 0.5, stack, move)));
    }

    static void spawn(ServerLevel level, double x, double y, double z, ItemStack stack, Move move) {
        ItemEntity item = new ItemEntity(level, x, y, z, stack);
        item.setDefaultPickUpDelay();
        item.addTag(mark(move));
        level.addFreshEntity(item);
    }
}
