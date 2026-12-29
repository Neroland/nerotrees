package za.co.neroland.nerotrees.heart;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;

/**
 * An ordinary tree that Heartsap woke. It keeps the blocks it had: this only says which they are. Its Heart is in the
 * ground under the lowest log, so nothing of the tree itself changes. Never changes once made.
 */
public final class Woken {

    public static final int MOST_LOGS = 320;
    public static final int MOST_LEAVES = 2_000;
    /** As many kinds of leaves as the tone of a leaf can tell apart. */
    public static final int MOST_KINDS = 16;

    private static final Direction.Axis[] AXES = {Direction.Axis.X, Direction.Axis.Y, Direction.Axis.Z};

    private final Identifier log;
    private final List<Identifier> leaves;
    private final Identifier ground;
    private final int[] cells;
    private final int[] voxels;
    private final int way;
    private final Block wood;
    private final List<Block> green;
    private @Nullable Plan plan;

    /**
     * @param ground what the Heart took the place of
     * @param cells  the Heart, then logs from the foot up, then leaves
     * @param voxels the tone of a leaf is the number of its kind in {@code leaves}
     */
    public Woken(Identifier log, List<Identifier> leaves, Identifier ground, int[] cells, int[] voxels, int way) {
        this.log = log;
        this.leaves = List.copyOf(leaves);
        this.ground = ground;
        this.cells = cells;
        this.voxels = voxels;
        this.way = way & 3;
        this.wood = block(log);
        this.green = this.leaves.stream().map(Woken::block).toList();
    }

    private static Block block(Identifier id) {
        return BuiltInRegistries.BLOCK.getOptional(id).orElse(Blocks.AIR);
    }

    /** @param all false for what a client needs: it draws the leaves with the rest of the world */
    CompoundTag save(boolean all) {
        CompoundTag out = new CompoundTag();
        out.putString("log", log.toString());
        for (int i = 0; i < leaves.size(); i++) {
            out.putString("leaf_" + i, leaves.get(i).toString());
        }
        out.putString("ground", ground.toString());
        int most = cells.length;
        while (!all && most > 0 && !Voxel.part(voxels[most - 1]).wooden()) {
            most--;
        }
        out.putIntArray("cells", Arrays.copyOf(cells, most));
        out.putIntArray("voxels", Arrays.copyOf(voxels, most));
        out.putInt("way", way);
        return out;
    }

    static @Nullable Woken load(CompoundTag tag) {
        Identifier log = Identifier.tryParse(Tags.text(tag, "log", ""));
        Identifier ground = Identifier.tryParse(Tags.text(tag, "ground", ""));
        int[] cells = Tags.ints(tag, "cells");
        int[] voxels = Tags.ints(tag, "voxels");
        if (log == null || log.getPath().isEmpty() || ground == null || cells.length < 2 || cells.length != voxels.length
                || cells.length > 1 + MOST_LOGS + MOST_LEAVES) {
            return null;
        }
        List<Identifier> leaves = new ArrayList<>();
        for (int i = 0; i < MOST_KINDS; i++) {
            Identifier leaf = Identifier.tryParse(Tags.text(tag, "leaf_" + i, ""));
            if (leaf == null || leaf.getPath().isEmpty()) {
                break;
            }
            leaves.add(leaf);
        }
        return new Woken(log, leaves, ground, cells, voxels, Tags.number(tag, "way", 0));
    }

    /** The same blocks counted from the foot of the trunk instead of from the Heart below it: a fallen tree has no Heart. */
    public Woken fromFoot() {
        int[] raised = cells.clone();
        for (int i = 0; i < raised.length; i++) {
            raised[i] = Cells.move(raised[i], 0, -1, 0);
        }
        return new Woken(log, leaves, ground, raised, voxels, way);
    }

    /** Every block of it. The same object each time; any thread. */
    public Plan plan() {
        Plan out = plan;
        if (out == null) {
            out = Plan.standing(cells, voxels, way);
            plan = out;
        }
        return out;
    }

    public Identifier log() {
        return log;
    }

    public List<Identifier> leaves() {
        return leaves;
    }

    /** What belongs where the Heart is once the tree sleeps again. */
    public BlockState ground() {
        return block(ground).defaultBlockState();
    }

    public boolean isWood(BlockState state) {
        return state.is(wood);
    }

    public boolean isGreen(BlockState state) {
        return green.contains(state.getBlock());
    }

    /** Null for the Heart, which is its species' own. */
    @Nullable BlockState state(int voxel) {
        if (Voxel.part(voxel) == Part.LOG) {
            BlockState state = wood.defaultBlockState();
            return state.hasProperty(RotatedPillarBlock.AXIS)
                    ? state.setValue(RotatedPillarBlock.AXIS, AXES[Voxel.axis(voxel)]) : state;
        }
        return Voxel.part(voxel) == Part.LEAF && Voxel.tone(voxel) < green.size()
                ? green.get(Voxel.tone(voxel)).defaultBlockState() : null;
    }

    /** Whether they are the same tree, however much of it a client was told. */
    static boolean same(@Nullable Woken a, @Nullable Woken b) {
        return a == b || a != null && b != null && a.log.equals(b.log) && a.way == b.way
                && Arrays.equals(a.cells, b.cells) && Arrays.equals(a.voxels, b.voxels);
    }
}
