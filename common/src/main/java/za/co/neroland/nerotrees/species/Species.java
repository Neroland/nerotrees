package za.co.neroland.nerotrees.species;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrees.grow.Shape;

/**
 * One species, as its file {@code data/<namespace>/nerotrees/species/<id>.json} says.
 *
 * @param sap    the colour of its sap, {@code 0xRRGGBB}
 * @param bark   the colour of its bark, for its face
 * @param job    what it does for its grove, the id of a behaviour
 * @param gift   the id of the block it bears; nothing grows while no such block is registered
 * @param walks  whether an elder can pull up its roots
 * @param blocks what it is made of
 */
public record Species(Identifier id, Shape shape, int sap, int bark, Identifier job, Identifier gift,
        boolean walks, Blocks blocks) {

    /** The ids of its five blocks. */
    public record Blocks(Identifier log, Identifier wood, Identifier leaves, Identifier strand, Identifier heart) {
    }

    /** The key of its name in the language file. */
    public String nameKey() {
        return "species." + id.getNamespace() + "." + id.getPath();
    }
}
