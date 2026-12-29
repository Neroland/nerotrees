package za.co.neroland.nerotrees.heart;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Shape;
import za.co.neroland.nerotrees.grow.Site;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.item.SeedTraits;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * The Heart of a living tree. {@link #data()} is what the tree is; what its blocks look like right now can be a little
 * behind, and is kept beside it. {@link Groves} lets it think and gives it its share of the work.
 */
public class HeartBlockEntity extends BlockEntity {

    /** The species of a tree whose species nobody knows any more. */
    public static final Identifier UNKNOWN = TreeData.UNKNOWN;

    private static final String TREE = "tree";
    private static final String STANDS = "stands";
    private static final float DAY = 24_000;
    /** A tree that nobody hurt still looks over all its blocks this often. */
    private static final int LOOKS_OVER = 12_000;
    /** So long after a cut it starts to mend it, once it has healed. */
    private static final int MENDS_AFTER = 600;
    /** How far its leaves may reach over the end of its trunk. */
    private static final int HIGHEST_CROWN = 16;
    /** A plan nobody asked for in this time is forgotten; it can always be made again. */
    private static final int KEEPS_PLAN = 1_200;
    /** Water lasts two days, and wounds heal in one. */
    private static final float DRINKS = 50;
    private static final float HEALS = 100;

    /** Every Heart a client has loaded; it looks through them for the nearest. Only used by the client's own thread. */
    private static final Set<HeartBlockEntity> SEEN = Collections.newSetFromMap(new IdentityHashMap<>());

    private TreeData data = new TreeData(UNKNOWN, 0);
    /** How the tree looks in the world, as {@link TreeData#look()} gives it; null while that is what {@link #data} says. */
    private @Nullable CompoundTag stands;
    private @Nullable Dress dress;
    private @Nullable Dress standing;
    private @Nullable SpeciesCatalog dressedBy;
    private @Nullable Plan plan;
    private long planUsed;
    private @Nullable GrowthPass pass;
    boolean queued;
    private boolean lifted;
    private boolean cut;
    private long nextLook;
    private long saved;
    private long waterLooked;
    private boolean waterNear;

    public HeartBlockEntity(BlockPos pos, BlockState state) {
        super(SpeciesContent.HEART.get(), pos, state);
        Identifier species = SpeciesContent.speciesOf(state.getBlock());
        if (species != null) {
            data = new TreeData(species, 0);
        }
    }

    /** Client only. Hearts of a world the client has left may still be in it, and may be taken out. */
    public static Set<HeartBlockEntity> seen() {
        return SEEN;
    }

    // What it is.

    /** Everything about the tree. After changing something here that is saved, call {@link #changed()}. */
    public TreeData data() {
        return data;
    }

    public @Nullable Species species() {
        return level == null ? null : SpeciesCatalog.of(level).get(data.species);
    }

    /** The body and blocks the tree is growing into. Null when its species is unknown. */
    public @Nullable Dress dress() {
        fit();
        return dress;
    }

    /** The body and blocks that stand in the world. */
    public @Nullable Dress standing() {
        fit();
        return standing;
    }

    private void fit() {
        if (level == null) {
            return;
        }
        SpeciesCatalog catalog = SpeciesCatalog.of(level);
        if (dressedBy != catalog) {
            dressedBy = catalog;
            dress = Dress.of(data, catalog);
            standing = stands == null ? dress : Dress.of(TreeData.load(stands), catalog);
            plan = null;
        }
    }

    /** Whether it was an ordinary tree before Heartsap woke it. It never grows, and its blocks are not ours. */
    public boolean woken() {
        return data.woken != null;
    }

    /** Every block of the tree as it stands in the world. Made when somebody asks, and forgotten again after a while. */
    public @Nullable Plan plan() {
        Dress now = standing();
        if (now == null || level == null) {
            return null;
        }
        planUsed = level.getGameTime();
        if (plan == null) {
            plan = now.plan(data.shown);
        }
        return plan;
    }

    public int cellOf(BlockPos pos) {
        return Cells.at(pos.getX() - worldPosition.getX(), pos.getY() - worldPosition.getY(),
                pos.getZ() - worldPosition.getZ());
    }

    public BlockPos posOf(int cell) {
        return worldPosition.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
    }

    /** Whether the tree has a block at {@code pos}, going by its plan. */
    public boolean has(BlockPos pos) {
        int dx = Math.abs(pos.getX() - worldPosition.getX());
        int dz = Math.abs(pos.getZ() - worldPosition.getZ());
        int dy = pos.getY() - worldPosition.getY();
        if (dx > 2 * Shape.WIDEST || dz > 2 * Shape.WIDEST || dy > 100 || dy < -40) {
            return false;
        }
        Plan now = plan();
        return now != null && now.has(cellOf(pos));
    }

    /** What a seed of this tree inherits. */
    public SeedTraits traits() {
        boolean cross = !data.leaves.equals(data.species) || !data.gift.equals(data.species);
        boolean same = data.shown == 0 && Tags.number(data.more, "same", 0) != 0;
        return new SeedTraits(same ? Optional.of(data.seed) : Optional.empty(),
                cross ? Optional.of(data.leaves) : Optional.empty(),
                cross ? Optional.of(data.gift) : Optional.empty());
    }

    // What happens to it. All of it on the server.

    /** Marks it to be saved. */
    public void changed() {
        if (level instanceof ServerLevel server) {
            server.blockEntityChanged(worldPosition);
            saved = server.getGameTime();
        }
    }

    /** Something in {@link TreeData#look()} is different now. */
    public void tellClients() {
        if (level instanceof ServerLevel server && !isRemoved()) {
            server.getChunkSource().blockChanged(worldPosition);
        }
    }

    /** Somebody planted the seed. Nobody remembers who. */
    public void planted(SeedTraits traits) {
        if (level instanceof ServerLevel server) {
            data.seed = traits.seed().orElseGet(() -> server.getRandom().nextLong());
            data.more.putInt("same", traits.seed().isPresent() ? 1 : 0);
            data.leaves = traits.leaves().orElse(data.species);
            data.gift = traits.gift().orElse(data.species);
            stands = null;
            dressedBy = null;
            note(Diary.Event.PLANTED, "");
        }
    }

    /**
     * Makes this Heart the Heart of {@code tree}. {@code tree.shown} has to say how much of it stands in the world.
     */
    public void take(TreeData tree) {
        data = tree;
        stands = null;
        pass = null;
        cut = false;
        dressedBy = null;
        if (level instanceof ServerLevel) {
            changed();
            tellClients();
        }
    }

    /** Everything about the tree, ready to be put somewhere else. */
    public CompoundTag save() {
        return data.save();
    }

    /** Writes into the diary. @param detail the id of a block or species, or empty; never a player or a place */
    public void note(Diary.Event event, String detail) {
        data.diary.add(event, data.day(), detail);
        changed();
    }

    /** Hurts it by {@code amount} out of 100. From 5 on it is wounded and does not grow until it has healed. */
    public void hurt(float amount, Diary.Event why) {
        data.hurt = Math.min(100, data.hurt + amount);
        note(why, "");
        feel();
        show(FEELS_HURT);
        Groves.tell("hurt", listener -> listener.hurt(this, why));
    }

    /** Binds its wounds. */
    public void heal(float amount) {
        if (data.hurt > 0) {
            data.hurt = Math.max(0, data.hurt - amount);
            if (data.hurt == 0) {
                note(Diary.Event.HEALED, "");
            }
            feel();
        }
    }

    /** Lets it drink {@code amount} out of 100. False when it is full. */
    public boolean water(float amount) {
        if (data.water > 95) {
            return false;
        }
        data.water = Math.min(100, data.water + amount);
        note(Diary.Event.WATERED, "");
        feel();
        show(FEELS_JOY);
        return true;
    }

    /** Makes it older by up to {@code days}, never into its next stage. False when that did nothing. */
    public boolean feed(float days) {
        float fed = Growth.fed(data.age, days, data.stage);
        if (fed <= data.age) {
            return false;
        }
        data.age = fed;
        data.growth = Math.max(data.growth, Growth.at(data.age, data.stage));
        note(Diary.Event.FED, "");
        show(FEELS_JOY);
        grow();
        return true;
    }

    /** Grafts a branch of another species on it. False when it has all it can bear, or is too young. */
    public boolean addGraft(Identifier species) {
        if (woken() || data.grafts.size() >= Body.MOST_GRAFTS || data.stage.ordinal() < Stage.SAPLING.ordinal()
                || level == null || SpeciesCatalog.of(level).get(species) == null) {
            return false;
        }
        data.grafts.add(species);
        note(Diary.Event.GRAFT, species.toString());
        bodyChanged();
        return true;
    }

    /** Gives it the leaves of one species and the gift of another. */
    public void setCross(Identifier leaves, Identifier gift) {
        if (woken()) {
            return;
        }
        data.leaves = leaves;
        data.gift = gift;
        bodyChanged();
    }

    /** Makes it another species, keeping its age and memory. The Heart is another block afterwards: returns that one. */
    public HeartBlockEntity setSpecies(Identifier species) {
        if (!(level instanceof ServerLevel server) || woken() || species.equals(data.species)) {
            return this;
        }
        rememberLook();
        TreeData mine = data;
        CompoundTag look = stands;
        mine.leaves = mine.leaves.equals(mine.species) ? species : mine.leaves;
        mine.gift = mine.gift.equals(mine.species) ? species : mine.gift;
        mine.species = species;
        HeartBlockEntity next = Groves.swap(server, this, mine);
        if (next != this) {
            next.stands = look;
            next.dressedBy = null;
            next.grow();
        }
        return next;
    }

    /** Call it after changing something in {@link #data()} that makes the body another one. */
    public void bodyChanged() {
        if (woken()) {
            dressedBy = null;
            changed();
            return;
        }
        rememberLook();
        dress = level == null ? null : Dress.of(data, SpeciesCatalog.of(level));
        changed();
        grow();
    }

    /** Keeps the look of what stands before {@link #data} becomes something else. {@link #dress} still is the old one. */
    private void rememberLook() {
        if (stands == null && dress != null) {
            stands = standing == null ? data.look() : look(standing);
        }
    }

    private CompoundTag look(Dress of) {
        CompoundTag out = data.look();
        TreeData old = TreeData.load(out);
        old.site = of.body().site();
        old.seed = of.body().seed();
        old.species = of.id();
        old.leaves = of.leaves();
        old.gift = data.gift;
        old.grafts.clear();
        old.grafts.addAll(of.grafts());
        return old.look();
    }

    /** Puts it into {@code stage}, with everything that comes with it. An Ancestor stops growing for good. */
    public void setStage(Stage stage) {
        if (data.stage == stage || woken() && !stage.alive()) {
            return;
        }
        Stage before = data.stage;
        data.stage = stage;
        data.age = Math.max(data.age, stage.day());
        data.lived = Math.max(data.lived, data.age);
        data.blooms = stage.ordinal() >= Stage.ELDER.ordinal() ? Math.max(data.blooms, Growth.BLOOMS) : data.blooms;
        data.growth = Math.max(data.growth, Growth.at(data.age, stage));
        reached(before, stage);
    }

    private void reached(Stage before, Stage now) {
        for (int i = before.ordinal() + 1; i <= now.ordinal(); i++) {
            note(switch (Stage.byNumber(i)) {
                case SEED -> Diary.Event.PLANTED;
                case SPROUT -> Diary.Event.SPROUTED;
                case SAPLING -> Diary.Event.SAPLING;
                case MATURE -> Diary.Event.MATURED;
                case ELDER -> Diary.Event.ELDER;
                case ANCESTOR -> Diary.Event.ANCESTOR;
            }, "");
        }
        if (now.ordinal() <= Stage.MATURE.ordinal()) {
            // It looks round once more: its next body fits what has been built meanwhile.
            data.seen = false;
        }
        Groves.tell("stage", listener -> listener.stage(this, before, now));
        changed();
        tellClients();
    }

    /** Takes the tree out of the world without anybody hearing of it. The blocks stay: whoever lifts it looks after them. */
    public TreeData lift() {
        lifted = true;
        pass = null;
        return data;
    }

    public boolean lifted() {
        return lifted;
    }

    /** The Heart's block is gone. */
    public void lost() {
        if (lifted || !(level instanceof ServerLevel server)) {
            return;
        }
        Groves.lost(server, this);
        lifted = true;
    }

    // Growing.

    /** Whether it is busy growing. */
    public boolean growing() {
        return pass != null;
    }

    /** Starts to bring its blocks in line with its data, unless they are or it already does. */
    void grow() {
        if (woken()) {
            data.growth = data.shown;
            return;
        }
        if (pass != null || lifted || !(level instanceof ServerLevel) || !Groves.roomForMore()) {
            return;
        }
        if (!data.stage.alive() && data.shown >= data.growth) {
            // An Ancestor grows nothing back.
            return;
        }
        Dress to = dress();
        Dress from = standing();
        if (to == null || from == null) {
            return;
        }
        boolean healthy = data.hurt < 5;
        long now = level.getGameTime();
        boolean look = healthy && now >= nextLook || cut && healthy;
        if (data.growth == data.shown && to.same(from) && !look) {
            return;
        }
        cut = false;
        nextLook = now + LOOKS_OVER + (Cells.hash(data.seed, 1, 2, 3) & 2047);
        pass = new GrowthPass(to, from, data.shown, data.growth);
        Groves.busy(this);
    }

    /** @return whether there is more to do */
    boolean work(ServerLevel in, GrowthPass.Budget budget) {
        GrowthPass now = pass;
        if (now == null || lifted || isRemoved()) {
            pass = null;
            return false;
        }
        if (now.failed()) {
            pass = null;
            nextLook = in.getGameTime() + LOOKS_OVER;
            Groves.failed(new IllegalStateException("a tree could not be planned"), "grow");
            return false;
        }
        switch (now.work(in, worldPosition, budget)) {
            case GOING_ON -> {
                return true;
            }
            case NOT_LOADED -> pass = null;
            case DONE -> finished(now);
        }
        return false;
    }

    private void finished(GrowthPass done) {
        int from = data.shown;
        pass = null;
        boolean other = standing == null || !done.dress().same(standing) || done.to() != from;
        standing = done.dress();
        plan = done.plan();
        planUsed = level == null ? 0 : level.getGameTime();
        data.shown = done.to();
        stands = dress != null && dress.same(standing) ? null : look(standing);
        changed();
        if (other) {
            tellClients();
            if (from != done.to()) {
                Groves.tell("grew", listener -> listener.grew(this, from, done.to()));
            }
        }
        grow();
    }

    /** Grows all the way at once, however long that takes. For commands, tests and trees that are put back. */
    public void growNow() {
        if (!(level instanceof ServerLevel server) || woken()) {
            return;
        }
        look(server);
        for (int i = 0; i < 4 && !lifted; i++) {
            if (pass == null) {
                Dress to = dress();
                Dress from = standing();
                if (to == null || from == null || data.growth == data.shown && to.same(from) && i > 0) {
                    return;
                }
                pass = new GrowthPass(to, from, data.shown, data.growth);
            }
            pass.await();
            if (work(server, new GrowthPass.Budget(Integer.MAX_VALUE, Integer.MAX_VALUE))) {
                return;
            }
        }
    }

    private void look(ServerLevel in) {
        Dress now = dress();
        if (data.seen || now == null || woken()) {
            return;
        }
        data.seen = true;
        Site site = SiteScan.look(in, worldPosition, now.species().shape(), data.seed);
        if (!site.equals(data.site)) {
            rememberLook();
            data.site = site;
            dress = Dress.of(data, SpeciesCatalog.of(in));
        }
        waterNear = site.water() >= 0;
        waterLooked = in.getGameTime();
    }

    // Living.

    /** About every five seconds. */
    void think(ServerLevel in) {
        Dress now = dress();
        if (now == null || lifted) {
            return;
        }
        if (woken() && !Groves.stands(in, this)) {
            Groves.sleep(in, this);
            return;
        }
        long time = in.getGameTime();
        long ticks = data.thought == 0 ? 0 : Math.max(0, Math.min(time - data.thought, NeroTreesConfig.catchUpTicks()));
        data.thought = time;
        if (plan != null && time - planUsed > KEEPS_PLAN) {
            plan = null;
        }
        look(in);
        if (data.stage.alive()) {
            live(in, now, ticks);
        }
        grow();
        Groves.tell("thinks", listener -> listener.thinks(this, ticks));
        if (time - saved > LOOKS_OVER / 4) {
            changed();
        }
    }

    private void live(ServerLevel in, Dress now, long ticks) {
        if (data.more.contains(TreeData.STILL)) {
            data.water = 100;
            data.hurt = 0;
            data.light = true;
            feel();
            return;
        }
        float days = ticks / DAY;
        drink(in, days);
        data.light = !in.dimensionType().hasSkyLight() || in.canSeeSky(aboveCrown());
        if (data.hurt > 0) {
            heal(days * HEALS);
        }
        feel();
        data.lived += days;
        if (data.mood.grows()) {
            float speed = data.mood == Mood.THRIVING || data.mood == Mood.DREAMING && data.light ? 1 : 0.8F;
            data.age += days * speed * NeroTreesConfig.growthSpeed();
        }
        while (Growth.blooms(data.age, data.blooms, data.stage)) {
            data.blooms++;
            note(Diary.Event.BLOOM, "");
            Groves.tell("bloomed", listener -> listener.bloomed(this));
        }
        Stage next = Growth.stage(data.age, data.blooms, data.stage);
        if (next != data.stage) {
            Stage before = data.stage;
            data.stage = next;
            reached(before, next);
            look(in);
        }
        data.growth = Math.max(data.growth, Growth.at(data.age, data.stage));
    }

    /**
     * The first place over the Heart that is above all of the tree's own leaves, so that no tree stands in its own shade.
     * Crowns are hollow: a gap is not the end of one.
     */
    public BlockPos aboveCrown() {
        Dress now = dress();
        if (now == null || level == null) {
            return worldPosition.above();
        }
        if (now.woken() != null) {
            return worldPosition.above(now.woken().plan().height());
        }
        int first = Math.max(1, now.species().shape().height() * data.shown / Stage.GROWN + 4);
        int out = first;
        for (int y = first; y < first + HIGHEST_CROWN; y++) {
            if (now.owns(level.getBlockState(worldPosition.above(y)))) {
                out = y + 1;
            }
        }
        return worldPosition.above(out);
    }

    private void drink(ServerLevel in, float days) {
        long time = in.getGameTime();
        if (time - waterLooked > 1_200 || time < waterLooked) {
            waterLooked = time;
            waterNear = SiteScan.water(in, worldPosition) >= 0;
        }
        boolean had = data.water > 0;
        if (waterNear || in.isRainingAt(worldPosition.above(60)) || Groves.watered(this)) {
            data.water = 100;
            if (!had) {
                note(Diary.Event.WATER, "");
            }
        } else if (had) {
            data.water = Math.max(0, data.water - days * DRINKS);
            if (data.water <= 0) {
                note(Diary.Event.DROUGHT, "");
            }
        }
    }

    /** Works out its mood again and tells everybody when it has changed. */
    public void feel() {
        Dress now = dress();
        if (now == null || level == null || !data.stage.alive()) {
            return;
        }
        Mood before = data.mood;
        Mood next = Mood.of(data.hurt, data.water, data.light, roomy(), night());
        if (before != next) {
            data.mood = next;
            changed();
            tellClients();
            Groves.tell("mood", listener -> listener.mood(this, before, next));
        }
    }

    /** Whether its crown has most of the room it would like. */
    public boolean roomy() {
        Dress now = dress();
        if (now == null || woken()) {
            return true;
        }
        int spread = now.species().shape().spread();
        int free = 0;
        for (byte room : data.site.room()) {
            free += Math.min(room, spread);
        }
        return free * 10 >= spread * Site.WAYS * 6;
    }

    /** Whether it is dark enough to sleep. */
    public boolean night() {
        return level != null && level.getSkyDarken() >= 8;
    }

    /** A player broke one of its blocks, and nobody else dealt with it. */
    void wasCut(boolean wood) {
        cut = true;
        nextLook = Objects.requireNonNull(level).getGameTime() + MENDS_AFTER;
        if (wood) {
            hurt(6, Diary.Event.CUT);
        }
    }

    // What its face shows for a moment. Only a client reads it, and nothing of it is saved.

    public static final int FEELS_HURT = 1;
    public static final int FEELS_ALARM = 2;
    public static final int FEELS_JOY = 3;
    private int feeling;
    private int feelings;
    private long alarmed = Long.MIN_VALUE / 2;

    /** Shows everybody near what it feels right now: one of {@link #FEELS_HURT}, {@link #FEELS_ALARM}, {@link #FEELS_JOY}. */
    public void show(int what) {
        if (level instanceof ServerLevel server && !isRemoved() && !lifted) {
            server.blockEvent(worldPosition, getBlockState().getBlock(), what, 0);
        }
    }

    /** The ticks since a neighbour's trouble last alarmed it. */
    public long sinceAlarm() {
        long since = level == null ? Long.MAX_VALUE : level.getGameTime() - alarmed;
        return since < 0 ? Long.MAX_VALUE : since;
    }

    /** Shows alarm, unless it did so in the last {@code pause} ticks. */
    void alarm(int pause) {
        if (level != null && (level.getGameTime() - alarmed >= pause || level.getGameTime() < alarmed)) {
            alarmed = level.getGameTime();
            show(FEELS_ALARM);
        }
    }

    @Override
    public boolean triggerEvent(int what, int more) {
        if (what < FEELS_HURT || what > FEELS_JOY) {
            return super.triggerEvent(what, more);
        }
        feeling = what;
        feelings++;
        return true;
    }

    /** The last thing it felt, and {@link #feelings()} how often it has felt something. */
    public int feeling() {
        return feeling;
    }

    public int feelings() {
        return feelings;
    }

    // Block entity.

    @Override
    public void setLevel(Level in) {
        super.setLevel(in);
        if (in instanceof ServerLevel server && !isRemoved()) {
            Groves.join(server, this);
        } else if (!isRemoved()) {
            SEEN.add(this);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level instanceof ServerLevel server) {
            Groves.join(server, this);
        } else if (level != null) {
            SEEN.add(this);
        }
    }

    /** Also when its chunk is unloaded, so nothing here may touch the world. */
    @Override
    public void setRemoved() {
        super.setRemoved();
        pass = null;
        if (level instanceof ServerLevel server) {
            Groves.leave(server, this);
        } else {
            SEEN.remove(this);
        }
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        lost();
    }
    //?}

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** What stands, with the mood and stage of now. */
    private CompoundTag forClients() {
        CompoundTag look = stands == null ? data.look() : stands.copy();
        look.putInt("shown", data.shown);
        look.putInt("stage", data.stage.ordinal());
        look.putInt("mood", data.mood.ordinal());
        look.putInt("metal", data.metal);
        CompoundTag out = new CompoundTag();
        out.put(TREE, look);
        return out;
    }

    private void read(CompoundTag tree, CompoundTag look) {
        if (tree.isEmpty()) {
            return;
        }
        data = TreeData.load(tree);
        stands = look.isEmpty() ? null : look;
        pass = null;
        dressedBy = null;
    }

    //? if >=26.4 {
    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return forClients();
    }
    //?} else if >=1.20.5 {
    /*@Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        return forClients();
    }
    *///?} else {
    /*@Override
    public CompoundTag getUpdateTag() {
        return forClients();
    }
    *///?}

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        read(input.read(TREE, CompoundTag.CODEC).orElseGet(CompoundTag::new),
                input.read(STANDS, CompoundTag.CODEC).orElseGet(CompoundTag::new));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store(TREE, CompoundTag.CODEC, data.save());
        if (stands != null) {
            output.store(STANDS, CompoundTag.CODEC, stands);
        }
    }
    //?} else {
    /*@Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        read(Tags.part(tag, TREE), Tags.part(tag, STANDS));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TREE, data.save());
        if (stands != null) {
            tag.put(STANDS, stands.copy());
        }
    }
    *///?}
}
