package za.co.neroland.nerotrees.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

import za.co.neroland.nerotrees.NeroTreesCommon;

/**
 * Fabric entry point for NeroTrees: common init (Fabric registers eagerly, so nothing needs attaching), then the
 * payloads on {@code nerotrees:main} and the server lifecycle.
 */
public final class NeroTreesFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        NeroTreesCommon.LOGGER.info("[NeroTrees] Fabric bootstrap");
        NeroTreesCommon.init();
        FabricTreeNetwork.registerCommon();
        ServerLifecycleEvents.SERVER_STARTED.register(NeroTreesCommon::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(NeroTreesCommon::onServerStopping);
    }
}
