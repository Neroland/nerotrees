package za.co.neroland.nerotrees.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * What NeroTrees' screens share: the panel, a title, buttons that press a vanilla menu button, and one place to
 * show the synced values. Places are counted from the panel's corner.
 */
abstract class PanelScreen<M extends AbstractContainerMenu> extends AbstractContainerScreen<M> {

    protected static final int PAD = 8;

    protected final int wide;
    protected final int high;

    protected PanelScreen(M menu, Inventory inventory, Component title, int wide, int high) {
        super(menu, inventory, title, wide, high);
        this.wide = wide;
        this.high = high;
    }

    @Override
    protected void init() {
        super.init();
        build();
        refresh();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    /** Adds the buttons and readings. */
    protected abstract void build();

    /** Shows the synced values on them. */
    protected abstract void refresh();

    /** Draws what is not a button, from (0, 0) at the panel's corner. */
    protected abstract void paint(GuiGraphicsExtractor graphics);

    protected final Flat.Push push(int x, int y, int w, int h, Flat.Kind kind, Component label, Component hover, int button) {
        return addRenderableWidget(new Flat.Push(leftPos + x, topPos + y, w, h, kind, label, hover, () -> press(button)));
    }

    protected final void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
        }
    }

    protected final Flat.Reading reading(int x, int y, int w, int h) {
        return addRenderableWidget(new Flat.Reading(leftPos + x, topPos + y, w, h));
    }

    /** The plates below the slots and buttons, from the screen's corner. */
    protected void plates(GuiGraphicsExtractor graphics, int x, int y) {
    }

    @Override
    //? if >=26.4 {
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
    //?} else {
    /*public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
    *///?}
        Flat.panel(graphics, leftPos, topPos, wide, high);
        plates(graphics, leftPos, topPos);
    }

    @Override
    //? if >=26.4 {
    protected void extractLabels(GuiGraphicsExtractor graphics) {
    //?} else {
    /*protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    *///?}
        Flat.text(graphics, font, title.getString(), PAD, 8, wide / 2, Flat.TEXT, Flat.Align.LEFT);
        paint(graphics);
    }
}
