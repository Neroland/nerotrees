package za.co.neroland.nerotrees.graft;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.hollow.RootHollowBlockEntity;
import za.co.neroland.nerotrees.item.SeedTraits;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.species.TreeBlocks;

/** Two thriving trees whose roots touch sometimes leave a crossed seed when one of them blooms. */
public final class Crossing implements HeartListener {

    /** Roots of two trees touch up to here. */
    public static final int REACH = 16;

    @Override
    public void bloomed(HeartBlockEntity tree) {
        if (!(tree.getLevel() instanceof ServerLevel level) || !ready(tree)) {
            return;
        }
        HeartBlockEntity other = partner(level, tree);
        if (other == null || !Cross.seeds(tree.data().seed, other.data().seed, tree.data().blooms)) {
            return;
        }
        ItemStack seed = seed(level, tree, other, tree.data().blooms);
        if (seed.isEmpty()) {
            return;
        }
        for (RootHollowBlockEntity hollow : RootHollowBlockEntity.near(level, tree.getBlockPos())) {
            if (hollow.gather(seed)) {
                return;
            }
        }
        BlockPos at = tree.getBlockPos();
        // Beside the trunk, where somebody finds it.
        Block.popResource(level, at.offset(other.getBlockPos().getX() < at.getX() ? -4 : 4, 1, 0), seed);
    }

    private static boolean ready(HeartBlockEntity tree) {
        int stage = tree.data().stage.ordinal();
        return !tree.woken() && tree.data().mood == Mood.THRIVING && stage >= Stage.MATURE.ordinal() && stage < Stage.ANCESTOR.ordinal();
    }

    /** The nearest tree of another kind that can cross. */
    private static @Nullable HeartBlockEntity partner(ServerLevel level, HeartBlockEntity tree) {
        HeartBlockEntity best = null;
        for (HeartBlockEntity other : Groves.near(level, tree.getBlockPos(), REACH)) {
            if (other != tree && ready(other) && !other.data().species.equals(tree.data().species)
                    && (best == null || other.getBlockPos().distSqr(tree.getBlockPos())
                            < best.getBlockPos().distSqr(tree.getBlockPos()))) {
                best = other;
            }
        }
        return best;
    }

    /** The seed the two would leave at that bloom. */
    public static ItemStack seed(ServerLevel level, HeartBlockEntity tree, HeartBlockEntity other, int bloom) {
        SpeciesCatalog catalog = SpeciesCatalog.of(level);
        Identifier one = tree.data().species;
        Identifier two = other.data().species;
        Cross.Child child = Cross.child(one.getPath(), tree.data().seed, two.getPath(), other.data().seed, bloom);
        Identifier kind = of(child.shape(), one, two);
        Species species = catalog.get(kind);
        if (species == null) {
            return ItemStack.EMPTY;
        }
        ItemStack out = new ItemStack(TreeBlocks.of(species).heart);
        Identifier leaves = of(child.leaves(), one, two);
        Identifier gift = of(child.gift(), one, two);
        new SeedTraits(Optional.empty(), leaves.equals(kind) ? Optional.empty() : Optional.of(leaves),
                gift.equals(kind) ? Optional.empty() : Optional.of(gift)).put(out);
        tree.note(Diary.Event.NEIGHBOUR, two.toString());
        return out;
    }

    private static Identifier of(String name, Identifier one, Identifier two) {
        return name.equals(one.getPath()) ? one : name.equals(two.getPath()) ? two
                : Identifier.fromNamespaceAndPath(one.getNamespace(), name);
    }
}
