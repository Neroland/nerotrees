package za.co.neroland.nerotrees.heart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.minecraft.nbt.CompoundTag;

class DiaryTest {

    @Test
    void theSameThingInOneSeasonIsOneEntry() {
        Diary diary = new Diary();
        diary.add(Diary.Event.CUT, 1, "");
        diary.add(Diary.Event.CUT, 5, "");
        diary.add(Diary.Event.CUT, 9, "");
        assertEquals(2, diary.entries().size());
        assertEquals(3, diary.count(Diary.Event.CUT));
    }

    @Test
    void itForgetsOldThingsButNotItsAges() {
        Diary diary = new Diary();
        diary.add(Diary.Event.PLANTED, 0, "");
        for (int i = 0; i < Diary.MOST * 2; i++) {
            diary.add(Diary.Event.CUT, i * 8, "");
        }
        assertEquals(Diary.MOST, diary.entries().size());
        assertEquals(Diary.Event.PLANTED, diary.entries().get(0).event());
    }

    @Test
    void itIsTheSameAfterASave() {
        Diary diary = new Diary();
        diary.add(Diary.Event.PLANTED, 0, "");
        diary.add(Diary.Event.ORE, 12, "minecraft:iron_ore");
        diary.add(Diary.Event.ORE, 13, "minecraft:iron_ore");
        CompoundTag tag = new CompoundTag();
        tag.put("diary", diary.save());
        Diary again = new Diary();
        again.load(tag, "diary");
        assertEquals(diary.entries(), again.entries());
    }

    @Test
    void whatItCannotReadItLeavesOut() {
        CompoundTag entry = new CompoundTag();
        entry.putInt("e", 9999);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        list.add(entry);
        CompoundTag tag = new CompoundTag();
        tag.put("diary", list);
        Diary diary = new Diary();
        diary.load(tag, "diary");
        assertTrue(diary.entries().isEmpty());
    }
}
