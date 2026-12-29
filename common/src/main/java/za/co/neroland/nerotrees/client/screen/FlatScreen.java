package za.co.neroland.nerotrees.client.screen;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A panel in the middle of the screen that belongs to no menu: only this client knows of it. */
abstract class FlatScreen extends Screen {

    protected static final int PAD = 8;

    protected final int wide;
    protected final int high;
    private final @Nullable Screen parent;

    protected FlatScreen(Component title, @Nullable Screen parent, int wide, int high) {
        super(title);
        this.parent = parent;
        this.wide = wide;
        this.high = high;
    }

    /** Opens {@code screen}, or closes whatever is open for null. */
    static void open(@Nullable Screen screen) {
        //? if >=26.2 {
        Minecraft.getInstance().gui.setScreen(screen);
        //?} else {
        /*Minecraft.getInstance().setScreen(screen);
        *///?}
    }

    protected final int left() {
        return (width - wide) / 2;
    }

    protected final int top() {
        return (height - high) / 2;
    }

    /** Draws the panel and what is on it, below the buttons. */
    protected abstract void paint(GuiGraphicsExtractor graphics, int x, int y);

    private void body(GuiGraphicsExtractor graphics) {
        Flat.panel(graphics, left(), top(), wide, high);
        paint(graphics, left(), top());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        open(parent);
    }

    //? if >=26.4 {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        body(graphics);
        super.extractRenderState(graphics);
    }
    //?} else if >=26.1 {
    /*@Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        body(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }
    *///?} else if >=1.20.2 {
    /*@Override
    public void renderBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        body(graphics);
    }
    *///?} else {
    /*@Override
    public void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics);
        body(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    *///?}
}
