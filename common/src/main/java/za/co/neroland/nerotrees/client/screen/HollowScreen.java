package za.co.neroland.nerotrees.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.hollow.RootHollowMenu;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;

/** The Root Hollow: whose gifts it gathers, how many hang there, and what has dropped into it. */
public final class HollowScreen extends AbstractContainerScreen<RootHollowMenu> {

    private static final int WIDE = 176;
    private static final int HIGH = 204;
    private static final int TEXT = 0xFF4A3524;
    private static final int SOFT = 0xFF7D6650;
    private static final int LEAF = 0xFF3F8A3C;
    private static final int GOLD = 0xFFC77E12;
    /** The colour of each mood, in their order. */
    private static final int[] MOODS = {0xFF43B649, 0xFF8CBF3F, 0xFFE0A030, 0xFFD9483B, 0xFF7C6BD6};

    public HollowScreen(RootHollowMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDE, HIGH);
    }

    @Override
    //? if >=26.4 {
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
    //?} else {
    /*public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
    *///?}
        int x = leftPos;
        int y = topPos;
        // Bark around pale wood, with a light edge on top.
        plate(graphics, x - 3, y - 3, WIDE + 6, HIGH + 6, 0xFF6B4A2E);
        plate(graphics, x - 2, y - 2, WIDE + 4, HIGH + 4, 0xFFA87A4C);
        graphics.fill(x, y, x + WIDE, y + HIGH, 0xFFF3E3C3);
        for (int ring = 0; ring < 5; ring++) {
            int at = y + 118 + ring * 19;
            graphics.fill(x + 3, at, x + WIDE - 3, at + 1, 0x14A8703C);
        }
        graphics.fill(x + 6, y + 18, x + WIDE - 6, y + 44, 0xFFE4F0CF);
        graphics.fill(x + 6, y + 18, x + 8, y + 44, tree() == 0 ? SOFT : MOODS[mood().ordinal() % MOODS.length]);
        for (Slot slot : menu.slots) {
            boolean own = slot.index < RootHollowMenu.SIZE;
            graphics.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, own ? 0xFF8A6238 : 0xFFC2A57C);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 17, y + slot.y + 17, 0xFFFFF6DF);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, own ? 0xFFD9BE90 : 0xFFE6D2AC);
        }
    }

    private static void plate(GuiGraphicsExtractor graphics, int x, int y, int wide, int high, int colour) {
        graphics.fill(x + 1, y, x + wide - 1, y + high, colour);
        graphics.fill(x, y + 1, x + wide, y + high - 1, colour);
    }

    private int tree() {
        return menu.data(RootHollowMenu.SPECIES);
    }

    private Mood mood() {
        return Mood.byNumber(menu.data(RootHollowMenu.MOOD));
    }

    @Override
    //? if >=26.4 {
    protected void extractLabels(GuiGraphicsExtractor graphics) {
    //?} else {
    /*protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
    *///?}
        graphics.text(font, title, 8, 6, TEXT, false);
        int tree = tree();
        if (tree <= 0 || tree > SpeciesContent.SPECIES.size()) {
            graphics.text(font, Component.translatable("screen.nerotrees.hollow.none"), 13, 27, SOFT, false);
        } else {
            Component name = Component.translatable("species.nerotrees." + SpeciesContent.SPECIES.get(tree - 1));
            Component stage = Component.translatable("nerotrees.stage." + Stage.byNumber(menu.data(RootHollowMenu.STAGE)).id());
            Component how = Component.translatable("nerotrees.mood." + mood().id());
            graphics.text(font, name, 13, 21, LEAF, false);
            Component state = Component.translatable("screen.nerotrees.hollow.stage", stage, how);
            graphics.text(font, state, WIDE - 11 - font.width(state), 21, SOFT, false);
            boolean full = full();
            graphics.text(font, full ? Component.translatable("screen.nerotrees.hollow.full")
                    : Component.translatable("screen.nerotrees.hollow.ripe", menu.data(RootHollowMenu.RIPE),
                            menu.data(RootHollowMenu.GROWING)), 13, 33, full ? GOLD : TEXT, false);
        }
        graphics.text(font, playerInventoryTitle, 8, RootHollowMenu.INVENTORY_Y - 11, SOFT, false);
    }

    private boolean full() {
        for (int i = 0; i < RootHollowMenu.SIZE; i++) {
            if (!menu.slots.get(i).hasItem()) {
                return false;
            }
        }
        return true;
    }
}
