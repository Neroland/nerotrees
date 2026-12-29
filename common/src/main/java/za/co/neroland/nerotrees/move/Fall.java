package za.co.neroland.nerotrees.move;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.BiFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.Placing;
import za.co.neroland.nerotrees.heart.TreeData;

/** One tree that falls. Its drops are worked out while it does, a few blocks a tick, and lie along the trunk at the end. */
final class Fall implements Moves.Running {

    /** The clients get this long to make their picture before the blocks go. */
    static final int GETS_READY = 4;
    private static final int LOOTS = 48;
    /** What lies this close together on the ground is one heap. */
    private static final double HEAP = 3;

    private final ServerLevel level;
    private final BlockPos heart;
    private final HeartBlockEntity standing;
    private final CompoundTag tree;
    private final CompoundTag look;
    private final int way;
    private final double lands;
    private final double hinge;
    private final int height;
    private final int ticks;
    private final boolean drops;
    private final ItemStack tool;
    private @Nullable ServerPlayer player;
    private List<Piece> pieces;
    private @Nullable Move move;
    private @Nullable MovingTree entity;
    private int age;
    private int looted;
    private boolean swept;
    private final Map<Integer, List<ItemStack>> heaps = new TreeMap<>();

    private Fall(ServerLevel level, HeartBlockEntity heart, List<Piece> pieces, int way, double lands, double hinge,
            int height, ServerPlayer player, ItemStack tool) {
        this.level = level;
        this.heart = foot(heart);
        this.standing = heart;
        TreeData data = heart.data();
        if (data.woken != null) {
            data = TreeData.load(data.save());
            data.woken = Objects.requireNonNull(data.woken).fromFoot();
        }
        this.tree = data.save();
        this.look = data.whole();
        this.pieces = pieces;
        this.way = way;
        this.lands = lands;
        this.hinge = hinge;
        this.height = height;
        this.ticks = FallRules.ticks(height);
        this.drops = !player.getAbilities().instabuild;
        this.player = player;
        this.tool = tool;
    }

    /** What a falling tree turns around: its Heart, or the lowest log of a woken one, whose Heart is in the ground. */
    static BlockPos foot(HeartBlockEntity tree) {
        return tree.woken() ? tree.getBlockPos().above() : tree.getBlockPos();
    }

    /** Null when there is no way it could fall. */
    static @Nullable Fall of(ServerLevel level, HeartBlockEntity tree, List<Piece> pieces, ServerPlayer player,
            ItemStack tool) {
        BlockPos heart = foot(tree);
        int height = 1;
        int wide = 0;
        for (Piece piece : pieces) {
            int y = Cells.y(piece.cell());
            boolean wood = !piece.load() && LivingBlock.woody(piece.state());
            height = wood ? Math.max(height, y + 1) : height;
            if (wood && y == 1) {
                wide = Math.max(wide, Math.max(Math.abs(Cells.x(piece.cell())), Math.abs(Cells.z(piece.cell()))));
            }
        }
        double hinge = wide + 0.5;
        double[] degrees = new double[FallRules.WAYS];
        for (int way = 0; way < degrees.length; way++) {
            degrees[way] = lands(level, heart, way, hinge, height, player);
        }
        int wanted = FallRules.way(heart.getX() + 0.5 - player.getX(), heart.getZ() + 0.5 - player.getZ());
        int way = FallRules.pick(wanted, degrees);
        return way < 0 ? null : new Fall(level, tree, pieces, way, degrees[way], hinge, height, player, tool);
    }

    private static double lands(ServerLevel level, BlockPos heart, int way, double hinge, int height,
            ServerPlayer player) {
        double[] floors = new double[height];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < height; i++) {
            double far = hinge + i + 1;
            int top = (int) Math.sqrt((double) height * height - i * i);
            floors[i] = -8;
            for (int side = -1; side <= 1; side++) {
                int x = (int) Math.floor(heart.getX() + 0.5 + FallRules.x(way) * far - FallRules.z(way) * side);
                int z = (int) Math.floor(heart.getZ() + 0.5 + FallRules.z(way) * far + FallRules.x(way) * side);
                if (!level.isLoaded(pos.set(x, heart.getY(), z))
                        || ClaimChecks.active() && !ClaimChecks.mayInteract(player, level, pos.immutable())) {
                    return 0;
                }
                for (int y = top; y > floors[i]; y--) {
                    BlockState state = level.getBlockState(pos.set(x, heart.getY() + y - 1, z));
                    if (Handling.solid(level, pos, state) && !state.is(BlockTags.LEAVES)
                            && !(state.getBlock() instanceof LivingBlock)
                            || !state.getFluidState().isEmpty() && !Placing.free(state)) {
                        floors[i] = y;
                        break;
                    }
                }
            }
        }
        return FallRules.lands(floors, height);
    }

    /** From here on the journal has the tree, before the player's cut can be saved without the rest of the fall. */
    void write() {
        Journal journal = Journal.of(level.getServer());
        Move old = move;
        Move next = new Move(old == null ? journal.nextId() : old.id, false, Move.name(level), heart, heart, tree, pieces);
        next.live = true;
        journal.add(next);
        journal.saveNow(level.getServer());
        move = next;
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public boolean begin() {
        entity = new MovingTree(level, Vec3.atBottomCenterOf(heart));
        entity.tell(told());
        level.addFreshEntity(entity);
        level.playSound(null, heart, SoundEvents.CREAKING_TWITCH, SoundSource.BLOCKS, 1.4F, 0.6F);
        return true;
    }

    private CompoundTag told() {
        CompoundTag out = new CompoundTag();
        out.putLong("from", heart.asLong());
        out.put("look", look);
        out.putInt("way", way);
        out.putFloat("lands", (float) lands);
        out.putFloat("hinge", (float) hinge);
        out.putInt("ticks", ticks);
        out.putInt("begins", GETS_READY);
        Told.pieces(level, out, pieces);
        return out;
    }

    @Override
    public boolean tick() {
        age++;
        MovingTree now = entity;
        if (now == null || now.isRemoved()) {
            finish();
            return false;
        }
        now.age(age);
        if (age == GETS_READY) {
            sweep();
            if (!swept) {
                now.discard();
                entity = null;
                return false;
            }
        }
        if (age > GETS_READY) {
            loot(LOOTS);
        }
        int t = age - GETS_READY;
        if (t == ticks) {
            lands();
        }
        if (t < ticks + FallRules.LIES) {
            return true;
        }
        finish();
        return false;
    }

    /** The blocks go. */
    private void sweep() {
        if (!Handling.loaded(level, heart, pieces)) {
            // Its part of the world has gone. It stands there when it comes back, or loses its leaves without its Heart.
            if (pieces.stream().noneMatch(piece -> piece.cell() == Cells.at(0, 0, 0))) {
                Groves.wither(level, standing);
            }
            Move page = move;
            if (page != null) {
                Journal.of(level.getServer()).remove(page);
                move = null;
            }
            return;
        }
        BlockPos at = heart;
        if (pieces.removeIf(piece -> !Handling.is(level.getBlockState(Move.at(at, piece.cell())), piece.state()))
                || move == null) {
            write();
        }
        swept = true;
        List<BlockPos> changed = Handling.sweep(level, heart, pieces, pos -> true, null);
        Handling.heal(level, heart, tree, changed);
        Handling.settle(level, changed);
        Moves.watch(level, Objects.requireNonNull(move));
        ServerPlayer who = player;
        if (drops && who != null && !tool.isEmpty() && !who.hasDisconnected()
                && who.getMainHandItem().is(tool.getItem()) && who.getMainHandItem().isDamageableItem()) {
            // Every log wears the axe, as if it had been cut by itself.
            int logs = (int) pieces.stream().filter(piece -> !piece.load() && LivingBlock.woody(piece.state())).count();
            who.getMainHandItem().hurtAndBreak(logs, who, EquipmentSlot.MAINHAND);
        }
    }

    private void loot(int most) {
        for (int i = 0; i < most && looted < pieces.size(); i++) {
            Piece piece = pieces.get(looted++);
            if (!drops && piece.more() == null) {
                continue;
            }
            double along = Math.max(0, Cells.y(piece.cell()))
                    + Math.max(0, FallRules.x(way) * Cells.x(piece.cell()) + FallRules.z(way) * Cells.z(piece.cell())) * 0.3;
            ServerPlayer who = player != null && !player.hasDisconnected() ? player : null;
            for (ItemStack stack : Falling.loot(level, heart, piece, who, tool)) {
                Falling.add(heaps.computeIfAbsent((int) (along / HEAP), key -> new ArrayList<>()), stack);
            }
        }
        if (looted >= pieces.size()) {
            player = null;
        }
    }

    /** The place on the ground {@code along} blocks up the trunk. */
    private Vec3 lies(double along) {
        double angle = Math.toRadians(lands);
        double far = hinge + Math.sin(angle) * along;
        return new Vec3(heart.getX() + 0.5 + FallRules.x(way) * far, heart.getY() + Math.cos(angle) * along + 0.6,
                heart.getZ() + 0.5 + FallRules.z(way) * far);
    }

    private void lands() {
        Vec3 middle = lies(height * 0.6);
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.GENERIC_BIG_FALL, SoundSource.BLOCKS, 2, 0.5F);
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.MACE_SMASH_GROUND, SoundSource.BLOCKS, 0.8F, 0.6F);
        BlockState leaf = null;
        BlockState wood = null;
        for (Piece piece : pieces) {
            if (!piece.load()) {
                if (LivingBlock.woody(piece.state())) {
                    wood = wood == null ? piece.state() : wood;
                } else {
                    leaf = leaf == null ? piece.state() : leaf;
                }
            }
        }
        List<LivingEntity> hit = new ArrayList<>();
        BiFunction<Vec3, Double, AABB> around = (at, wide) -> new AABB(at.x - wide, at.y - 1.6, at.z - wide, at.x + wide,
                at.y + 1.6, at.z + wide);
        for (double along = 1; along < height; along += 1.5) {
            Vec3 at = lies(along);
            for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, around.apply(at, 1.6))) {
                if (!hit.contains(one) && !one.isSpectator()) {
                    hit.add(one);
                }
            }
            level.sendParticles(ParticleTypes.POOF, at.x, at.y - 0.4, at.z, 3, 0.8, 0.1, 0.8, 0.03);
            if (leaf != null && along > height * 0.35) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, leaf), at.x, at.y, at.z, 24, 1.8, 0.8, 1.8,
                        0.12);
            } else if (wood != null) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, wood), at.x, at.y, at.z, 8, 0.6, 0.3, 0.6,
                        0.08);
            }
        }
        for (LivingEntity one : hit) {
            // To the side it already is on, never along the trunk.
            double side = (one.getX() - heart.getX() - 0.5) * -FallRules.z(way)
                    + (one.getZ() - heart.getZ() - 0.5) * FallRules.x(way) >= 0 ? 0.5 : -0.5;
            Bystanders.shove(one, -FallRules.z(way) * side, 0.25, FallRules.x(way) * side);
            if (NeroTreesConfig.fallingTreeDamage() > 0) {
                one.hurtServer(level, level.damageSources().generic(), NeroTreesConfig.fallingTreeDamage());
            }
        }
    }

    @Override
    public void finish() {
        if (entity != null) {
            entity.discard();
            entity = null;
        }
        if (!swept) {
            sweep();
        }
        Move done = move;
        if (done == null || done.phase == Phase.DONE) {
            return;
        }
        done.live = false;
        loot(Integer.MAX_VALUE);
        if (!level.isLoaded(heart)) {
            // Its part of the world has gone meanwhile. The journal lets it lie there when it comes back.
            done.open = null;
            return;
        }
        for (Map.Entry<Integer, List<ItemStack>> heap : heaps.entrySet()) {
            Vec3 at = lies((heap.getKey() + 0.5) * HEAP);
            Vec3 place = level.isLoaded(BlockPos.containing(at)) ? at : Vec3.atCenterOf(heart);
            heap.getValue().forEach(stack -> Falling.spawn(level, place.x, place.y, place.z, stack, done));
        }
        heaps.clear();
        // The disk goes on saying that it falls, until the drops are saved as well.
        done.unsaved = done.phase;
        Journal.of(level.getServer()).phase(done, Phase.DONE);
        if (done.open == null || done.open.isEmpty()) {
            Moves.watch(level, done);
        }
    }
}
