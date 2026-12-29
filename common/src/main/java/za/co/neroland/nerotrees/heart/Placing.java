package za.co.neroland.nerotrees.heart;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.registry.ModTags;

/** What a growing tree may put a block into. Everything a player built stays. */
public final class Placing {

    /** How high above the Heart's floor a trunk still pushes through the slope it stands on. */
    private static final int SLOPE = 1;

    private Placing() {
    }

    /** Air and what makes way for anything: grass, snow, vines. No fluid. */
    public static boolean free(BlockState state) {
        return state.isAir() || state.getFluidState().isEmpty()
                && (state.canBeReplaced() || state.is(ModTags.MAKES_WAY));
    }

    /** @param y how high above the Heart it is */
    public static boolean may(BlockState state, Part part, int y) {
        if (free(state)) {
            return true;
        }
        if (!part.wooden()) {
            return false;
        }
        // Wood stands in water, and pushes through natural ground at its foot and below. A pond in the ground stays: roots
        // that filled it would leave the tree without its water.
        return y >= 0 && state.canBeReplaced() && state.getFluidState().is(FluidTags.WATER)
                || (part == Part.ROOT || y <= SLOPE) && state.is(ModTags.ROOTS_PASS);
    }
}
