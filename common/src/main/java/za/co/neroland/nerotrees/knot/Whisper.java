package za.co.neroland.nerotrees.knot;

import java.util.Locale;
import java.util.function.Predicate;

import net.minecraft.util.StringRepresentable;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.heart.Why;

/** The one thing a Whisper Knot listens for. Part of the block's state: never rename one. */
public enum Whisper implements StringRepresentable {

    /** A gift hangs ripe. */
    RIPE,
    THIRSTY,
    HURT,
    /** It has become an elder. */
    ELDER,
    /** An elder is old enough to become an Ancestor, if a player wants it to. */
    READY,
    /** A tree of its grove has just been hurt. */
    WARNING;

    /** A warning is heard for this many ticks. */
    public static final int HEARD = 60;
    /** From this wound on a tree says that it hurts. */
    private static final float SORE = 5;

    private static final Whisper[] ALL = values();
    private static Predicate<HeartBlockEntity> ripe = tree -> false;

    /** For the feature that hangs gifts on trees: whether one of them is ripe. During common init. */
    public static void ripe(Predicate<HeartBlockEntity> now) {
        ripe = now;
    }

    public Whisper step(int by) {
        return ALL[Math.floorMod(ordinal() + by, ALL.length)];
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Whether {@code tree} says it right now. */
    public boolean said(HeartBlockEntity tree) {
        return this == RIPE ? ripe.test(tree) : said(tree.data(), tree.sinceAlarm());
    }

    /** The same without a world, for all but gifts. @param alarm the ticks since the tree was last alarmed */
    boolean said(TreeData tree, long alarm) {
        return switch (this) {
            case RIPE -> false;
            case THIRSTY -> tree.stage.alive() && tree.water < Why.ENOUGH;
            case HURT -> tree.stage.alive() && tree.hurt >= SORE;
            case ELDER -> tree.stage.ordinal() >= Stage.ELDER.ordinal();
            case READY -> tree.stage == Stage.ELDER && tree.age >= Stage.ANCESTOR.day();
            case WARNING -> alarm < HEARD;
        };
    }
}
