package za.co.neroland.nerotrees.compat;

import java.util.Map;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerolandcore.palette.Finish;
import za.co.neroland.nerolandcore.palette.PaletteRegistry;
import za.co.neroland.nerotrees.NeroTreesCommon;

/** The colours of the crowns in Neroland Core's palette, for every mod that paints or dyes. */
public final class LeafFinishes {

    /** The names are English text of the palette, as Core's own finishes have it. */
    static final Map<String, Integer> COLOURS = Map.ofEntries(
            Map.entry("heartoak", 0x7CC653),
            Map.entry("veinroot", 0x5B7BE8),
            Map.entry("larder_tree", 0xABDD63),
            Map.entry("moonwheel", 0xF6E9FF),
            Map.entry("lantern_willow", 0xC48BF4),
            Map.entry("strider_elm", 0xF8705C),
            Map.entry("hollowheart", 0x5CB276),
            Map.entry("thornguard", 0xE94C3C),
            Map.entry("airbloom", 0x92F0D8),
            Map.entry("emberpalm", 0xF9603A),
            Map.entry("frostspire", 0x9496F8),
            Map.entry("voidbloom", 0xE064D4),
            Map.entry("chimewood", 0x44D6C6));

    private LeafFinishes() {
    }

    /** Common init step 5. */
    public static void init() {
        COLOURS.forEach((species, colour) -> PaletteRegistry.register(Finish.accent(
                Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, species + "_leaves"), name(species), colour)));
    }

    /** {@code larder_tree} is "Larder Tree Leaves". */
    static String name(String species) {
        StringBuilder name = new StringBuilder();
        for (String word : species.split("_")) {
            name.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length()).append(' ');
        }
        return name.append("Leaves").toString();
    }
}
