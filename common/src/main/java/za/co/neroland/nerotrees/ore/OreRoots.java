package za.co.neroland.nerotrees.ore;

import java.util.Map;
import java.util.WeakHashMap;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.gift.Land;
import za.co.neroland.nerotrees.gift.ToneBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.ModTags;
import za.co.neroland.nerotrees.registry.content.GiftContent;

/**
 * Roots that grow to ore and drink it. An ore block becomes spent stone in the same step in which its metal goes into a
 * pod, so there is never more or less than was in the ground. Spent stone fills again, slowly.
 */
public final class OreRoots implements HeartListener {

    private static final String KEY = "ore";
    /** So many places a root may look at on its way. */
    private static final int LOOKS = 8_000;
    /** So many of its roots a tree remembers, to start from them again. */
    private static final int MOST_ROOTS = 512;
    private static final Identifier POD = Identifier.fromNamespaceAndPath("nerotrees", "geode_pod");

    private static final Map<HeartBlockEntity, OreSearch> SEARCHES = new WeakHashMap<>();

    /** What a tree is doing underground; saved with it. */
    private static final class Work {
        /** The ore it goes to, or null. */
        @Nullable BlockPos ore;
        /** The way there and how far along it is. */
        int[] way = {};
        int at;
        /** How much of the ore it has drunk, in ticks, and time it still has to use. */
        float drunk;
        float time;
        /** Hundredths of an item it owes. */
        int rest;
        float refill;
        IntArrayList roots = new IntArrayList();

        static Work read(TreeData data) {
            CompoundTag tag = Tags.part(data.more, KEY);
            Work out = new Work();
            if (tag.contains("ore")) {
                out.ore = BlockPos.of(Tags.large(tag, "ore", 0));
                out.way = ints(tag, "way");
                out.at = Tags.number(tag, "at", 0);
                out.drunk = Tags.real(tag, "drunk", 0);
            }
            out.time = Tags.real(tag, "time", 0);
            out.rest = Tags.number(tag, "rest", 0);
            out.refill = Tags.real(tag, "refill", 0);
            out.roots = new IntArrayList(ints(tag, "roots"));
            return out;
        }

        private static int[] ints(CompoundTag tag, String key) {
            return tag.get(key) instanceof IntArrayTag array ? array.getAsIntArray() : new int[0];
        }

        void write(TreeData data) {
            CompoundTag tag = new CompoundTag();
            if (ore != null) {
                tag.putLong("ore", ore.asLong());
                tag.putIntArray("way", way);
                tag.putInt("at", at);
                tag.putFloat("drunk", drunk);
            }
            tag.putFloat("time", time);
            tag.putInt("rest", rest);
            tag.putFloat("refill", refill);
            tag.putIntArray("roots", roots.toIntArray());
            data.more.put(KEY, tag);
        }

        void leave() {
            ore = null;
            way = new int[0];
            at = 0;
            drunk = 0;
        }
    }

    /** How fast this tree drinks: 1 when ore is its own gift, half that with a graft that bears it, else 0. */
    public static float strength(HeartBlockEntity tree) {
        if (tree.data().stage != Stage.MATURE && tree.data().stage != Stage.ELDER) {
            return 0;
        }
        for (int graft = 0; graft <= tree.data().grafts.size(); graft++) {
            Block gift = Gifts.wanted(tree, graft);
            if (gift != null && BuiltInRegistries.BLOCK.getKey(gift).equals(POD)) {
                return graft == 0 ? 1 : 0.5F;
            }
        }
        return 0;
    }

    @Override
    public void thinks(HeartBlockEntity tree, long ticks) {
        TreeData data = tree.data();
        float strength = strength(tree);
        if (!(tree.getLevel() instanceof ServerLevel level) || strength == 0 && data.spent.isEmpty() && data.metal == 0) {
            return;
        }
        Work work = Work.read(data);
        if (data.mood.gifts() > 0) {
            refill(level, tree, work, ticks);
        }
        if (strength == 0) {
            work.leave();
            work.time = 0;
        } else if (data.mood.gifts() > 0) {
            work.time = Math.min(OreRules.MOST_TIME, work.time
                    + ticks * strength * data.mood.gifts() / 100F * NeroTreesConfig.oreSpeed());
            dig(level, tree, work);
        }
        work.write(data);
        // The bark shows what it drinks, once a root is there.
        int metal = work.ore != null && work.at >= work.way.length && level.isLoaded(work.ore)
                ? 1 + Metals.tone(level, level.getBlockState(work.ore)) : 0;
        if (metal != data.metal) {
            data.metal = metal;
            tree.changed();
            tree.tellClients();
        }
    }

    private static void dig(ServerLevel level, HeartBlockEntity tree, Work work) {
        for (int steps = 0; steps < 256; steps++) {
            if (work.ore == null && !aim(level, tree, work)) {
                return;
            }
            if (work.at < work.way.length) {
                BlockPos pos = tree.posOf(work.way[work.at]);
                if (!level.isLoaded(pos)) {
                    return;
                }
                BlockState state = level.getBlockState(pos);
                if (work.at == 0 || state.is(GiftContent.VEIN_ROOT.get()) || state.is(GiftContent.SPENT_STONE.get())
                        || state.is(ModTags.LIVING)) {
                    work.at++;
                    continue;
                }
                if (!state.is(ModTags.ROOTS_PASS) || !Land.may(level, tree, pos)) {
                    // Somebody built there. It looks for another way.
                    work.leave();
                    return;
                }
                if (work.time < OreRules.ROOT_TICKS) {
                    return;
                }
                work.time -= OreRules.ROOT_TICKS;
                level.setBlock(pos, GiftContent.VEIN_ROOT.get().defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS, axis(work.way[work.at - 1], work.way[work.at]))
                        .setValue(ToneBlock.TONE, level.isLoaded(work.ore)
                                ? Metals.tone(level, level.getBlockState(work.ore)) : 0), Block.UPDATE_CLIENTS);
                if (work.roots.size() < MOST_ROOTS) {
                    work.roots.add(work.way[work.at]);
                }
                work.at++;
                tree.changed();
                continue;
            }
            if (!level.isLoaded(work.ore)) {
                return;
            }
            BlockState ore = level.getBlockState(work.ore);
            if (!OreSearch.drinkable(ore) || !Land.may(level, tree, work.ore)) {
                work.leave();
                continue;
            }
            if (Gifts.emptyPods(level, tree) == 0) {
                // It waits, and does not save the time up.
                work.time = 0;
                return;
            }
            float missing = OreRules.DRINK_TICKS - work.drunk;
            if (work.time < missing) {
                work.drunk += work.time;
                work.time = 0;
                return;
            }
            work.time -= missing;
            if (!drink(level, tree, work, ore)) {
                work.drunk = OreRules.DRINK_TICKS;
                work.time = 0;
                return;
            }
        }
    }

    /** The one place where ore leaves the ground. */
    private static boolean drink(ServerLevel level, HeartBlockEntity tree, Work work, BlockState ore) {
        BlockPos pos = work.ore;
        Metals.Metal metal = Metals.of(level, pos, ore);
        OreRules.Yield got = OreRules.yield(metal.gives().getCount(), NeroTreesConfig.oreYield(), work.rest);
        ItemStack stack = metal.gives().copyWithCount(Math.min(got.count(), metal.gives().getMaxStackSize()));
        if (got.count() > 0 && !Gifts.fillPod(level, tree, stack, metal.tone())) {
            return false;
        }
        work.rest = got.rest();
        level.setBlock(pos, GiftContent.SPENT_STONE.get().defaultBlockState(), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 0.7F, 0.6F);
        TreeData data = tree.data();
        Identifier id = BuiltInRegistries.BLOCK.getKey(ore.getBlock());
        if (!ore.is(ModTags.NO_REFILL) && data.spent.size() < TreeData.MOST_SPENT && NeroTreesConfig.oreRefillTicks() > 0) {
            data.spent.put(pos.asLong(), id);
        }
        tree.note(Diary.Event.ORE, id.toString());
        BlockPos next = beside(level, tree, pos);
        work.leave();
        if (next != null) {
            go(level, tree, work, next);
        }
        return true;
    }

    /** The rest of the vein comes first. */
    private static @Nullable BlockPos beside(ServerLevel level, HeartBlockEntity tree, BlockPos ore) {
        OreSearch search = search(tree);
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(ore.offset(-1, -1, -1), ore.offset(1, 1, 1))) {
            if (search.may(level, pos) && Land.may(level, tree, pos)
                    && (best == null || pos.distSqr(ore) < best.distSqr(ore))) {
                best = pos.immutable();
            }
        }
        return best;
    }

    private static OreSearch search(HeartBlockEntity tree) {
        int reach = OreRules.reach(tree.data().stage == Stage.ELDER);
        OreSearch search = SEARCHES.get(tree);
        if (search == null || search.reach() != reach) {
            search = new OreSearch(tree.getBlockPos(), reach);
            SEARCHES.put(tree, search);
        }
        return search;
    }

    /** Chooses the next ore. False when it has none yet. */
    private static boolean aim(ServerLevel level, HeartBlockEntity tree, Work work) {
        OreSearch search = search(tree);
        if (Gifts.emptyPods(level, tree) == 0 || search.resting(level)) {
            work.time = 0;
            return false;
        }
        BlockPos ore = search.next(level);
        return ore != null && go(level, tree, work, ore);
    }

    private static boolean go(ServerLevel level, HeartBlockEntity tree, Work work, BlockPos ore) {
        int[] way = Land.may(level, tree, ore) ? way(level, tree, work, ore) : null;
        if (way == null) {
            search(tree).unreachable(ore);
            return false;
        }
        work.ore = ore;
        work.way = way;
        work.at = 0;
        work.drunk = 0;
        tree.changed();
        return true;
    }

    private static int @Nullable [] way(ServerLevel level, HeartBlockEntity tree, Work work, BlockPos ore) {
        Plan plan = tree.plan();
        if (plan == null) {
            return null;
        }
        IntArrayList from = new IntArrayList();
        for (int cell : plan.order()) {
            if (Cells.y(cell) < 0 && Voxel.part(plan.voxel(cell)) == Part.ROOT) {
                BlockPos pos = tree.posOf(cell);
                if (level.isLoaded(pos) && level.getBlockState(pos).is(ModTags.LIVING)) {
                    from.add(cell);
                }
            }
        }
        work.roots.removeIf((int cell) -> level.isLoaded(tree.posOf(cell))
                && !level.getBlockState(tree.posOf(cell)).is(GiftContent.VEIN_ROOT.get()));
        from.addAll(work.roots);
        if (from.isEmpty()) {
            from.add(Cells.at(0, 0, 0));
        }
        return RootPath.find(from, tree.cellOf(ore), cell -> {
            BlockPos pos = tree.posOf(cell);
            if (!level.isLoaded(pos)) {
                return 0;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(GiftContent.SPENT_STONE.get())) {
                return RootPath.CHEAPEST;
            }
            if (!state.is(ModTags.ROOTS_PASS) || !Land.may(level, tree, pos)) {
                return 0;
            }
            // It would rather not show itself.
            return level.getBlockState(pos.above()).isAir() ? 3 * RootPath.CHEAPEST : RootPath.CHEAPEST;
        }, LOOKS);
    }

    private static Direction.Axis axis(int from, int to) {
        return Cells.x(from) != Cells.x(to) ? Direction.Axis.X
                : Cells.y(from) != Cells.y(to) ? Direction.Axis.Y : Direction.Axis.Z;
    }

    private static void refill(ServerLevel level, HeartBlockEntity tree, Work work, long ticks) {
        TreeData data = tree.data();
        if (data.spent.isEmpty()) {
            work.refill = 0;
            return;
        }
        boolean forgot = false;
        for (LongIterator it = data.spent.keySet().iterator(); it.hasNext();) {
            BlockPos pos = BlockPos.of(it.nextLong());
            if (level.isLoaded(pos) && !level.getBlockState(pos).is(GiftContent.SPENT_STONE.get())) {
                // Somebody took the stone away.
                it.remove();
                forgot = true;
            }
        }
        OreRules.Refill done = OreRules.refill(work.refill, ticks, NeroTreesConfig.oreRefillTicks(), data.spent.size());
        work.refill = done.clock();
        for (int i = 0; i < done.stones(); i++) {
            long at = data.spent.firstLongKey();
            BlockPos pos = BlockPos.of(at);
            if (!level.isLoaded(pos)) {
                break;
            }
            Block ore = BuiltInRegistries.BLOCK.getOptional(data.spent.removeFirst()).orElse(null);
            if (ore != null && Land.may(level, tree, pos)) {
                level.setBlock(pos, ore.defaultBlockState(), Block.UPDATE_ALL);
            }
            forgot = true;
        }
        if (forgot) {
            tree.changed();
        }
    }

    /** The server has stopped. */
    public static void forget() {
        SEARCHES.clear();
        Metals.forget();
    }
}
