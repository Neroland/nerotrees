package za.co.neroland.nerotrees.compat;

import java.util.function.Consumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** Reads NBT the same way on every Minecraft version: what is missing gives the value asked for. */
public final class Tags {

    private Tags() {
    }

    public static int number(CompoundTag tag, String key, int otherwise) {
        //? if >=1.21.5 {
        return tag.getIntOr(key, otherwise);
        //?} else {
        /*return tag.contains(key) ? tag.getInt(key) : otherwise;
        *///?}
    }

    public static long large(CompoundTag tag, String key, long otherwise) {
        //? if >=1.21.5 {
        return tag.getLongOr(key, otherwise);
        //?} else {
        /*return tag.contains(key) ? tag.getLong(key) : otherwise;
        *///?}
    }

    public static float real(CompoundTag tag, String key, float otherwise) {
        //? if >=1.21.5 {
        return tag.getFloatOr(key, otherwise);
        //?} else {
        /*return tag.contains(key) ? tag.getFloat(key) : otherwise;
        *///?}
    }

    public static String text(CompoundTag tag, String key, String otherwise) {
        //? if >=1.21.5 {
        return tag.getStringOr(key, otherwise);
        //?} else {
        /*return tag.contains(key) ? tag.getString(key) : otherwise;
        *///?}
    }

    public static byte[] bytes(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        return tag.getByteArray(key).orElseGet(() -> new byte[0]);
        //?} else {
        /*return tag.getByteArray(key);
        *///?}
    }

    public static int[] ints(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        return tag.getIntArray(key).orElseGet(() -> new int[0]);
        //?} else {
        /*return tag.getIntArray(key);
        *///?}
    }

    public static long[] longs(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        return tag.getLongArray(key).orElseGet(() -> new long[0]);
        //?} else {
        /*return tag.getLongArray(key);
        *///?}
    }

    /** Never null; a copy only when there is none. */
    public static CompoundTag part(CompoundTag tag, String key) {
        //? if >=1.21.5 {
        return tag.getCompoundOrEmpty(key);
        //?} else {
        /*return tag.getCompound(key);
        *///?}
    }

    /** Every compound in the list under {@code key}. */
    public static void each(CompoundTag tag, String key, Consumer<CompoundTag> to) {
        if (tag.get(key) instanceof ListTag list) {
            for (Tag entry : list) {
                if (entry instanceof CompoundTag one) {
                    to.accept(one);
                }
            }
        }
    }
}
