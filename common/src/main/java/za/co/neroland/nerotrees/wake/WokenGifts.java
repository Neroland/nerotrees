package za.co.neroland.nerotrees.wake;

import java.util.Map;

import it.unimi.dsi.fastutil.ints.IntArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.gift.GiftRules;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.heart.Woken;
import za.co.neroland.nerotrees.hollow.RootHollowBlockEntity;

/** What a woken tree gives: now and then something small of its own kind drops out of its crown. */
public final class WokenGifts implements HeartListener {

    private static final String KEY = "woken_gift";
    private static final float DAY = 24_000;
    /** After a long time away it has this many at most. */
    private static final int MOST = 3;
    /** By what the name of the wood begins with. Other woods give what their own leaves drop. */
    private static final Map<String, String> GIVES = Map.of("oak", "apple", "dark_oak", "apple", "cherry", "pink_petals",
            "jungle", "cocoa_beans", "spruce", "sweet_berries", "birch", "honeycomb", "mangrove", "mangrove_propagule",
            "pale_oak", "resin_clump", "acacia", "honeycomb");

    @Override
    public void thinks(HeartBlockEntity tree, long ticks) {
        Woken woken = tree.data().woken;
        if (woken == null || !(tree.getLevel() instanceof ServerLevel level) || tree.data().stage == Stage.SEED) {
            return;
        }
        float had = Tags.real(tree.data().more, KEY, 0);
        int slots = tree.data().stage == Stage.ELDER ? 4 : 2;
        float now = Math.min(MOST, had + slots
                * GiftRules.ripens(ticks / DAY, tree.data().mood.gifts(), NeroTreesConfig.giftSpeed()));
        while (now >= 1) {
            now--;
            give(level, tree, woken);
        }
        if (now != had) {
            tree.data().more.putFloat(KEY, now);
        }
    }

    private static void give(ServerLevel level, HeartBlockEntity tree, Woken woken) {
        RandomSource random = level.getRandom();
        ItemStack gift = gift(level, tree, woken);
        if (gift.isEmpty()) {
            return;
        }
        for (RootHollowBlockEntity hollow : RootHollowBlockEntity.near(level, tree.getBlockPos())) {
            if (hollow.gather(gift.copy())) {
                return;
            }
        }
        Plan plan = woken.plan();
        IntArrayList leaves = new IntArrayList();
        for (int cell : plan.order()) {
            if (Voxel.part(plan.voxel(cell)) == Part.LEAF) {
                leaves.add(cell);
            }
        }
        for (int i = 0; i < 24 && !leaves.isEmpty(); i++) {
            BlockPos leaf = tree.posOf(leaves.getInt(random.nextInt(leaves.size())));
            BlockPos below = leaf.below();
            if (level.isLoaded(leaf) && woken.isGreen(level.getBlockState(leaf)) && level.getBlockState(below).isAir()) {
                ItemEntity item = new ItemEntity(level, below.getX() + 0.5, below.getY() + 0.6, below.getZ() + 0.5, gift);
                item.setDeltaMovement(0, 0, 0);
                item.setDefaultPickUpDelay();
                level.addFreshEntity(item);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, below.getX() + 0.5, below.getY() + 0.7,
                        below.getZ() + 0.5, 4, 0.3, 0.2, 0.3, 0);
                return;
            }
        }
    }

    /** One of what this wood gives; empty when nothing is known. */
    static ItemStack gift(ServerLevel level, HeartBlockEntity tree, Woken woken) {
        String wood = woken.log().getPath().replaceAll("_(log|wood)$", "");
        String gives = woken.log().getNamespace().equals("minecraft") ? GIVES.get(wood) : null;
        if (gives != null) {
            Item item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(gives)).orElse(null);
            if (item != null) {
                return new ItemStack(item);
            }
        }
        for (int i = 0; i < 40 && !woken.leaves().isEmpty(); i++) {
            Block leaves = BuiltInRegistries.BLOCK.getOptional(woken.leaves().get(i % woken.leaves().size()))
                    .orElse(Blocks.AIR);
            for (ItemStack drop : Block.getDrops(leaves.defaultBlockState(), level, tree.getBlockPos(), null, null, ItemStack.EMPTY)) {
                if (!drop.isEmpty()) {
                    return drop.copyWithCount(1);
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
