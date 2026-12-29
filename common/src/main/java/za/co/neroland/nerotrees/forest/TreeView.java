package za.co.neroland.nerotrees.forest;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Mood;

/** A tree as the map and the companion app see it. Its place is for the map only. */
public record TreeView(String species, String nameKey, Stage stage, Mood mood, int ripe, int unripe, int x, int y, int z) {

    public boolean hurt() {
        return mood == Mood.WOUNDED;
    }
}
