package za.co.neroland.nerotrees.tender;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerotrees.menu.ClickLimit;
import za.co.neroland.nerotrees.menu.Halves;
import za.co.neroland.nerotrees.registry.ModMenus;

/** A Grove Tender's slots and readings. Button 0 turns timber mode on and off. */
public class TenderMenu extends AbstractContainerMenu {

    static final int ENERGY_LOW = 0;
    static final int ENERGY_HIGH = 1;
    static final int WATER = 2;
    static final int STATUS = 3;
    static final int TREES = 4;
    static final int TIMBER = 5;
    static final int DATA = 6;

    public static final int BUTTON_TIMBER = 0;

    /** Where the slots stand; the screen draws their wells there. */
    public static final int LEFT = 8;
    public static final int SAP_Y = 24;
    public static final int TOOLS_Y = 68;
    public static final int FEED_X = 38;
    public static final int SEEDS_X = 104;
    public static final int OUT_Y = 100;
    public static final int INVENTORY_Y = 152;
    private static final int CELL = 18;

    private final Container tender;
    private final ContainerData data;
    private final ClickLimit clicks = new ClickLimit();

    /** The client's menu. */
    public TenderMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(GroveTenderBlockEntity.SIZE), new SimpleContainerData(DATA));
    }

    public TenderMenu(int containerId, Inventory inventory, Container tender, ContainerData data) {
        super(ModMenus.GROVE_TENDER.get(), containerId);
        this.tender = tender;
        this.data = data;
        for (int i = 0; i < GroveTenderBlockEntity.SIZE; i++) {
            int slot = i;
            addSlot(new Slot(tender, slot, x(slot), y(slot), Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return GroveTenderBlockEntity.fits(slot, stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, LEFT + column * CELL, INVENTORY_Y + row * CELL,
                        Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, LEFT + column * CELL, INVENTORY_Y + 58, Slot.Section.HOTBAR));
        }
        addDataSlots(data);
    }

    private static int x(int slot) {
        if (slot < GroveTenderBlockEntity.FEED) {
            return LEFT;
        }
        if (slot < GroveTenderBlockEntity.SEEDS) {
            return FEED_X + (slot - GroveTenderBlockEntity.FEED) * CELL;
        }
        return slot < GroveTenderBlockEntity.OUT ? SEEDS_X + (slot - GroveTenderBlockEntity.SEEDS) * CELL
                : LEFT + (slot - GroveTenderBlockEntity.OUT) * CELL;
    }

    private static int y(int slot) {
        return slot == GroveTenderBlockEntity.SAP ? SAP_Y : slot < GroveTenderBlockEntity.OUT ? TOOLS_Y : OUT_Y;
    }

    public int energy() {
        return Halves.join(data.get(ENERGY_LOW), data.get(ENERGY_HIGH));
    }

    public int water() {
        return data.get(WATER);
    }

    public TenderRules.Status status() {
        return TenderRules.Status.byNumber(data.get(STATUS));
    }

    public int trees() {
        return data.get(TREES);
    }

    public boolean timber() {
        return data.get(TIMBER) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != BUTTON_TIMBER || !(tender instanceof GroveTenderBlockEntity machine) || !stillValid(player)
                || player.isSpectator() || !clicks.allows(System.nanoTime())) {
            return false;
        }
        machine.setTimber(!machine.timber());
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < GroveTenderBlockEntity.SIZE
                ? moveItemStackTo(stack, GroveTenderBlockEntity.SIZE, slots.size(), true)
                : moveItemStackTo(stack, 0, GroveTenderBlockEntity.OUT, false);
        if (!moved) {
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
        return tender.stillValid(player);
    }
}
