package za.co.neroland.nerotrees.grow;

import java.util.Arrays;

/**
 * What the place a tree stands at does to its body. Looked at now and then and kept with the tree, so that its plan
 * always comes out the same until it is looked at again.
 *
 * @param leanX  how the trunk leans, in blocks at its top for every ten blocks of height
 * @param stunt  1 for full height, less where it is windy
 * @param water  the way to the nearest water, 0 to 7 from north clockwise, or -1
 * @param room   for each of the eight ways, how many blocks a limb may reach before it meets a wall or another crown
 */
public record Site(float leanX, float leanZ, float stunt, int water, byte[] room) {

    public static final int WAYS = 8;
    public static final Site OPEN = new Site(0, 0, 1, -1, open());

    public Site {
        leanX = Math.max(-3, Math.min(3, leanX));
        leanZ = Math.max(-3, Math.min(3, leanZ));
        stunt = Math.max(0.5F, Math.min(1, stunt));
        room = room.length == WAYS ? room.clone() : open();
    }

    private static byte[] open() {
        byte[] out = new byte[WAYS];
        Arrays.fill(out, (byte) Shape.WIDEST);
        return out;
    }

    /** How far a limb that leaves at this angle may reach; the angle is 0 to the north and grows clockwise. */
    float reach(double angle) {
        double at = angle / (2 * Math.PI) * WAYS;
        int low = Math.floorMod((int) Math.floor(at), WAYS);
        float part = (float) (at - Math.floor(at));
        return room[low] * (1 - part) + room[(low + 1) % WAYS] * part;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Site site && leanX == site.leanX && leanZ == site.leanZ && stunt == site.stunt
                && water == site.water && Arrays.equals(room, site.room);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(room) * 31 + Float.hashCode(leanX) * 17 + Float.hashCode(leanZ) * 7
                + Float.hashCode(stunt) + water;
    }
}
