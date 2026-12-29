package za.co.neroland.nerotrees.ancestor;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;
import za.co.neroland.nerotrees.roots.Hall;
import za.co.neroland.nerotrees.roots.RootPlan;

/**
 * What an Ancestor remembers: all that shapes its rooms, and what its seed passes on. Worked out once from the diary of the
 * tree, on the day it lets go. Never a player.
 *
 * @param seed   the body and face of the tree
 * @param gift   the one gift its seed keeps
 * @param metals what it drank
 * @param grafts the species it carried
 * @param loves  the numbers of the species its doors ask for, from 1
 * @param scenes which scenes hang in its amber
 */
public record AncestorStory(Identifier species, Identifier leaves, Identifier gift, long seed, RootPlan plan,
        List<Metal> metals, List<Identifier> grafts, List<Integer> loves, List<Integer> scenes) {

    /** So often somebody has to have watered it, before a pool remembers that. */
    static final int WATERED = 3;

    /** @param way where its face looks */
    public static AncestorStory of(TreeData tree, int way, int radius, int depth, float trunk) {
        Diary diary = tree.diary;
        List<Hall> rooms = new ArrayList<>();
        List<Metal> metals = new ArrayList<>();
        List<Integer> loves = new ArrayList<>();
        for (Diary.Entry entry : diary.entries()) {
            Identifier detail = Identifier.tryParse(entry.detail());
            switch (entry.event()) {
                case ORE -> {
                    Metal metal = Metal.of(detail == null ? "" : detail.getPath());
                    if (!metals.contains(metal)) {
                        metals.add(metal);
                    }
                    once(rooms, Hall.GEODE);
                }
                case GRAFT -> {
                    once(rooms, Hall.LARDER);
                    love(loves, detail);
                }
                case NEIGHBOUR -> {
                    once(rooms, Hall.MOSS);
                    love(loves, detail);
                }
                case LIGHTNING -> once(rooms, Hall.SCAR);
                case DROUGHT -> once(rooms, Hall.DRY);
                case BLOOM, HAPPY -> once(rooms, Hall.AMBER);
                case WATERED -> {
                    if (diary.count(Diary.Event.WATERED) >= WATERED) {
                        once(rooms, Hall.POOL);
                    }
                }
                default -> {
                }
            }
        }
        if (!tree.grafts.isEmpty()) {
            once(rooms, Hall.LARDER);
        }
        tree.grafts.forEach(graft -> love(loves, graft));
        love(loves, tree.species);
        if (metals.isEmpty()) {
            metals.add(Metal.AMETHYST);
        }
        Identifier gift = tree.grafts.isEmpty() ? tree.gift
                : tree.grafts.get(Math.floorMod(Cells.hash(tree.seed, 4, 4, 4), tree.grafts.size()));
        return new AncestorStory(tree.species, tree.leaves, gift, tree.seed,
                new RootPlan(tree.seed, way, radius, depth, trunk, rooms), List.copyOf(metals), List.copyOf(tree.grafts),
                List.copyOf(loves), scenes(diary));
    }

    private static void once(List<Hall> rooms, Hall room) {
        if (!rooms.contains(room)) {
            rooms.add(room);
        }
    }

    private static void love(List<Integer> loves, @Nullable Identifier species) {
        int number = species == null ? 0 : SpeciesContent.SPECIES.indexOf(species.getPath()) + 1;
        if (number > 0 && !loves.contains(number)) {
            loves.add(number);
        }
    }

    /** 0 its first leaf, 1 a bloom, 2 rain, 3 friends, 4 a gift, 5 a walk. */
    private static List<Integer> scenes(Diary diary) {
        List<Integer> out = new ArrayList<>(List.of(0, 1));
        if (diary.count(Diary.Event.WATERED) + diary.count(Diary.Event.WATER) > 0) {
            out.add(2);
        }
        if (diary.count(Diary.Event.NEIGHBOUR) > 0) {
            out.add(3);
        }
        out.add(4);
        if (diary.count(Diary.Event.WALK) > 0) {
            out.add(5);
        }
        return List.copyOf(out);
    }

    public CompoundTag save() {
        CompoundTag out = new CompoundTag();
        out.putString("species", species.toString());
        out.putString("leaves", leaves.toString());
        out.putString("gift", gift.toString());
        out.putLong("seed", seed);
        out.putInt("way", plan.way());
        out.putInt("radius", plan.radius());
        out.putInt("depth", plan.depth());
        out.putFloat("trunk", plan.trunk());
        out.putByteArray("rooms", bytes(plan.rooms().stream().map(Hall::ordinal).toList()));
        out.putByteArray("metals", bytes(metals.stream().map(Metal::ordinal).toList()));
        out.putByteArray("loves", bytes(loves));
        out.putByteArray("scenes", bytes(scenes));
        out.putString("grafts", String.join(",", grafts.stream().map(Identifier::toString).toList()));
        return out;
    }

    /** Null when there is none in it. */
    public static @Nullable AncestorStory load(CompoundTag tag) {
        Identifier species = Identifier.tryParse(Tags.text(tag, "species", "-"));
        Identifier leaves = Identifier.tryParse(Tags.text(tag, "leaves", "-"));
        Identifier gift = Identifier.tryParse(Tags.text(tag, "gift", "-"));
        if (species == null || !species.getPath().matches("[a-z_]+") || leaves == null || gift == null) {
            return null;
        }
        long seed = Tags.large(tag, "seed", 0);
        List<Identifier> grafts = new ArrayList<>();
        for (String one : Tags.text(tag, "grafts", "").split(",")) {
            Identifier id = one.isEmpty() ? null : Identifier.tryParse(one);
            if (id != null) {
                grafts.add(id);
            }
        }
        List<Metal> metals = numbers(tag, "metals").stream().map(Metal::byNumber).toList();
        List<Integer> scenes = numbers(tag, "scenes");
        return new AncestorStory(species, leaves, gift, seed,
                new RootPlan(seed, Tags.number(tag, "way", 0), Tags.number(tag, "radius", RootPlan.RADIUS),
                        Tags.number(tag, "depth", RootPlan.DEPTH), Tags.real(tag, "trunk", 2),
                        numbers(tag, "rooms").stream().map(Hall::byNumber).toList()),
                metals.isEmpty() ? List.of(Metal.AMETHYST) : metals, List.copyOf(grafts), numbers(tag, "loves"),
                scenes.isEmpty() ? List.of(0) : scenes);
    }

    private static byte[] bytes(List<Integer> from) {
        byte[] out = new byte[from.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = from.get(i).byteValue();
        }
        return out;
    }

    private static List<Integer> numbers(CompoundTag tag, String key) {
        List<Integer> out = new ArrayList<>();
        for (byte one : Tags.bytes(tag, key)) {
            out.add((int) one);
        }
        return List.copyOf(out);
    }
}
