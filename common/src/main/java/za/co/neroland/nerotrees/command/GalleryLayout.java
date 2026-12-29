package za.co.neroland.nerotrees.command;

import java.util.ArrayList;
import java.util.List;

import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.roots.Hall;
import za.co.neroland.nerotrees.species.SpeciesNames;

/**
 * Where everything in the gallery stands, counted from the block its builder stands on: x to the east, y up from the
 * first block above the ground, z to the south. The twelve elders stand to the south, the ages of a tree and the rooms
 * of an Ancestor to the north, and every block and item in between.
 */
public final class GalleryLayout {

    /** A block, with the parts of its state that are not the usual ones, such as {@code ripe=true}. */
    public record Spot(String block, int x, int y, int z, String state) {
    }

    /** A tree for show. */
    public record Tree(String species, long seed, Stage stage, int x, int z, List<String> grafts) {
    }

    /** A room of an Ancestor, cut open to the south. */
    public record Room(Hall kind, int x, int z) {
    }

    static final int NORTH = 0;
    static final int SOUTH = 2;
    /** How far apart two elders stand, and how far a tree reaches from its Heart. */
    static final int APART = 31;
    static final int REACH = 15;
    /** The second row of elders looks the other way. */
    static final int SECOND_ROW = 78;

    static final List<Tree> TREES = trees();
    static final List<Room> ROOMS = List.of(new Room(Hall.HEART, -80, -30), new Room(Hall.GEODE, -54, -30),
            new Room(Hall.MOSS, -32, -30));
    /** The foot of an ordinary oak that has been woken. */
    static final int OAK_X = 68;
    static final int OAK_Z = -26;

    /** What an Ancestor's roots are made of, and the rest that stands on its own, in the order it stands in. */
    private static final List<String> SINGLE = List.of("silver_bark", "silver_wood", "root_wood", "root_rib", "root_path",
            "root_path_slab", "cracked_wood", "charred_wood", "sap_vein", "scar_vein", "vein_root", "spent_stone",
            "geode_stone", "amber", "amber_lamp", "amber_scene", "sap_knot", "sap_door", "ancestor_heart",
            "moonwheel_leaves", "glow_moss", "grove_tender", "root_hollow", "wander_post", "grovekeepers_stone");
    public static final List<String> GIFTS = List.of("heartsap_bead", "geode_pod", "applebread", "honeycomb_pod", "sun_melon",
            "night_plum", "moon_cheese", "lantern_bud", "amber_bead", "burr", "thorn", "air_pod", "ember_nut",
            "frost_cone", "void_fruit", "crystal_chime");
    /** What is no block. The seeds and grafts of the species come first. */
    static final List<String> ITEMS = items();
    static final int WALL_X = 4;
    static final int WALL_Z = 20;
    static final int WALL_WIDE = 12;
    static final int WALL_HIGH = 3;

    static final List<Spot> SPOTS = spots();

    private GalleryLayout() {
    }

    /** The {@code number}th seed of a tree whose face looks {@code way}. */
    public static long seed(int way, int number) {
        long seed = 1;
        for (int left = number; ; seed++) {
            if (Grower.way(seed) == way && left-- == 0) {
                return seed;
            }
        }
    }

    private static List<Tree> trees() {
        List<Tree> out = new ArrayList<>();
        List<String> all = SpeciesNames.ALL;
        for (int i = 0; i < all.size(); i++) {
            int across = i % 6;
            boolean first = i < 6;
            out.add(new Tree(all.get(i), seed(first ? NORTH : SOUTH, i), Stage.ELDER, across * APART - 5 * APART / 2,
                    first ? 46 : SECOND_ROW, List.of()));
        }
        out.add(new Tree("heartoak", 1, Stage.SEED, -13, -14, List.of()));
        out.add(new Tree("heartoak", 1, Stage.SPROUT, -9, -14, List.of()));
        out.add(new Tree("heartoak", 1, Stage.SAPLING, -2, -16, List.of()));
        out.add(new Tree("heartoak", 1, Stage.MATURE, 14, -22, List.of()));
        out.add(new Tree("larder_tree", seed(SOUTH, 0), Stage.ELDER, 41, -28,
                List.of("chimewood", "emberpalm", "voidbloom")));
        return List.copyOf(out);
    }

    private static List<String> items() {
        List<String> out = new ArrayList<>();
        SpeciesNames.ALL.forEach(species -> out.add(species + "_seed"));
        SpeciesNames.ALL.forEach(species -> out.add(species + "_graft"));
        out.addAll(List.of("moonwheel_graft", "ancestor_seed", "grafting_knife", "grove_ribbon", "ring_lens", "ring_slice",
                "wander_bell", "paper_bark", "grove_platter", "plum_tart"));
        return List.copyOf(out);
    }

    private static List<Spot> spots() {
        List<Spot> out = new ArrayList<>();
        for (int i = 0; i < SINGLE.size(); i++) {
            String block = SINGLE.get(i);
            String state = switch (block) {
                case "root_hollow" -> "facing=north,full=true";
                case "grove_tender", "wander_post" -> "facing=north,lit=true";
                case "geode_stone" -> "metal=diamond";
                case "amber_scene" -> "scene=1";
                default -> "";
            };
            out.add(new Spot(block, i * 2 - 28, 0, 6, state));
        }
        int geode = SINGLE.indexOf("geode_stone") * 2 - 28;
        out.add(new Spot("crystal_cluster", geode, 1, 6, "facing=up,metal=diamond"));
        int moss = SINGLE.indexOf("glow_moss") * 2 - 28;
        out.add(new Spot("glow_fern", moss, 1, 6, ""));
        // What needs something to grow on, hang from or cling to.
        out.add(new Spot("glow_moss", 24, 0, 6, ""));
        out.add(new Spot("glow_cap", 24, 1, 6, ""));
        out.add(new Spot("silver_wood", 27, 0, 6, ""));
        out.add(new Spot("silver_wood", 27, 1, 6, ""));
        out.add(new Spot("silver_wood", 27, 2, 6, ""));
        out.add(new Spot("silver_wood", 28, 2, 6, ""));
        out.add(new Spot("glow_strand", 28, 1, 6, "end=true,tone=1"));
        out.add(new Spot("whisper_knot", 27, 1, 5, "facing=north,powered=true"));
        // The wood of every species.
        for (int i = 0; i < SpeciesNames.ALL.size(); i++) {
            String species = SpeciesNames.ALL.get(i);
            int x = i * 4 - 23;
            out.add(new Spot(species + "_log", x, 0, 12, ""));
            out.add(new Spot(species + "_wood", x, 1, 12, ""));
            for (int tone = 0; tone < 4; tone++) {
                out.add(new Spot(species + "_leaves", x + tone % 2, 2 + tone / 2, 12, "tone=" + tone * 2));
            }
            out.add(new Spot(species + "_strand", x + 1, 1, 12, "end=true"));
        }
        // A beam with every gift.
        int from = WALL_X - 3 - GIFTS.size();
        for (int y = 0; y < 3; y++) {
            out.add(new Spot("larder_tree_log", from - 1, y, WALL_Z, ""));
            out.add(new Spot("larder_tree_log", from + GIFTS.size(), y, WALL_Z, ""));
        }
        for (int i = -1; i <= GIFTS.size(); i++) {
            out.add(new Spot("larder_tree_log", from + i, 3, WALL_Z, "axis=x"));
        }
        for (int i = 0; i < GIFTS.size(); i++) {
            out.add(new Spot(GIFTS.get(i), from + i, 2, WALL_Z, "ripe=true"));
        }
        // The wall for what is no block.
        for (int x = 0; x < WALL_WIDE; x++) {
            for (int y = 0; y < WALL_HIGH; y++) {
                out.add(new Spot("strider_elm_wood", WALL_X + x, y, WALL_Z, ""));
            }
        }
        return List.copyOf(out);
    }
}
