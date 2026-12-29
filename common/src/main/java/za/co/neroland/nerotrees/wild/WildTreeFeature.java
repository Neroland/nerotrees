package za.co.neroland.nerotrees.wild;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
//? if >=26.3 {
import com.mojang.serialization.MapCodec;
//?}
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
//? if >=26.4 {
import net.minecraft.core.registries.codec.RegistryCodecs;
//?} else {
/*import net.minecraft.core.RegistryCodecs;
*///?}
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
//? if <26.3 {
/*import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
*///?}
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.ancestor.WildAncestors;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Dress;
import za.co.neroland.nerotrees.heart.Growth;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.Placing;
import za.co.neroland.nerotrees.heart.SiteScan;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.ModTags;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.species.TreeBlocks;

/**
 * Living trees in new chunks. It runs once a chunk and mostly ends with a single roll; otherwise the same grower as
 * everywhere makes a tree of some age, which is put in whole, with a Heart that knows all about it. It takes free places
 * only, so nothing that already stands there is replaced, and stays away from structures. Which species grow in which
 * biomes is in the feature's own file.
 */
//? if >=26.3 {
public final class WildTreeFeature implements Feature {
//?} else {
/*public final class WildTreeFeature extends Feature<WildTreeFeature.Config> {
*///?}

    /** @param overOre whether it wants ore in the ground below it */
    public record Kind(Identifier species, HolderSet<Biome> biomes, float chance, boolean overOre) {

        //? if >=26.4 {
        private static final Codec<HolderSet<Biome>> BIOMES = RegistryCodecs.holderSet(Registries.BIOME);
        //?} else {
        /*private static final Codec<HolderSet<Biome>> BIOMES = RegistryCodecs.homogeneousList(Registries.BIOME);
        *///?}
        static final Codec<Kind> CODEC = RecordCodecBuilder.create(in -> in.group(
                Identifier.CODEC.fieldOf("species").forGetter(Kind::species),
                BIOMES.fieldOf("biomes").forGetter(Kind::biomes),
                Codec.floatRange(0, 1).fieldOf("chance").forGetter(Kind::chance),
                Codec.BOOL.optionalFieldOf("over_ore", false).forGetter(Kind::overOre)).apply(in, Kind::new));
    }

    //? if >=26.3 {
    public static final MapCodec<WildTreeFeature> CODEC = Kind.CODEC.listOf().fieldOf("kinds")
            .xmap(WildTreeFeature::new, feature -> feature.kinds);

    private final List<Kind> kinds;

    public WildTreeFeature(List<Kind> kinds) {
        this.kinds = kinds;
    }

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, net.minecraft.world.level.chunk.ChunkGenerator generator,
            RandomSource random, BlockPos origin) {
        return grow(level, random, origin, kinds);
    }
    //?} else {
    /*public record Config(List<Kind> kinds) implements FeatureConfiguration {

        static final Codec<Config> CODEC = Kind.CODEC.listOf().fieldOf("kinds").xmap(Config::new, Config::kinds).codec();
    }

    public WildTreeFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        return grow(context.level(), context.random(), context.origin(), context.config().kinds());
    }
    *///?}

    /** While a chunk gets its trees, where structures begin is known for eight chunks around it. */
    private static final int STARTS_WITHIN = 8;
    /** How far below a tree that wants ore it may lie. */
    private static final int ORE_DEPTH = 28;

    private static boolean grow(WorldGenLevel level, RandomSource random, BlockPos origin, List<Kind> kinds) {
        if (!WildRules.here(NeroTreesConfig.wildTreeOneIn(), random.nextFloat())) {
            return false;
        }
        long start = System.nanoTime();
        boolean grown = false;
        float which = random.nextFloat();
        int cx = origin.getX() >> 4;
        int cz = origin.getZ() >> 4;
        if (WildAncestors.standsBy(level.getLevel(), cx, cz)) {
            return false;
        }
        for (int i = 0; i < WildRules.TRIES && !grown; i++) {
            int x = (cx << 4) + random.nextInt(16);
            int z = (cz << 4) + random.nextInt(16);
            BlockPos heart = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
            Species species = suits(level, heart, kinds, which);
            grown = species != null && put(level, random, heart, species);
        }
        WildCount.add(grown, System.nanoTime() - start);
        return grown;
    }

    /** The species that grows at {@code heart}, when it can. */
    private static @Nullable Species suits(WorldGenLevel level, BlockPos heart, List<Kind> kinds, float which) {
        if (!level.getBlockState(heart.below()).is(ModTags.GROWS_ON) || !Placing.free(level.getBlockState(heart))) {
            return null;
        }
        Holder<Biome> biome = level.getBiome(heart);
        float[] chances = new float[kinds.size()];
        for (int i = 0; i < chances.length; i++) {
            Kind kind = kinds.get(i);
            chances[i] = kind.biomes().contains(biome) ? kind.chance() : 0;
        }
        int pick = WildRules.pick(chances, which);
        if (pick < 0 || kinds.get(pick).overOre() && !ore(level, heart)) {
            return null;
        }
        return SpeciesCatalog.of(level.getLevel().getServer()).get(kinds.get(pick).species());
    }

    private static boolean ore(WorldGenLevel level, BlockPos heart) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = -4; x <= 4; x += 2) {
            for (int z = -4; z <= 4; z += 2) {
                for (int y = 2; y < ORE_DEPTH; y++) {
                    if (level.getBlockState(at.setWithOffset(heart, x, -y, z)).is(ModTags.SHOWS_ORE)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean put(WorldGenLevel level, RandomSource random, BlockPos heart, Species species) {
        WildRules.Age age = WildRules.age(random.nextFloat(), random.nextFloat());
        int reach = species.shape().spread() + 3;
        if (heart.getY() + species.shape().height() + 8 > level.getMaxY() || built(level, heart, reach)) {
            return false;
        }
        TreeData tree = TreeData.at(species.id(), random.nextLong(), age.stage());
        tree.age = age.age();
        tree.lived = age.age();
        tree.growth = Growth.at(age.age(), age.stage());
        tree.water = 100;
        tree.seen = true;
        tree.site = SiteScan.look(level, heart, species.shape(), tree.seed);
        Dress dress = Dress.of(tree, SpeciesCatalog.of(level.getLevel().getServer()));
        if (dress == null) {
            return false;
        }
        Plan plan = Grower.plan(dress.body(), tree.growth);
        List<BlockPos> places = new ArrayList<>(plan.size());
        List<BlockState> states = new ArrayList<>(plan.size());
        int wood = 0;
        int fits = 0;
        for (int cell : plan.order()) {
            Part part = Voxel.part(plan.voxel(cell));
            if (part == Part.HEART) {
                continue;
            }
            BlockPos pos = heart.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
            // Roots only go where the ground lets them, and that is fine.
            boolean counts = part.wooden() && part != Part.ROOT;
            wood += counts ? 1 : 0;
            if (inside(heart, pos) && !level.isOutsideBuildHeight(pos.getY())
                    && Placing.may(level.getBlockState(pos), part, Cells.y(cell))) {
                fits += counts ? 1 : 0;
                places.add(pos);
                states.add(dress.state(plan, cell));
            }
        }
        if (fits < wood * WildRules.ROOM) {
            return false;
        }
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int i = 0; i < places.size(); i++) {
            level.setBlock(places.get(i), states.get(i), flags);
        }
        level.setBlock(heart, TreeBlocks.of(species).heart(true), flags);
        tree.shown = tree.growth;
        if (level.getBlockEntity(heart) instanceof HeartBlockEntity entity) {
            entity.take(tree);
            WildCount.last(heart, species.id());
        }
        return true;
    }

    /** A feature may only touch its own chunk and those around it. */
    private static boolean inside(BlockPos heart, BlockPos pos) {
        return Math.abs((pos.getX() >> 4) - (heart.getX() >> 4)) <= 1
                && Math.abs((pos.getZ() >> 4) - (heart.getZ() >> 4)) <= 1;
    }

    /** Whether a structure stands or will stand there: villages, ruins, and what other mods build. */
    private static boolean built(WorldGenLevel level, BlockPos heart, int reach) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        int[] tree = {heart.getX() - reach, heart.getZ() - reach, heart.getX() + reach, heart.getZ() + reach};
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (StructureStart start : starts(region, (heart.getX() >> 4) + x, (heart.getZ() >> 4) + z)) {
                    for (StructurePiece piece : start.getPieces()) {
                        BoundingBox box = piece.getBoundingBox();
                        // What lies deep below, such as a mineshaft, is in nobody's way.
                        if (box.maxY() >= heart.getY() - 6 && WildRules.meets(tree,
                                new int[] {box.minX(), box.minZ(), box.maxX(), box.maxZ()}, 0)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /** The structures that touch a chunk, but for those that begin too far away to be known here. */
    private static List<StructureStart> starts(WorldGenRegion region, int x, int z) {
        List<StructureStart> out = new ArrayList<>();
        ChunkAccess chunk = region.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES);
        chunk.getAllReferences().forEach((structure, places) -> places.forEach((long place) -> {
            int fromX = (int) place;
            int fromZ = (int) (place >>> 32);
            if (Math.max(Math.abs(fromX - x), Math.abs(fromZ - z)) < STARTS_WITHIN) {
                StructureStart start = region.getChunk(fromX, fromZ, ChunkStatus.STRUCTURE_STARTS)
                        .getStartForStructure(structure);
                if (start != null) {
                    out.add(start);
                }
            }
        }));
        return out;
    }
}
