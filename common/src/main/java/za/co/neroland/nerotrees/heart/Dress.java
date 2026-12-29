package za.co.neroland.nerotrees.heart;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Room;
import za.co.neroland.nerotrees.grow.Shape;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.species.TreeBlocks;

/**
 * Turns a plan into blocks: the body of a tree together with the blocks of its own species, the species whose leaves it
 * has, and its grafts. Never changes, so world generation and background work can use one from any thread.
 */
public final class Dress {

    private final Species species;
    private final Identifier leaves;
    private final List<Identifier> kinds;
    private final Body body;
    private final TreeBlocks own;
    private final TreeBlocks green;
    private final List<TreeBlocks> grafts;
    /** The shade of each graft's leaves; 0 when they are as its species has them. */
    private final int[] shades;
    private final Room room;
    private final @Nullable Woken woken;

    private Dress(Species species, TreeData data, Body body, TreeBlocks green, List<TreeBlocks> grafts,
            int[] shades) {
        this.species = species;
        this.leaves = data.leaves;
        this.kinds = List.copyOf(data.grafts);
        this.body = body;
        this.own = TreeBlocks.of(species);
        this.green = green;
        this.grafts = grafts;
        this.shades = shades;
        this.woken = data.woken;
        this.room = woken == null ? Rooms.of(species, data) : Room.NONE;
    }

    /** Null when its species is not there (any more). */
    public static @Nullable Dress of(TreeData data, SpeciesCatalog catalog) {
        Species species = catalog.get(data.species);
        if (species == null) {
            return null;
        }
        Species leaves = catalog.get(data.leaves);
        leaves = leaves == null ? species : leaves;
        List<Shape> shapes = new ArrayList<>();
        List<TreeBlocks> blocks = new ArrayList<>();
        int[] shades = new int[data.grafts.size()];
        for (Identifier id : data.grafts) {
            Species graft = catalog.get(id);
            graft = graft == null ? species : graft;
            shapes.add(graft.shape());
            blocks.add(TreeBlocks.of(graft));
            shades[blocks.size() - 1] = Gifts.shade(catalog.get(data.gift), graft, data.grafts, blocks.size());
        }
        return new Dress(species, data, new Body(data.seed, species.shape(), leaves.shape(), shapes, data.site),
                TreeBlocks.of(leaves), blocks, shades);
    }

    public Species species() {
        return species;
    }

    Identifier id() {
        return species.id();
    }

    Identifier leaves() {
        return leaves;
    }

    /** The species of its grafts. */
    List<Identifier> grafts() {
        return kinds;
    }

    public Body body() {
        return body;
    }

    /** Every block of it when it is grown that far. Any thread. */
    public Plan plan(int growth) {
        return woken == null ? Grower.plan(body, growth) : woken.plan();
    }

    /** What it was before it woke; null for a tree that grew from a seed. */
    public @Nullable Woken woken() {
        return woken;
    }

    /** What its trunk leaves open. */
    public Room room() {
        return room;
    }

    public TreeBlocks blocks() {
        return own;
    }

    /** A leaf of the tree itself, or of one of its grafts, counted from 1. */
    public BlockState leaf(int graft, int tone) {
        int shade = graft == 0 || graft > shades.length ? 0 : shades[graft - 1];
        // A quarter of the crown is lighter, or it would be a lump of one colour.
        return green(graft).leaf(shade == 0 ? tone : tone % 4 == 3 ? Gifts.LIGHT : shade);
    }

    public BlockState strand(int graft) {
        return green(graft).strand(false);
    }

    private TreeBlocks green(int graft) {
        return graft == 0 || graft > grafts.size() ? green : grafts.get(graft - 1);
    }

    /** What belongs at {@code cell} of {@code plan}; null when nothing does. */
    public @Nullable BlockState state(Plan plan, int cell) {
        int voxel = plan.voxel(cell);
        if (voxel < 0) {
            return null;
        }
        if (woken != null && Voxel.part(voxel) != Part.HEART) {
            return woken.state(voxel);
        }
        int graft = Voxel.graft(voxel);
        TreeBlocks wood = graft == 0 || graft > grafts.size() ? own : grafts.get(graft - 1);
        TreeBlocks leaf = green(graft);
        return switch (Voxel.part(voxel)) {
            case HEART -> own.heart(plan.size() > 1);
            case LOG -> wood.log(Voxel.axis(voxel));
            case WOOD, ROOT -> wood.wood(Voxel.axis(voxel));
            case LEAF -> leaf(graft, Voxel.tone(voxel));
            case STRAND -> {
                int below = plan.voxel(Cells.move(cell, 0, -1, 0));
                yield leaf.strand(below < 0 || Voxel.part(below) != Part.STRAND);
            }
        };
    }

    /** Whether {@code state} is wood of one of the species this tree is made of. */
    public boolean isWood(BlockState state) {
        if (woken != null) {
            return woken.isWood(state) || state.is(own.heart);
        }
        if (own.isWood(state)) {
            return true;
        }
        for (TreeBlocks graft : grafts) {
            if (graft.isWood(state)) {
                return true;
            }
        }
        return false;
    }

    /** The same for leaves and strands. */
    public boolean isGreen(BlockState state) {
        if (woken != null) {
            return woken.isGreen(state);
        }
        if (green.isGreen(state) || own.isGreen(state)) {
            return true;
        }
        for (TreeBlocks graft : grafts) {
            if (graft.isGreen(state)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the same tree has the same body and the same blocks in both. */
    public boolean same(Dress other) {
        return body.equals(other.body) && own == other.own && green == other.green && grafts.equals(other.grafts)
                && Arrays.equals(shades, other.shades)
                && room.equals(other.room) && Woken.same(woken, other.woken);
    }

    public boolean owns(BlockState state) {
        return isWood(state) || isGreen(state);
    }
}
