package za.co.neroland.nerotrees.compat;

import java.util.List;
import java.util.stream.Stream;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * What trees and doors ask of other Neroland mods, by their public classes. Each {@code *Bridge} is the only class that
 * names the types of its mod and is touched only while that mod is there.
 */
public final class Siblings {

    static final Sibling NEROSPACE = new Sibling("nerospace");
    static final Sibling NEROTECH = new Sibling("nerotech");
    static final Sibling NEROSECURITY = new Sibling("nerosecurity");
    static final Sibling NEROCREATURES = new Sibling("nerocreatures");

    private Siblings() {
    }

    /** Common init step 5. */
    public static void init() {
        NEROSPACE.init();
        NEROTECH.init();
        NEROSECURITY.init();
        NEROCREATURES.init();
    }

    /** Nerospace: makes the ground round {@code center} friendlier, up to {@code stage} (1 to 3). */
    public static void terraform(ServerLevel level, Identifier id, BlockPos center, int radius, int stage) {
        NEROSPACE.ask(false, () -> NerospaceBridge.terraform(level, id, center, radius, stage));
    }

    /** Nerospace: the ground is again what it was without this tree. */
    public static void barren(ServerLevel level, Identifier id) {
        NEROSPACE.ask(false, () -> NerospaceBridge.barren(level, id));
    }

    /** NeroTech: takes up to {@code amount} of the pollution round {@code pos} away. How much it was. */
    public static int scrub(ServerLevel level, BlockPos pos, int amount) {
        return NEROTECH.ask(0, () -> NeroTechBridge.scrub(level, pos, amount));
    }

    /** NeroSecurity: whether this player may open what stands there. */
    public static boolean mayOpen(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return NEROSECURITY.ask(true, () -> NeroSecurityBridge.mayOpen(player, level, pos));
    }

    /** NeroCreatures: a grove has had a day of this {@code health} (0 to 1), which is good for the wild round it. */
    public static void goodDay(ServerLevel level, BlockPos grove, double health) {
        NEROCREATURES.ask(false, () -> {
            NeroCreaturesBridge.goodDay(level, grove, health);
            return true;
        });
    }

    /** NeroCreatures: offers the air on top of a bough to whatever nests in the wild. Whether something moved in. */
    public static boolean offerBough(ServerLevel level, BlockPos site) {
        return NEROCREATURES.ask(false, () -> NeroCreaturesBridge.offerBough(level, site));
    }

    /** Whether anybody would hear of the two above. */
    public static boolean wild() {
        return NEROCREATURES.ask(false, () -> true);
    }

    /** The installed mods that NeroTrees goes on without, because a call to them failed. */
    public static List<String> failed() {
        return Stream.of(NEROSPACE, NEROTECH, NEROSECURITY, NEROCREATURES).filter(Sibling::failed).map(Sibling::toString).toList();
    }
}
