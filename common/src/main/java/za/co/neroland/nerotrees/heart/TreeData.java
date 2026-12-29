package za.co.neroland.nerotrees.heart;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Site;
import za.co.neroland.nerotrees.grow.Stage;

/**
 * Everything about one tree, and everything a tree needs to be put back together somewhere else. No player is in it.
 * Its Heart keeps it; {@link #save()} and {@link #load(CompoundTag)} carry it while the tree falls, walks or is made
 * with the world.
 */
public final class TreeData {

    /** How many blocks of spent stone one tree refills. */
    public static final int MOST_SPENT = 64;
    /** A species that is not there any more. */
    public static final Identifier UNKNOWN = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "unknown");

    /** In {@link #more}: a tree for show. It stays as old as it is and never wants for anything. */
    public static final String STILL = "still";

    public Identifier species;
    /** Whose leaves it has, and whose gift it bears: its own, unless it is a cross. */
    public Identifier leaves;
    public Identifier gift;
    public long seed;
    public Site site = Site.OPEN;
    /** Whether anybody has looked at the place it stands at. */
    public boolean seen;
    /** How grown it is meant to be, and how grown the blocks in the world are. */
    public int growth;
    public int shown;
    /** Days of good care, and all days it has lived. */
    public float age;
    public float lived;
    public Stage stage = Stage.SEED;
    public int blooms;
    public final List<Identifier> grafts = new ArrayList<>();
    public Mood mood = Mood.CONTENT;
    /** Both out of 100. */
    public float hurt;
    public float water = 50;
    public boolean light = true;
    public final Diary diary = new Diary();
    /** Spent stone by its place, with the ore it was. */
    public final Long2ObjectLinkedOpenHashMap<Identifier> spent = new Long2ObjectLinkedOpenHashMap<>();
    /** The colour of the ore its roots drink now, counted from 1; 0 for none. The bark shows it. */
    public int metal;
    /** The blocks it had before it woke, and still has; null for a tree that grew from a seed. */
    public @Nullable Woken woken;
    /** When it last thought, in game time; 0 when it never did. */
    public long thought;
    /** For other features: each keeps what it needs under its own name. Never a player. */
    public CompoundTag more = new CompoundTag();

    public TreeData(Identifier species, long seed) {
        this.species = species;
        this.leaves = species;
        this.gift = species;
        this.seed = seed;
    }

    /** A tree as it is on the day it gets to {@code stage}. Its blocks are not in the world yet. */
    public static TreeData at(Identifier species, long seed, Stage stage) {
        TreeData out = new TreeData(species, seed);
        out.reach(stage);
        return out;
    }

    /** Makes it as old as {@code stage}. */
    public void reach(Stage to) {
        stage = to;
        age = to.day();
        lived = Math.max(lived, age);
        blooms = to.ordinal() >= Stage.ELDER.ordinal() ? Math.max(blooms, Growth.BLOOMS) : 0;
        growth = to.growth();
    }

    /** The day of its life. */
    public int day() {
        return (int) lived;
    }

    public CompoundTag save() {
        CompoundTag out = whole();
        out.putInt("growth", growth);
        out.putFloat("age", age);
        out.putFloat("lived", lived);
        out.putInt("blooms", blooms);
        out.putFloat("hurt", hurt);
        out.putFloat("water", water);
        out.putInt("light", light ? 1 : 0);
        out.putInt("seen", seen ? 1 : 0);
        out.putLong("thought", thought);
        out.put("diary", diary.save());
        ListTag stones = new ListTag();
        for (Map.Entry<Long, Identifier> stone : spent.long2ObjectEntrySet()) {
            CompoundTag tag = new CompoundTag();
            tag.putLong("at", stone.getKey());
            tag.putString("was", stone.getValue().toString());
            stones.add(tag);
        }
        out.put("spent", stones);
        if (!more.isEmpty()) {
            out.put("more", more.copy());
        }
        return out;
    }

    /** {@link #look()} with every leaf of a tree that was woken, for when the whole tree has to be drawn. */
    public CompoundTag whole() {
        CompoundTag out = look();
        if (woken != null) {
            out.put("woken", woken.save(true));
        }
        return out;
    }

    /** What a client needs to know to draw what moves. */
    public CompoundTag look() {
        CompoundTag out = new CompoundTag();
        out.putString("species", species.toString());
        if (!leaves.equals(species)) {
            out.putString("leaves", leaves.toString());
        }
        if (!gift.equals(species)) {
            out.putString("gift", gift.toString());
        }
        out.putLong("seed", seed);
        out.putFloat("lean_x", site.leanX());
        out.putFloat("lean_z", site.leanZ());
        out.putFloat("stunt", site.stunt());
        out.putInt("water_way", site.water());
        out.putByteArray("room", site.room());
        out.putInt("shown", shown);
        out.putInt("stage", stage.ordinal());
        out.putInt("mood", mood.ordinal());
        out.putInt("metal", metal);
        ListTag on = new ListTag();
        for (Identifier graft : grafts) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", graft.toString());
            on.add(tag);
        }
        out.put("grafts", on);
        if (woken != null) {
            out.put("woken", woken.save(false));
        }
        return out;
    }

    /** Reads either of the two; what is missing keeps its first value. */
    public static TreeData load(CompoundTag tag) {
        Identifier species = id(Tags.text(tag, "species", ""), UNKNOWN);
        TreeData out = new TreeData(species, Tags.large(tag, "seed", 0));
        out.leaves = id(Tags.text(tag, "leaves", ""), species);
        out.gift = id(Tags.text(tag, "gift", ""), species);
        out.site = new Site(Tags.real(tag, "lean_x", 0), Tags.real(tag, "lean_z", 0), Tags.real(tag, "stunt", 1),
                Tags.number(tag, "water_way", -1), Tags.bytes(tag, "room"));
        out.shown = grown(Tags.number(tag, "shown", 0));
        out.growth = grown(Tags.number(tag, "growth", out.shown));
        out.age = Tags.real(tag, "age", 0);
        out.lived = Tags.real(tag, "lived", 0);
        out.stage = Stage.byNumber(Tags.number(tag, "stage", 0));
        out.blooms = Tags.number(tag, "blooms", 0);
        out.mood = Mood.byNumber(Tags.number(tag, "mood", 1));
        out.metal = Tags.number(tag, "metal", 0);
        out.hurt = Tags.real(tag, "hurt", 0);
        out.water = Tags.real(tag, "water", 50);
        out.light = Tags.number(tag, "light", 1) != 0;
        out.seen = Tags.number(tag, "seen", 0) != 0;
        out.thought = Tags.large(tag, "thought", 0);
        out.diary.load(tag, "diary");
        out.woken = Woken.load(Tags.part(tag, "woken"));
        Tags.each(tag, "grafts", graft -> {
            Identifier id = id(Tags.text(graft, "id", ""), null);
            if (id != null && out.grafts.size() < Body.MOST_GRAFTS) {
                out.grafts.add(id);
            }
        });
        Tags.each(tag, "spent", stone -> {
            Identifier was = id(Tags.text(stone, "was", ""), null);
            if (was != null && out.spent.size() < MOST_SPENT) {
                out.spent.put(Tags.large(stone, "at", 0), was);
            }
        });
        out.more = Tags.part(tag, "more").copy();
        return out;
    }

    private static int grown(int growth) {
        return Math.max(0, Math.min(Stage.GROWN, growth));
    }

    private static Identifier id(String text, Identifier otherwise) {
        Identifier id = text.isEmpty() ? null : Identifier.tryParse(text);
        return id == null ? otherwise : id;
    }
}
