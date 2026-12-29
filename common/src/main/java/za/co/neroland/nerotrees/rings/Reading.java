package za.co.neroland.nerotrees.rings;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Growth;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.heart.Moods;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.heart.Why;

/**
 * What can be read in a tree: a Ring Lens shows it to a player, a Ring Slice keeps it. It names no player and no place.
 *
 * @param left     the days until its next stage, 0 when only blooms are missing or an elder is ready, -1 for never
 * @param blooming how many blooms it still needs for its next stage
 */
public record Reading(Identifier species, Identifier leaves, Identifier gift, long seed, Stage stage, int lived,
        Mood mood, List<Why> why, int left, int blooming, List<Identifier> grafts, List<Diary.Entry> diary) {

    public static final Codec<Reading> CODEC = CompoundTag.CODEC.xmap(Reading::load, Reading::save);

    public Reading {
        why = List.copyOf(why);
        grafts = List.copyOf(grafts);
        diary = List.copyOf(diary);
    }

    public static Reading of(HeartBlockEntity tree) {
        TreeData data = tree.data();
        List<Why> why = !data.stage.alive() || tree.getLevel() == null ? List.of()
                : Why.of(data.hurt, data.water, data.light, tree.roomy(), tree.night(), Moods.company(tree));
        return new Reading(data.species, data.leaves, data.gift, data.seed, data.stage, data.day(), data.mood, why,
                left(data.age, data.stage), data.stage == Stage.MATURE ? Math.max(0, Growth.BLOOMS - data.blooms) : 0,
                data.grafts, data.diary.entries());
    }

    static int left(float age, Stage stage) {
        return stage == Stage.ANCESTOR ? -1
                : (int) Math.ceil(Math.max(0, Stage.byNumber(stage.ordinal() + 1).day() - age));
    }

    /** Whether an elder is old enough that a player may turn it into an Ancestor. */
    public boolean ready() {
        return stage == Stage.ELDER && left == 0;
    }

    public List<Ring> rings() {
        return Rings.of(diary, lived);
    }

    public CompoundTag save() {
        CompoundTag out = new CompoundTag();
        out.putString("species", species.toString());
        out.putString("leaves", leaves.toString());
        out.putString("gift", gift.toString());
        out.putLong("seed", seed);
        out.putInt("stage", stage.ordinal());
        out.putInt("lived", lived);
        out.putInt("mood", mood.ordinal());
        int bits = 0;
        for (Why one : why) {
            bits |= 1 << one.ordinal();
        }
        out.putInt("why", bits);
        out.putInt("left", left);
        out.putInt("blooming", blooming);
        ListTag on = new ListTag();
        for (Identifier graft : grafts) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", graft.toString());
            on.add(tag);
        }
        out.put("grafts", on);
        Diary book = new Diary();
        book.fill(diary);
        out.put("diary", book.save());
        return out;
    }

    /** Also what a player made up with a command: nothing in it can be wrong enough to fail. */
    public static Reading load(CompoundTag tag) {
        Identifier species = id(tag, "species", HeartBlockEntity.UNKNOWN);
        List<Why> why = new ArrayList<>();
        int bits = Tags.number(tag, "why", 0);
        for (Why one : Why.values()) {
            if ((bits & 1 << one.ordinal()) != 0) {
                why.add(one);
            }
        }
        List<Identifier> grafts = new ArrayList<>();
        Tags.each(tag, "grafts", graft -> {
            if (grafts.size() < Body.MOST_GRAFTS) {
                grafts.add(id(graft, "id", HeartBlockEntity.UNKNOWN));
            }
        });
        Diary book = new Diary();
        book.load(tag, "diary");
        return new Reading(species, id(tag, "leaves", species), id(tag, "gift", species), Tags.large(tag, "seed", 0),
                Stage.byNumber(Tags.number(tag, "stage", 0)), Math.max(0, Math.min(1_000_000, Tags.number(tag, "lived", 0))),
                Mood.byNumber(Tags.number(tag, "mood", 1)), why, Tags.number(tag, "left", -1),
                Tags.number(tag, "blooming", 0), grafts, book.entries());
    }

    private static Identifier id(CompoundTag tag, String key, Identifier otherwise) {
        Identifier out = Identifier.tryParse(Tags.text(tag, key, ""));
        return out == null || out.getPath().isEmpty() ? otherwise : out;
    }
}
