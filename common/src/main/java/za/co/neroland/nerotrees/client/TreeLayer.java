package za.co.neroland.nerotrees.client;

/**
 * Something more to draw on the nearest trees, such as the face of an elder. Registered once with
 * {@link ClientTrees#layer}, called on the render thread for every tree that is drawn in a frame.
 */
@FunctionalInterface
public interface TreeLayer {

    /**
     * @param tree  the tree; its plan, dress, stage, mood and how far away it is
     * @param ticks the time in ticks with the part of the tick that has gone by; stands still while the game does
     * @param out   takes what is to be drawn this frame, around the middle of the Heart
     */
    void draw(ClientTree tree, double ticks, Canvas out);
}
