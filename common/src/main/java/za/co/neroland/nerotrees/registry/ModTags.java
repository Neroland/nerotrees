package za.co.neroland.nerotrees.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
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

    /** Ore a wild tree stands over. */
    public static final TagKey<Block> SHOWS_ORE = block("shows_ore");

    private ModTags() {
    }

    private static TagKey<Block> block(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path));
    }
}
