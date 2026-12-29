package za.co.neroland.nerotrees.rings;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerotrees.heart.Diary;

/** Turns what a tree remembers into the rings of its trunk, the oldest in the middle. Pure. */
public final class Rings {

    /** Days of a season: each leaves at least one ring. */
    public static final int SEASON = 8;
    /** More rings than this cannot be told apart. */
    public static final int MOST = 26;

    private Rings() {
    }

    /** @param entries a diary, the oldest first */
    public static List<Ring> of(List<Diary.Entry> entries, int lived) {
        List<Ring> out = new ArrayList<>();
        int next = 0;
        int seasons = Math.max(0, lived) / SEASON;
        // Of a very old tree, several quiet seasons share a ring.
        int every = seasons / 100 + 1;
        for (int season = 0; season <= seasons; season++) {
            boolean quiet = true;
            while (next < entries.size() && entries.get(next).day() / SEASON <= season) {
                Diary.Entry entry = entries.get(next);
                out.add(new Ring(entry.event(), entry.day(), Ring.width(entry.event()), List.of(next)));
                quiet = false;
                next++;
            }
            if (quiet && season % every == 0) {
                out.add(new Ring(null, season * SEASON, 3, List.of()));
            }
        }
        while (out.size() > MOST) {
            join(out);
        }
        return out;
    }

    /** Puts the least important ring into the smaller of its neighbours. */
    private static void join(List<Ring> rings) {
        int least = 0;
        for (int i = 1; i < rings.size(); i++) {
            int size = Integer.compare(Ring.weight(rings.get(i).event()), Ring.weight(rings.get(least).event()));
            if (size < 0 || size == 0 && beside(rings, i) < beside(rings, least)) {
                least = i;
            }
        }
        boolean inwards = least == rings.size() - 1
                || least > 0 && rings.get(least - 1).entries().size() <= rings.get(least + 1).entries().size();
        int first = inwards ? least - 1 : least;
        Ring inner = rings.get(first);
        Ring outer = rings.remove(first + 1);
        Ring kept = inwards ? inner : outer;
        List<Integer> entries = new ArrayList<>(inner.entries());
        entries.addAll(outer.entries());
        rings.set(first, new Ring(kept.event(), inner.day(), Math.min(5, kept.width() + 1), List.copyOf(entries)));
    }

    /** How many entries the ring and the lighter of its neighbours stand for together. */
    private static int beside(List<Ring> rings, int i) {
        int before = i == 0 ? Integer.MAX_VALUE : rings.get(i - 1).entries().size();
        int after = i == rings.size() - 1 ? Integer.MAX_VALUE : rings.get(i + 1).entries().size();
        return rings.get(i).entries().size() + Math.min(before, after);
    }
}
