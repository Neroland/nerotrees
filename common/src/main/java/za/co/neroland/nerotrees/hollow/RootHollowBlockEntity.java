package za.co.neroland.nerotrees.hollow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.IntStream;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.registry.content.GiftContent;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;

/** What trees dropped into a Root Hollow. Only trees fill it; players, hoppers and pipes empty it. */
public class RootHollowBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {

    /** So far from a Heart a Hollow may stand: the thickest trunk and a step. */
    public static final int REACH = 7;
    private static final int RISE = 3;
    private static final int[] SLOTS = IntStream.range(0, RootHollowMenu.SIZE).toArray();
    /** The Hollows in loaded chunks. Only places: which of them still stands is looked up. */
    private static final Map<ServerLevel, Set<BlockPos>> LOADED = new WeakHashMap<>();

    private NonNullList<ItemStack> items = NonNullList.withSize(RootHollowMenu.SIZE, ItemStack.EMPTY);

    private final ContainerData data = new ContainerData() {
        private final int[] seen = new int[RootHollowMenu.DATA];
        private long at = -1;

        @Override
        public int get(int index) {
            if (level instanceof ServerLevel server && server.getGameTime() / 20 != at) {
                at = server.getGameTime() / 20;
                look(server, seen);
            }
            return seen[index];
        }

        @Override
        public void set(int index, int value) {
            // Only the server changes it.
        }

        @Override
        public int getCount() {
            return RootHollowMenu.DATA;
        }
    };

    public RootHollowBlockEntity(BlockPos pos, BlockState state) {
        super(GiftContent.HOLLOW.get(), pos, state);
    }

    // ---- the trees beside it ----------------------------------------------------------------------------------

    /** The loaded Hollows at the foot of the tree at {@code heart}, the nearest first. */
    public static List<RootHollowBlockEntity> near(ServerLevel level, BlockPos heart) {
        Set<BlockPos> all = LOADED.get(level);
        if (all == null || all.isEmpty()) {
            return List.of();
        }
        List<RootHollowBlockEntity> out = new ArrayList<>(1);
        for (BlockPos pos : List.copyOf(all)) {
            if (close(pos, heart) && level.isLoaded(pos)
                    && level.getBlockEntity(pos) instanceof RootHollowBlockEntity hollow) {
                out.add(hollow);
            }
        }
        out.sort(Comparator.comparingDouble(hollow -> hollow.worldPosition.distSqr(heart)));
        return out;
    }

    private static boolean close(BlockPos pos, BlockPos heart) {
        return Math.abs(pos.getX() - heart.getX()) <= REACH && Math.abs(pos.getZ() - heart.getZ()) <= REACH
                && Math.abs(pos.getY() - heart.getY()) <= RISE;
    }

    /** The nearest tree a Hollow at {@code pos} gathers from. */
    public static @Nullable HeartBlockEntity tree(ServerLevel level, BlockPos pos) {
        return Groves.near(level, pos, 2 * REACH).stream().filter(tree -> close(pos, tree.getBlockPos()))
                .min(Comparator.comparingDouble(tree -> tree.getBlockPos().distSqr(pos))).orElse(null);
    }

    private void look(ServerLevel server, int[] out) {
        java.util.Arrays.fill(out, 0);
        HeartBlockEntity tree = tree(server, worldPosition);
        if (tree == null) {
            return;
        }
        out[RootHollowMenu.SPECIES] = 1 + SpeciesContent.SPECIES.indexOf(tree.data().species.getPath());
        out[RootHollowMenu.STAGE] = tree.data().stage.ordinal();
        out[RootHollowMenu.MOOD] = tree.data().mood.ordinal();
        int[] gifts = Gifts.count(server, tree);
        out[RootHollowMenu.RIPE] = gifts[0];
        out[RootHollowMenu.GROWING] = gifts[1];
    }

    /** Takes in the whole of {@code stack}, or nothing. */
    public boolean gather(ItemStack stack) {
        int left = stack.getCount();
        for (ItemStack in : items) {
            left -= in.isEmpty() ? stack.getMaxStackSize()
                    : ItemStack.isSameItemSameComponents(in, stack) ? in.getMaxStackSize() - in.getCount() : 0;
        }
        if (stack.isEmpty() || left > 0) {
            return false;
        }
        left = stack.getCount();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < items.size() && left > 0; i++) {
                ItemStack in = items.get(i);
                if (pass == 0 && !in.isEmpty() && ItemStack.isSameItemSameComponents(in, stack)) {
                    int put = Math.min(left, in.getMaxStackSize() - in.getCount());
                    in.grow(put);
                    left -= put;
                } else if (pass == 1 && in.isEmpty()) {
                    int put = Math.min(left, stack.getMaxStackSize());
                    items.set(i, stack.copyWithCount(put));
                    left -= put;
                }
            }
        }
        setChanged();
        return true;
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        join();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        join();
    }

    private void join() {
        if (level instanceof ServerLevel server) {
            LOADED.computeIfAbsent(server, l -> new HashSet<>()).add(worldPosition.immutable());
        }
    }

    // Also when its chunk unloads, so it must not touch the world.
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel server && LOADED.get(server) != null) {
            LOADED.get(server).remove(worldPosition);
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (level instanceof ServerLevel server && !isRemoved()) {
            boolean full = items.stream().noneMatch(ItemStack::isEmpty);
            BlockState state = server.getBlockState(worldPosition);
            if (state.getBlock() instanceof RootHollowBlock && state.getValue(RootHollowBlock.FULL) != full) {
                server.setBlock(worldPosition, state.setValue(RootHollowBlock.FULL, full), Block.UPDATE_CLIENTS);
            }
        }
    }

    // ---- the slots --------------------------------------------------------------------------------------------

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
        return items.size();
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

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.nerotrees.root_hollow");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new RootHollowMenu(id, inventory, this, data);
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(RootHollowMenu.SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
    }
    //?} else if >=1.20.5 {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(RootHollowMenu.SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }
    *///?} else {
    /*@Override
    public void load(net.minecraft.nbt.CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(RootHollowMenu.SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }
    *///?}
}
