package za.co.neroland.nerotrees.ancestor;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import za.co.neroland.nerotrees.block.AncestorHeartBlock;
import za.co.neroland.nerotrees.block.RootDecorBlock;
import za.co.neroland.nerotrees.block.RootThings;
import za.co.neroland.nerotrees.block.SapDoorBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.registry.content.AncestorContent;
import za.co.neroland.nerotrees.roots.Bit;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.species.TreeBlocks;

/** Turns the plan of the roots into blocks, with the colours, metals and fruit of this one tree. */
final class RootDress {

    private static final Direction[] SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH,
        Direction.WEST, Direction.EAST};

    private final AncestorStory story;
    private final int heart;
    private final List<TreeBlocks> green = new ArrayList<>();
    private final List<BlockState> fruit = new ArrayList<>();

    RootDress(AncestorStory story, int heart, SpeciesCatalog catalog) {
        this.story = story;
        this.heart = heart;
        List<Identifier> kinds = new ArrayList<>(story.grafts());
        if (kinds.isEmpty()) {
            kinds.add(story.leaves());
        }
        for (Identifier id : kinds) {
            Species species = catalog.get(id);
            if (species != null) {
                green.add(TreeBlocks.of(species));
                fruit.add(fruit(species));
            }
        }
    }

    /** The ripe gift of a species as a block, or air when it has none that can hang here. */
    private static BlockState fruit(Species species) {
        Block block = BuiltInRegistries.BLOCK.getOptional(species.gift()).orElse(Blocks.AIR);
        if (block instanceof EntityBlock) {
            return Blocks.AIR.defaultBlockState();
        }
        BlockState state = block.defaultBlockState();
        if (block.getStateDefinition().getProperty("ripe") instanceof BooleanProperty ripe) {
            state = state.setValue(ripe, true);
        }
        return state;
    }

    void all(int[] cells, int[] packed) {
        for (int i = 0; i < cells.length; i++) {
            state(cells[i], packed[i]);
        }
    }

    BlockState state(int cell, int packed) {
        int which = Bit.which(packed);
        Direction held = SIDES[Math.min(5, Bit.side(packed))];
        return switch (Bit.bit(packed)) {
            case AIR -> Blocks.AIR.defaultBlockState();
            case WATER -> Blocks.WATER.defaultBlockState();
            case SLAB -> AncestorContent.ROOT_PATH_SLAB.get().defaultBlockState();
            case FLOOR -> AncestorContent.ROOT_PATH.get().defaultBlockState();
            case WALL, SKIN -> AncestorContent.ROOT_WOOD.get().defaultBlockState();
            case RIB -> AncestorContent.ROOT_RIB.get().defaultBlockState();
            case VEIN -> AncestorContent.SAP_VEIN.get().defaultBlockState();
            case MOUND -> AncestorContent.SILVER_BARK.get().defaultBlockState();
            case SILVER_WOOD -> AncestorContent.SILVER_WOOD.get().defaultBlockState();
            case MOSS -> AncestorContent.GLOW_MOSS.get().defaultBlockState();
            case CRACKED -> AncestorContent.CRACKED_WOOD.get().defaultBlockState();
            case CHARRED -> AncestorContent.CHARRED_WOOD.get().defaultBlockState();
            case SCAR -> AncestorContent.SCAR_VEIN.get().defaultBlockState();
            case AMBER -> AncestorContent.AMBER.get().defaultBlockState();
            case LAMP -> AncestorContent.AMBER_LAMP.get().defaultBlockState();
            case SCENE -> AncestorContent.AMBER_SCENE.get().defaultBlockState().setValue(RootThings.Scene.SCENE,
                    story.scenes().get(which % story.scenes().size()) % RootThings.Scene.SCENES);
            case GEODE -> AncestorContent.GEODE_STONE.get().defaultBlockState().setValue(RootDecorBlock.METAL, metal(which));
            case CRYSTAL -> AncestorContent.CRYSTAL_CLUSTER.get().defaultBlockState()
                    .setValue(RootDecorBlock.METAL, metal(which))
                    .setValue(RootDecorBlock.Crystal.FACING, held.getOpposite());
            case GREEN -> green.isEmpty() ? Blocks.MOSS_BLOCK.defaultBlockState()
                    : green.get(which % green.size()).leaf(Cells.hash(story.seed(), Cells.x(cell) >> 1, Cells.y(cell),
                            Cells.z(cell) >> 1) & 7);
            case FRUIT -> fruit.isEmpty() ? Blocks.AIR.defaultBlockState() : fruit.get(which % fruit.size());
            case STRAND -> AncestorContent.GLOW_STRAND.get().defaultBlockState()
                    .setValue(RootDecorBlock.TONE, which % RootDecorBlock.TONES);
            case CAP -> AncestorContent.GLOW_CAP.get().defaultBlockState()
                    .setValue(RootDecorBlock.TONE, which % RootDecorBlock.TONES);
            case FERN -> AncestorContent.GLOW_FERN.get().defaultBlockState()
                    .setValue(RootDecorBlock.TONE, which % RootDecorBlock.TONES);
            // Low green between the caps: a fern here and there, and the moss itself.
            case CARPET -> (Cells.hash(story.seed(), Cells.x(cell), Cells.y(cell), Cells.z(cell)) & 3) != 0
                    ? Blocks.AIR.defaultBlockState() : AncestorContent.GLOW_FERN.get().defaultBlockState()
                            .setValue(RootDecorBlock.TONE, which % RootDecorBlock.TONES);
            case PULSE_DOOR -> door(0, packed);
            case GIFT_DOOR -> door(story.loves().isEmpty() ? 0 : story.loves().get(which % story.loves().size()), packed);
            case KNOT -> AncestorContent.SAP_KNOT.get().defaultBlockState()
                    .setValue(RootThings.Knot.TIER, Math.min(2, which));
            case HEART -> AncestorContent.ANCESTOR_HEART.get().defaultBlockState()
                    .setValue(AncestorHeartBlock.CORE, cell == heart);
        };
    }

    private static BlockState door(int loves, int packed) {
        return AncestorContent.SAP_DOOR.get().defaultBlockState().setValue(SapDoorBlock.LOVES, Math.min(12, loves))
                .setValue(SapDoorBlock.AXIS, Bit.side(packed) == 4 ? Direction.Axis.X : Direction.Axis.Z);
    }

    private Metal metal(int which) {
        return story.metals().get(which % story.metals().size());
    }

    /** Whether {@code above} is a strand that is not the lowest any more once {@code state} hangs below it. */
    static boolean hangsBelowOne(BlockState state, BlockState above) {
        return state.is(AncestorContent.GLOW_STRAND.get()) && above.is(AncestorContent.GLOW_STRAND.get())
                && above.getValue(RootDecorBlock.END);
    }

    static BlockState further(BlockState strand) {
        return strand.setValue(RootDecorBlock.END, false);
    }
}
