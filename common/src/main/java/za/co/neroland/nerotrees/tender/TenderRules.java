package za.co.neroland.nerotrees.tender;

import za.co.neroland.nerotrees.grow.Stage;

/** What a Grove Tender does and what it costs. Plain sums. */
public final class TenderRules {

    /** It looks after trees this far away. */
    public static final int REACH = 16;
    /** One job in this many ticks. */
    public static final int EVERY = 40;
    public static final int ENERGY = 40_000;
    /** What one job costs. */
    public static final int JOB = 200;
    /** What felling a tree costs. */
    public static final int FELLING = 2_000;
    /** What one Heartsap is worth: forty jobs. */
    public static final int SAP = 8_000;
    /** Millibuckets. */
    public static final int TANK = 8_000;
    /** What one watering takes, and what it gives a tree out of 100: the same as by bucket. */
    public static final int DRINK = 500;
    public static final float WATERS = 50;
    /** A tree with less than this is watered. */
    public static final float DRY = 45;
    /** One job heals this much, out of 100. */
    public static final float BINDS = 20;
    /** A tree is fed this many days at a time, and no more often than this: a third faster than without. */
    public static final float MEAL = 0.25F;
    public static final int MEAL_EVERY = 18_000;
    /** An axe is worn by one for this many logs. */
    public static final int LOGS_A_WEAR = 4;

    /** What the screen says. The order is what is sent. */
    public enum Status {
        IDLE, WORKING, STOPPED, NO_ENERGY, NO_WATER, NO_AXE, FULL;

        private static final Status[] ALL = values();

        static Status byNumber(int number) {
            return ALL[Math.max(0, Math.min(ALL.length - 1, number))];
        }
    }

    private TenderRules() {
    }

    /** Whether timber mode may take this tree. Elders, grafted trees and those with a ribbon are never touched. */
    public static boolean fells(Stage stage, boolean growing, int grafts, boolean ribbon) {
        return stage == Stage.MATURE && !growing && grafts == 0 && !ribbon;
    }

    /** Whether a tree fed at {@code last} may be fed again; a tree never fed has 0. Times are game seconds. */
    public static boolean hungry(int last, int now) {
        return last == 0 || now < last || now - last >= MEAL_EVERY / 20;
    }

    public static int wear(int logs) {
        return Math.max(1, logs / LOGS_A_WEAR);
    }

    /** The comparator: 0 for nothing gathered, 15 for no room left. */
    public static int signal(int items, int room) {
        return items <= 0 || room <= 0 ? 0 : 1 + (int) (14L * Math.min(items, room) / room);
    }
}
