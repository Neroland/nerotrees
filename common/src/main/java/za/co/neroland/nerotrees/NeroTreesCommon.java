package za.co.neroland.nerotrees;

import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.network.TreeNetwork;
import za.co.neroland.nerotrees.platform.Services;
import za.co.neroland.nerotrees.registry.ModCreativeTab;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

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

        // 3. Content registries, in dependency order: data components, blocks, block entities, entities, items and
        //    menus come here with the first living tree; the creative tab stays last.
        ModCreativeTab.init();

        // 4. Player data (reserved): every store that names a player registers its eraser and exporter with Neroland
        //    Core here. There is none yet.
        // 5. Integrations through Neroland Core's APIs (reserved).
        // 6. Network payloads on NeroTrees' own channel, nerotrees:main. Each loader registers the declared
        //    payloads right after this init returns.
        TreeNetwork.init();
        // 7. The NeroLink module (reserved): it goes last and swallows its own failures.
    }

    /** Each loader calls this once the server has started. */
    public static void onServerStarted(MinecraftServer server) {
        // Reserved: the index of living trees starts here.
    }

    /** Each loader calls this when the server is stopping. */
    public static void onServerStopping(MinecraftServer server) {
        // Reserved: the index of living trees is dropped here.
    }
}
