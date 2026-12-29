package za.co.neroland.nerotrees.forest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.roots.Hall;

/** A forest for the tests: one grove of the owner, one tree beside it, and two rooms below an Ancestor. */
public final class Forests implements ForestSource {

    public static final UUID OWNER = UUID.fromString("11111111-2222-3333-4444-555555555555");
    public static final UUID STRANGER = UUID.fromString("99999999-8888-7777-6666-555555555555");
    public static final String WORLD = "minecraft:overworld";

    public boolean link = true;
    public final List<GroveView> groves = new ArrayList<>(List.of(grove(7, OWNER, Mood.CONTENT)));
    public final List<RoomView> rooms = List.of(new RoomView(1, 0, Hall.HUB, 40, 40, 6, 30, 36),
            new RoomView(1, 1, Hall.HEART, 52, 44, 8, 10, 22));

    public static TreeView tree(Mood mood, int x) {
        return new TreeView("nerotrees:heartoak", "species.nerotrees.heartoak", Stage.ELDER, mood, 3, 2, x, 64, 8);
    }

    public static GroveView grove(long id, UUID owner, Mood mood) {
        return new GroveView(id, WORLD, 8, 64, 8, false, owner, List.of(tree(mood, 4), tree(Mood.THRIVING, 14)));
    }

    @Override
    public boolean linkEnabled() {
        return link;
    }

    @Override
    public List<GroveView> groves() {
        return groves;
    }

    @Override
    public List<TreeView> trees(String dimension) {
        return dimension.equals(WORLD) ? List.of(tree(Mood.THIRSTY, 30)) : List.of();
    }

    @Override
    public List<RoomView> visited(UUID player, String dimension) {
        return player.equals(OWNER) && dimension.equals(WORLD) ? rooms : List.of();
    }

    @Override
    public int ore(String dimension, int chunkX, int chunkZ) {
        return dimension.equals(WORLD) && chunkX >= 0 ? chunkX * 8 : -1;
    }
}
