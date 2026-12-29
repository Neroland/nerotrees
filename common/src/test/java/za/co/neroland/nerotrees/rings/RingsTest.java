package za.co.neroland.nerotrees.rings;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.heart.Why;

class RingsTest {

    private static List<Diary.Entry> busy() {
        Diary diary = new Diary();
        diary.add(Diary.Event.PLANTED, 0, "");
        for (int day = 1; day < 300; day++) {
            diary.add(Diary.Event.values()[day * 7 % Diary.Event.values().length], day, "");
        }
        return diary.entries();
    }

    @Test
    void everySeasonLeavesARing() {
        assertEquals(1, Rings.of(List.of(), 0).size());
        assertEquals(4, Rings.of(List.of(), 31).size());
        List<Ring> rings = Rings.of(List.of(new Diary.Entry(Diary.Event.DROUGHT, 9, 2, "")), 31);
        assertEquals(4, rings.size());
        assertEquals(Diary.Event.DROUGHT, rings.get(1).event());
        assertTrue(rings.get(1).width() < rings.get(0).width(), "a dry season is a narrow ring");
    }

    @Test
    void nothingIsLostWhenRingsAreJoined() {
        for (int lived : new int[] {300, 5_000, 1_000_000}) {
            List<Ring> rings = Rings.of(busy(), lived);
            assertTrue(rings.size() <= Rings.MOST, rings.size() + " rings");
            Set<Integer> entries = new HashSet<>();
            int day = -1;
            for (Ring ring : rings) {
                assertTrue(ring.day() >= day, "a ring is out of order");
                day = ring.day();
                entries.addAll(ring.entries());
            }
            assertEquals(busy().size(), entries.size());
        }
    }

    @Test
    void theSameTreeGivesTheSameSlice() {
        List<Ring> rings = Rings.of(busy(), 300);
        RingPicture one = new RingPicture(rings, 96, 9, 0x805030);
        assertArrayEquals(one.paint(-1), new RingPicture(rings, 96, 9, 0x805030).paint(-1));
        Set<Integer> found = new HashSet<>();
        for (int y = 0; y < 96; y++) {
            for (int x = 0; x < 96; x++) {
                found.add(one.ringAt(x, y));
            }
        }
        assertEquals(rings.size() + 1, found.size(), "a ring cannot be pointed at");
        assertEquals(0, one.paint(-1)[0], "the corner is not empty");
        assertEquals(-1, one.ringAt(48, 48));
    }

    @Test
    void aReadingIsTheSameAfterASaveAndNamesNobody() {
        Identifier id = Identifier.fromNamespaceAndPath("nerotrees", "heartoak");
        Reading one = new Reading(id, Identifier.fromNamespaceAndPath("nerotrees", "airbloom"), id, -77, Stage.MATURE, 41,
                Mood.THIRSTY, List.of(Why.DRY, Why.ALONE, Why.SUN), 12, 2, List.of(id), busy());
        CompoundTag tag = one.save();
        assertEquals(one, Reading.load(tag));
        assertEquals(Set.of("species", "leaves", "gift", "seed", "stage", "lived", "mood", "why", "left", "blooming",
                "grafts", "diary"), new HashSet<>(tag.keySet()));
    }

    @Test
    void nonsenseStillOpens() {
        CompoundTag tag = new CompoundTag();
        tag.putString("species", "Not An Id");
        tag.putInt("stage", 900);
        tag.putInt("lived", -4);
        tag.putInt("mood", -1);
        Reading out = Reading.load(tag);
        assertEquals(1, out.rings().size());
        assertFalse(out.ready());
        tag.putInt("lived", Integer.MAX_VALUE);
        assertTrue(new ArrayList<>(Reading.load(tag).rings()).size() <= Rings.MOST);
    }

    @Test
    void itKnowsHowLongIsLeft() {
        assertEquals(22, Reading.left(8, Stage.MATURE));
        assertEquals(1, Reading.left(29.5F, Stage.MATURE));
        assertEquals(0, Reading.left(400, Stage.ELDER));
        assertEquals(-1, Reading.left(400, Stage.ANCESTOR));
    }
}
