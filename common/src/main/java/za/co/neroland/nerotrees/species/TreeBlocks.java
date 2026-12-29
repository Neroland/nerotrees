package za.co.neroland.nerotrees.species;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.block.HeartBlock;
import za.co.neroland.nerotrees.block.LivingLeavesBlock;
import za.co.neroland.nerotrees.block.LivingLogBlock;
import za.co.neroland.nerotrees.block.StrandBlock;
import za.co.neroland.nerotrees.grow.Shape;

/** The blocks of a species, with every state its body needs worked out once. */
public final class TreeBlocks {

    private static final Direction.Axis[] AXES = {Direction.Axis.X, Direction.Axis.Y, Direction.Axis.Z};
    private static final Map<Species.Blocks, TreeBlocks> KNOWN = new ConcurrentHashMap<>();

    public final Block log;
    public final Block wood;
    public final Block leaves;
    public final Block strand;
    public final Block heart;
    private final BlockState[] logs = new BlockState[3];
    private final BlockState[] woods = new BlockState[3];
    private final BlockState[] tones = new BlockState[Shape.MOST_TONES];
    private final BlockState hanging;
    private final BlockState end;

    private TreeBlocks(Species.Blocks ids) {
        log = block(ids.log());
        wood = block(ids.wood());
        leaves = block(ids.leaves());
        strand = block(ids.strand());
        heart = block(ids.heart());
        for (int i = 0; i < 3; i++) {
            logs[i] = turned(log, i);
            woods[i] = turned(wood, i);
        }
        for (int i = 0; i < tones.length; i++) {
            BlockState state = leaves.defaultBlockState();
            tones[i] = state.hasProperty(LivingLeavesBlock.TONE) ? state.setValue(LivingLeavesBlock.TONE, i) : state;
        }
        BlockState state = strand.defaultBlockState();
        hanging = state.hasProperty(StrandBlock.END) ? state.setValue(StrandBlock.END, false) : state;
        end = state.hasProperty(StrandBlock.END) ? state.setValue(StrandBlock.END, true) : state;
    }

    public static TreeBlocks of(Species species) {
        return KNOWN.computeIfAbsent(species.blocks(), TreeBlocks::new);
    }

    /** An id nobody registered gives air, and that part of the tree does not grow. */
    private static Block block(Identifier id) {
        return BuiltInRegistries.BLOCK.getOptional(id).orElse(Blocks.AIR);
    }

    private static BlockState turned(Block block, int axis) {
        BlockState state = block.defaultBlockState();
        return state.hasProperty(LivingLogBlock.AXIS) ? state.setValue(LivingLogBlock.AXIS, AXES[axis]) : state;
    }

    public BlockState log(int axis) {
        return logs[axis];
    }

    public BlockState wood(int axis) {
        return woods[axis];
    }

    public BlockState leaf(int tone) {
        return tones[tone % tones.length];
    }

    public BlockState strand(boolean lowest) {
        return lowest ? end : hanging;
    }

    /** @param grown false looks like a seed in the ground */
    public BlockState heart(boolean grown) {
        BlockState state = heart.defaultBlockState();
        return state.hasProperty(HeartBlock.GROWN) ? state.setValue(HeartBlock.GROWN, grown) : state;
    }

    public boolean isWood(BlockState state) {
        return state.is(log) || state.is(wood) || state.is(heart);
    }

    public boolean isGreen(BlockState state) {
        return state.is(leaves) || state.is(strand);
    }
}
