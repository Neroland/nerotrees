package za.co.neroland.nerotrees.tender;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.energy.EnergyBuffer;
import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.fluid.NeroFluidStorage;
import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerotrees.block.HeartBlock;
import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.grove.GroveRibbon;
import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.Growth;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.item.SeedTraits;
import za.co.neroland.nerotrees.registry.ModTags;
import za.co.neroland.nerotrees.registry.content.GroveContent;
import za.co.neroland.nerotrees.species.TreeBlocks;

/**
 * A Grove Tender's slots, water and energy, and its one job every two seconds. It stores no player: of protected ground
 * it only keeps the chunks where whoever placed or opened it may act, and the numbers of the stones they may pass.
 */
public class GroveTenderBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {

    public static final int SAP = 0;
    public static final int AXE = 1;
    public static final int FEED = 2;
    public static final int SEEDS = 5;
    public static final int OUT = 8;
    public static final int SIZE = 17;
    private static final int OUTPUTS = SIZE - OUT;
    /** Room for what one tree gives while the output is full. */
    private static final int GATHERED = 27;
    /** Chunks to each side of its own that its trees can reach into. */
    private static final int CHUNKS = 2;
    private static final int[] SLOTS = java.util.stream.IntStream.range(0, SIZE).toArray();

    private final EnergyBuffer energy = new EnergyBuffer(TenderRules.ENERGY, 1_000, 0, this::quietly);
    private final WaterTank water = new WaterTank(this::quietly);
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private NonNullList<ItemStack> gathered = NonNullList.withSize(GATHERED, ItemStack.EMPTY);
    private final LongSet ground = new LongOpenHashSet();
    private final LongSet stones = new LongOpenHashSet();
    private boolean timber;
    private TenderRules.Status status = TenderRules.Status.IDLE;
    private int trees;
    private int signal = -1;

    /** What the open screen is sent. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case TenderMenu.ENERGY_LOW -> za.co.neroland.nerotrees.menu.Halves.low(energy.getRaw());
                case TenderMenu.ENERGY_HIGH -> za.co.neroland.nerotrees.menu.Halves.high(energy.getRaw());
                case TenderMenu.WATER -> water.amount();
                case TenderMenu.STATUS -> status.ordinal();
                case TenderMenu.TREES -> trees;
                case TenderMenu.TIMBER -> timber ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Only the server changes it.
        }

        @Override
        public int getCount() {
            return TenderMenu.DATA;
        }
    };

    public GroveTenderBlockEntity(BlockPos pos, BlockState state) {
        super(GroveContent.TENDER.get(), pos, state);
    }

    // What others give it.

    public NeroEnergyStorage energy() {
        return energy;
    }

    public NeroFluidStorage water() {
        return water;
    }

    /** One bucket. */
    boolean pour() {
        if (water.amount() > TenderRules.TANK - 1_000) {
            return false;
        }
        water.set(water.amount() + 1_000);
        setChanged();
        return true;
    }

    public boolean timber() {
        return timber;
    }

    public void setTimber(boolean on) {
        timber = on;
        setChanged();
    }

    public TenderRules.Status status() {
        return status;
    }

    private void quietly() {
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    /** Remembers where on protected ground this player may act, so that the machine never does more than they could. */
    void learnGround(ServerPlayer player) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        int x = worldPosition.getX() >> 4;
        int z = worldPosition.getZ() >> 4;
        for (int i = x - CHUNKS; i <= x + CHUNKS; i++) {
            for (int j = z - CHUNKS; j <= z + CHUNKS; j++) {
                BlockPos middle = new BlockPos((i << 4) + 8, worldPosition.getY(), (j << 4) + 8);
                if (ClaimChecks.isProtected(server, middle) && ClaimChecks.mayInteract(player, server, middle)) {
                    ground.add(key(i, j));
                }
            }
        }
        GroveGuard.passes(player, server, worldPosition, stones);
        quietly();
    }

    private static long key(int x, int z) {
        //? if >=26.1 {
        return ChunkPos.pack(x, z);
        //?} else {
        /*return ChunkPos.asLong(x, z);
        *///?}
    }

    private boolean allowed(ServerLevel server, BlockPos pos) {
        return !ClaimChecks.isProtected(server, pos) || ground.contains(key(pos.getX() >> 4, pos.getZ() >> 4));
    }

    // The work.

    void tick(ServerLevel server) {
        if (Math.floorMod(server.getGameTime() + worldPosition.hashCode(), TenderRules.EVERY) != 0) {
            return;
        }
        putAway();
        if (energy.getRaw() < TenderRules.FELLING && items.get(SAP).is(ModTags.HEARTSAP)) {
            items.get(SAP).shrink(1);
            energy.generate(TenderRules.SAP);
            setChanged();
        }
        List<HeartBlockEntity> grove = grove(server);
        trees = grove.size();
        if (server.hasNeighborSignal(worldPosition)) {
            status = TenderRules.Status.STOPPED;
        } else if (energy.getRaw() < TenderRules.JOB) {
            status = TenderRules.Status.NO_ENERGY;
        } else {
            status = TenderRules.Status.IDLE;
            if (heal(server, grove) || water(server, grove) || feed(server, grove) || timber && fell(server, grove)) {
                status = TenderRules.Status.WORKING;
            }
        }
        BlockState state = getBlockState();
        boolean lit = status != TenderRules.Status.STOPPED && status != TenderRules.Status.NO_ENERGY;
        if (state.getValue(GroveTenderBlock.LIT) != lit) {
            server.setBlock(worldPosition, state.setValue(GroveTenderBlock.LIT, lit), Block.UPDATE_ALL);
        }
        if (signal != signal()) {
            signal = signal();
            server.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    private List<HeartBlockEntity> grove(ServerLevel server) {
        List<HeartBlockEntity> out = new ArrayList<>();
        for (HeartBlockEntity tree : Groves.near(server, worldPosition, TenderRules.REACH)) {
            if (Math.abs(tree.getBlockPos().getY() - worldPosition.getY()) <= TenderRules.REACH
                    && allowed(server, tree.getBlockPos())) {
                out.add(tree);
            }
        }
        return out;
    }

    private void spent(ServerLevel server, HeartBlockEntity tree, SimpleParticleType look, int cost) {
        energy.consume(cost);
        setChanged();
        BlockPos at = tree.getBlockPos();
        double fromY = worldPosition.getY() + 1.5;
        for (int i = 0; i <= 12; i++) {
            double part = i / 12.0;
            double arc = Math.sin(part * Math.PI) * 1.8;
            server.sendParticles(look, worldPosition.getX() + 0.5 + (at.getX() - worldPosition.getX()) * part,
                    fromY + (at.getY() - worldPosition.getY() - 0.5) * part + arc,
                    worldPosition.getZ() + 0.5 + (at.getZ() - worldPosition.getZ()) * part, 2, 0.12, 0.12, 0.12, 0);
        }
        server.sendParticles(look, at.getX() + 0.5, at.getY() + 0.8, at.getZ() + 0.5, 14, 0.9, 0.5, 0.9, 0.05);
    }

    private boolean heal(ServerLevel server, List<HeartBlockEntity> grove) {
        HeartBlockEntity worst = null;
        for (HeartBlockEntity tree : grove) {
            if (tree.data().hurt > 0 && (worst == null || tree.data().hurt > worst.data().hurt)) {
                worst = tree;
            }
        }
        if (worst == null) {
            return false;
        }
        worst.heal(TenderRules.BINDS);
        spent(server, worst, ParticleTypes.HAPPY_VILLAGER, TenderRules.JOB);
        return true;
    }

    private boolean water(ServerLevel server, List<HeartBlockEntity> grove) {
        HeartBlockEntity driest = null;
        for (HeartBlockEntity tree : grove) {
            if (tree.data().water < TenderRules.DRY && (driest == null || tree.data().water < driest.data().water)) {
                driest = tree;
            }
        }
        if (driest == null) {
            return false;
        }
        if (!water.use(TenderRules.DRINK)) {
            status = TenderRules.Status.NO_WATER;
            return false;
        }
        driest.water(TenderRules.WATERS);
        spent(server, driest, ParticleTypes.SPLASH, TenderRules.JOB);
        return true;
    }

    private boolean feed(ServerLevel server, List<HeartBlockEntity> grove) {
        int slot = -1;
        for (int i = FEED; i < SEEDS; i++) {
            if (items.get(i).is(ModTags.FERTILISER)) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            return false;
        }
        int now = (int) (server.getGameTime() / 20 % Integer.MAX_VALUE);
        for (HeartBlockEntity tree : grove) {
            TreeData known = tree.data();
            if (known.mood.grows() && !tree.growing() && TenderRules.hungry(Tags.number(known.more, "tended", 0), now)
                    && tree.feed(TenderRules.MEAL)) {
                known.more.putInt("tended", Math.max(1, now));
                tree.changed();
                items.get(slot).shrink(1);
                spent(server, tree, ParticleTypes.COMPOSTER, TenderRules.JOB);
                return true;
            }
        }
        return false;
    }

    // Timber.

    private boolean fell(ServerLevel server, List<HeartBlockEntity> grove) {
        HeartBlockEntity tree = null;
        for (HeartBlockEntity one : grove) {
            TreeData known = one.data();
            if (TenderRules.fells(known.stage, one.growing(), known.grafts.size(), GroveRibbon.tied(one))
                    && GroveGuard.mayPass(server, one.getBlockPos(), stones) && ownGround(server, one)) {
                tree = one;
                break;
            }
        }
        if (tree == null) {
            return false;
        }
        if (gathered.stream().anyMatch(stack -> !stack.isEmpty())) {
            status = TenderRules.Status.FULL;
            return false;
        }
        ItemStack axe = items.get(AXE);
        if (axe.isEmpty()) {
            status = TenderRules.Status.NO_AXE;
            return false;
        }
        if (energy.getRaw() < TenderRules.FELLING) {
            status = TenderRules.Status.NO_ENERGY;
            return false;
        }
        int logs = take(server, tree);
        spent(server, tree, ParticleTypes.HAPPY_VILLAGER, TenderRules.FELLING);
        wear(server, axe, TenderRules.wear(logs));
        putAway();
        return true;
    }

    /** Whether every block of it stands where the machine may work. */
    private boolean ownGround(ServerLevel server, HeartBlockEntity tree) {
        Plan plan = tree.plan();
        if (plan == null || tree.standing() == null || tree.woken()) {
            return false;
        }
        long last = Long.MIN_VALUE;
        for (int cell : plan.order()) {
            BlockPos pos = tree.posOf(cell);
            long chunk = key(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk != last && (!server.isLoaded(pos) || !allowed(server, pos))) {
                return false;
            }
            last = chunk;
        }
        return true;
    }

    /** Fells it, gathers the wood and lets the next one grow from a seed, or from the same Heart when there is none. */
    private int take(ServerLevel server, HeartBlockEntity tree) {
        BlockPos at = tree.getBlockPos();
        Plan plan = tree.plan();
        Map<Item, Integer> wood = new LinkedHashMap<>();
        List<BlockPos> below = new ArrayList<>();
        int logs = 0;
        for (int cell : plan.order()) {
            BlockPos pos = tree.posOf(cell);
            BlockState state = server.getBlockState(pos);
            if (!Voxel.part(plan.voxel(cell)).wooden() || !tree.standing().owns(state)) {
                continue;
            }
            wood.merge(TreeBlocks.of(tree.species()).log.asItem(), 1, Integer::sum);
            logs++;
            if (pos.getY() < at.getY()) {
                below.add(pos);
            }
            if (logs % 6 == 0) {
                server.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.4,
                        0.4, 0.4, 0.01);
            }
        }
        server.playSound(null, at, SoundEvents.AXE_STRIP.value(), SoundSource.BLOCKS, 1, 0.7F);
        wood.merge(tree.getBlockState().getBlock().asItem(), 1 + server.getRandom().nextInt(2), Integer::sum);
        Gifts.shed(tree, true);
        TreeData old = Groves.clear(server, tree);
        // The ground closes where the roots were.
        below.sort(java.util.Comparator.comparingInt(BlockPos::getY));
        for (BlockPos pos : below) {
            if (server.getBlockState(pos).isAir() && held(server, pos)) {
                server.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        if (!plant(server, at)) {
            old.stage = Stage.SPROUT;
            old.age = Stage.SPROUT.day();
            old.growth = Growth.at(old.age, old.stage);
            old.blooms = 0;
            HeartBlockEntity again = Groves.place(server, at, old, false);
            if (again != null) {
                again.note(Diary.Event.CUT, "");
            }
        }
        wood.forEach(this::gather);
        return logs;
    }

    private static boolean held(ServerLevel server, BlockPos pos) {
        int solid = 0;
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            if (server.isLoaded(beside) && server.getBlockState(beside).isFaceSturdy(server, beside, side.getOpposite())) {
                solid++;
            }
        }
        return solid >= 2;
    }

    private boolean plant(ServerLevel server, BlockPos at) {
        for (int i = SEEDS; i < OUT; i++) {
            ItemStack seed = items.get(i);
            if (seed.getItem() instanceof BlockItem item && item.getBlock() instanceof HeartBlock heart
                    && heart.defaultBlockState().canSurvive(server, at)) {
                server.setBlock(at, heart.defaultBlockState(), Block.UPDATE_ALL);
                if (server.getBlockEntity(at) instanceof HeartBlockEntity next) {
                    next.planted(SeedTraits.of(seed));
                    seed.shrink(1);
                    return true;
                }
            }
        }
        return false;
    }

    private void gather(Item item, int count) {
        int most = new ItemStack(item).getMaxStackSize();
        for (int i = 0; i < GATHERED && count > 0; i++) {
            if (gathered.get(i).isEmpty()) {
                int now = Math.min(most, count);
                gathered.set(i, new ItemStack(item, now));
                count -= now;
            }
        }
    }

    private void putAway() {
        boolean moved = false;
        for (ItemStack stack : gathered) {
            for (int slot = OUT; slot < SIZE && !stack.isEmpty(); slot++) {
                ItemStack there = items.get(slot);
                if (there.isEmpty()) {
                    items.set(slot, stack.split(stack.getCount()));
                    moved = true;
                } else if (ItemStack.isSameItemSameComponents(there, stack)) {
                    int now = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
                    there.grow(now);
                    stack.shrink(now);
                    moved |= now > 0;
                }
            }
        }
        if (moved) {
            setChanged();
        }
    }

    private void wear(ServerLevel server, ItemStack axe, int by) {
        //? if >=1.21 {
        axe.hurtAndBreak(by, server, (ServerPlayer) null, broken -> server.playSound(null, worldPosition,
                SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 1.6F));
        //?} else if >=1.20.5 {
        /*axe.hurtAndBreak(by, server.getRandom(), null, () -> axe.shrink(1));
        *///?} else {
        /*if (axe.hurt(by, server.getRandom(), null)) {
            axe.shrink(1);
        }
        *///?}
    }

    int signal() {
        int count = 0;
        for (int i = OUT; i < SIZE; i++) {
            count += items.get(i).getCount() * 64 / Math.max(1, items.get(i).getMaxStackSize());
        }
        return TenderRules.signal(count, OUTPUTS * 64);
    }

    void dropGathered(Level world) {
        Containers.dropContents(world, worldPosition, gathered);
        gathered.clear();
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            dropGathered(level);
        }
    }
    //?}

    // The slots.

    //? if >=1.20.5
    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    //? if >=1.20.5
    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = ContainerHelper.removeItem(items, slot, amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    /** What belongs in which slot; the screen asks the same. */
    public static boolean fits(int slot, ItemStack stack) {
        if (slot == SAP) {
            return stack.is(ModTags.HEARTSAP);
        }
        if (slot == AXE) {
            return stack.is(ItemTags.AXES);
        }
        if (slot < SEEDS) {
            return stack.is(ModTags.FERTILISER);
        }
        return slot < OUT && stack.is(ModTags.SEEDS);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return fits(slot, stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return fits(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= OUT;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.nerotrees.grove_tender");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new TenderMenu(id, inventory, this, data);
    }

    // Saving.

    private static void put(LongSet to, List<Long> from) {
        to.clear();
        to.addAll(from);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        gathered = NonNullList.withSize(GATHERED, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input.childOrEmpty("gathered"), gathered);
        energy.setRaw(input.getIntOr("energy", 0));
        water.set(input.getIntOr("water", 0));
        timber = input.getBooleanOr("timber", false);
        put(ground, input.read("ground", Codec.LONG.listOf()).orElse(List.of()));
        put(stones, input.read("stones", Codec.LONG.listOf()).orElse(List.of()));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        ContainerHelper.saveAllItems(output.child("gathered"), gathered);
        output.putInt("energy", energy.getRaw());
        output.putInt("water", water.amount());
        output.putBoolean("timber", timber);
        output.store("ground", Codec.LONG.listOf(), List.copyOf(ground));
        output.store("stones", Codec.LONG.listOf(), List.copyOf(stones));
    }
    //?} else {
    /*// Before 1.21.6 a block entity saves to a tag with the registries.
    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        gathered = NonNullList.withSize(GATHERED, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(Tags.part(tag, "gathered"), gathered, registries);
        energy.setRaw(Tags.number(tag, "energy", 0));
        water.set(Tags.number(tag, "water", 0));
        timber = Tags.number(tag, "timber", 0) != 0;
        put(ground, longs(tag, "ground"));
        put(stones, longs(tag, "stones"));
    }

    private static List<Long> longs(net.minecraft.nbt.CompoundTag tag, String key) {
        return Codec.LONG.listOf().parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.get(key) == null
                ? new net.minecraft.nbt.ListTag() : tag.get(key)).result().orElse(List.of());
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        net.minecraft.nbt.CompoundTag more = new net.minecraft.nbt.CompoundTag();
        ContainerHelper.saveAllItems(more, gathered, registries);
        tag.put("gathered", more);
        tag.putInt("energy", energy.getRaw());
        tag.putInt("water", water.amount());
        tag.putInt("timber", timber ? 1 : 0);
        Codec.LONG.listOf().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, List.copyOf(ground)).result()
                .ifPresent(list -> tag.put("ground", list));
        Codec.LONG.listOf().encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, List.copyOf(stones)).result()
                .ifPresent(list -> tag.put("stones", list));
    }
    *///?}
}
