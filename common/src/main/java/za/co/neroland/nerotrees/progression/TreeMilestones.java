package za.co.neroland.nerotrees.progression;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerolandcore.progression.ProgressionGates;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;
import za.co.neroland.nerotrees.item.SeedTraits;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/**
 * NeroTrees' record gates ({@code data/nerotrees/neroland_gates/}): milestones of one player that a quest or a trophy
 * waits for. They are opened only here and nothing reads them to decide what a player may do. A gate says that something
 * happened, never at which tree or where. The player id goes only into Neroland Core's gate store.
 */
public final class TreeMilestones {

    public static final Identifier FIRST_SEED = gate("first_seed");
    public static final Identifier FOREST_KEEPER = gate("forest_keeper");
    public static final Identifier FIRST_GIFT = gate("first_gift");
    public static final Identifier FIRST_POD = gate("first_pod");
    public static final Identifier FIRST_GRAFT = gate("first_graft");
    public static final Identifier FIRST_CROSS = gate("first_cross");
    public static final Identifier FIRST_GROVE = gate("first_grove");
    /** A server setting can switch walking off, so nothing may wait for this one. */
    public static final Identifier FIRST_WALK = gate("first_walk");
    public static final Identifier FIRST_ELDER = gate("first_elder");
    public static final Identifier WOKEN_TREE = gate("woken_tree");
    public static final Identifier READ_RINGS = gate("read_rings");
    public static final Identifier FIRST_ANCESTOR = gate("first_ancestor");
    public static final Identifier HEART_REACHED = gate("heart_reached");

    /** The twelve living species. A species that a data pack adds has no gate. */
    static final List<String> SPECIES = List.of("heartoak", "veinroot", "larder_tree", "lantern_willow", "strider_elm",
            "hollowheart", "thornguard", "airbloom", "emberpalm", "frostspire", "voidbloom", "chimewood");

    private TreeMilestones() {
    }

    private static Identifier gate(String path) {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path);
    }

    /** A tree that becomes an elder counts for the owner of the Grovekeeper's Stone that guards it, never for whoever is near. */
    public static void init() {
        Groves.listen(new HeartListener() {
            @Override
            public void stage(HeartBlockEntity tree, Stage before, Stage now) {
                if (now.ordinal() >= Stage.ELDER.ordinal() && before.ordinal() < Stage.ELDER.ordinal()
                        && tree.getLevel() instanceof ServerLevel level) {
                    record(level.getServer(), GroveGuard.ownerOf(level, tree.getBlockPos()), FIRST_ELDER);
                }
            }
        });
    }

    /** Opened by planting a seed of {@code species}. */
    public static Identifier planted(String species) {
        return gate("planted_" + species);
    }

    /** Every record gate. */
    public static List<Identifier> all() {
        List<Identifier> out = new ArrayList<>(List.of(FIRST_SEED, FOREST_KEEPER, FIRST_GIFT, FIRST_POD, FIRST_GRAFT,
                FIRST_CROSS, FIRST_GROVE, FIRST_WALK, FIRST_ELDER, WOKEN_TREE, READ_RINGS, FIRST_ANCESTOR, HEART_REACHED));
        for (String species : SPECIES) {
            out.add(planted(species));
        }
        return out;
    }

    /** A player planted a seed. */
    public static void planted(ServerPlayer player, String species, SeedTraits traits) {
        record(player, FIRST_SEED);
        if (SPECIES.contains(species)) {
            record(player, planted(species));
        }
        if (traits.species().isEmpty() && (traits.leaves().isPresent() || traits.gift().isPresent())) {
            record(player, FIRST_CROSS);
        }
        MinecraftServer server = player.level().getServer();
        try {
            for (String each : SPECIES) {
                if (!ProgressionGates.isOpen(server, player.getUUID(), planted(each))) {
                    return;
                }
            }
        } catch (RuntimeException e) {
            NeroTreesTelemetry.captureHandledException(e, "progression", "all_species");
            return;
        }
        record(player, FOREST_KEEPER);
    }

    /** A player picked a gift. {@code tree} is the one it hung on, if it still stands. */
    public static void picked(ServerPlayer player, String gift, @Nullable HeartBlockEntity tree) {
        record(player, FIRST_GIFT);
        if (gift.equals("geode_pod")) {
            record(player, FIRST_POD);
        }
        if (tree != null) {
            met(player, tree);
        }
    }

    /** A player looked after a tree or read it: an elder counts. */
    public static void met(ServerPlayer player, HeartBlockEntity tree) {
        if (tree.data().stage.ordinal() >= Stage.ELDER.ordinal()) {
            record(player, FIRST_ELDER);
        }
    }

    public static void record(ServerPlayer player, Identifier gate) {
        record(player.level().getServer(), player.getUUID(), gate);
    }

    /** Opens {@code gate} for {@code player}, online or not. A failure never reaches the trees. */
    public static void record(MinecraftServer server, @Nullable UUID player, Identifier gate) {
        if (player == null) {
            return;
        }
        try {
            if (!ProgressionGates.isOpen(server, player, gate)) {
                ProgressionGates.open(server, player, gate);
            }
        } catch (RuntimeException e) {
            NeroTreesTelemetry.captureHandledException(e, "progression", "record_gate");
        }
    }
}
