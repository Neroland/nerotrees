package za.co.neroland.nerotrees.wake;

import java.util.List;

import it.unimi.dsi.fastutil.ints.IntArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.ModTags;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * Heartsap on an ordinary tree wakes it: its blocks go, and in the same moment a living tree of the species that goes
 * with its wood, and about as high, begins to grow in its place. Everything goes in one tick, so a crash never leaves
 * half a tree.
 */
public final class Waking {

    /** What wakes a tree. The item is Neroland Core's. */
    public static final TagKey<Item> HEARTSAP = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath("neroland", "heartsap"));
    /** Trees from other mods, whose wood is in no tag of ours. */
    private static final String OTHERS = "heartoak";

    private Waking() {
    }

    /** Null when this is not somebody waking a tree. */
    public static @Nullable InteractionResult use(ItemStack stack, UseOnContext context) {
        if (!stack.is(HEARTSAP) || context.getPlayer() == null) {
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
        String problem = wake(level, context.getClickedPos(), player);
        if (problem != null) {
            player.sendOverlayMessage(Component.translatable(problem));
            return InteractionResult.FAIL;
        }
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private static boolean wood(BlockState state) {
        return state.is(BlockTags.LOGS) && !(state.getBlock() instanceof LivingBlock);
    }

    /** @return the text of what is wrong, or null when it is awake */
    private static @Nullable String wake(ServerLevel level, BlockPos clicked, ServerPlayer player) {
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
                if (!ClaimChecks.mayInteract(player, level, pos(clicked, part.getInt(i)))) {
                    return "nerotrees.wake.claimed";
                }
            }
        }
        Species species = SpeciesCatalog.of(level.getServer()).get(species(log.defaultBlockState()));
        if (species == null) {
            return "nerotrees.wake.no_tree";
        }
        TreeData awake = new TreeData(species.id(), level.getRandom().nextLong());
        awake.growth = WakeSearch.growth(tree.height(), species.shape().height());
        awake.stage = awake.growth >= Stage.MATURE.growth() ? Stage.MATURE : Stage.SAPLING;
        awake.age = WakeSearch.age(awake.growth);
        awake.lived = awake.age;
        awake.water = 100;
        awake.diary.add(Diary.Event.WOKEN, awake.day(), "");
        // Leaves first, or they would all begin to look for their logs.
        for (IntArrayList part : List.of(tree.leaves(), tree.logs())) {
            for (int i = 0; i < part.size(); i++) {
                BlockPos at = pos(clicked, part.getInt(i));
                if (i % 6 == 0) {
                    level.sendParticles(ParticleTypes.WAX_ON, at.getX() + 0.5, at.getY() + 0.5,
                            at.getZ() + 0.5, 3, 0.4, 0.4, 0.4, 2);
                }
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        HeartBlockEntity heart = Groves.place(level, foot, awake, false);
        level.playSound(null, foot, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.4F);
        return heart == null ? "nerotrees.wake.no_tree" : null;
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
