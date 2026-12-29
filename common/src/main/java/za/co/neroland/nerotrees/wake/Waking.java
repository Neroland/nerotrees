package za.co.neroland.nerotrees.wake;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.Growth;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.heart.Woken;
import za.co.neroland.nerotrees.progression.TreeMilestones;
import za.co.neroland.nerotrees.registry.ModTags;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * Heartsap on an ordinary tree wakes it. Every log and leaf stays as it is: only the ground under its foot becomes a
 * Heart, which remembers the blocks of the tree ({@link Woken}) and feels, ages and gives for it from then on.
 */
public final class Waking {

    /** Trees from other mods, whose wood is in no tag of ours. */
    private static final String OTHERS = "heartoak";

    private Waking() {
    }

    /** Null when this is not somebody waking a tree. */
    public static @Nullable InteractionResult use(ItemStack stack, UseOnContext context) {
        if (!stack.is(ModTags.HEARTSAP) || context.getPlayer() == null) {
            return null;
        }
        BlockState log = context.getLevel().getBlockState(context.getClickedPos());
        if (!wood(log) || !context.getPlayer().mayUseItemAt(context.getClickedPos(), context.getClickedFace(), stack)) {
            return null;
        }
        if (!(context.getLevel() instanceof ServerLevel level)
                || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        String problem = wake(level, context.getClickedPos(), player,
                context.getClickedFace().getAxis().isHorizontal() ? context.getClickedFace()
                        : player.getDirection().getOpposite());
        if (problem != null) {
            player.sendOverlayMessage(Component.translatable(problem));
            return InteractionResult.FAIL;
        }
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        TreeMilestones.record(player, TreeMilestones.WOKEN_TREE);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static boolean wood(BlockState state) {
        return state.is(BlockTags.LOGS) && !(state.getBlock() instanceof LivingBlock);
    }

    /**
     * @param player who wakes it, asked about the land; null for a tree in the gallery
     * @param way    where its face will look: to whoever woke it
     * @return the text of what is wrong, or null when it is awake
     */
    public static @Nullable String wake(ServerLevel level, BlockPos clicked, @Nullable ServerPlayer player,
            Direction way) {
        Block log = level.getBlockState(clicked).getBlock();
        WakeSearch.Tree tree = WakeSearch.find((x, y, z) -> look(level, clicked.offset(x, y, z), log));
        if (tree == null) {
            return "nerotrees.wake.no_tree";
        }
        BlockPos foot = pos(clicked, tree.foot());
        if (!level.getBlockState(foot.below()).is(ModTags.GROWS_ON)) {
            return "nerotrees.wake.no_ground";
        }
        for (IntArrayList part : List.of(tree.logs(), tree.leaves())) {
            for (int i = 0; i < part.size(); i++) {
                if (player != null && !ClaimChecks.mayInteract(player, level, pos(clicked, part.getInt(i)))) {
                    return "nerotrees.wake.claimed";
                }
            }
        }
        if (player != null && !ClaimChecks.mayInteract(player, level, foot.below())) {
            return "nerotrees.wake.claimed";
        }
        Species species = SpeciesCatalog.of(level.getServer()).get(species(log.defaultBlockState()));
        if (species == null) {
            return "nerotrees.wake.no_tree";
        }
        for (int i = 0; i < tree.logs().size(); i++) {
            if (Groves.treeAt(level, pos(clicked, tree.logs().getInt(i))) != null) {
                return "nerotrees.wake.awake";
            }
        }
        TreeData awake = new TreeData(species.id(), level.getRandom().nextLong());
        awake.woken = woken(level, clicked, tree, way);
        awake.growth = Stage.GROWN;
        awake.shown = Stage.GROWN;
        awake.seen = true;
        awake.stage = Stage.MATURE;
        awake.age = WakeSearch.age(tree.height());
        awake.lived = awake.age;
        while (Growth.blooms(awake.age, awake.blooms, awake.stage)) {
            awake.blooms++;
        }
        awake.water = 100;
        awake.diary.add(Diary.Event.WOKEN, awake.day(), "");
        if (Groves.wake(level, foot.below(), awake) == null) {
            return "nerotrees.wake.no_tree";
        }
        for (IntArrayList part : List.of(tree.leaves(), tree.logs())) {
            for (int i = 0; i < part.size(); i += 6) {
                BlockPos at = pos(clicked, part.getInt(i));
                level.sendParticles(ParticleTypes.WAX_ON, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 3, 0.4, 0.4,
                        0.4, 2);
            }
        }
        level.playSound(null, foot, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.4F);
        return null;
    }

    /** What the tree is made of, counted from the ground under its foot. */
    private static Woken woken(ServerLevel level, BlockPos clicked, WakeSearch.Tree tree, Direction way) {
        IntOpenHashSet trunk = WakeSearch.trunk(tree);
        int x = -Cells.x(tree.foot());
        int y = 1 - Cells.y(tree.foot());
        int z = -Cells.z(tree.foot());
        int[] cells = new int[1 + tree.logs().size() + tree.leaves().size()];
        int[] voxels = new int[cells.length];
        cells[0] = Cells.at(0, 0, 0);
        voxels[0] = Voxel.of(Part.HEART, Voxel.AXIS_Y, 0, 0, 0);
        List<Identifier> kinds = new ArrayList<>();
        IntArrayList logs = new IntArrayList(tree.logs());
        logs.sort((a, b) -> Cells.y(a) != Cells.y(b) ? Integer.compare(Cells.y(a), Cells.y(b)) : Integer.compare(a, b));
        int at = 1;
        for (int i = 0; i < logs.size(); i++) {
            int cell = logs.getInt(i);
            BlockState state = level.getBlockState(pos(clicked, cell));
            int axis = state.hasProperty(RotatedPillarBlock.AXIS) ? state.getValue(RotatedPillarBlock.AXIS).ordinal()
                    : Voxel.AXIS_Y;
            cells[at] = Cells.move(cell, x, y, z);
            voxels[at++] = Voxel.of(Part.LOG, axis, 0, 0, trunk.contains(Cells.move(cell, 0, -Cells.y(cell), 0)) ? 0 : 1);
        }
        for (int i = 0; i < tree.leaves().size(); i++) {
            int cell = tree.leaves().getInt(i);
            Identifier kind = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos(clicked, cell)).getBlock());
            if (!kinds.contains(kind) && kinds.size() < Woken.MOST_KINDS) {
                kinds.add(kind);
            }
            cells[at] = Cells.move(cell, x, y, z);
            voxels[at++] = Voxel.of(Part.LEAF, Voxel.AXIS_Y, Math.max(0, kinds.indexOf(kind)), 0, 1);
        }
        BlockPos ground = pos(clicked, tree.foot()).below();
        return new Woken(BuiltInRegistries.BLOCK.getKey(level.getBlockState(clicked).getBlock()), kinds,
                BuiltInRegistries.BLOCK.getKey(level.getBlockState(ground).getBlock()), cells, voxels,
                way.get2DDataValue() + 2);
    }

    private static int look(ServerLevel level, BlockPos pos, Block log) {
        if (!level.isLoaded(pos)) {
            return WakeSearch.NOTHING;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(log)) {
            return WakeSearch.LOG;
        }
        boolean grew = state.getBlock() instanceof LeavesBlock && !(state.getBlock() instanceof LivingBlock)
                && !state.getValue(LeavesBlock.PERSISTENT);
        return grew ? state.getValue(LeavesBlock.DISTANCE) : WakeSearch.NOTHING;
    }

    private static Identifier species(BlockState log) {
        for (String name : SpeciesContent.SPECIES) {
            if (log.is(TagKey.create(Registries.BLOCK, id("wakes/" + name)))) {
                return id(name);
            }
        }
        return id(OTHERS);
    }

    private static BlockPos pos(BlockPos from, int cell) {
        return from.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path);
    }
}
