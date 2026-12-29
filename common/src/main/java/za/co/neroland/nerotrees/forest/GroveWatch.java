package za.co.neroland.nerotrees.forest;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Notices when a tree in somebody's grove is hurt, by comparing what it sees with what it saw last. Memory only. A grove
 * that is not loaded keeps what was last seen of it, for as long as its stone stands.
 */
public final class GroveWatch {

    /** Where the news goes. */
    public interface News {

        /** {@code hurt} trees of the grove are wounded now, more than before. */
        void hurt(UUID owner, long grove, int hurt);

        /** None of the groves of {@code owner} has a wounded tree any more. */
        void allWell(UUID owner);
    }

    /** Whether a stone that is not loaded still belongs to somebody. */
    public interface Keeps {
        boolean keeps(long grove, UUID owner);
    }

    private record State(UUID owner, int hurt) {
    }

    private final Map<Long, State> last = new HashMap<>();

    /** Forgets everything: a new server. */
    public void reset() {
        last.clear();
    }

    /** Forgets that {@code player} owned anything. */
    public void forget(UUID player) {
        last.values().removeIf(state -> state.owner.equals(player));
    }

    public void look(Collection<GroveView> groves, Keeps keeps, News news) {
        Set<UUID> worried = worried();
        Set<Long> seen = new HashSet<>();
        for (GroveView grove : groves) {
            seen.add(grove.id());
            int hurt = grove.hurt();
            State was = last.put(grove.id(), new State(grove.owner(), hurt));
            if (was == null) {
                // What was hurt when it was first seen is no news; an old alert goes when all is well.
                worried.add(grove.owner());
            }
            if (was != null && was.owner.equals(grove.owner()) && hurt > was.hurt) {
                news.hurt(grove.owner(), grove.id(), hurt);
            }
        }
        last.entrySet().removeIf(e -> !seen.contains(e.getKey()) && !keeps.keeps(e.getKey(), e.getValue().owner));
        worried.removeAll(worried());
        worried.forEach(news::allWell);
    }

    private Set<UUID> worried() {
        Set<UUID> out = new HashSet<>();
        last.values().stream().filter(state -> state.hurt > 0).forEach(state -> out.add(state.owner));
        return out;
    }

    public boolean mentions(UUID player) {
        return last.values().stream().anyMatch(state -> state.owner.equals(player));
    }
}
