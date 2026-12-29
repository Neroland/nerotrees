package za.co.neroland.nerotrees.gift;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.hollow.RootHollowBlockEntity;
import za.co.neroland.nerotrees.job.Jobs;
import za.co.neroland.nerotrees.registry.ModTags;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * Hangs gifts in the crowns of grown trees, lets them ripen and hands ripe ones to a Root Hollow. The tree remembers where
 * its gifts hang and how old they are; whether one is ripe says its block alone, so nothing can be picked twice.
 */
public final class Gifts implements HeartListener {

    /** What Larder branches bring to a Larder Tree, one after the other. */
    public static final List<Identifier> FOODS = List.of(id("applebread"), id("honeycomb_pod"), id("sun_melon"),
            id("night_plum"));
    public static final Identifier MOON_CHEESE = id("moon_cheese");

    /** The leaves of a Larder Tree have so many shades of green. After them comes one for each other food, then the light one. */
    private static final int GREENS = 4;
    public static final int LIGHT = GREENS + 3;

    private static final String KEY = "gifts";
    private static final String KEPT = "kept";
    private static final String NEXT = "nextGift";
    /** When there is no good place in the whole crown, it looks again after this long. */
    private static final int LOOKS_AGAIN = 2_400;
    private static final float DAY = 24_000;

    /** One gift that hangs: where, on which graft, and how ripe. */
    private static final class Hanging {
        final int cell;
        final int graft;
        float ripe;

        Hanging(int cell, int graft, float ripe) {
            this.cell = cell;
            this.graft = graft;
            this.ripe = ripe;
        }
    }

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path);
    }

    @Override
    public void thinks(HeartBlockEntity tree, long ticks) {
        if (!(tree.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Stage stage = tree.data().stage;
        if (stage == Stage.ANCESTOR) {
            shed(tree, true);
            return;
        }
        List<Hanging> all = read(tree);
        boolean other = false;
        float more = GiftRules.ripens(ticks / DAY, tree.data().mood.gifts(),
                NeroTreesConfig.giftSpeed() * Jobs.gifts(tree));
        List<RootHollowBlockEntity> hollows = RootHollowBlockEntity.near(level, tree.getBlockPos());
        for (int i = all.size() - 1; i >= 0; i--) {
            Hanging one = all.get(i);
            BlockPos pos = tree.posOf(one.cell);
            if (!level.isLoaded(pos) || !level.isLoaded(pos.above())) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof GiftBlock gift)) {
                all.remove(i);
                other = true;
            } else if (!level.getBlockState(pos.above()).is(ModTags.LIVING)) {
                level.destroyBlock(pos, true);
                all.remove(i);
                other = true;
            } else {
                boolean ripe = state.getValue(GiftBlock.RIPE);
                if (ripe && gather(level, hollows, pos, state, gift)) {
                    ripe = false;
                    state = level.getBlockState(pos);
                }
                if (!ripe && gift != wanted(tree, one.graft)) {
                    // It bears something else by now.
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    all.remove(i);
                    other = true;
                } else if (!ripe && !(gift instanceof GeodePodBlock)) {
                    one.ripe += more;
                    while (one.ripe >= 1) {
                        one.ripe--;
                        ripen(level, pos, state);
                        if (!gather(level, hollows, pos, level.getBlockState(pos), gift)) {
                            one.ripe = 0;
                            break;
                        }
                    }
                }
            }
        }
        if (GiftRules.graftSlots(stage) > 0 && !tree.growing() && tree.data().mood.gifts() > 0) {
            other |= hang(level, tree, all);
        }
        write(tree, all);
        if (other) {
            tree.changed();
        }
    }

    private static void ripen(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(GiftBlock.RIPE, true), Block.UPDATE_CLIENTS);
    }

    /** Puts a ripe gift into the Hollow. False when there is none, or it is full. */
    private static boolean gather(ServerLevel level, List<RootHollowBlockEntity> hollows, BlockPos pos,
            BlockState state, GiftBlock gift) {
        if (hollows.isEmpty()) {
            return false;
        }
        ItemStack in = gift.content(level, pos, state);
        for (RootHollowBlockEntity hollow : hollows) {
            if (!in.isEmpty() && hollow.gather(in)) {
                gift.take(level, pos, state);
                return true;
            }
        }
        return false;
    }

    /** Hangs what is missing. Going through a crown is some work, so it only looks when there is something to hang. */
    private static boolean hang(ServerLevel level, HeartBlockEntity tree, List<Hanging> all) {
        long now = level.getGameTime();
        if (now < Tags.large(tree.data().more, NEXT, 0)) {
            return false;
        }
        boolean out = false;
        boolean nowhere = false;
        for (int graft = 0; graft <= tree.data().grafts.size(); graft++) {
            GiftBlock gift = wanted(tree, graft);
            if (gift == null) {
                continue;
            }
            int slots = graft == 0 ? GiftRules.slots(tree.data().stage, gift instanceof GeodePodBlock)
                    : GiftRules.graftSlots(tree.data().stage);
            for (Hanging one : all) {
                slots -= one.graft == graft ? 1 : 0;
            }
            Plan plan = slots > 0 ? tree.plan() : null;
            if (plan == null) {
                continue;
            }
            IntArrayList taken = new IntArrayList();
            all.forEach(one -> taken.add(one.cell));
            boolean hung = false;
            // More than are missing: somebody may have built in some of the places.
            for (int cell : GiftRules.places(plan, graft, tree.data().seed, taken, slots + 8)) {
                BlockPos pos = tree.posOf(cell);
                if (slots <= 0) {
                    break;
                }
                if (!level.isLoaded(pos) || !level.getBlockState(pos).isAir()
                        || !level.getBlockState(pos.above()).is(ModTags.LIVING)) {
                    continue;
                }
                place(level, tree, pos, gift, Voxel.tone(plan.voxel(Cells.move(cell, 0, 1, 0))));
                all.add(new Hanging(cell, graft, 0));
                slots--;
                hung = true;
            }
            out |= hung;
            nowhere |= slots > 0;
        }
        if (nowhere) {
            tree.data().more.putLong(NEXT, now + LOOKS_AGAIN);
        }
        return out;
    }

    /** Hangs one gift: one it kept from another place, when it has one of this kind, else a new one. */
    private static void place(ServerLevel level, HeartBlockEntity tree, BlockPos pos, GiftBlock gift, int tone) {
        level.setBlock(pos, gift.hung(tone), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        ListTag left = new ListTag();
        boolean[] done = {false};
        Tags.each(tree.data().more, KEPT, one -> {
            if (!done[0] && Tags.text(one, "gift", "").equals(name(gift))) {
                done[0] = true;
                if (gift instanceof GeodePodBlock) {
                    ItemStack in = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(
                            net.minecraft.nbt.NbtOps.INSTANCE), one.get("gives")).result().orElse(ItemStack.EMPTY);
                    if (!in.isEmpty()) {
                        GeodePodBlock.fill(level, pos, in, Tags.number(one, "tone", 0));
                    }
                } else {
                    ripen(level, pos, level.getBlockState(pos));
                }
            } else {
                left.add(one);
            }
        });
        if (done[0]) {
            tree.data().more.put(KEPT, left);
        }
    }

    private static String name(GiftBlock gift) {
        return BuiltInRegistries.BLOCK.getKey(gift).toString();
    }

    /** What limbs of {@code graft} bear; 0 is the tree itself. */
    public static @Nullable GiftBlock wanted(HeartBlockEntity tree, int graft) {
        if (tree.getLevel() == null || tree.woken()) {
            return null;
        }
        SpeciesCatalog catalog = SpeciesCatalog.of(tree.getLevel());
        Species own = catalog.get(tree.data().gift);
        List<Identifier> grafts = tree.data().grafts;
        Species of = graft == 0 ? own : graft <= grafts.size() ? catalog.get(grafts.get(graft - 1)) : null;
        if (of == null) {
            return null;
        }
        Identifier gives = food(own, of, grafts, graft);
        return BuiltInRegistries.BLOCK.getOptional(gives).orElse(null) instanceof GiftBlock block ? block : null;
    }

    /** What the graft {@code of} number {@code graft} bears: on a Larder Tree every Larder branch brings another food. */
    private static Identifier food(@Nullable Species own, Species of, List<Identifier> grafts, int graft) {
        Identifier gives = of.gift();
        if (graft > 0 && own != null && larder(own.gift()) && gives.equals(FOODS.get(0))) {
            int nth = 0;
            for (int i = 0; i < graft - 1; i++) {
                nth += grafts.get(i).equals(grafts.get(graft - 1)) ? 1 : 0;
            }
            Identifier food = GiftRules.food(own.gift(), FOODS, nth);
            gives = food == null ? gives : food;
        }
        return gives;
    }

    /**
     * The first shade of the leaves around the food of a Larder branch, so that every branch of a Larder Tree has a colour
     * of its own; 0 for a branch with the leaves of its species.
     */
    public static int shade(@Nullable Species own, Species of, List<Identifier> grafts, int graft) {
        int food = FOODS.indexOf(of.gift()) == 0 ? FOODS.indexOf(food(own, of, grafts, graft)) : 0;
        return food > 0 ? GREENS + food - 1 : 0;
    }

    /** Whether a tree that bears this is a Larder Tree. */
    public static boolean larder(Identifier gift) {
        return FOODS.contains(gift) || MOON_CHEESE.equals(gift);
    }

    /** The empty pods of a tree. */
    public static int emptyPods(ServerLevel level, HeartBlockEntity tree) {
        int out = 0;
        for (Hanging one : read(tree)) {
            out += empty(level, tree.posOf(one.cell)) ? 1 : 0;
        }
        return out;
    }

    private static boolean empty(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof GeodePodBlock
                && !level.getBlockState(pos).getValue(GiftBlock.RIPE);
    }

    /** Puts raw ore into an empty pod, or right into the Hollow. False when there is no room. */
    public static boolean fillPod(ServerLevel level, HeartBlockEntity tree, ItemStack stack, int tone) {
        for (Hanging one : read(tree)) {
            BlockPos pos = tree.posOf(one.cell);
            if (empty(level, pos) && GeodePodBlock.fill(level, pos, stack.copy(), tone)) {
                List<RootHollowBlockEntity> hollows = RootHollowBlockEntity.near(level, tree.getBlockPos());
                BlockState state = level.getBlockState(pos);
                gather(level, hollows, pos, state, (GiftBlock) state.getBlock());
                return true;
            }
        }
        return false;
    }

    /** How many gifts of a tree are ripe, and how many still grow. For screens. */
    public static int[] count(ServerLevel level, HeartBlockEntity tree) {
        int[] out = new int[2];
        for (Hanging one : read(tree)) {
            BlockPos pos = tree.posOf(one.cell);
            if (level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof GiftBlock) {
                out[level.getBlockState(pos).getValue(GiftBlock.RIPE) ? 0 : 1]++;
            }
        }
        return out;
    }

    /** Everything ripe falls to the ground. @return how many */
    public static int shake(ServerLevel level, HeartBlockEntity tree) {
        int out = 0;
        for (Hanging one : read(tree)) {
            BlockPos pos = tree.posOf(one.cell);
            if (level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof GiftBlock gift) {
                ItemStack got = gift.take(level, pos, level.getBlockState(pos));
                if (!got.isEmpty()) {
                    Block.popResource(level, pos, got);
                    out++;
                }
            }
        }
        return out;
    }

    /**
     * Takes every gift off the tree, before its body goes. Call it before {@code Groves.clear}.
     *
     * @param drop true: what is ripe falls. False: the tree keeps it, in its data, and hangs it up again where it is put next
     */
    public static void shed(HeartBlockEntity tree, boolean drop) {
        if (!(tree.getLevel() instanceof ServerLevel level) || !tree.data().more.contains(KEY)) {
            return;
        }
        ListTag kept = new ListTag();
        Tags.each(tree.data().more, KEPT, kept::add);
        for (Hanging one : read(tree)) {
            BlockPos pos = tree.posOf(one.cell);
            if (!level.isLoaded(pos) || !(level.getBlockState(pos).getBlock() instanceof GiftBlock gift)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            ItemStack in = gift.take(level, pos, state);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (in.isEmpty()) {
                continue;
            }
            if (drop) {
                Block.popResource(level, pos, in);
            } else {
                CompoundTag tag = new CompoundTag();
                tag.putString("gift", name(gift));
                if (gift instanceof GeodePodBlock) {
                    tag.putInt("tone", state.getValue(ToneBlock.TONE));
                    ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(
                            net.minecraft.nbt.NbtOps.INSTANCE), in).result().ifPresent(nbt -> tag.put("gives", nbt));
                }
                kept.add(tag);
            }
        }
        tree.data().more.remove(KEY);
        tree.data().more.remove(NEXT);
        if (!drop && !kept.isEmpty()) {
            tree.data().more.put(KEPT, kept);
        }
        tree.changed();
    }

    @Override
    public boolean gone(HeartBlockEntity tree, @Nullable Cut cut) {
        shed(tree, true);
        return false;
    }

    /** Sneak and shake the trunk with an empty hand. */
    @Override
    public InteractionResult use(HeartBlockEntity tree, BlockPos pos, BlockState state, ServerPlayer player,
            InteractionHand hand, ItemStack stack) {
        if (!stack.isEmpty() || !player.isShiftKeyDown() || !(state.getBlock() instanceof LivingBlock block)
                || !block.wooden() || !(tree.getLevel() instanceof ServerLevel level)
                || !ClaimChecks.mayInteract(player, level, pos) || shake(level, tree) == 0) {
            return InteractionResult.PASS;
        }
        level.playSound(null, pos, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.5F, 0.7F);
        return InteractionResult.SUCCESS;
    }

    /** Into the player's pockets, or at their feet. */
    public static void give(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack) && !stack.isEmpty()) {
            Block.popResource(player.level(), player.blockPosition(), stack);
        }
    }

    /** Where its gifts hang, ripe or not. */
    public static List<BlockPos> places(HeartBlockEntity tree) {
        List<BlockPos> out = new ArrayList<>();
        for (Hanging one : read(tree)) {
            out.add(tree.posOf(one.cell));
        }
        return out;
    }

    private static List<Hanging> read(HeartBlockEntity tree) {
        List<Hanging> out = new ArrayList<>();
        Tags.each(tree.data().more, KEY, one -> out.add(new Hanging(Tags.number(one, "at", 0),
                Tags.number(one, "graft", 0), Tags.real(one, "ripe", 0))));
        return out;
    }

    private static void write(HeartBlockEntity tree, List<Hanging> all) {
        if (all.isEmpty() && !tree.data().more.contains(KEY)) {
            return;
        }
        ListTag out = new ListTag();
        for (Hanging one : all) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("at", one.cell);
            tag.putInt("graft", one.graft);
            tag.putFloat("ripe", one.ripe);
            out.add(tag);
        }
        tree.data().more.put(KEY, out);
    }
}
