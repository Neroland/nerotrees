package za.co.neroland.nerotrees.client.screen;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Why;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.rings.Reading;
import za.co.neroland.nerotrees.rings.Ring;
import za.co.neroland.nerotrees.rings.RingPicture;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * The rings of a tree with what each of them stands for. Through a Ring Lens there is a second page: how the tree is
 * now, why, and what it needs.
 */
public final class ReadingScreen extends FlatScreen {

    private static final int WIDE = 336;
    private static final int HIGH = 206;
    private static final int DISC = 152;
    private static final int TOP = 26;
    private static final int LIST_X = PAD + DISC + 10;
    private static final int LIST_W = WIDE - LIST_X - PAD;
    private static final int ROW = 12;
    private static final int ROWS = 12;
    private static final int SOIL = 0x8A5A3A;

    private final Reading reading;
    private final boolean standing;
    private final List<Ring> rings;
    private final RingPicture slice;
    /** The ring of each entry of the diary. */
    private final int[] ringOf;

    private boolean memories;
    private int first;
    private int mouseX = -1;
    private int mouseY = -1;
    private int shown = -2;
    private Picture picture;
    private Flat.Push now;
    private Flat.Push past;
    private Flat.Push up;
    private Flat.Push down;

    private ReadingScreen(Reading reading, boolean standing) {
        super(Component.translatable("nerotrees.reading.title", species(reading.species()),
                Component.translatable("nerotrees.stage." + reading.stage().id())), null, WIDE, HIGH);
        this.reading = reading;
        this.standing = standing;
        memories = !standing;
        rings = reading.rings();
        slice = new RingPicture(rings, DISC, reading.seed(), bark(reading));
        ringOf = new int[reading.diary().size()];
        for (int ring = 0; ring < rings.size(); ring++) {
            for (int entry : rings.get(ring).entries()) {
                ringOf[entry] = ring;
            }
        }
    }

    /** @param standing whether the tree still stands */
    public static void open(Reading reading, boolean standing) {
        open(new ReadingScreen(reading, standing));
    }

    private static int bark(Reading reading) {
        Minecraft minecraft = Minecraft.getInstance();
        Species species = minecraft.level == null ? null : SpeciesCatalog.of(minecraft.level).get(reading.species());
        return species == null ? SOIL : species.bark();
    }

    private static Component species(Identifier id) {
        return Component.translatable("species." + id.getNamespace() + "." + id.getPath());
    }

    @Override
    protected void init() {
        super.init();
        if (picture == null) {
            picture = new Picture("tree_rings", DISC, DISC);
        }
        shown = -2;
        int x = left() + LIST_X;
        if (standing) {
            now = addRenderableWidget(tab(x, "now", false));
            past = addRenderableWidget(tab(x + LIST_W / 2 + 1, "memories", true));
        }
        up = addRenderableWidget(arrow(x + LIST_W - 32, "\u25B2", -ROWS));
        down = addRenderableWidget(arrow(x + LIST_W - 15, "\u25BC", ROWS));
        addRenderableWidget(new Flat.Push(x, top() + HIGH - 22, 60, 15, Flat.Kind.MAIN,
                Component.translatable("nerotrees.screen.done"), Component.translatable("nerotrees.screen.done.hover"),
                this::onClose));
        scroll(0);
    }

    private Flat.Push tab(int x, String page, boolean toMemories) {
        String key = "nerotrees.reading." + page;
        return new Flat.Push(x, top() + 6, LIST_W / 2 - 1, 15, Flat.Kind.PLAIN, Component.translatable(key),
                Component.translatable(key + ".hover"), () -> {
                    memories = toMemories;
                    scroll(0);
                });
    }

    private Flat.Push arrow(int x, String sign, int by) {
        return new Flat.Push(x, top() + HIGH - 22, 15, 15, Flat.Kind.PLAIN, Component.literal(sign),
                Component.translatable("nerotrees.reading.more"), () -> scroll(by));
    }

    private void scroll(int by) {
        int most = Math.max(0, ringOf.length - ROWS);
        first = Math.max(0, Math.min(most, first + by));
        if (standing) {
            now.show(true, !memories);
            past.show(true, memories);
        }
        up.there(memories && most > 0);
        down.there(memories && most > 0);
        up.show(first > 0, false);
        down.show(first < most, false);
    }

    @Override
    //? if >=1.20.2 {
    public boolean mouseScrolled(double x, double y, double sideways, double by) {
        if (memories && by != 0) {
            scroll(by > 0 ? -3 : 3);
            return true;
        }
        return super.mouseScrolled(x, y, sideways, by);
    }
    //?} else {
    /*public boolean mouseScrolled(double x, double y, double by) {
        if (memories && by != 0) {
            scroll(by > 0 ? -3 : 3);
            return true;
        }
        return super.mouseScrolled(x, y, by);
    }
    *///?}

    @Override
    public void mouseMoved(double x, double y) {
        mouseX = (int) x;
        mouseY = (int) y;
        super.mouseMoved(x, y);
    }

    @Override
    public void removed() {
        super.removed();
        if (picture != null) {
            picture.close();
            picture = null;
        }
    }

    @Override
    protected void paint(GuiGraphicsExtractor graphics, int x, int y) {
        if (picture == null) {
            return;
        }
        Flat.text(graphics, font, title.getString(), x + PAD, y + 9, DISC, Flat.TEXT, Flat.Align.LEFT);

        int row = row(mouseX - x, mouseY - y);
        int ring = row >= 0 ? ringOf[row] : slice.ringAt(mouseX - x - PAD, mouseY - y - TOP);
        if (row < 0 && ring >= 0 && memories && !rings.get(ring).entries().isEmpty()) {
            int entry = rings.get(ring).entries().get(0);
            if (entry < first || entry >= first + ROWS) {
                scroll(entry - ROWS / 2 - first);
            }
        }
        if (ring != shown) {
            shown = ring;
            picture.show(slice.paint(ring));
        }
        picture.blit(graphics, x + PAD, y + TOP, DISC, DISC);
        under(graphics, x + PAD, y + TOP + DISC + 5, ring, row);
        if (memories) {
            memories(graphics, x + LIST_X, y + TOP, ring);
        } else {
            now(graphics, x + LIST_X, y + TOP);
        }
    }

    /** The entry of the diary under the mouse, or -1. */
    private int row(int x, int y) {
        if (!memories || x < LIST_X || x >= LIST_X + LIST_W || y < TOP || y >= TOP + ROWS * ROW) {
            return -1;
        }
        int row = first + (y - TOP) / ROW;
        return row < ringOf.length ? row : -1;
    }

    /** What the ring under the mouse is, or how old the tree is. */
    private void under(GuiGraphicsExtractor graphics, int x, int y, int ring, int row) {
        Component text;
        int colour = Flat.SUBTLE;
        if (ring < 0) {
            text = Component.translatable("nerotrees.reading.lived", reading.lived(), rings.size());
        } else {
            List<Integer> entries = rings.get(ring).entries();
            int entry = row >= 0 ? row : entries.isEmpty() ? -1 : entries.get(0);
            text = entry < 0 ? Component.translatable("nerotrees.reading.quiet", rings.get(ring).day())
                    : Component.translatable("nerotrees.reading.entry", reading.diary().get(entry).day(),
                            event(reading.diary().get(entry)));
            colour = Flat.TEXT;
        }
        int line = y;
        for (String part : TextFit.lines(text.getString(), DISC, 2, font::width)) {
            Flat.text(graphics, font, part, x, line, DISC, colour, Flat.Align.MIDDLE);
            line += 9;
        }
    }

    /** What happened, without the day. */
    private static Component event(Diary.Entry entry) {
        String key = "nerotrees.event." + entry.event().id();
        Identifier of = entry.detail().isEmpty() ? null : Identifier.tryParse(entry.detail());
        Component what = switch (entry.event()) {
            case GRAFT, NEIGHBOUR -> of == null ? Component.empty() : species(of);
            case ORE -> of == null ? Component.empty()
                    : Component.translatable("block." + of.getNamespace() + "." + of.getPath().replace('/', '.'));
            default -> Component.empty();
        };
        Component out = Component.translatable(key, what);
        return entry.times() > 1 ? Component.translatable("nerotrees.reading.times", out, entry.times()) : out;
    }

    private void memories(GuiGraphicsExtractor graphics, int x, int y, int ring) {
        Flat.well(graphics, x, y - 1, LIST_W, ROWS * ROW + 2);
        if (ringOf.length == 0) {
            Flat.caption(graphics, font, Component.translatable("nerotrees.reading.nothing"), x + 4, y + 4, LIST_W - 8,
                    Flat.Align.LEFT);
        }
        for (int i = first; i < Math.min(ringOf.length, first + ROWS); i++) {
            Diary.Entry entry = reading.diary().get(i);
            int line = y + (i - first) * ROW;
            boolean lit = ringOf[i] == ring;
            if (lit) {
                graphics.fill(x + 1, line, x + LIST_W - 1, line + ROW, 0xFF417A54);
            }
            int colour = 0xFF000000 | Ring.colour(entry.event());
            graphics.fill(x + 4, line + 2, x + 11, line + 9, 0xFF3A2408);
            graphics.fill(x + 5, line + 3, x + 10, line + 8, colour);
            Flat.text(graphics, font, Integer.toString(entry.day()), x + 13, line + 2, 20, Flat.SUBTLE, 0.85F,
                    Flat.Align.RIGHT);
            Flat.text(graphics, font, event(entry).getString(), x + 38, line + 2, LIST_W - 41,
                    lit ? Flat.TEXT : 0xFFF0EBD2, 0.9F, Flat.Align.LEFT);
        }
    }

    private void now(GuiGraphicsExtractor graphics, int x, int y) {
        int line = y;
        if (reading.stage().alive()) {
            Flat.caption(graphics, font, Component.translatable("nerotrees.reading.feels"), x, line, LIST_W, Flat.Align.LEFT);
            Flat.text(graphics, font, Component.translatable("nerotrees.mood." + reading.mood().id()).getString(), x,
                    line + 8, LIST_W, mood(), 1.25F, Flat.Align.LEFT);
            line += 22;
            for (Why why : reading.why()) {
                int colour = why.good() > 0 ? Flat.GOOD : why.good() < 0 ? Flat.DANGER : Flat.SUBTLE;
                graphics.fill(x + 1, line + 2, x + 5, line + 6, colour);
                line = lines(graphics, Component.translatable(why.key()), x + 9, line, Flat.TEXT, 1);
                if (why.good() < 0) {
                    line = lines(graphics, Component.translatable(why.need()), x + 9, line, Flat.WARN, 2);
                }
                line += 2;
            }
        }
        line += 3;
        graphics.fill(x, line, x + LIST_W, line + 1, Flat.EDGE);
        line = lines(graphics, next(), x, line + 5, Flat.TEXT, 3) + 3;
        if (!reading.grafts().isEmpty()) {
            List<String> names = new ArrayList<>();
            reading.grafts().forEach(graft -> names.add(species(graft).getString()));
            line = lines(graphics, Component.translatable("nerotrees.reading.grafts", String.join(", ", names)), x, line,
                    Flat.TEXT, 2) + 3;
        }
        if (!reading.leaves().equals(reading.species()) || !reading.gift().equals(reading.species())) {
            lines(graphics, Component.translatable("nerotrees.reading.cross", species(reading.leaves()),
                    species(reading.gift())), x, line, Flat.TEXT, 2);
        }
    }

    private int mood() {
        return switch (reading.mood()) {
            case THRIVING -> Flat.GOOD;
            case CONTENT -> Flat.TEXT;
            case THIRSTY -> Flat.WARN;
            case WOUNDED -> Flat.DANGER;
            case DREAMING -> 0xFFBFD4FF;
        };
    }

    /** What it takes to get to the next stage. */
    private Component next() {
        Stage stage = reading.stage();
        if (stage == Stage.ANCESTOR) {
            return Component.translatable("nerotrees.next.never");
        }
        if (reading.ready()) {
            return Component.translatable("nerotrees.next.ready");
        }
        Component name = Component.translatable("nerotrees.stage." + Stage.byNumber(stage.ordinal() + 1).id());
        if (stage == Stage.ELDER) {
            return Component.translatable("nerotrees.next.ancestor", reading.left());
        }
        if (reading.blooming() > 0) {
            return Component.translatable("nerotrees.next.blooms", name, reading.left(), reading.blooming());
        }
        return Component.translatable("nerotrees.next.days", name, reading.left());
    }

    /** @return where the next line goes */
    private int lines(GuiGraphicsExtractor graphics, Component text, int x, int y, int colour, int most) {
        float size = 0.85F;
        int room = LIST_X + LIST_W - (x - left());
        int line = y;
        for (String part : TextFit.lines(text.getString(), (int) (room / size), most, font::width)) {
            Flat.text(graphics, font, part, x, line, room, colour, size, Flat.Align.LEFT);
            line += 9;
        }
        return line;
    }
}
