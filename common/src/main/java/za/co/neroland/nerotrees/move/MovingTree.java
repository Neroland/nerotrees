package za.co.neroland.nerotrees.move;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
//? if >=26.4 {
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.PositionPath;
//?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.network.MovePayload;
import za.co.neroland.nerotrees.network.TreeNetwork;
import za.co.neroland.nerotrees.registry.content.MoveContent;

/**
 * Stands for a tree while it falls or walks. The server moves it and knows its blocks; a client is told once what it
 * looks like and does the rest by itself. It is never saved: the journal has the tree.
 */
public class MovingTree extends Entity {

    private static final EntityDataAccessor<Integer> AGE =
            SynchedEntityData.defineId(MovingTree.class, EntityDataSerializers.INT);
    private static final int TELLS_EVERY = 20;
    /** How far below the floor under them somebody sits who rides on it. */
    private static final double SITS = 0.45;

    /** What a client does with it. */
    public interface Watcher {
        void tick(MovingTree tree);
    }

    private static volatile Watcher watcher = tree -> { };

    private final Map<Integer, Vec3> seats = new HashMap<>();
    private final Set<ServerPlayer> seenBy = new HashSet<>();
    private @Nullable CompoundTag told;
    private boolean coupled;
    /** Client: its own clock, which never jumps while it is only a little off. */
    private double clock = -1;
    private double before;
    private @Nullable Vec3 off;
    private @Nullable Solid solid;
    /** Client: it goes by its own clock, and nobody else moves it. */
    private boolean follows;

    public MovingTree(EntityType<? extends MovingTree> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    MovingTree(ServerLevel level, Vec3 at) {
        this(MoveContent.MOVING_TREE.get(), level);
        coupled = true;
        setPos(at.x, at.y, at.z);
    }

    /** During client init. */
    public static void watch(Watcher next) {
        watcher = next;
    }

    // Server.

    /** Tells everybody who sees it, and everybody who will. */
    void tell(CompoundTag tree) {
        told = tree;
        seenBy.forEach(this::tell);
    }

    private void tell(ServerPlayer player) {
        if (told != null) {
            CompoundTag now = told.copy();
            now.putInt("age", age());
            ListTag riders = new ListTag();
            seats.forEach((id, at) -> {
                CompoundTag one = new CompoundTag();
                one.putInt("id", id);
                one.putFloat("x", (float) at.x);
                one.putFloat("y", (float) at.y);
                one.putFloat("z", (float) at.z);
                riders.add(one);
            });
            now.put("riders", riders);
            TreeNetwork.send(player, new MovePayload(getId(), now));
        }
    }

    void age(int age) {
        if (age % TELLS_EVERY == 0) {
            entityData.set(AGE, age);
        }
        exactly = age;
    }

    private int exactly;

    int age() {
        return exactly;
    }

    /** Lets somebody ride at a place on it, as they stand there now. */
    void seat(LivingEntity who, Vec3 heart) {
        Vec3 at = who.position().subtract(heart);
        seats.put(who.getId(), at);
        if (!who.startRiding(this, true, false)) {
            seats.remove(who.getId());
        }
    }

    Map<Integer, Vec3> seats() {
        return seats;
    }

    /** Puts everybody down where they stood on it, when it stands at {@code heart} again. */
    void setDown(Vec3 heart) {
        for (Entity rider : Set.copyOf(getPassengers())) {
            Vec3 seat = seats.get(rider.getId());
            off = seat == null ? null : heart.add(seat).add(0, 0.05, 0);
            rider.stopRiding();
            if (off != null) {
                rider.teleportTo(off.x, off.y, off.z);
            }
            off = null;
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        seenBy.add(player);
        tell(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        seenBy.remove(player);
    }

    // Client.

    /** A client has been told what it is. */
    public void started(int age, Map<Integer, Vec3> riders) {
        follows = true;
        if (clock < 0 || Math.abs(clock - age) > 10) {
            clock = age;
            before = age;
        }
        seats.clear();
        seats.putAll(riders);
    }

    /** How old it is right now, in ticks; below 0 when nobody has told yet. */
    public double clock(float partial) {
        return clock < 0 ? -1 : before + (clock - before) * partial;
    }

    //? if >=26.4 {
    /** A client that knows the way does not wait to be told where it is. */
    @Override
    protected InterpolationHandler createInterpolationHandler() {
        return new InterpolationHandler.NoOpInterpolationHandler() {
            @Override
            public boolean interpolateTo(@Nullable PositionPath position, float yRot, float xRot, boolean turns) {
                return level().isClientSide() && clock >= 0;
            }
        };
    }
    //?}

    /** A client puts it where it is by its clock. */
    public void goesTo(Vec3 at) {
        follows = false;
        setPos(at.x, at.y, at.z);
        follows = true;
    }

    // Both.

    /** What of it nobody gets through; only on its way. */
    public @Nullable Solid solid() {
        return solid;
    }

    public void solid(@Nullable Solid now) {
        solid = now;
        if (now != null && !isRemoved()) {
            Solid.add(this);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        Solid.drop(this);
    }

    /** What the server says about its place now and then is a little late, and would make it jump. */
    @Override
    public void setPos(double x, double y, double z) {
        if (!follows) {
            super.setPos(x, y, z);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (clock >= 0) {
                before = clock;
                clock += 1;
            }
            watcher.tick(this);
        } else if (!coupled) {
            // It came out of a save because somebody rode on it. The tree itself is in the journal.
            ejectPassengers();
            discard();
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (AGE.equals(key) && level().isClientSide() && clock >= 0) {
            double wrong = entityData.get(AGE) - clock;
            clock += Math.abs(wrong) > 10 ? wrong : wrong * 0.1;
        }
    }

    //? if >=1.20.5 {
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(AGE, 0);
    }
    //?} else {
    /*@Override
    protected void defineSynchedData() {
        entityData.define(AGE, 0);
    }
    *///?}

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return seats.containsKey(passenger.getId()) || level().isClientSide();
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        Vec3 seat = seats.get(passenger.getId());
        if (seat == null) {
            super.positionRider(passenger, move);
        } else {
            move.accept(passenger, getX() + seat.x, getY() + seat.y - SITS, getZ() + seat.z);
        }
    }

    /** Down to the ground beside it. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (off != null) {
            return off;
        }
        Vec3 down = level() instanceof ServerLevel server ? Bystanders.ground(server, passenger, position()) : null;
        return down == null ? super.getDismountLocationForPassenger(passenger) : down;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    /** Only with an animal on it, which would be lost otherwise. */
    @Override
    public boolean shouldBeSaved() {
        return super.shouldBeSaved() && getPassengers().stream().anyMatch(rider -> !(rider instanceof Player));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 192 * 192;
    }

    //? if >=1.21.6 {
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
    //?} else {
    /*@Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
    *///?}
}
