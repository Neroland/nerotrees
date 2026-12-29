package za.co.neroland.nerotrees.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.registry.content.GiftContent;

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
        ItemStorage.SIDED.registerForBlockEntity((hollow, side) -> ContainerStorage.of(hollow, side),
                GiftContent.HOLLOW.get());
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                NeroTreesCommon.registerCommands(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(NeroTreesCommon::onServerStarted);
        ServerTickEvents.END_SERVER_TICK.register(NeroTreesCommon::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(NeroTreesCommon::onServerStopping);
    }
}
