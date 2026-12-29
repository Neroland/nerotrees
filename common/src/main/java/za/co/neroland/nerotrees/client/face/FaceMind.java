package za.co.neroland.nerotrees.client.face;

import za.co.neroland.nerotrees.heart.Mood;

/**
 * What goes on behind one face: which look it is heading for, where it looks and when it blinks. Knows no game, only
 * ticks, so the same calls always give the same face.
 */
public final class FaceMind {

    /** It looks up when somebody is this near, and dozes off again when they are further than the second. */
    public static final double WAKES = 18;
    public static final double DOZES = 24;
    /** So near it peeks with one eye when it is asleep. */
    private static final double PEEKS = 5;
    private static final int WINCES = 16;
    private static final int STARTLES = 70;
    private static final int DELIGHTS = 44;

    private Look look = Look.of(Mood.DREAMING);
    private boolean started;
    private boolean awake;
    private double last;
    private double opened = -1_000;
    private double felt = -1_000;
    private Feeling feeling = Feeling.HURT;
    private double nextBlink;
    private double blinks = -100;
    private double peeks = -1_000;
    private boolean near;
    private float gazeX;
    private float gazeY;
    private float shut;
    private float other;
    private double breath;

    /** Something a tree feels for a moment. */
    public enum Feeling {
        HURT, ALARM, JOY
    }

    /** It opens its eyes for the first time, slowly, and is glad to be here. */
    public void opens(double now) {
        started = true;
        last = now;
        opened = now;
        nextBlink = now + 110;
        look = Look.of(Mood.DREAMING);
        feel(Feeling.JOY, now + 70);
    }

    /** Something happened to it. */
    public void feel(Feeling what, double now) {
        feeling = what;
        felt = now;
    }

    /**
     * @param far   how many blocks away the nearest player is that it can see; as much as you like when there is none
     * @param side  where that player is from the middle of the face, -1 to 1 for all it can turn its eyes to its left
     *              and right, {@code up} the same for down and up
     * @param still whether nothing may move by itself
     */
    public void step(Mood mood, double now, double far, float side, float up, boolean still, FaceStyle style, int seed) {
        double passed = started ? Math.max(0, Math.min(10, now - last)) : 100;
        if (!started) {
            started = true;
            awake = far < DOZES;
            nextBlink = now + 20 + (seed & 63);
        }
        last = now;
        awake = far < (awake ? DOZES : WAKES);
        double since = now - felt;
        Look to = target(mood, since);
        float speed = feeling == Feeling.HURT && since >= 0 && since < WINCES ? 0.5F : now - opened < 70 ? 0.035F : 0.16F;
        look = look.towards(to, still ? 1 : part(speed, passed));
        boolean sleeps = to.lid() > 0.95F;
        float turnX = sleeps || !awake ? 0 : clamp(side);
        float turnY = sleeps || !awake ? -to.down() * 0.6F : clamp(up) - to.down() * 0.35F;
        float turn = still ? 1 : part(0.22F, passed);
        gazeX = Look.mix(gazeX, turnX, turn);
        gazeY = Look.mix(gazeY, clamp(turnY), turn);
        if (still) {
            shut = look.lid();
            other = shut;
            breath = 0;
            return;
        }
        breath = now * (sleeps ? 0.05 : 0.09) + (seed & 255);
        if (now >= nextBlink) {
            blinks = now;
            // Slowly, and now and then twice.
            nextBlink = now + ((seed ^ (long) now) % 5 == 0 ? 9 : 70 + Math.floorMod(seed * 31L + (long) now * 17, 90));
        }
        if (sleeps && far < PEEKS && !near) {
            peeks = now + 12;
        }
        near = far < PEEKS;
        float rest = Math.max(look.lid(), style.sleepy() * (1 - look.brow() * 0.5F));
        float blink = blink(now - blinks);
        shut = Math.max(rest, blink);
        // Asleep, but curious: one eye opens a crack.
        float peek = sleeps ? bump(now - peeks, 34) * 0.6F : 0;
        other = Math.max(0, shut - peek);
        if (peek > 0) {
            gazeX = Look.mix(gazeX, clamp(side), 0.3F);
        }
    }

    private Look target(Mood mood, double since) {
        Look usual = Look.of(mood);
        if (since >= 0) {
            switch (feeling) {
                case HURT -> {
                    if (since < WINCES) {
                        return Look.WINCE;
                    }
                }
                case ALARM -> {
                    if (since < STARTLES) {
                        return Look.STARTLED;
                    }
                }
                case JOY -> {
                    if (since < DELIGHTS) {
                        return Look.DELIGHTED;
                    }
                }
            }
        }
        return awake || mood == Mood.DREAMING ? usual : usual.dozing();
    }

    /** Down in four ticks, up in seven. */
    static float blink(double since) {
        if (since < 0 || since > 11) {
            return 0;
        }
        return (float) (since < 4 ? since / 4 : 1 - (since - 4) / 7);
    }

    private static float bump(double since, double lasts) {
        return since < 0 || since > lasts ? 0 : (float) Math.sin(since / lasts * Math.PI);
    }

    /** Of the way that is left, as much for ten small steps as for one large one. */
    private static float part(float speed, double passed) {
        return (float) (1 - Math.pow(1 - speed, passed));
    }

    private static float clamp(float value) {
        return Math.max(-1, Math.min(1, value));
    }

    public Look look() {
        return look;
    }

    /** How far the lid of the left ({@code false}) or right eye is closed. */
    public float lid(boolean right) {
        return right ? other : shut;
    }

    public float gazeX() {
        return gazeX;
    }

    public float gazeY() {
        return gazeY;
    }

    /** In and out, -1 to 1. */
    public float breath() {
        return (float) Math.sin(breath);
    }

    /** Runs on and on, for what drips and blinks. */
    public double clock() {
        return last;
    }

    /** The mind of a face that is only wood now. */
    public static FaceMind carved() {
        FaceMind out = new FaceMind();
        out.look = Look.CARVED;
        out.shut = 1;
        out.other = 1;
        out.started = true;
        return out;
    }
}
