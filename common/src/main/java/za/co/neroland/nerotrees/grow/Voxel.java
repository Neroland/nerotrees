package za.co.neroland.nerotrees.grow;

/** One block of a plan packed into an int: part, axis, tone, whose leaves it has, and the limb it belongs to. */
public final class Voxel {

    public static final int AXIS_X = 0;
    public static final int AXIS_Y = 1;
    public static final int AXIS_Z = 2;

    private Voxel() {
    }

    /**
     * @param tone  0 to 15, the shade of a leaf
     * @param graft 0 for the tree's own, else the number of the graft it grew from
     * @param limb  the limb that carries it; the trunk is 0
     */
    public static int of(Part part, int axis, int tone, int graft, int limb) {
        return part.ordinal() | axis << 4 | tone << 6 | graft << 10 | limb << 13;
    }

    public static Part part(int voxel) {
        return Part.byNumber(voxel & 15);
    }

    public static int axis(int voxel) {
        return voxel >>> 4 & 3;
    }

    public static int tone(int voxel) {
        return voxel >>> 6 & 15;
    }

    public static int graft(int voxel) {
        return voxel >>> 10 & 7;
    }

    public static int limb(int voxel) {
        return voxel >>> 13 & 255;
    }
}
