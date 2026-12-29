package za.co.neroland.nerotrees.forest;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;

import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import za.co.neroland.nerotrees.ore.OreSearch;

/**
 * How much ore lies where roots could drink it, chunk by chunk. It looks at loaded chunks only, at a few each tick, and
 * remembers what it found for a while. About the ground and never about a player.
 */
final class OreSurvey {

    /** More ores than this below a chunk make no difference. */
    static final int MOST = 64;
    /** How far below the surface the roots of an elder go. */
    private static final int DEEP = 48;
    private static final int EACH_TICK = 16;
    private static final int KEEPS = 4_096;
    /** Five minutes. */
    private static final long STAYS = 6_000;

    /** Chunk to the tick it was looked at, times 256, plus the number of ores. */
    private final Long2LongOpenHashMap known = new Long2LongOpenHashMap();
    private long tick = -1;
    private int looked;

    /** The number of ores, up to {@link #MOST}, or -1 when the chunk is not loaded or it is not its turn yet. */
    int at(ServerLevel level, int x, int z) {
        long now = level.getGameTime();
        long key = (long) x & 0xFFFFFFFFL | ((long) z & 0xFFFFFFFFL) << 32;
        if (known.containsKey(key)) {
            long found = known.get(key);
            if (now >= found >> 8 && now - (found >> 8) < STAYS) {
                return (int) (found & 255);
            }
        }
        if (tick != now) {
            tick = now;
            looked = 0;
        }
        LevelChunk chunk = looked < EACH_TICK ? level.getChunkSource().getChunkNow(x, z) : null;
        if (chunk == null) {
            return -1;
        }
        looked++;
        if (known.size() >= KEEPS) {
            known.clear();
        }
        int ores = count(chunk);
        known.put(key, now << 8 | ores);
        return ores;
    }

    private static int count(LevelChunk chunk) {
        int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, 8, 8);
        int first = Math.max(0, chunk.getSectionIndex(Math.max(top - DEEP, chunk.getMinY())));
        LevelChunkSection[] sections = chunk.getSections();
        int last = Math.min(sections.length - 1, chunk.getSectionIndex(top));
        int[] ores = new int[1];
        for (int i = first; i <= last; i++) {
            if (!sections[i].hasOnlyAir() && sections[i].maybeHas(OreSearch::drinkable)) {
                sections[i].getStates().count((state, n) -> ores[0] += OreSearch.drinkable(state) ? n : 0);
            }
        }
        return Math.min(MOST, ores[0]);
    }

    static int chunk(int block) {
        return SectionPos.blockToSectionCoord(block);
    }
}
