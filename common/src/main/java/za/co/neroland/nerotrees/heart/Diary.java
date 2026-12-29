package za.co.neroland.nerotrees.heart;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import za.co.neroland.nerotrees.compat.Tags;

/** What a tree remembers: events and the day of its life they happened on, never who caused them. */
public final class Diary {

    /** Saved by number: append only. */
    public enum Event {
        PLANTED, SPROUTED, SAPLING, MATURED, ELDER, ANCESTOR,
        /** It bloomed. */
        BLOOM,
        /** It had no water; it had water again. */
        DROUGHT, WATER,
        /** Somebody watered it by hand or machine. */
        WATERED,
        CUT, FIRE, LIGHTNING, HEALED,
        /** Detail: the species. */
        GRAFT,
        /** Detail: the block it drank. */
        ORE,
        WALK, FED, HAPPY,
        /** Detail: the species of another tree near it. */
        NEIGHBOUR,
        /** An ordinary tree that was woken. */
        WOKEN;

        private static final Event[] ALL = values();

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** @param detail the id of a block or species, or empty; never a player or a place */
    public record Entry(Event event, int day, int times, String detail) {
    }

    /** The oldest entries beyond this many are forgotten, except its ages. */
    public static final int MOST = 160;

    private final List<Entry> entries = new ArrayList<>();

    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    /** Writes something down. The same thing within a season of 8 days becomes one entry that counts. */
    public void add(Event event, int day, String detail) {
        for (int i = entries.size() - 1; i >= 0 && entries.get(i).day() / 8 == day / 8; i--) {
            Entry known = entries.get(i);
            if (known.event() == event && known.detail().equals(detail)) {
                entries.set(i, new Entry(event, known.day(), known.times() + 1, detail));
                return;
            }
        }
        entries.add(new Entry(event, day, 1, detail));
        if (entries.size() > MOST) {
            for (int i = 0; i < entries.size(); i++) {
                if (entries.get(i).event().ordinal() > Event.ANCESTOR.ordinal()) {
                    entries.remove(i);
                    return;
                }
            }
        }
    }

    /** Takes over what somebody else wrote. */
    public void fill(List<Entry> from) {
        entries.clear();
        entries.addAll(from.subList(Math.max(0, from.size() - MOST), from.size()));
    }

    public int count(Event event) {
        int out = 0;
        for (Entry entry : entries) {
            out += entry.event() == event ? entry.times() : 0;
        }
        return out;
    }

    public ListTag save() {
        ListTag out = new ListTag();
        for (Entry entry : entries) {
            CompoundTag tag = new CompoundTag();
            tag.putInt("e", entry.event().ordinal());
            tag.putInt("d", entry.day());
            if (entry.times() > 1) {
                tag.putInt("n", entry.times());
            }
            if (!entry.detail().isEmpty()) {
                tag.putString("of", entry.detail());
            }
            out.add(tag);
        }
        return out;
    }

    public void load(CompoundTag from, String key) {
        entries.clear();
        Tags.each(from, key, tag -> {
            int event = Tags.number(tag, "e", -1);
            if (event >= 0 && event < Event.ALL.length && entries.size() < MOST) {
                entries.add(new Entry(Event.ALL[event], Tags.number(tag, "d", 0),
                        Math.max(1, Tags.number(tag, "n", 1)), Tags.text(tag, "of", "").toLowerCase(Locale.ROOT)));
            }
        });
    }
}
