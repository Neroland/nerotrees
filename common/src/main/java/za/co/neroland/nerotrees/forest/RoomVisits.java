package za.co.neroland.nerotrees.forest;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The rooms that each player has been in since they joined, so that their map can draw a floor plan of them. Memory only:
 * it is never saved, logged or sent to anybody else, and it goes when the player leaves or asks to be forgotten.
 */
public final class RoomVisits {

    /** A map keeps this many rooms of one player; the oldest go first. */
    static final int MOST = 128;

    private final Map<UUID, Map<String, Set<RoomView>>> visits = new HashMap<>();

    public void visited(UUID player, String dimension, RoomView room) {
        Map<String, Set<RoomView>> mine = visits.computeIfAbsent(player, p -> new HashMap<>());
        Set<RoomView> here = mine.computeIfAbsent(dimension, d -> new LinkedHashSet<>());
        if (here.add(room) && here.size() > MOST) {
            here.remove(here.iterator().next());
        }
    }

    public List<RoomView> of(UUID player, String dimension) {
        return List.copyOf(visits.getOrDefault(player, Map.of()).getOrDefault(dimension, Set.of()));
    }

    /** Keeps only those who are still here. */
    public void only(Set<UUID> online) {
        visits.keySet().retainAll(online);
    }

    public void forget(UUID player) {
        visits.remove(player);
    }

    public void clear() {
        visits.clear();
    }

    public boolean mentions(UUID player) {
        return visits.containsKey(player);
    }
}
