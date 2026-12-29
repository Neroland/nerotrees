package za.co.neroland.nerotrees.client.screen;

import java.util.function.BooleanSupplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.client.TreeSettings;

/** How this player likes to see trees. The mod list opens it, and {@code /nerotrees-client settings}. */
public final class SettingsScreen extends FlatScreen {

    private static final int WIDE = 236;
    private static final int FIRST = 24;
    private static final int ROW = 22;
    private static final int HIGH = FIRST + 4 * ROW + 42;

    private int row;

    public SettingsScreen(@Nullable Screen parent) {
        super(Component.translatable("nerotrees.settings.title"), parent, WIDE, HIGH);
    }

    /** Opens it over the game. */
    public static void open() {
        open(new SettingsScreen(null));
    }

    @Override
    protected void init() {
        super.init();
        row = 0;
        flips("reduced_motion", TreeSettings::reducedMotion,
                () -> TreeSettings.change(settings -> settings.setReducedMotion(!TreeSettings.reducedMotion())));
        flips("leaves", TreeSettings::leaves,
                () -> TreeSettings.change(settings -> settings.setLeaves(!TreeSettings.leaves())));
        flips("faces", TreeSettings::faces,
                () -> TreeSettings.change(settings -> settings.setFaces(!TreeSettings.faces())));
        Flat.Push[] far = new Flat.Push[1];
        far[0] = add(Flat.Kind.PLAIN, "distance", far(), () -> {
            TreeSettings.change(TreeSettings::nextDistance);
            far[0].setMessage(far());
        });
        far[0].show(true, false);
        addRenderableWidget(new Flat.Push(left() + WIDE / 2 - 40, top() + HIGH - 24, 80, 16, Flat.Kind.MAIN,
                Component.translatable("nerotrees.screen.done"), Component.translatable("nerotrees.screen.done.hover"),
                this::onClose));
    }

    private void flips(String id, BooleanSupplier now, Runnable flip) {
        Flat.Push[] push = new Flat.Push[1];
        push[0] = add(Flat.Kind.SWITCH, id, Component.translatable("nerotrees.settings." + id), () -> {
            flip.run();
            push[0].show(true, now.getAsBoolean());
        });
        push[0].show(true, now.getAsBoolean());
    }

    private Flat.Push add(Flat.Kind kind, String id, Component label, Runnable press) {
        return addRenderableWidget(new Flat.Push(left() + PAD, top() + FIRST + ROW * row++, WIDE - 2 * PAD, ROW - 4, kind,
                label, Component.translatable("nerotrees.settings." + id + ".hover"), press));
    }

    private static Component far() {
        return Component.translatable("nerotrees.settings.distance", TreeSettings.distance());
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics, int x, int y) {
        Flat.text(graphics, font, title.getString(), x + PAD, y + 8, WIDE - 2 * PAD, Flat.TEXT, Flat.Align.LEFT);
        Flat.caption(graphics, font, Component.translatable("nerotrees.settings.mine"), x + PAD, y + HIGH - 38,
                WIDE - 2 * PAD, Flat.Align.MIDDLE);
    }
}
