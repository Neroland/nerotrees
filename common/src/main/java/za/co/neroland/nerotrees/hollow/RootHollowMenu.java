package za.co.neroland.nerotrees.hollow;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerotrees.registry.ModMenus;

/** What is in a Root Hollow, to take out only, and how the tree beside it is doing. */
public class RootHollowMenu extends AbstractContainerMenu {

    /** The number of the tree's species, counted from 1; 0 when no tree is near. */
    public static final int SPECIES = 0;
    public static final int STAGE = 1;
    public static final int MOOD = 2;
    public static final int RIPE = 3;
    public static final int GROWING = 4;
    public static final int DATA = 5;

    public static final int SIZE = 27;
    public static final int X = 8;
    public static final int Y = 50;
    public static final int INVENTORY_Y = 122;
    public static final int HOTBAR_Y = INVENTORY_Y + 58;
    private static final int CELL = 18;

    private final Container hollow;
    private final ContainerData data;

    /** The client's menu. */
    public RootHollowMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SIZE), new SimpleContainerData(DATA));
    }

    public RootHollowMenu(int id, Inventory inventory, Container hollow, ContainerData data) {
        super(ModMenus.ROOT_HOLLOW.get(), id);
        this.hollow = hollow;
        this.data = data;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(hollow, i, X + i % 9 * CELL, Y + i / 9 * CELL, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        for (int i = 0; i < 27; i++) {
            addSlot(new Slot(inventory, 9 + i, X + i % 9 * CELL, INVENTORY_Y + i / 9 * CELL, Slot.Section.INVENTORY));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inventory, i, X + i * CELL, HOTBAR_Y, Slot.Section.HOTBAR));
        }
        addDataSlots(data);
    }

    public int data(int index) {
        return data.get(index);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index >= SIZE || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!moveItemStackTo(stack, SIZE, slots.size(), true)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return hollow.stillValid(player);
    }
}
