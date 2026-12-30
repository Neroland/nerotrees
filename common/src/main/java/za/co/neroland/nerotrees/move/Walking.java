package za.co.neroland.nerotrees.move;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Dress;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.network.NoticePayload;
import za.co.neroland.nerotrees.network.TreeNetwork;
import za.co.neroland.nerotrees.species.Species;

/** One elder that has been called: it looks for a place and a way, goes there, and plants itself again. */
public final class Walking implements Moves.Running {

    /** Put into {@code TreeData.more} with a number other than 0, a tree stays where it is whoever calls. */
    public static final String STAYS = "stays";
    /** So many blocks a Strider Elm carries. */
    public static final int CARRIES = 256;
    /** The clients get this long to make their picture before the blocks go. */
    static final int GETS_READY = 20;
    private static final int LINGERS = 4;
    private static final Identifier CARRIER = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "strider_elm");
    /** How far from where it is called it may end up. */
    private static final int AROUND = 12;
    private static final int SPOTS = 6;
    /** For less than this it does not get up. */
    private static final int STEP = 5;
    private static final int PLACES = 36;
    private static final int MOST_PLACES = 5000;
    /** Players this near hear why it does not come. */
    private static final int HEARS = 24;

    /** Where it should go, and who wants to know. */
    public static final class Call {
        private final ServerLevel level;
        private final HeartBlockEntity tree;
        private final BlockPos goal;
        private final Predicate<BlockPos> allowed;
        private @Nullable BlockPos spot;
        private @Nullable ServerPlayer ringer;
        private boolean quiet;
        private Consumer<BlockPos> arrives = at -> { };
        private Consumer<Refusal> refuses = why -> { };

        /**
         * @param goal    it comes as near as it can, but not onto it
         * @param allowed whether whoever calls may change blocks at a place that is in a loaded chunk
         */
        public Call(ServerLevel level, HeartBlockEntity tree, BlockPos goal, Predicate<BlockPos> allowed) {
            this.level = level;
            this.tree = tree;
            this.goal = goal.immutable();
            this.allowed = allowed;
        }

        /** If it has room there, it stands exactly here. */
        public Call spot(@Nullable BlockPos at) {
            spot = at;
            return this;
        }

        public Call ringer(ServerPlayer player) {
            ringer = player;
            return this;
        }

        /** Nobody is told when it refuses. */
        public Call quiet(boolean now) {
            quiet = now;
            return this;
        }

        public Call arrives(Consumer<BlockPos> then) {
            arrives = then;
            return this;
        }

        public Call refuses(Consumer<Refusal> then) {
            refuses = then;
            return this;
        }

        /** Calls it. It answers in a moment, or refuses at once. */
        public void go() {
            if (Moves.goes(tree)) {
                return;
            }
            Moves.add(new Walking(this));
        }
    }

    private enum At { ASKED, SPOT, ROUTE, READY, REFUSED, GOES, STANDS }

    private final Call call;
    private final ServerLevel level;
    private final HeartBlockEntity tree;
    private final BlockPos from;
    private At at = At.ASKED;
    private @Nullable Room room;
    private List<int[]> spots = List.of();
    /** The nearest place with room where nothing grows: taken when there is no better one. */
    private @Nullable BlockPos firm;
    /** So many more places it looks at for a better one, so that nobody waits long for an answer. */
    private int patience = 60;
    private int spot;
    private @Nullable BlockPos to;
    private @Nullable Route route;
    private WalkWay way = WalkWay.of(new float[0]);
    private int radius;
    private List<Piece> pieces = List.of();
    private @Nullable Move move;
    private @Nullable MovingTree entity;
    private CompoundTag look = new CompoundTag();
    private int age;
    private int total;
    private double stepped;

    private Walking(Call call) {
        this.call = call;
        this.level = call.level;
        this.tree = call.tree;
        this.from = tree.getBlockPos();
    }

    /** Whether a tree is one that can walk at all. */
    public static boolean walks(HeartBlockEntity tree) {
        Species species = tree.species();
        return species != null && !tree.woken() && species.walks() && tree.data().stage == Stage.ELDER && !tree.lifted();
    }

    /** Whether it carries what is built on it. */
    public static boolean carries(HeartBlockEntity tree) {
        Species species = tree.species();
        return species != null && species.job().equals(CARRIER);
    }

    /** The nearest elder that can walk, but not one that stands there already. */
    public static @Nullable HeartBlockEntity nearest(ServerLevel level, BlockPos pos, int from, int reach) {
        HeartBlockEntity best = null;
        double least = Double.MAX_VALUE;
        for (HeartBlockEntity one : Groves.near(level, pos, reach)) {
            double far = one.getBlockPos().distSqr(pos);
            if (walks(one) && far < least && far >= (double) from * from && far <= (double) reach * reach) {
                best = one;
                least = far;
            }
        }
        return best;
    }

    /** Everything on it that goes along. Null when its blocks are not all loaded. */
    static @Nullable Load load(ServerLevel level, HeartBlockEntity tree) {
        List<Piece> own = Handling.tree(level, tree, tree.getBlockState());
        return own == null ? null : Load.of(level, tree.getBlockPos(), own, carries(tree) ? CARRIES : 0);
    }

    HeartBlockEntity tree() {
        return tree;
    }

    // Before it goes.

    @Override
    public boolean ready() {
        switch (at) {
            case ASKED -> ask();
            case SPOT -> spot();
            case ROUTE -> route();
            default -> { }
        }
        return at == At.REFUSED || at == At.READY && !Moves.written(level, from);
    }

    /** Collects its blocks. @return false when it refuses */
    private boolean gather() {
        if (tree.isRemoved() || !walks(tree)) {
            at = At.REFUSED;
            return false;
        }
        if (!NeroTreesConfig.treesWalk()) {
            return refuse(Refusal.OFF);
        }
        if (Tags.number(tree.data().more, STAYS, 0) != 0) {
            return refuse(Refusal.HELD);
        }
        List<Piece> own = Handling.tree(level, tree, tree.getBlockState());
        if (own == null) {
            return refuse(Refusal.AWAY);
        }
        Load load = Load.of(level, from, own, carries(tree) ? CARRIES : 0);
        if (load.why() != null) {
            return refuse(load.why());
        }
        own.addAll(load.pieces());
        pieces = own;
        return true;
    }

    private void ask() {
        if (!gather()) {
            return;
        }
        radius = 1;
        for (Piece piece : pieces) {
            int y = Cells.y(piece.cell());
            if (y >= 3 && y <= 5 && !piece.load() && piece.state().getBlock() instanceof LivingBlock living
                    && living.wooden()) {
                int far = (int) Math.round(Math.hypot(Cells.x(piece.cell()), Cells.z(piece.cell())));
                // Limbs that hang low are not the trunk.
                radius = Math.max(radius, Math.min(4, far));
            }
        }
        room = new Room(level, from, pieces, radius, call.allowed);
        spots = Spiral.around(radius + 2, AROUND + radius, from.getX() - call.goal.getX(),
                from.getZ() - call.goal.getZ());
        at = At.SPOT;
        if (!call.allowed.test(from)) {
            refuse(Refusal.CLAIMED);
        } else if (call.spot != null && level.isLoaded(call.spot) && room.fits(call.spot)) {
            route(call.spot);
        }
    }

    private void spot() {
        for (int i = 0; i < SPOTS; i++) {
            if (spot >= spots.size() || patience <= 0) {
                if (firm != null) {
                    route(firm);
                    return;
                }
                refuse(room.claimed() ? Refusal.CLAIMED : Refusal.NO_PLACE);
                return;
            }
            int[] next = spots.get(spot++);
            BlockPos place = room.spot(call.goal.getX() + next[0], call.goal.getZ() + next[1], call.goal.getY(), 6);
            if (place == null || near(place)) {
                continue;
            }
            if (room.soft(place)) {
                route(place);
                return;
            }
            if (firm == null) {
                firm = place;
            } else {
                patience--;
            }
        }
    }

    /** Whether it is hardly a step from where it stands. */
    private boolean near(BlockPos place) {
        return Math.max(Math.abs(place.getX() - from.getX()), Math.abs(place.getZ() - from.getZ())) < STEP;
    }

    private void route(BlockPos goal) {
        to = goal;
        int reach = (int) (Math.max(Math.abs(goal.getX() - from.getX()), Math.abs(goal.getZ() - from.getZ())) * 1.3) + 24;
        route = new Route(room, from.getX(), from.getY(), from.getZ(), goal.getX(), goal.getY(), goal.getZ(), reach,
                MOST_PLACES);
        at = At.ROUTE;
    }

    private void route() {
        switch (route.work(PLACES)) {
            case FOUND -> {
                way = WalkWay.through(route.way(), room);
                at = At.READY;
            }
            case NONE -> refuse(room.claimed() ? Refusal.CLAIMED : Refusal.NO_WAY);
            default -> { }
        }
    }

    private boolean refuse(Refusal why) {
        at = At.REFUSED;
        if (!call.quiet) {
            Species species = tree.species();
            NoticePayload notice = new NoticePayload(species == null ? "" : species.nameKey(), why.key());
            for (ServerPlayer player : List.copyOf(level.players())) {
                if (player == call.ringer || player.blockPosition().closerThan(from, HEARS)) {
                    TreeNetwork.send(player, notice);
                }
            }
        }
        call.refuses.accept(why);
        return false;
    }

    // On its way.

    @Override
    public boolean begin() {
        if (at != At.READY || !gather()) {
            return false;
        }
        total = Gait.total(way.length());
        look = tree.data().look();
        entity = new MovingTree(level, Vec3.atBottomCenterOf(from));
        entity.tell(told());
        level.addFreshEntity(entity);
        level.playSound(null, from, SoundEvents.CREAKING_TWITCH, SoundSource.BLOCKS, 2, 0.5F);
        at = At.GOES;
        return true;
    }

    private CompoundTag told() {
        CompoundTag out = new CompoundTag();
        out.putLong("from", from.asLong());
        out.put("look", look);
        out.putInt("walks", 1);
        out.putInt("carries", carries(tree) ? 1 : 0);
        out.putInt("begins", GETS_READY);
        float[] points = way.points();
        int[] bits = new int[points.length];
        for (int i = 0; i < bits.length; i++) {
            bits[i] = Float.floatToIntBits(points[i]);
        }
        out.putIntArray("way", bits);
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
        if (at == At.STANDS) {
            if (age < total + LINGERS) {
                return true;
            }
            now.discard();
            entity = null;
            return false;
        }
        if (age < GETS_READY) {
            return true;
        }
        if (age == GETS_READY && !lift(now)) {
            now.discard();
            entity = null;
            return false;
        }
        int t = age - GETS_READY;
        double gone = Gait.gone(t, way.length());
        double[] place = way.at(gone);
        now.setPos(place[0] + 0.5, place[1] + Gait.high(t, way.length()), place[2] + 0.5);
        Solid solid = now.solid();
        if (solid != null) {
            solid.step(t, box -> level.getEntities(now, box, one -> !(one instanceof ServerPlayer)));
        }
        if (t < total) {
            goes(now, t, gone, place);
            return true;
        }
        land(to);
        total = age;
        at = At.STANDS;
        return true;
    }

    private void goes(MovingTree now, int t, double gone, double[] place) {
        Vec3 middle = new Vec3(place[0] + 0.5, place[1], place[2] + 0.5);
        Bystanders.push(level, middle, radius + 1.8);
        if (gone - stepped > 1.95 || t == 1) {
            stepped = gone;
            level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.RAVAGER_STEP, SoundSource.BLOCKS, 1.6F, 0.55F);
            level.playSound(null, middle.x, middle.y + 6, middle.z, SoundEvents.CREAKING_STEP, SoundSource.BLOCKS, 1, 0.5F);
            BlockState ground = level.getBlockState(BlockPos.containing(middle).below());
            if (!ground.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), middle.x, middle.y + 0.2, middle.z,
                        t == 1 ? 60 : 16, radius + 1, 0.1, radius + 1, 0.1);
            }
        }
        if (t % 20 == 0 && (!level.isLoaded(BlockPos.containing(middle)) || !loaded(to))) {
            finish();
        }
    }

    private boolean loaded(BlockPos heart) {
        return Handling.loaded(level, heart, pieces);
    }

    /** Pulls up its roots. From here on the journal has the tree. */
    private boolean lift(MovingTree now) {
        if (!loaded(from) || !loaded(to) || !gather()) {
            return false;
        }
        Vec3 middle = Vec3.atBottomCenterOf(from);
        List<LivingEntity> on = Bystanders.on(level, from, pieces);
        CompoundTag saved = tree.save();
        Solid solid = solid();
        tree.lift();
        Journal journal = Journal.of(level.getServer());
        Move next = new Move(journal.nextId(), true, Move.name(level), from, to, saved, pieces);
        next.live = true;
        journal.add(next);
        journal.saveNow(level.getServer());
        move = next;
        List<BlockPos> changed = Handling.sweep(level, from, pieces, pos -> true, null);
        Handling.heal(level, from, saved, changed);
        Handling.settle(level, changed);
        room.left();
        Moves.watch(level, next);
        now.solid(solid);
        for (LivingEntity one : on) {
            if (carries(tree)) {
                now.seat(one, middle);
            } else {
                Bystanders.setDown(level, one, middle);
            }
        }
        // Once more: something may have been put on it, and now there are riders.
        now.tell(told());
        return true;
    }

    private @Nullable Solid solid() {
        Dress dress = tree.standing();
        Plan plan = tree.plan();
        if (dress == null || plan == null) {
            return null;
        }
        int[] own = pieces.stream().filter(piece -> !piece.load()).mapToInt(Piece::cell).sorted().toArray();
        IntOpenHashSet wood = Legs.wood(plan, own);
        for (Piece piece : pieces) {
            if (piece.load() && piece.state().canOcclude()) {
                wood.add(piece.cell());
            }
        }
        return new Solid(Legs.of(plan, own, Grower.hip(dress.body(), tree.data().shown)), wood, way);
    }

    /** Plants it at {@code goal}, or as near as it can. */
    private void land(BlockPos goal) {
        Move done = move;
        if (done == null || done.phase == Phase.DONE) {
            return;
        }
        BlockPos place = room.fits(goal) ? goal : null;
        for (int[] beside : place == null ? Spiral.around(1, AROUND, 0, 0) : List.<int[]>of()) {
            place = room.spot(goal.getX() + beside[0], goal.getZ() + beside[1], goal.getY(), 4);
            if (place != null) {
                break;
            }
        }
        if (place == null) {
            place = loaded(from) && room.fits(from) ? from : goal;
        }
        done.to = place;
        Journal journal = Journal.of(level.getServer());
        journal.phase(done, Phase.DONE);
        journal.saveNow(level.getServer());
        Handling.settle(level, Handling.plant(level, done, pos -> true));
        done.live = false;
        Moves.watch(level, done);
        MovingTree now = entity;
        if (now != null) {
            now.setDown(Vec3.atBottomCenterOf(place));
        }
        Bystanders.free(level, place, radius + 3);
        HeartBlockEntity heart = Groves.heartAt(level, place);
        if (heart != null) {
            heart.note(Diary.Event.WALK, "");
        }
        level.playSound(null, place, SoundEvents.RAVAGER_STEP, SoundSource.BLOCKS, 2, 0.4F);
        call.arrives.accept(place);
    }

    @Override
    public void finish() {
        Move now = move;
        if (now != null && now.phase != Phase.DONE) {
            if (loaded(to)) {
                land(to);
            } else if (loaded(from)) {
                land(from);
            } else {
                // Both ends have gone. The journal puts it back when its old place is loaded again.
                now.live = false;
                now.open = null;
            }
        }
        if (entity != null) {
            entity.ejectPassengers();
            entity.discard();
            entity = null;
        }
        at = At.REFUSED;
    }

}
