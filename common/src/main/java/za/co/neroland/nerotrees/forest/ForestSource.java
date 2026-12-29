package za.co.neroland.nerotrees.forest;

import java.util.List;
import java.util.UUID;

/** Where the map and the companion app get the trees from. */
public interface ForestSource {

    /** Whether the companion app may be told anything. */
    boolean linkEnabled();

    /** The loaded groves of every world. */
    List<GroveView> groves();

    /** The loaded grown trees of a world, without those in a grove that is closed to guests. */
    List<TreeView> trees(String dimension);

    /** The rooms of a world that this player has been in since they joined. */
    List<RoomView> visited(UUID player, String dimension);

    /** How many ores a root could drink below a chunk, or -1 when nobody knows now. */
    int ore(String dimension, int chunkX, int chunkZ);
}
