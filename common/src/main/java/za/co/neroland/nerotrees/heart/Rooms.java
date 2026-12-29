package za.co.neroland.nerotrees.heart;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grow.Room;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.species.Species;

/** The rooms of a tree of the Hollowheart's job, kept with its data: one storey when it is grown, two as an elder. */
public final class Rooms {

    private static final String JOB = "nerotrees:hollowheart";
    private static final String KEY = "room";

    private Rooms() {
    }

    /** What the trunk of a tree leaves open at its age. */
    public static Room of(Species species, TreeData data) {
        if (!species.job().toString().equals(JOB) || data.stage.ordinal() < Stage.MATURE.ordinal()) {
            return Room.NONE;
        }
        CompoundTag tag = Tags.part(data.more, KEY);
        int own = data.stage.ordinal() >= Stage.ELDER.ordinal() ? 2 : 1;
        return new Room(Math.min(Room.MOST_FLOORS, Math.max(own, Tags.number(tag, "floors", 0))),
                tag.get("open") instanceof IntArrayTag open ? open.getAsIntArray() : new int[0]);
    }

    /** Lets the tree open its trunk like this from now on. Its blocks follow with its next growth. */
    public static void set(HeartBlockEntity tree, Room room) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("floors", room.floors());
        tag.putIntArray("open", room.openings());
        tree.data().more.put(KEY, tag);
        tree.bodyChanged();
    }
}
