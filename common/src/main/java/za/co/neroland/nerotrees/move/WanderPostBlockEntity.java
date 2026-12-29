package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.registry.content.MoveContent;

/**
 * Sends the elder that stands at it on to the next post once it has rested. It remembers where a tree stood, and in which
 * protected places whoever joined the posts may change blocks: places, never a player.
 */
public class WanderPostBlockEntity extends BlockEntity {

    /** A tree with its Heart this near stands at the post. */
    static final int AT = 14;
    private static final int LOOKS_EVERY = 20;
    private static final int TRIES_AGAIN = 1200;
    /** Items in one look, for every pair of containers. */
    private static final int MOVES = 64;

    private @Nullable BlockPos next;
    private @Nullable BlockPos spot;
    private Goods goods = Goods.NONE;
    private int rested;
    private LongOpenHashSet allowed = new LongOpenHashSet();
    /** The numbers of the Grovekeeper's Stones whose trees may be sent. */
    private LongOpenHashSet stones = new LongOpenHashSet();

    // Only while the game runs.
    private int waits;
    private boolean told;
    private @Nullable HeartBlockEntity here;
    private List<BlockPos> crates = List.of();
    private int cratesFrom;

    public WanderPostBlockEntity(BlockPos pos, BlockState state) {
        super(MoveContent.POST.get(), pos, state);
    }

    public Goods goods() {
        return goods;
    }

    public @Nullable BlockPos next() {
        return next;
    }

    void nextGoods() {
        goods = Goods.byNumber((goods.ordinal() + 1) % Goods.values().length);
        crates = List.of();
        cratesFrom = 0;
        setChanged();
    }

    /** From here trees go to {@code other}; and back, if they have nowhere to go from there. */
    void join(ServerLevel level, WanderPostBlockEntity other, ServerPlayer by) {
        next = other.getBlockPos();
        boolean back = other.next == null;
        if (back) {
            other.next = getBlockPos();
        }
        if (goods == Goods.NONE && other.goods == Goods.NONE) {
            goods = Goods.LOAD;
            other.goods = Goods.UNLOAD;
        }
        allowed = allowed(level, by);
        other.allowed.addAll(allowed);
        stones.clear();
        GroveGuard.passes(by, level, worldPosition, stones);
        GroveGuard.passes(by, level, other.worldPosition, stones);
        other.stones.addAll(stones);
        waits = 0;
        told = false;
        setChanged();
        other.setChanged();
    }

    /** The protected parts of the land between the posts in which this player may change blocks. */
    private LongOpenHashSet allowed(ServerLevel level, ServerPlayer by) {
        LongOpenHashSet out = new LongOpenHashSet();
        if (!ClaimChecks.active() || next == null) {
            return out;
        }
        int x0 = Math.min(worldPosition.getX(), next.getX()) - 48 >> 4;
        int x1 = Math.max(worldPosition.getX(), next.getX()) + 48 >> 4;
        int z0 = Math.min(worldPosition.getZ(), next.getZ()) - 48 >> 4;
        int z1 = Math.max(worldPosition.getZ(), next.getZ()) + 48 >> 4;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean some = false;
                boolean all = true;
                for (int corner = 0; corner < 5; corner++) {
                    BlockPos pos = new BlockPos((x << 4) + (corner == 4 ? 8 : corner % 2 * 15), worldPosition.getY(),
                            (z << 4) + (corner == 4 ? 8 : corner / 2 * 15));
                    if (ClaimChecks.isProtected(level, pos)) {
                        some = true;
                        all &= ClaimChecks.mayInteract(by, level, pos);
                    }
                }
                if (some && all) {
                    out.add(chunk(x, z));
                }
            }
        }
        return out;
    }

    private static long chunk(int x, int z) {
        return BlockPos.asLong(x, 0, z);
    }

    private boolean mayWalk(ServerLevel level, BlockPos pos) {
        return !ClaimChecks.isProtected(level, pos) || allowed.contains(chunk(pos.getX() >> 4, pos.getZ() >> 4));
    }

    /** The walker that stands here now. */
    private @Nullable HeartBlockEntity look(ServerLevel level) {
        HeartBlockEntity best = null;
        for (HeartBlockEntity one : Groves.near(level, worldPosition, AT)) {
            if (Walking.walks(one) && !Moves.goes(one) && (best == null || one.getBlockPos().distSqr(worldPosition)
                    < best.getBlockPos().distSqr(worldPosition))) {
                best = one;
            }
        }
        return best;
    }

    void tick(ServerLevel level) {
        if ((level.getGameTime() + worldPosition.hashCode()) % LOOKS_EVERY != 0) {
            return;
        }
        HeartBlockEntity tree = look(level);
        if (tree != here) {
            here = tree;
            cratesFrom = 0;
            if (tree == null && rested > 0) {
                rested = 0;
                setChanged();
            }
        }
        boolean lit = tree != null;
        if (getBlockState().getValue(WanderPostBlock.LIT) != lit) {
            level.setBlock(worldPosition, getBlockState().setValue(WanderPostBlock.LIT, lit), Block.UPDATE_ALL);
        }
        if (tree == null || !GroveGuard.mayPass(level, tree.getBlockPos(), stones)) {
            return;
        }
        if (goods != Goods.NONE && Walking.carries(tree)) {
            handle(level, tree);
        }
        if (next == null || level.hasNeighborSignal(worldPosition)) {
            return;
        }
        rested += LOOKS_EVERY;
        setChanged();
        waits -= LOOKS_EVERY;
        if (rested >= NeroTreesConfig.wanderPostStay() && waits <= 0) {
            send(level, tree, next);
        }
    }

    private void send(ServerLevel level, HeartBlockEntity tree, BlockPos to) {
        if (!level.isLoaded(to)) {
            return;
        }
        if (!(level.getBlockEntity(to) instanceof WanderPostBlockEntity other)) {
            next = null;
            setChanged();
            return;
        }
        if (other.look(level) != null) {
            // It waits until there is room.
            return;
        }
        waits = TRIES_AGAIN;
        new Walking.Call(level, tree, to, pos -> mayWalk(level, pos)).spot(other.spot).quiet(told)
                .refuses(why -> told = true)
                .arrives(at -> {
                    told = false;
                    waits = 0;
                    if (!other.isRemoved()) {
                        other.spot = at;
                        other.rested = 0;
                        other.setChanged();
                    }
                }).go();
    }

    // What it carries.

    private void handle(ServerLevel level, HeartBlockEntity tree) {
        List<Container> beside = new ArrayList<>();
        for (Direction way : Direction.values()) {
            Container one = HopperBlockEntity.getContainerAt(level, worldPosition.relative(way));
            if (one != null) {
                beside.add(one);
            }
        }
        if (beside.isEmpty()) {
            return;
        }
        if (cratesFrom <= 0) {
            cratesFrom = 10;
            Load load = Walking.load(level, tree);
            crates = load == null ? List.of() : load.pieces().stream().filter(piece -> piece.more() != null)
                    .map(piece -> tree.posOf(piece.cell())).toList();
        }
        cratesFrom--;
        for (BlockPos pos : crates) {
            Container crate = level.isLoaded(pos) && level.getBlockEntity(pos) instanceof Container
                    ? HopperBlockEntity.getContainerAt(level, pos) : null;
            if (crate == null) {
                continue;
            }
            for (Container one : beside) {
                int left = goods == Goods.LOAD ? move(one, crate) : move(crate, one);
                if (left < MOVES) {
                    return;
                }
            }
        }
    }

    /** As a hopper would, but a stack at a time. Nothing is ever lost or doubled. @return what it could still have moved */
    static int move(Container from, Container to) {
        int left = MOVES;
        int[] slots = from instanceof WorldlyContainer sided ? sided.getSlotsForFace(Direction.DOWN)
                : IntStream.range(0, from.getContainerSize()).toArray();
        for (int slot : slots) {
            ItemStack stack = from.getItem(slot);
            if (stack.isEmpty() || !from.canTakeItem(to, slot, stack)
                    || from instanceof WorldlyContainer sided && !sided.canTakeItemThroughFace(slot, stack, Direction.DOWN)) {
                continue;
            }
            int wants = Math.min(left, stack.getCount());
            ItemStack taken = from.removeItem(slot, wants);
            int all = taken.getCount();
            ItemStack rest = HopperBlockEntity.addItem(from, to, taken, Direction.UP);
            left -= all - rest.getCount();
            if (!rest.isEmpty()) {
                ItemStack still = from.getItem(slot);
                if (still.isEmpty()) {
                    from.setItem(slot, rest);
                } else {
                    still.grow(rest.getCount());
                }
            }
            from.setChanged();
            if (left <= 0) {
                break;
            }
        }
        return left;
    }

    // Saved.

    private static final String NEXT = "next";
    private static final String SPOT = "spot";
    private static final String GOODS = "goods";
    private static final String RESTED = "rested";
    private static final String ALLOWED = "allowed";
    private static final String STONES = "stones";

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        next = input.read(NEXT, BlockPos.CODEC).orElse(null);
        spot = input.read(SPOT, BlockPos.CODEC).orElse(null);
        goods = Goods.byNumber(input.getIntOr(GOODS, 0));
        rested = input.getIntOr(RESTED, 0);
        allowed = new LongOpenHashSet(input.read(ALLOWED, com.mojang.serialization.Codec.LONG.listOf()).orElse(List.of()));
        stones = new LongOpenHashSet(input.read(STONES, com.mojang.serialization.Codec.LONG.listOf()).orElse(List.of()));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable(NEXT, BlockPos.CODEC, next);
        output.storeNullable(SPOT, BlockPos.CODEC, spot);
        output.putInt(GOODS, goods.ordinal());
        output.putInt(RESTED, rested);
        output.store(ALLOWED, com.mojang.serialization.Codec.LONG.listOf(), List.copyOf(allowed));
        output.store(STONES, com.mojang.serialization.Codec.LONG.listOf(), List.copyOf(stones));
    }
    //?} else {
    /*private void read(CompoundTag tag) {
        next = tag.contains(NEXT) ? BlockPos.of(za.co.neroland.nerotrees.compat.Tags.large(tag, NEXT, 0)) : null;
        spot = tag.contains(SPOT) ? BlockPos.of(za.co.neroland.nerotrees.compat.Tags.large(tag, SPOT, 0)) : null;
        goods = Goods.byNumber(za.co.neroland.nerotrees.compat.Tags.number(tag, GOODS, 0));
        rested = za.co.neroland.nerotrees.compat.Tags.number(tag, RESTED, 0);
        allowed = new LongOpenHashSet(za.co.neroland.nerotrees.compat.Tags.longs(tag, ALLOWED));
        stones = new LongOpenHashSet(za.co.neroland.nerotrees.compat.Tags.longs(tag, STONES));
    }

    private void write(CompoundTag tag) {
        if (next != null) {
            tag.putLong(NEXT, next.asLong());
        }
        if (spot != null) {
            tag.putLong(SPOT, spot.asLong());
        }
        tag.putInt(GOODS, goods.ordinal());
        tag.putInt(RESTED, rested);
        tag.putLongArray(ALLOWED, allowed.toLongArray());
        tag.putLongArray(STONES, stones.toLongArray());
    }
    *///?}

    //? if <1.21.6 && >=1.20.5 {
    /*@Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        read(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(tag);
    }
    *///?} else if <1.20.5 {
    /*@Override
    public void load(CompoundTag tag) {
        super.load(tag);
        read(tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        write(tag);
    }
    *///?}
}
