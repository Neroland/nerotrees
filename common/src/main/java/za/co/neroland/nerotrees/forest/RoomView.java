package za.co.neroland.nerotrees.forest;

import za.co.neroland.nerotrees.roots.Hall;

/** One room below an Ancestor, where it is in the world. {@code tree} is the place of its Heart, as a number. */
public record RoomView(long tree, int number, Hall kind, int x, int z, int radius, int floor, int ceiling) {

    public boolean holds(double px, double py, double pz) {
        double dx = px - x;
        double dz = pz - z;
        return dx * dx + dz * dz <= radius * radius && py >= floor - 1 && py <= ceiling + 1;
    }
}
