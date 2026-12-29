package za.co.neroland.nerotrees.ore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import za.co.neroland.nerotrees.registry.ModTags;

/**
 * One tree feeling around for ore, a few chunk sections at a time and the near ones first. It never loads a chunk, and
 * nothing of it is saved.
 */
public final class OreSearch {

    /** It looks into so many sections a think, and goes through every block of so many. */
    private static final int LOOKS = 16;
    private static final int SCANS = 2;
    /** So many sections all trees together go through in one tick. */
    private static final int ALL_SCANS = 4;
    private static final int ENOUGH = 256;
    /** When there is nothing in reach, it feels around again after this long. */
    private static final int RESTS = 6_000;
    /** No ore higher than this over the Heart. */
    private static final int HIGHEST = 8;

    private record Section(int x, int y, int z, double near) {
    }

    private static long scanTick;
    private static int scans;

    private final BlockPos heart;
    private final int reach;
    private final List<Section> sections = new ArrayList<>();
    private final LongArrayList found = new LongArrayList();
    private final LongOpenHashSet outOfReach = new LongOpenHashSet();
    private int at;
    private long restsUntil;

    OreSearch(BlockPos heart, int reach) {
        this.heart = heart;
        this.reach = reach;
        for (int x = heart.getX() - reach >> 4; x <= heart.getX() + reach >> 4; x++) {
            for (int y = heart.getY() - reach >> 4; y <= heart.getY() + HIGHEST >> 4; y++) {
                for (int z = heart.getZ() - reach >> 4; z <= heart.getZ() + reach >> 4; z++) {
                    double near = near(x, heart.getX()) + near(y, heart.getY()) + near(z, heart.getZ());
                    if (near <= reach * reach) {
                        sections.add(new Section(x, y, z, near));
                    }
                }
            }
        }
        sections.sort(Comparator.comparingDouble(Section::near));
    }

    private static double near(int section, int at) {
        int off = Math.max(0, Math.max((section << 4) - at, at - (section << 4) - 15));
        return off * (double) off;
    }

    int reach() {
        return reach;
    }

    public static boolean drinkable(BlockState state) {
        return state.is(ModTags.DRINKABLE_ORES) && !state.is(ModTags.NOT_DRINKABLE);
    }

    /** No root got to this one. */
    void unreachable(BlockPos ore) {
        outOfReach.add(ore.asLong());
    }

    boolean inReach(BlockPos pos) {
        return pos.distSqr(heart) <= reach * reach && pos.getY() <= heart.getY() + HIGHEST;
    }

    boolean may(ServerLevel level, BlockPos pos) {
        return inReach(pos) && !outOfReach.contains(pos.asLong()) && level.isLoaded(pos)
                && drinkable(level.getBlockState(pos));
    }

    /** Whether it has looked everywhere and found nothing. */
    boolean resting(ServerLevel level) {
        return level.getGameTime() < restsUntil;
    }

    /** The nearest ore, or null when it does not know one yet. */
    BlockPos next(ServerLevel level) {
        if (resting(level)) {
            return null;
        }
        feel(level);
        BlockPos best = null;
        for (int i = found.size() - 1; i >= 0; i--) {
            BlockPos pos = BlockPos.of(found.getLong(i));
            if (!may(level, pos)) {
                found.set(i, found.getLong(found.size() - 1));
                found.removeLong(found.size() - 1);
            } else if (best == null || pos.distSqr(heart) < best.distSqr(heart)) {
                best = pos;
            }
        }
        boolean done = at >= sections.size() || found.size() >= ENOUGH;
        if (best != null && (done || best.distSqr(heart) <= sections.get(at).near)) {
            return best;
        }
        if (done) {
            at = 0;
            outOfReach.clear();
            restsUntil = level.getGameTime() + RESTS;
        }
        return null;
    }

    private void feel(ServerLevel level) {
        if (scanTick != level.getGameTime()) {
            scanTick = level.getGameTime();
            scans = 0;
        }
        int mine = 0;
        for (int i = 0; i < LOOKS && at < sections.size() && found.size() < ENOUGH; i++) {
            Section section = sections.get(at);
            LevelChunk chunk = level.getChunkSource().getChunkNow(section.x, section.z);
            int index = chunk == null ? -1 : chunk.getSectionIndex(section.y << 4);
            if (index < 0 || index >= chunk.getSections().length) {
                at++;
                continue;
            }
            LevelChunkSection blocks = chunk.getSections()[index];
            if (!blocks.hasOnlyAir() && blocks.maybeHas(OreSearch::drinkable)) {
                if (mine >= SCANS || scans >= ALL_SCANS) {
                    return;
                }
                mine++;
                scans++;
                scan(blocks, section);
            }
            at++;
        }
    }

    private void scan(LevelChunkSection blocks, Section section) {
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    if (drinkable(blocks.getBlockState(x, y, z))) {
                        BlockPos pos = new BlockPos((section.x << 4) + x, (section.y << 4) + y, (section.z << 4) + z);
                        if (inReach(pos)) {
                            found.add(pos.asLong());
                        }
                    }
                }
            }
        }
    }
}
