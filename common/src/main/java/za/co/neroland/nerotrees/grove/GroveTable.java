package za.co.neroland.nerotrees.grove;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

/** Whose Grovekeeper's Stone is whose: the only thing NeroTrees knows about players. No name and no place. */
public final class GroveTable {

    /**
     * @param stone the number the stone in the world carries
     * @param day   the last day its owner was online, counted since 1970; no time of day
     */
    public record Row(long stone, UUID owner, int day) {
    }

    private final Map<Long, Row> rows = new LinkedHashMap<>();
    private long next;

    public GroveTable() {
        this(List.of(), 1);
    }

    public GroveTable(Collection<Row> rows, long next) {
        rows.forEach(row -> this.rows.put(row.stone(), row));
        this.next = Math.max(1, Math.max(next, this.rows.keySet().stream().mapToLong(Long::longValue).max().orElse(0) + 1));
    }

    /** A new stone of this player. */
    public long claim(UUID owner, int day) {
        long stone = next++;
        rows.put(stone, new Row(stone, owner, day));
        return stone;
    }

    public @Nullable UUID owner(long stone) {
        Row row = rows.get(stone);
        return row == null ? null : row.owner();
    }

    public boolean remove(long stone) {
        return rows.remove(stone) != null;
    }

    /** @return whether anything changed */
    public boolean seen(UUID owner, int day) {
        boolean changed = false;
        for (Map.Entry<Long, Row> entry : rows.entrySet()) {
            Row row = entry.getValue();
            if (row.owner().equals(owner) && row.day() < day) {
                entry.setValue(new Row(row.stone(), owner, day));
                changed = true;
            }
        }
        return changed;
    }

    /** Forgets every owner not seen for longer than {@code days}. */
    public boolean sweep(int today, int days) {
        return rows.values().removeIf(row -> today - row.day() > days);
    }

    public boolean erase(UUID player) {
        return rows.values().removeIf(row -> row.owner().equals(player));
    }

    public boolean mentions(UUID player) {
        return rows.values().stream().anyMatch(row -> row.owner().equals(player));
    }

    public List<Row> of(UUID player) {
        return rows.values().stream().filter(row -> row.owner().equals(player)).toList();
    }

    public List<Row> rows() {
        return new ArrayList<>(rows.values());
    }

    public long next() {
        return next;
    }
}
