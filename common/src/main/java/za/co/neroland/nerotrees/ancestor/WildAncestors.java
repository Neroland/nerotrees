package za.co.neroland.nerotrees.ancestor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureSet;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.roots.Hall;
import za.co.neroland.nerotrees.roots.RootPlan;
import za.co.neroland.nerotrees.roots.Roots;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * Where the wild Ancestors of a world stand. It follows from the seed of the world and its shape alone, so every chunk finds
 * the same answer by itself, in whatever order they are made, and nothing is saved.
 */
public final class WildAncestors {

    /** Biomes one may stand in. Its roots go on under all others. */
    public static final TagKey<Biome> STANDS_IN = TagKey.create(Registries.BIOME,
            Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "wild_ancestor"));

    /** How far its roots reach, in chunks. */
    static final int REACH = (RootPlan.WILD_RADIUS >> 4) + 2;
    private static final int LEAST_SIDE = 2 * REACH + 2;
    /** Villages, strongholds and the like begin at least so many chunks away. */
    private static final int KEEPS_OFF = 5;
    private static final int MOST_KEPT = 1_024;
    private static final long SALT = 0x4E65726F_416E63L;
    private static final List<String> SPECIES = List.of("heartoak", "heartoak", "veinroot", "larder_tree", "lantern_willow",
            "strider_elm", "hollowheart", "thornguard", "airbloom");

    /** One of them: the place of its Heart, and its story. */
    static final class Site {
        final BlockPos heart;
        final AncestorStory story;
        private @Nullable Roots roots;
        private @Nullable RootDress dress;
        private @Nullable SpeciesCatalog dressed;

        Site(BlockPos heart, AncestorStory story) {
            this.heart = heart;
            this.story = story;
        }

        synchronized Roots roots() {
            Roots now = roots;
            if (now == null) {
                now = new Roots(story.plan());
                roots = now;
            }
            return now;
        }

        /** The blocks of its roots, the same for every chunk until the species change. */
        synchronized RootDress dress(SpeciesCatalog catalog) {
            RootDress now = dress;
            if (now == null || dressed != catalog) {
                now = new RootDress(story, roots().heart(), catalog);
                dress = now;
                dressed = catalog;
            }
            return now;
        }
    }

    private record Square(ResourceKey<Level> level, long seed, int side, int x, int z) {
    }

    private static final Map<Square, Optional<Site>> KEPT = new ConcurrentHashMap<>();

    private WildAncestors() {
    }

    static void forget() {
        KEPT.clear();
    }

    private static int side() {
        int side = NeroTreesConfig.wildAncestorChunks();
        return side == 0 ? 0 : Math.max(LEAST_SIDE, side);
    }

    /** The one whose roots may reach {@code chunkX, chunkZ}, or null. */
    static @Nullable Site near(ServerLevel level, int chunkX, int chunkZ) {
        int side = side();
        if (side == 0) {
            return null;
        }
        Site site = of(level, side, WildGrid.square(chunkX, side), WildGrid.square(chunkZ, side));
        return site != null && Math.abs((site.heart.getX() >> 4) - chunkX) <= REACH
                && Math.abs((site.heart.getZ() >> 4) - chunkZ) <= REACH ? site : null;
    }

    /** Whether one stands within two chunks: other living trees leave it that room. */
    public static boolean standsBy(ServerLevel level, int chunkX, int chunkZ) {
        Site site = near(level, chunkX, chunkZ);
        return site != null && Math.abs((site.heart.getX() >> 4) - chunkX) <= 2
                && Math.abs((site.heart.getZ() >> 4) - chunkZ) <= 2;
    }

    /** The nearest one within {@code squares} squares that is not in {@code but}, or null. It works out a good deal of ground: not for the server thread. */
    public static @Nullable BlockPos nearest(ServerLevel level, BlockPos from, int squares, Set<BlockPos> but) {
        int side = side();
        if (side == 0) {
            return null;
        }
        int x = WildGrid.square(from.getX() >> 4, side);
        int z = WildGrid.square(from.getZ() >> 4, side);
        BlockPos best = null;
        for (int away = 0; away <= squares; away++) {
            for (int dx = -away; dx <= away; dx++) {
                for (int dz = -away; dz <= away; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != away) {
                        continue;
                    }
                    Site site = of(level, side, x + dx, z + dz);
                    if (site != null && !but.contains(site.heart) && (best == null || flat(site.heart, from) < flat(best, from))) {
                        best = site.heart;
                    }
                }
            }
            // Whatever lies further out than this is further away.
            if (best != null && flat(best, from) <= Math.pow(away * side * 16.0, 2)) {
                break;
            }
        }
        return best;
    }

    /** Whether the one that belongs at {@code heart} is there, or its land is still to be made. Never loads a chunk. */
    public static java.util.concurrent.CompletableFuture<Boolean> stands(ServerLevel level, BlockPos heart) {
        return FarRoots.stands(level, heart);
    }

    private static double flat(BlockPos a, BlockPos b) {
        return Math.pow(a.getX() - b.getX(), 2) + Math.pow(a.getZ() - b.getZ(), 2);
    }

    private static @Nullable Site of(ServerLevel level, int side, int x, int z) {
        Square square = new Square(level.dimension(), level.getSeed(), side, x, z);
        Optional<Site> kept = KEPT.get(square);
        if (kept == null) {
            kept = Optional.ofNullable(find(level, side, x, z));
            if (KEPT.size() >= MOST_KEPT) {
                KEPT.clear();
            }
            // Two threads may have found it at once: all go on with the same one.
            Optional<Site> before = KEPT.putIfAbsent(square, kept);
            kept = before == null ? kept : before;
        }
        return kept.orElse(null);
    }

    private static @Nullable Site find(ServerLevel level, int side, int squareX, int squareZ) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState noise = level.getChunkSource().randomState();
        long seed = level.getSeed() ^ SALT;
        for (int i = 0; i < WildGrid.TRIES; i++) {
            int[] chunk = WildGrid.place(seed, side, squareX, squareZ, i, REACH);
            if (structures(level, chunk[0], chunk[1])) {
                continue;
            }
            // In the middle of its chunk, so that the trunk and the way in lie in one.
            int x = (chunk[0] << 4) + 8;
            int z = (chunk[1] << 4) + 8;
            int y = generator.getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, noise);
            if (y - level.getMinY() < RootPlan.LEAST_DEPTH + 8 || y > level.getMaxY() - 64 || !biome(level, generator, noise, x, y, z)
                    || !ground(level, generator, noise, x, y, z)) {
                continue;
            }
            BlockPos heart = new BlockPos(x, y, z);
            return new Site(heart, story(level, heart, seed));
        }
        return null;
    }

    private static boolean biome(ServerLevel level, ChunkGenerator generator, RandomState noise, int x, int y, int z) {
        //? if >=26.4 {
        Holder<Biome> biome = generator.getBiomeSource().createUncachedResolver(noise).getNoiseBiome(QuartPos.fromBlock(x),
                QuartPos.fromBlock(y), QuartPos.fromBlock(z));
        //?} else {
        /*Holder<Biome> biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y),
                QuartPos.fromBlock(z), noise.sampler());
        *///?}
        return biome.is(STANDS_IN);
    }

    private static boolean ground(ServerLevel level, ChunkGenerator generator, RandomState noise, int x, int y, int z) {
        int[] near = new int[8];
        int[] far = new int[6];
        for (int i = 0; i < near.length + far.length; i++) {
            boolean close = i < near.length;
            double turn = Math.PI * 2 * i / (close ? near.length : far.length);
            int reach = close ? 9 : 34;
            int atX = x + (int) Math.round(Math.cos(turn) * reach);
            int atZ = z + (int) Math.round(Math.sin(turn) * reach);
            int high = generator.getFirstFreeHeight(atX, atZ, Heightmap.Types.OCEAN_FLOOR_WG, level, noise);
            if (close && high < generator.getSeaLevel()) {
                return false;
            }
            if (close) {
                near[i] = high;
            } else {
                far[i - near.length] = high;
            }
        }
        return y >= generator.getSeaLevel() && WildGrid.level(y, near, far, 3, 16);
    }

    /** Whether some structure may begin close by. Mineshafts are everywhere, and go well with roots. */
    private static boolean structures(ServerLevel level, int chunkX, int chunkZ) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (!set.is(BuiltinStructureSets.MINESHAFTS) && !set.is(BuiltinStructureSets.BURIED_TREASURES)
                    && state.hasStructureChunkInRange(set, chunkX, chunkZ, KEEPS_OFF)) {
                return true;
            }
        }
        return false;
    }

    /** A life nobody has seen: most kinds of rooms, two or three metals, and some friends. */
    static AncestorStory story(ServerLevel level, BlockPos heart, long worldSeed) {
        RandomSource random = RandomSource.create(worldSeed ^ heart.asLong());
        List<Hall> rooms = new ArrayList<>(List.of(Hall.GEODE, Hall.LARDER, Hall.POOL, Hall.SCAR, Hall.DRY, Hall.MOSS,
                Hall.AMBER));
        while (rooms.size() > 5 && random.nextInt(3) == 0) {
            rooms.remove(random.nextInt(rooms.size()));
        }
        // A long life had more than one of some.
        rooms.add(rooms.get(random.nextInt(rooms.size())));
        rooms.add(Hall.GEODE);
        List<Metal> metals = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Metal metal = Metal.byNumber(random.nextInt(Metal.values().length));
            if (!metals.contains(metal)) {
                metals.add(metal);
            }
        }
        Identifier species = species(random);
        List<Identifier> grafts = new ArrayList<>(List.of(species));
        for (int i = 0; i < 2; i++) {
            Identifier graft = species(random);
            if (!grafts.contains(graft)) {
                grafts.add(graft);
            }
        }
        List<Integer> loves = grafts.stream()
                .map(id -> za.co.neroland.nerotrees.registry.content.SpeciesContent.SPECIES.indexOf(id.getPath()) + 1).toList();
        int depth = Math.min(RootPlan.DEPTH, Openings.depth(level, heart));
        long seed = random.nextLong();
        return new AncestorStory(species, species, species, seed, new RootPlan(seed, Grower.way(seed),
                72 + random.nextInt(RootPlan.WILD_RADIUS - 71), depth, 3.2F, rooms), List.copyOf(metals),
                List.copyOf(grafts), loves, List.of(0, 1, 2, 3, 4, 5));
    }

    private static Identifier species(RandomSource random) {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, SPECIES.get(random.nextInt(SPECIES.size())));
    }
}
