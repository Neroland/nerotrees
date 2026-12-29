package za.co.neroland.nerotrees.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import za.co.neroland.nerotrees.NeroTreesCommon;

/** NeroTrees' own tags, written by {@code tools/gen_resources.py}. */
public final class ModTags {

    /** What a seed can be planted on. */
    public static final TagKey<Block> GROWS_ON = block("grows_on");
    /** Natural ground: what roots and the foot of a trunk push through. */
    public static final TagKey<Block> ROOTS_PASS = block("roots_pass");
    /** What makes way for a growing branch or leaf, besides air and everything a player can build over. */
    public static final TagKey<Block> MAKES_WAY = block("makes_way");
    /** Every block of every living tree. */
    public static final TagKey<Block> LIVING = block("living");

    /** Everything that hangs in a crown until somebody picks it. */
    public static final TagKey<Block> GIFTS = block("gifts");
    /** The ores a Veinroot drinks. */
    public static final TagKey<Block> DRINKABLE_ORES = block("drinkable_ores");
    /** Ores no tree may drink, whatever other tags say. */
    public static final TagKey<Block> NOT_DRINKABLE = block("not_drinkable");
    /** Ores a tree drinks but does not bring back. */
    public static final TagKey<Block> NO_REFILL = block("no_refill");

    /** What a Hollowheart grows into its wall as a window. */
    public static final TagKey<Item> WINDOWS =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "windows"));
    /** What the roots of an opening Ancestor go through: natural ground of every kind, deep down too. */
    public static final TagKey<Block> ANCESTOR_PASSES = block("ancestor_passes");
    /** Ores and other finds: they stay in the walls of an Ancestor, and are only taken where a room is. */
    public static final TagKey<Block> ANCESTOR_KEEPS = block("ancestor_keeps");
    /** What an Ancestor is made of. */
    public static final TagKey<Block> ANCESTOR = block("ancestor");
    /** What grows on a tree and goes with it when it walks: fruit, nests, gifts. Never what a player builds. */
    public static final TagKey<Block> GOES_ALONG = block("goes_along");
    /** A tree with such a block on it does not walk: something lives there. */
    public static final TagKey<Block> HOLDS_STILL = block("holds_still");

    /** Ore a wild tree stands over. */
    public static final TagKey<Block> SHOWS_ORE = block("shows_ore");

    /** Crops that grow faster near an elder. */
    public static final TagKey<Block> ELDERS_HELP = block("elders_help");

    /** The sap of a living tree, whichever mod it comes from. */
    public static final TagKey<Item> HEARTSAP = item("neroland", "heartsap");
    /** What a Grove Tender feeds trees with. */
    public static final TagKey<Item> FERTILISER = item(NeroTreesCommon.MOD_ID, "fertiliser");
    public static final TagKey<Item> SEEDS = item(NeroTreesCommon.MOD_ID, "seeds");

    private static TagKey<Item> item(String namespace, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }

    private ModTags() {
    }

    private static TagKey<Block> block(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path));
    }
}
