package za.co.neroland.nerotrees.forest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.roots.Hall;

/** An owner hears once that a tree is hurt, and what is remembered about players goes when it should. */
class GroveWatchTest {

    private final List<String> news = new ArrayList<>();
    private final GroveWatch watch = new GroveWatch();
    private boolean stands = true;

    private void look(Mood... mood) {
        news.clear();
        List<GroveView> now = mood.length == 0 ? List.of() : List.of(Forests.grove(7, Forests.OWNER, mood[0]));
        watch.look(now, (grove, owner) -> stands, new GroveWatch.News() {
            @Override
            public void hurt(UUID owner, long grove, int hurt) {
                assertEquals(Forests.OWNER, owner);
                news.add("hurt " + grove + " " + hurt);
            }

            @Override
            public void allWell(UUID owner) {
                news.add("well");
            }
        });
    }

    @Test
    void tellsOnceAndTakesItBack() {
        look(Mood.CONTENT);
        look(Mood.WOUNDED);
        assertEquals(List.of("hurt 7 1"), news);
        look(Mood.WOUNDED);
        assertTrue(news.isEmpty());
        look(Mood.CONTENT);
        assertEquals(List.of("well"), news);
        look(Mood.CONTENT);
        assertTrue(news.isEmpty());
    }

    @Test
    void whatWasHurtBeforeIsNoNews() {
        look(Mood.WOUNDED);
        assertTrue(news.isEmpty());
    }

    @Test
    void anUnloadedGroveKeepsItsStateUntilTheStoneIsGone() {
        look(Mood.CONTENT);
        look(Mood.WOUNDED);
        look();
        assertTrue(news.isEmpty());
        look(Mood.WOUNDED);
        assertTrue(news.isEmpty());
        stands = false;
        look();
        assertEquals(List.of("well"), news);
        assertFalse(watch.mentions(Forests.OWNER));
    }

    @Test
    void forgetsAPlayer() {
        look(Mood.WOUNDED);
        assertTrue(watch.mentions(Forests.OWNER));
        watch.forget(Forests.OWNER);
        assertFalse(watch.mentions(Forests.OWNER));
        RoomVisits visits = new RoomVisits();
        visits.visited(Forests.OWNER, Forests.WORLD, new RoomView(1, 0, Hall.HUB, 0, 0, 5, 0, 5));
        assertEquals(1, visits.of(Forests.OWNER, Forests.WORLD).size());
        visits.only(Set.of(Forests.STRANGER));
        assertFalse(visits.mentions(Forests.OWNER));
    }

    @Test
    void keepsTheNewestRooms() {
        RoomVisits visits = new RoomVisits();
        for (int i = 0; i < RoomVisits.MOST + 5; i++) {
            visits.visited(Forests.OWNER, Forests.WORLD, new RoomView(1, i, Hall.HUB, 0, 0, 5, 0, 5));
        }
        List<RoomView> kept = visits.of(Forests.OWNER, Forests.WORLD);
        assertEquals(RoomVisits.MOST, kept.size());
        assertEquals(5, kept.get(0).number());
    }

    @Test
    void handlesSayNothingAndDoNotLast() {
        String handle = GroveHandles.of(7);
        assertEquals(GroveHandles.LENGTH, handle.length());
        assertEquals(handle, GroveHandles.of(7));
        assertNotEquals(handle, GroveHandles.of(8));
        GroveHandles.rotate();
        assertNotEquals(handle, GroveHandles.of(7));
    }
}
