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

    /** What the roots of an opening Ancestor go through: natural ground of every kind, deep down too. */
    public static final TagKey<Block> ANCESTOR_PASSES = block("ancestor_passes");
    /** Ores and other finds: they stay in the walls of an Ancestor, and are only taken where a room is. */
    public static final TagKey<Block> ANCESTOR_KEEPS = block("ancestor_keeps");
    /** What an Ancestor is made of. */
    public static final TagKey<Block> ANCESTOR = block("ancestor");
    /** What grows on a tree and goes with it when it walks: fruit, nests, gifts. Never what a player builds. */
    public static final TagKey<Block> GOES_ALONG = block("goes_along");

    /** Ore a wild tree stands over. */
    public static final TagKey<Block> SHOWS_ORE = block("shows_ore");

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
