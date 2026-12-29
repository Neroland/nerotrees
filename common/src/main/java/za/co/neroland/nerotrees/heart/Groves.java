package za.co.neroland.nerotrees.heart;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.species.TreeBlocks;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/**
 * Every living tree that is loaded, and the one place that gives them time to live. Features hang their work on
 * {@link #ticker} and {@link #listen}, find trees with {@link #treeAt} and {@link #near}, and put them into the world
 * with {@link #place}. Server thread only; nothing in here ever loads a chunk.
 */
public final class Groves {

    /** A tree thinks once in this many ticks. */
    public static final int THINKS_EVERY = 100;
    /** So many places all trees together may look at in one tick. */
    private static final int LOOKS = 4_000;
    /** So many trees work on their bodies at the same time; the others wait for their next thought. */
    private static final int MOST_BUSY = 24;

    /** How fast a player breaks a block of a living tree. Asked on both sides. */
    @FunctionalInterface
    public interface BreakRule {
        /** @return a factor: 1 leaves it as it is, 0.5 takes twice as long */
        float speed(BlockState state, Player player, net.minecraft.world.level.BlockGetter level, BlockPos pos);
    }

    private static final class Grove {
        private final List<List<HeartBlockEntity>> turns = new ArrayList<>();
        private final Long2ObjectOpenHashMap<List<HeartBlockEntity>> chunks = new Long2ObjectOpenHashMap<>();
        private final ArrayDeque<HeartBlockEntity> busy = new ArrayDeque<>();
        private final List<HeartBlockEntity> joined = new ArrayList<>();
        private final ArrayDeque<Wither> withering = new ArrayDeque<>();
        private int count;

        private Grove() {
            for (int i = 0; i < THINKS_EVERY; i++) {
                turns.add(new ArrayList<>());
            }
        }
    }

    /** The leaves of a tree that is gone. */
    private static final class Wither {
        private final BlockPos heart;
        private final Dress dress;
        private final IntArrayList green;

        private Wither(BlockPos heart, Dress dress, IntArrayList green) {
            this.heart = heart;
            this.dress = dress;
            this.green = green;
        }
    }

    private static final Map<ServerLevel, Grove> GROVES = new IdentityHashMap<>();
    private static final List<HeartListener> LISTENERS = new CopyOnWriteArrayList<>();
    private static final List<Consumer<MinecraftServer>> TICKERS = new CopyOnWriteArrayList<>();
    private static final List<BreakRule> RULES = new CopyOnWriteArrayList<>();
    private static int busy;
    private static long lastTook;
    private static int lent;
    private static int spare;

    private Groves() {
    }

    /** Common init. */
    public static void init() {
        listen(new Care());
        listen(new Moods());
        ticker(Moods::tick);
    }

    // For features.

    /** During common init. */
    public static void listen(HeartListener listener) {
        LISTENERS.add(listener);
    }

    /** Runs at the end of every server tick, after the trees. During common init. */
    public static void ticker(Consumer<MinecraftServer> work) {
        TICKERS.add(work);
    }

    /** During common init; the factors of all rules are multiplied. */
    public static void breakRule(BreakRule rule) {
        RULES.add(rule);
    }

    static List<HeartListener> listeners() {
        return LISTENERS;
    }

    static List<BreakRule> rules() {
        return RULES;
    }

    /** Every loaded tree of a level. */
    public static List<HeartBlockEntity> all(ServerLevel level) {
        List<HeartBlockEntity> out = new ArrayList<>();
        Grove grove = GROVES.get(level);
        if (grove != null) {
            grove.chunks.values().forEach(out::addAll);
        }
        return out;
    }

    public static int count(ServerLevel level) {
        Grove grove = GROVES.get(level);
        return grove == null ? 0 : grove.count;
    }

    /** The loaded trees whose Heart is at most {@code reach} blocks away, up and down not counted. */
    public static List<HeartBlockEntity> near(ServerLevel level, BlockPos pos, int reach) {
        Grove grove = GROVES.get(level);
        if (grove == null || grove.count == 0) {
            return List.of();
        }
        List<HeartBlockEntity> out = new ArrayList<>();
        for (int x = pos.getX() - reach >> 4; x <= pos.getX() + reach >> 4; x++) {
            for (int z = pos.getZ() - reach >> 4; z <= pos.getZ() + reach >> 4; z++) {
                for (HeartBlockEntity heart : grove.chunks.getOrDefault(ChunkPos.pack(x, z), List.of())) {
                    int dx = heart.getBlockPos().getX() - pos.getX();
                    int dz = heart.getBlockPos().getZ() - pos.getZ();
                    if (dx * dx + dz * dz <= reach * reach && !heart.lifted()) {
                        out.add(heart);
                    }
                }
            }
        }
        return out;
    }

    /** The tree that the block at {@code pos} belongs to, from its Heart to its last leaf; null when it is nobody's. */
    public static @Nullable HeartBlockEntity treeAt(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) ? treeAt(level, pos, level.getBlockState(pos)) : null;
    }

    /** The same for a block that may be gone already. */
    public static @Nullable HeartBlockEntity treeAt(ServerLevel level, BlockPos pos, BlockState state) {
        if (!LivingBlock.ofTree(state)) {
            return null;
        }
        HeartBlockEntity best = null;
        double nearest = Double.MAX_VALUE;
        for (HeartBlockEntity heart : near(level, pos, 31)) {
            Dress dress = heart.standing();
            double far = heart.getBlockPos().distSqr(pos);
            if (far < nearest && dress != null
                    && (dress.owns(state) || dress.blocks().heart == state.getBlock()) && heart.has(pos)) {
                best = heart;
                nearest = far;
            }
        }
        return best;
    }

    /** The Heart at {@code pos} itself. */
    public static @Nullable HeartBlockEntity heartAt(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof HeartBlockEntity heart ? heart : null;
    }

    /**
     * Puts a tree into the world: its Heart at {@code pos}, and its body a few blocks at a time, or at once.
     *
     * @param tree nothing of it stands yet. Clear {@link TreeData#seen} when it is new to this place, so that it looks
     *             round first
     * @return null when its species is unknown
     */
    public static @Nullable HeartBlockEntity place(ServerLevel level, BlockPos pos, TreeData tree, boolean now) {
        Species species = SpeciesCatalog.of(level.getServer()).get(tree.species);
        if (species == null || !level.isLoaded(pos)) {
            return null;
        }
        tree.shown = 0;
        level.setBlock(pos, TreeBlocks.of(species).heart(tree.growth > 0),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (!(level.getBlockEntity(pos) instanceof HeartBlockEntity heart)) {
            return null;
        }
        heart.take(tree);
        if (now) {
            heart.growNow();
        } else {
            heart.grow();
        }
        return heart;
    }

    /** Puts the Heart of a woken tree into the ground at {@code pos}. All its blocks stand already. */
    public static @Nullable HeartBlockEntity wake(ServerLevel level, BlockPos pos, TreeData tree) {
        Species species = SpeciesCatalog.of(level.getServer()).get(tree.species);
        if (species == null || tree.woken == null || !level.isLoaded(pos)) {
            return null;
        }
        level.setBlock(pos, TreeBlocks.of(species).heart(true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        HeartBlockEntity heart = heartAt(level, pos);
        if (heart != null) {
            heart.take(tree);
        }
        return heart;
    }

    /** Takes a tree away, every block of it, dropping nothing. Nobody hears of it. Its data keeps its ripe gifts. */
    public static TreeData clear(ServerLevel level, HeartBlockEntity heart) {
        Gifts.shed(heart, false);
        Plan plan = heart.plan();
        Dress dress = heart.standing();
        TreeData out = heart.lift();
        BlockState under = heart.woken() ? out.woken.ground() : Blocks.AIR.defaultBlockState();
        if (plan != null && dress != null) {
            int[] order = plan.order();
            for (int i = order.length - 1; i >= 0; i--) {
                BlockPos pos = heart.posOf(order[i]);
                if (level.isLoaded(pos) && dress.owns(level.getBlockState(pos))) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        level.setBlock(heart.getBlockPos(), under, Block.UPDATE_ALL);
        return out;
    }

    /** Whether enough of a woken tree is left: its foot, and a quarter of its logs. What is not loaded counts as left. */
    static boolean stands(ServerLevel level, HeartBlockEntity heart) {
        Plan plan = heart.plan();
        Dress dress = heart.standing();
        if (plan == null || dress == null) {
            return true;
        }
        int logs = 0;
        int left = 0;
        boolean foot = false;
        for (int cell : plan.order()) {
            if (Voxel.part(plan.voxel(cell)) == Part.LOG) {
                logs++;
                BlockPos pos = heart.posOf(cell);
                if (!level.isLoaded(pos) || dress.isWood(level.getBlockState(pos))) {
                    left++;
                    foot |= Voxel.limb(plan.voxel(cell)) == 0 && Cells.y(cell) <= 3;
                }
            }
        }
        return foot && left * 4 >= logs;
    }

    /** Makes a woken tree an ordinary one again: only its Heart goes, and the ground comes back. */
    public static void sleep(ServerLevel level, HeartBlockEntity heart) {
        Woken woken = heart.data().woken;
        if (woken == null || heart.lifted()) {
            return;
        }
        tell("gone", listener -> listener.gone(heart, null));
        heart.lift();
        if (heartAt(level, heart.getBlockPos()) == heart) {
            level.setBlock(heart.getBlockPos(), woken.ground(), Block.UPDATE_ALL);
        }
    }

    /**
     * Kills a tree: the Heart goes out and is gone, the leaves fall, and the wood stays where it is. One that was woken
     * only sleeps again.
     */
    public static void kill(ServerLevel level, HeartBlockEntity heart) {
        if (heart.woken()) {
            sleep(level, heart);
            return;
        }
        heart.plan();
        wither(level, heart);
        heart.lift();
        level.removeBlock(heart.getBlockPos(), false);
    }

    /** Lets the leaves of a tree fall a few at a time, with their drops. Its wood stays. */
    public static void wither(ServerLevel level, HeartBlockEntity heart) {
        Plan plan = heart.plan();
        Dress dress = heart.standing();
        if (plan == null || dress == null || heart.woken()) {
            return;
        }
        IntArrayList green = new IntArrayList();
        for (int cell : plan.order()) {
            if (!Voxel.part(plan.voxel(cell)).wooden()) {
                green.add(cell);
            }
        }
        if (!green.isEmpty()) {
            of(level).withering.add(new Wither(heart.getBlockPos(), dress, green));
        }
    }

    // For Hearts.

    static void join(ServerLevel level, HeartBlockEntity heart) {
        Grove grove = of(level);
        List<HeartBlockEntity> chunk =
                grove.chunks.computeIfAbsent(chunk(heart.getBlockPos()), key -> new ArrayList<>(1));
        if (!chunk.contains(heart)) {
            chunk.add(heart);
            grove.turns.get(turn(heart)).add(heart);
            grove.joined.add(heart);
            grove.count++;
        }
    }

    static void leave(ServerLevel level, HeartBlockEntity heart) {
        Grove grove = GROVES.get(level);
        if (grove == null) {
            return;
        }
        List<HeartBlockEntity> chunk = grove.chunks.get(chunk(heart.getBlockPos()));
        if (chunk != null && chunk.remove(heart)) {
            if (chunk.isEmpty()) {
                grove.chunks.remove(chunk(heart.getBlockPos()));
            }
            grove.turns.get(turn(heart)).remove(heart);
            grove.joined.remove(heart);
            grove.count--;
            tell("left", listener -> listener.left(heart));
        }
    }

    static boolean roomForMore() {
        return busy < MOST_BUSY;
    }

    static void busy(HeartBlockEntity heart) {
        if (!heart.queued && heart.getLevel() instanceof ServerLevel level) {
            heart.queued = true;
            busy++;
            of(level).busy.add(heart);
        }
    }

    static HeartBlockEntity swap(ServerLevel level, HeartBlockEntity heart, TreeData tree) {
        Species species = SpeciesCatalog.of(level.getServer()).get(tree.species);
        if (species == null) {
            return heart;
        }
        BlockPos pos = heart.getBlockPos();
        heart.lift();
        level.setBlock(pos, TreeBlocks.of(species).heart(tree.shown > 0),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (level.getBlockEntity(pos) instanceof HeartBlockEntity next && next != heart) {
            next.take(tree);
            return next;
        }
        return heart;
    }

    /** The Heart was broken, burnt, blown up or replaced. */
    static void lost(ServerLevel level, HeartBlockEntity heart) {
        HeartListener.Cut by = TreeTouch.heartCut(level, heart.getBlockPos());
        // Whoever digs up the Heart of a woken tree only puts it to sleep.
        HeartListener.Cut cut = heart.woken() ? null : by;
        if (heart.data().shown == 0) {
            return;
        }
        heart.plan();
        for (HeartListener listener : LISTENERS) {
            try {
                if (listener.gone(heart, cut)) {
                    return;
                }
            } catch (RuntimeException e) {
                failed(e, "gone");
            }
        }
        wither(level, heart);
    }

    static boolean watered(HeartBlockEntity heart) {
        for (HeartListener listener : LISTENERS) {
            try {
                if (listener.waters(heart)) {
                    return true;
                }
            } catch (RuntimeException e) {
                failed(e, "waters");
            }
        }
        return false;
    }

    /** A whole tree is about to come down: the others hear of it as of any wound. */
    public static void felled(HeartBlockEntity tree) {
        tell("hurt", listener -> listener.hurt(tree, Diary.Event.CUT));
    }

    static void tell(String what, Consumer<HeartListener> call) {
        for (HeartListener listener : LISTENERS) {
            try {
                call.accept(listener);
            } catch (RuntimeException e) {
                failed(e, what);
            }
        }
    }

    static void failed(RuntimeException e, String what) {
        NeroTreesTelemetry.captureHandledException(e, "groves", what);
    }

    // The tick.

    /** Each loader calls this at the end of every server tick. */
    public static void tick(MinecraftServer server) {
        long start = System.nanoTime();
        int share = Math.min(lent, NeroTreesConfig.growthBlocksPerTick());
        lent = 0;
        GrowthPass.Budget budget = new GrowthPass.Budget(NeroTreesConfig.growthBlocksPerTick() - share, LOOKS);
        for (ServerLevel level : server.getAllLevels()) {
            Grove grove = GROVES.get(level);
            if (grove != null) {
                try {
                    tick(level, grove, budget);
                } catch (RuntimeException e) {
                    failed(e, "tick");
                }
            }
        }
        spare = budget.left() + share;
        lastTook = System.nanoTime() - start;
        for (Consumer<MinecraftServer> ticker : TICKERS) {
            try {
                ticker.accept(server);
            } catch (RuntimeException e) {
                failed(e, "ticker");
            }
        }
    }

    /**
     * For a {@link #ticker} that changes many blocks: how many the trees have left of this tick's share.
     *
     * @param next how many of the next tick's blocks the trees shall leave over in any case
     */
    public static int spare(int next) {
        int out = spare;
        spare = 0;
        lent = Math.max(lent, next);
        return out;
    }

    /** How many nanoseconds the trees took in the last tick, without the work of other features. */
    public static long lastTook() {
        return lastTook;
    }

    private static void tick(ServerLevel level, Grove grove, GrowthPass.Budget budget) {
        TreeTouch.settle(level);
        if (!grove.joined.isEmpty()) {
            List<HeartBlockEntity> joined = List.copyOf(grove.joined);
            grove.joined.clear();
            joined.forEach(heart -> tell("joined", listener -> listener.joined(heart)));
        }
        List<HeartBlockEntity> turn = grove.turns.get((int) Math.floorMod(level.getGameTime(), (long) THINKS_EVERY));
        if (!turn.isEmpty()) {
            for (HeartBlockEntity heart : List.copyOf(turn)) {
                if (!heart.isRemoved()) {
                    heart.think(level);
                }
            }
        }
        for (int left = grove.busy.size(); left > 0 && !budget.spent(); left--) {
            HeartBlockEntity heart = grove.busy.poll();
            if (heart.work(level, budget)) {
                grove.busy.add(heart);
            } else if (heart.growing()) {
                // It has more to do: something changed while it was busy.
                grove.busy.add(heart);
            } else {
                heart.queued = false;
                busy--;
            }
        }
        for (int left = grove.withering.size(); left > 0; left--) {
            Wither wither = grove.withering.poll();
            if (fall(level, wither, NeroTreesConfig.growthBlocksPerTick() / 4 + 1)) {
                grove.withering.add(wither);
            }
        }
    }

    /** @return whether some leaves are left */
    private static boolean fall(ServerLevel level, Wither wither, int most) {
        for (int i = 0; i < most && !wither.green.isEmpty(); i++) {
            int cell = wither.green.popInt();
            BlockPos pos = wither.heart.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
            if (level.isLoaded(pos) && wither.dress.isGreen(level.getBlockState(pos))
                    && treeAt(level, pos) == null) {
                level.destroyBlock(pos, true);
            }
        }
        return !wither.green.isEmpty();
    }

    /** The server is going: nothing may be left half done. */
    public static void stop() {
        for (Map.Entry<ServerLevel, Grove> entry : GROVES.entrySet()) {
            for (Wither wither : entry.getValue().withering) {
                fall(entry.getKey(), wither, Integer.MAX_VALUE);
            }
        }
        GROVES.clear();
        busy = 0;
        lent = 0;
        TreeTouch.forget();
        SpeciesCatalog.forget();
    }

    private static Grove of(ServerLevel level) {
        return GROVES.computeIfAbsent(level, key -> new Grove());
    }

    private static long chunk(BlockPos pos) {
        return ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4);
    }

    private static int turn(HeartBlockEntity heart) {
        BlockPos pos = heart.getBlockPos();
        return Math.floorMod(Cells.hash(7, pos.getX(), pos.getY(), pos.getZ()), THINKS_EVERY);
    }
}
