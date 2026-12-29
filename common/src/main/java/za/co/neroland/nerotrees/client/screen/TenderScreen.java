package za.co.neroland.nerotrees.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import za.co.neroland.nerotrees.tender.TenderMenu;
import za.co.neroland.nerotrees.tender.TenderRules;

/** A Grove Tender: its energy and water, what it needs, what it gathered and what it is doing. */
public class TenderScreen extends PanelScreen<TenderMenu> {

    private static final int WIDTH = 176;
    private static final int HEIGHT = 234;
    private static final int BAR_X = 34;
    private static final int BAR_W = WIDTH - PAD - BAR_X;
    private static final int ENERGY_Y = 22;
    private static final int WATER_Y = 38;
    private static final int BAR_H = 12;
    private static final int ROW = 122;
    private static final int BLUE = 0xFF5CC8FF;

    private Flat.Reading energy;
    private Flat.Reading water;
    private Flat.Push timber;

    public TenderScreen(TenderMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void build() {
        energy = reading(BAR_X, ENERGY_Y, BAR_W, BAR_H);
        water = reading(BAR_X, WATER_Y, BAR_W, BAR_H);
        timber = push(PAD, ROW, 78, 15, Flat.Kind.SWITCH, Component.translatable("nerotrees.tender.timber"),
                Component.translatable("nerotrees.tender.timber.hover"), TenderMenu.BUTTON_TIMBER);
    }

    @Override
    protected void refresh() {
        energy.say(Component.translatable("nerotrees.tender.energy.hover", TenderRules.SAP));
        water.say(Component.translatable("nerotrees.tender.water.hover", TenderRules.REACH));
        timber.show(true, menu.timber());
    }

    private static int share(int now, int most) {
        return (int) (1000L * now / most);
    }

    @Override
    protected void plates(GuiGraphicsExtractor graphics, int x, int y) {
        menu.slots.forEach(slot -> Flat.well(graphics, x + slot.x - 1, y + slot.y - 1, 18, 18));
        Flat.bar(graphics, x + BAR_X, y + ENERGY_Y, BAR_W, BAR_H, share(menu.energy(), TenderRules.ENERGY), 0xFFE59A1E);
        Flat.bar(graphics, x + BAR_X, y + WATER_Y, BAR_W, BAR_H, share(menu.water(), TenderRules.TANK), 0xFF2C8FD0);
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics) {
        line(graphics, "energy", ENERGY_Y, menu.energy(), TenderRules.ENERGY);
        line(graphics, "water", WATER_Y, menu.water(), TenderRules.TANK);
        caption(graphics, "axe", TenderMenu.LEFT, 24);
        caption(graphics, "feed", TenderMenu.FEED_X, 60);
        caption(graphics, "seeds", TenderMenu.SEEDS_X, 60);
        Flat.caption(graphics, font, Component.translatable("nerotrees.tender.wood"), TenderMenu.LEFT, TenderMenu.OUT_Y - 10,
                100, Flat.Align.LEFT);
        Flat.text(graphics, font, Component.translatable("nerotrees.tender.trees", menu.trees()).getString(), 90, 8,
                WIDTH - PAD - 90, Flat.SUBTLE, Flat.Align.RIGHT);
        TenderRules.Status status = menu.status();
        int color = switch (status) {
            case WORKING, IDLE -> Flat.GOOD;
            case NO_WATER -> BLUE;
            default -> Flat.WARN;
        };
        Flat.text(graphics, font, Component.translatable("nerotrees.tender.status."
                + status.name().toLowerCase(java.util.Locale.ROOT)).getString(), 92, ROW + 4, WIDTH - PAD - 92, color,
                Flat.Align.RIGHT);
        Flat.text(graphics, font, playerInventoryTitle.getString(), TenderMenu.LEFT, TenderMenu.INVENTORY_Y - 11,
                WIDTH - 2 * PAD, Flat.SUBTLE, Flat.Align.LEFT);
    }

    private void caption(GuiGraphicsExtractor graphics, String key, int x, int room) {
        Flat.caption(graphics, font, Component.translatable("nerotrees.tender." + key), x, TenderMenu.TOOLS_Y - 10, room,
                Flat.Align.LEFT);
    }

    private void line(GuiGraphicsExtractor graphics, String key, int y, int now, int most) {
        Flat.text(graphics, font, Component.translatable("nerotrees.tender." + key).getString(), BAR_X + 4, y + 2, 50,
                Flat.TEXT, Flat.Align.LEFT);
        Flat.text(graphics, font, String.format(java.util.Locale.ROOT, "%,d / %,d", now, most), BAR_X + 54, y + 2,
                BAR_W - 58, Flat.TEXT, Flat.Align.RIGHT);
    }
}
