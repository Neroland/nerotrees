package za.co.neroland.nerotrees.ancestor;

import java.util.concurrent.atomic.LongAdder;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

//? if >=26.3 {
import com.mojang.serialization.MapCodec;
//?}

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
//? if <26.3 {
/*import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
*///?}

import za.co.neroland.nerotrees.block.RootDecorBlock;
import za.co.neroland.nerotrees.block.SapDoorBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Dress;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.ModTags;
import za.co.neroland.nerotrees.registry.content.AncestorContent;
import za.co.neroland.nerotrees.roots.Bit;
import za.co.neroland.nerotrees.roots.Roots;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * Wild Ancestors in new chunks. It runs in every chunk; where no roots reach, that is one look into a table. Otherwise the
 * chunk gets its own slice of the roots, and the one with the Heart the silver tree as well.
 */
//? if >=26.3 {
public final class WildAncestorFeature implements Feature {

    public static final MapCodec<WildAncestorFeature> CODEC = MapCodec.unit(WildAncestorFeature::new);

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, net.minecraft.world.level.chunk.ChunkGenerator generator,
            RandomSource random, BlockPos origin) {
        return put(level, origin);
    }
//?} else {
/*public final class WildAncestorFeature extends Feature<NoneFeatureConfiguration> {

    public WildAncestorFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return put(context.level(), context.origin());
    }
*///?}

    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Direction[] AROUND = Direction.values();

    /** How far the free ground round the tree goes, in blocks. */
    private static final double GLADE = 26;

    /** What it has cost: chunks and nanoseconds, all of them and only those with roots. */
    private static final LongAdder CHUNKS = new LongAdder();
    private static final LongAdder TOOK = new LongAdder();
    private static final LongAdder WITH_ROOTS = new LongAdder();
    private static final LongAdder TOOK_ROOTS = new LongAdder();

    /** For tests: the work so far in one line. */
    public static String cost() {
        return "%d chunks %.4f ms each; %d with roots %.2f ms each".formatted(CHUNKS.sum(),
                TOOK.sum() / 1e6 / Math.max(1, CHUNKS.sum()), WITH_ROOTS.sum(),
                TOOK_ROOTS.sum() / 1e6 / Math.max(1, WITH_ROOTS.sum()));
    }

    private static boolean put(WorldGenLevel level, BlockPos origin) {
        long start = System.nanoTime();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        ServerLevel world = level.getLevel();
        WildAncestors.Site site = WildAncestors.near(world, chunkX, chunkZ);
        boolean any = false;
        if (site != null) {
            MinecraftServer server = world.getServer();
            any = slice(level, server, site, chunkX, chunkZ);
            glade(level, site, chunkX, chunkZ);
        }
        long took = System.nanoTime() - start;
        CHUNKS.increment();
        TOOK.add(took);
        if (any) {
            WITH_ROOTS.increment();
            TOOK_ROOTS.add(took);
        }
        return any;
    }

    private static boolean slice(WorldGenLevel level, MinecraftServer server, WildAncestors.Site site, int chunkX,
            int chunkZ) {
        BlockPos heart = site.heart;
        Roots roots = site.roots();
        int fromX = (chunkX << 4) - heart.getX();
        int fromZ = (chunkZ << 4) - heart.getZ();
        if (heart.getX() >> 4 == chunkX && heart.getZ() >> 4 == chunkZ) {
            tree(level, server, site, roots, fromX, fromZ);
        }
        if (!roots.touched(fromX, fromZ)) {
            return false;
        }
        Roots.Slice slice = roots.slice(fromX, fromZ);
        RootDress dress = site.dress(SpeciesCatalog.of(server));
        IntOpenHashSet rooms = new IntOpenHashSet(slice.hollow());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < slice.shell().length; i++) {
            int cell = slice.shell()[i];
            put(pos, heart, cell);
            if (!level.isOutsideBuildHeight(pos.getY()) && clear(level.getBlockState(pos), false)) {
                level.setBlock(pos, dress.state(cell, slice.shellBits()[i]), QUIET);
            }
        }
        for (int i = 0; i < slice.hollow().length; i++) {
            int cell = slice.hollow()[i];
            put(pos, heart, cell);
            if (level.isOutsideBuildHeight(pos.getY())) {
                continue;
            }
            BlockState now = level.getBlockState(pos);
            if (!clear(now, true) && !now.is(AncestorContent.SILVER_BARK.get())) {
                continue;
            }
            BlockState to = Bit.bit(slice.hollowBits()[i]) != Bit.WATER && leaks(level, pos, cell, rooms)
                    ? AncestorContent.ROOT_WOOD.get().defaultBlockState() : dress.state(cell, slice.hollowBits()[i]);
            if (now != to) {
                // Whoever hears of it may keep the place.
                BlockPos here = to.isAir() ? pos : pos.immutable();
                level.setBlock(here, to, QUIET);
                if (!to.isAir()) {
                    settle(level, site, here, to);
                }
            }
        }
        return true;
    }

    /** What makes way here: what does so for any roots, and the glade a neighbouring chunk was given first. */
    private static boolean clear(BlockState state, boolean room) {
        return RootGround.passes(state, room) || state.is(Blocks.MOSS_CARPET) || state.is(AncestorContent.GLOW_CAP.get())
                || state.is(AncestorContent.GLOW_FERN.get()) || state.is(AncestorContent.GLOW_MOSS.get());
    }

    /**
     * Soft, glowing ground round the tree, bright near the trunk and thinner further out. No other tree grows on it, so
     * the old one stands free. It is laid before the plants of the chunk come.
     */
    private static void glade(WorldGenLevel level, WildAncestors.Site site, int chunkX, int chunkZ) {
        BlockPos heart = site.heart;
        if (Math.abs((heart.getX() >> 4) - chunkX) > 2 || Math.abs((heart.getZ() >> 4) - chunkZ) > 2) {
            return;
        }
        long seed = site.story.seed();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            int x = (chunkX << 4) + (i & 15);
            int z = (chunkZ << 4) + (i >> 4);
            double away = Math.hypot(x - heart.getX(), z - heart.getZ());
            double turn = Math.atan2(z - heart.getZ(), x - heart.getX());
            double edge = GLADE + 2.4 * Math.sin(turn * 3 + (seed & 7)) + 1.5 * Math.sin(turn * 7 + (seed >> 3 & 7));
            if (away > edge) {
                continue;
            }
            for (int y = heart.getY() + 14; y > heart.getY() - 16; y--) {
                BlockState ground = level.getBlockState(pos.set(x, y, z));
                if (!ground.getFluidState().isEmpty() || ground.is(ModTags.ANCESTOR) && !ground.is(AncestorContent.SILVER_BARK.get())) {
                    break;
                }
                if (!ground.isSolid() || ground.is(ModTags.ANCESTOR) || ground.is(BlockTags.LEAVES) || ground.is(BlockTags.LOGS)) {
                    continue;
                }
                BlockState above = level.getBlockState(pos.set(x, y + 1, z));
                if (RootGround.passes(ground, false) && (above.isAir() || above.canBeReplaced()) && above.getFluidState().isEmpty()) {
                    int luck = Cells.hash(seed, x, 3, z) & 1023;
                    boolean bright = luck < 1000 * (1.6 - away / edge);
                    level.setBlock(pos, plant(bright, luck), QUIET);
                    if (bright) {
                        level.setBlock(pos.set(x, y, z), AncestorContent.GLOW_MOSS.get().defaultBlockState(), QUIET);
                    }
                }
                break;
            }
        }
    }

    /** Glowing moss carries no trees, so there it may stay open to the sky. */
    private static BlockState plant(boolean bright, int luck) {
        if (!bright) {
            return Blocks.MOSS_CARPET.defaultBlockState();
        }
        int which = luck % 11;
        return which == 0 ? AncestorContent.GLOW_CAP.get().defaultBlockState().setValue(RootDecorBlock.TONE, luck % RootDecorBlock.TONES)
                : which < 4 ? AncestorContent.GLOW_FERN.get().defaultBlockState().setValue(RootDecorBlock.TONE, luck % RootDecorBlock.TONES)
                : Blocks.AIR.defaultBlockState();
    }

    private static void put(BlockPos.MutableBlockPos pos, BlockPos heart, int cell) {
        pos.set(heart.getX() + Cells.x(cell), heart.getY() + Cells.y(cell), heart.getZ() + Cells.z(cell));
    }

    private static BlockPos at(BlockPos heart, int cell) {
        return heart.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
    }

    /** Whether water or lava stands beside a room, where no wall could be put. The next chunk sees to its own side. */
    private static boolean leaks(WorldGenLevel level, BlockPos pos, int cell, IntOpenHashSet rooms) {
        for (Direction side : AROUND) {
            if (rooms.contains(Cells.move(cell, side.getStepX(), side.getStepY(), side.getStepZ()))) {
                continue;
            }
            BlockPos beside = pos.relative(side);
            if (beside.getX() >> 4 == pos.getX() >> 4 && beside.getZ() >> 4 == pos.getZ() >> 4
                    && !level.getFluidState(beside).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static void settle(WorldGenLevel level, WildAncestors.Site site, BlockPos pos, BlockState to) {
        if (RootDress.hangsBelowOne(to, level.getBlockState(pos.above()))) {
            level.setBlock(pos.above(), RootDress.further(to), QUIET);
        } else if (to.getBlock() instanceof SapDoorBlock && to.getValue(SapDoorBlock.LOVES) == 0) {
            level.scheduleTick(pos, to.getBlock(), 1);
        } else if (to.is(AncestorContent.ANCESTOR_HEART.get())
                && level.getBlockEntity(pos) instanceof AncestorHeartEntity great) {
            great.belongs(site.story, site.roots(), site.heart);
        }
    }

    /** The silver tree: no leaves, eyes closed. */
    private static void tree(WorldGenLevel level, MinecraftServer server, WildAncestors.Site site, Roots roots, int fromX,
            int fromZ) {
        AncestorStory story = site.story;
        BlockPos heart = site.heart;
        TreeData tree = TreeData.at(story.species(), story.seed(), Stage.ANCESTOR);
        tree.seen = true;
        tree.shown = tree.growth;
        Opening.finished(tree, story);
        Dress dress = Dress.of(tree, SpeciesCatalog.of(server));
        if (dress == null) {
            return;
        }
        // Where the way in is, there is no trunk, whichever chunk was made first.
        IntOpenHashSet ways = new IntOpenHashSet();
        for (int x = -16; x <= 16; x += 16) {
            for (int z = -16; z <= 16; z += 16) {
                if (roots.touched(fromX + x, fromZ + z)) {
                    ways.addAll(it.unimi.dsi.fastutil.ints.IntArrayList.wrap(roots.slice(fromX + x, fromZ + z).hollow()));
                }
            }
        }
        Plan plan = Grower.plan(dress.body(), tree.growth);
        for (int cell : plan.order()) {
            Part part = Voxel.part(plan.voxel(cell));
            BlockPos pos = at(heart, cell);
            BlockState old = dress.state(plan, cell);
            if (part == Part.HEART || !part.wooden() || part == Part.ROOT && Cells.y(cell) < 0 || ways.contains(cell)
                    || old == null || !dress.isWood(old) || level.isOutsideBuildHeight(pos.getY())
                    || Math.abs((pos.getX() >> 4) - (heart.getX() >> 4)) > 1
                    || Math.abs((pos.getZ() >> 4) - (heart.getZ() >> 4)) > 1
                    || !clear(level.getBlockState(pos), false)) {
                continue;
            }
            BlockState silver = AncestorContent.SILVER_BARK.get().defaultBlockState();
            if (old.hasProperty(RotatedPillarBlock.AXIS)) {
                silver = silver.setValue(RotatedPillarBlock.AXIS, old.getValue(RotatedPillarBlock.AXIS));
            }
            level.setBlock(pos, silver, QUIET);
        }
        level.setBlock(heart, dress.blocks().heart(true), QUIET);
        if (level.getBlockEntity(heart) instanceof HeartBlockEntity entity) {
            entity.take(tree);
        }
    }
}
