package za.co.neroland.nerotrees.ancestor;

import java.util.Locale;

import net.minecraft.util.StringRepresentable;

/** What the crystals of a geode are made of: the metals and stones the tree drank. */
public enum Metal implements StringRepresentable {
    COAL, IRON, COPPER, GOLD, REDSTONE, LAPIS, DIAMOND, EMERALD, QUARTZ,
    /** Everything else, such as the ores of other mods. */
    AMETHYST;

    private static final Metal[] ALL = values();

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @param ore the path of a block's id */
    public static Metal of(String ore) {
        for (Metal metal : ALL) {
            if (ore.contains(metal.getSerializedName())) {
                return metal;
            }
        }
        return AMETHYST;
    }

    public static Metal byNumber(int number) {
        return ALL[Math.floorMod(number, ALL.length)];
    }
}
