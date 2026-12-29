package za.co.neroland.nerotrees.item;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerotrees.registry.ModDataComponents;

/**
 * What a seed inherited. A plain seed has nothing: it becomes a tree of its own kind with a body nobody has seen before.
 *
 * @param seed   the body and face of the tree it comes from, for the seed of an Ancestor
 * @param leaves the species whose leaves it grows
 * @param gift   the species whose gift it bears
 */
public record SeedTraits(Optional<Long> seed, Optional<Identifier> leaves, Optional<Identifier> gift) {

    public static final SeedTraits PLAIN = new SeedTraits(Optional.empty(), Optional.empty(), Optional.empty());

    public static final Codec<SeedTraits> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.optionalFieldOf("seed").forGetter(SeedTraits::seed),
            Identifier.CODEC.optionalFieldOf("leaves").forGetter(SeedTraits::leaves),
            Identifier.CODEC.optionalFieldOf("gift").forGetter(SeedTraits::gift)).apply(i, SeedTraits::new));

    public static SeedTraits of(ItemStack stack) {
        return ModDataComponents.traits(stack);
    }

    /** Writes them on a seed; a plain seed stays plain, so that it stacks with the others. */
    public void put(ItemStack stack) {
        if (!equals(PLAIN)) {
            ModDataComponents.setTraits(stack, this);
        }
    }
}
