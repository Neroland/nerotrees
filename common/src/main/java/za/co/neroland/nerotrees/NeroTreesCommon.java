package za.co.neroland.nerotrees;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import za.co.neroland.nerotrees.command.TreeCommands;
import za.co.neroland.nerotrees.ancestor.Openings;
import za.co.neroland.nerotrees.compat.LeafFinishes;
import za.co.neroland.nerotrees.compat.Siblings;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.data.TreePlayerData;
import za.co.neroland.nerotrees.forest.ForestTies;
import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.graft.Crossing;
import za.co.neroland.nerotrees.graft.Grafting;
import za.co.neroland.nerotrees.grove.WildLife;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.job.Jobs;
import za.co.neroland.nerotrees.knot.Whisper;
import za.co.neroland.nerotrees.link.TreeLinkModule;
import za.co.neroland.nerotrees.move.Moves;
import za.co.neroland.nerotrees.network.SpeciesSync;
import za.co.neroland.nerotrees.network.TreeNetwork;
import za.co.neroland.nerotrees.ore.OreRoots;
import za.co.neroland.nerotrees.platform.Services;
import za.co.neroland.nerotrees.registry.ModCreativeTab;
import za.co.neroland.nerotrees.registry.ModDataComponents;
import za.co.neroland.nerotrees.registry.content.AncestorContent;
import za.co.neroland.nerotrees.registry.ModMenus;
import za.co.neroland.nerotrees.registry.content.GiftContent;
import za.co.neroland.nerotrees.registry.content.GroveContent;
import za.co.neroland.nerotrees.registry.content.MoveContent;
import za.co.neroland.nerotrees.registry.content.RingContent;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;
import za.co.neroland.nerotrees.registry.content.WildContent;
import za.co.neroland.nerotrees.room.RoomKeeper;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;
import za.co.neroland.nerotrees.wake.WokenGifts;

/**
 * Loader-agnostic entry point for NeroTrees. Each loader entry point (Fabric / Forge / NeoForge) calls
 * {@link #init()} once during mod construction.
 *
 * <p>The ordering below is not cosmetic. Fabric registers <em>eagerly</em> (the moment a registry class is
 * touched), so anything that must exist before something else has to be listed before it, on every loader. Later
 * phases fill the reserved steps; nobody inserts work wherever is convenient.
 */
public final class NeroTreesCommon {

    public static final String MOD_ID = "nerotrees";
    public static final Logger LOGGER = LoggerFactory.getLogger("NeroTrees");

    private NeroTreesCommon() {
    }

    /** Called once per loader during mod construction. */
    public static void init() {
        LOGGER.info("[NeroTrees] common init");

        // 0. Platform seams (PlatformInfo, NetworkPlatform), resolved here during construction and never lazily on a tick path.
        Services.init();

        // 1. Config first: everything below reads it, including telemetry's opt-out flag.
        NeroTreesConfig.init();

        // 2. Anonymous, NeroTrees-only crash reporting (opt-out via telemetryEnabled=false). A build whose DSN is
        //    the placeholder stays inert (see NeroTreesTelemetry's PLACEHOLDER_DSN guard).
        NeroTreesTelemetry.init();

        // 3. Content registries: data components, then one family after the other (registry/content; each registers its
        //    blocks before its block entities and items); the creative tab stays last.
        ModDataComponents.init();
        SpeciesContent.init();
        GiftContent.init();
        AncestorContent.init();
        MoveContent.init();
        RingContent.init();
        GroveContent.init();
        WildContent.init();
        ModMenus.init();
        ModCreativeTab.init();
        Groves.init();
        Groves.listen(new Gifts());
        Groves.listen(new WokenGifts());
        Whisper.ripe(tree -> tree.getLevel() instanceof ServerLevel level && Gifts.count(level, tree)[0] > 0);
        Groves.listen(new Grafting());
        Groves.listen(new Crossing());
        Groves.listen(new OreRoots());
        Groves.listen(new Jobs());
        Groves.listen(new RoomKeeper());
        Groves.listen(new WildLife());
        Openings.init();
        Moves.init();

        // 4. Player data: the one store that names players registers its eraser and exporter with Neroland Core.
        TreePlayerData.init();
        // 5. Integrations: colours in Neroland Core's palette, and the other Neroland mods, where they are installed.
        LeafFinishes.init();
        Siblings.init();
        // Milestones, the map and what the companion app sees.
        ForestTies.init();
        // 6. Network payloads on NeroTrees' own channel, nerotrees:main. Each loader registers the declared
        //    payloads right after this init returns.
        TreeNetwork.init();
        //? if >=26.3 {
        za.co.neroland.nerotrees.demo.NeroTreesDemoModule.register();
        //?}
        // 7. The NeroLink module : it goes last and swallows its own failures.
        TreeLinkModule.init();
    }

    /** Each loader calls this once the server has started. */
    public static void onServerStarted(MinecraftServer server) {
        ForestTies.started(server);
    }

    /** Each loader calls this at the end of every server tick. */
    public static void onServerTick(MinecraftServer server) {
        SpeciesSync.tick(server);
        Groves.tick(server);
        ForestTies.tick(server);
    }

    /** Each loader calls this when commands are registered. */
    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        TreeCommands.register(dispatcher);
    }

    /** Each loader calls this when the server is stopping. */
    public static void onServerStopping(MinecraftServer server) {
        ForestTies.stopping();
        Openings.stop();
        Moves.stop(server);
        Groves.stop();
        OreRoots.forget();
        Jobs.forget();
        GroveContent.forget();
    }
}
