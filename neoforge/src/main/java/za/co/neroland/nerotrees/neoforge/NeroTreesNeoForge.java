package za.co.neroland.nerotrees.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;

import za.co.neroland.nerotrees.NeroTreesCommon;

/** NeoForge entry point for NeroTrees. */
@Mod(NeroTreesCommon.MOD_ID)
public final class NeroTreesNeoForge {

    public NeroTreesNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        NeroTreesCommon.LOGGER.info("[NeroTrees] NeoForge bootstrap");
        NeroTreesCommon.init();
        // Common init created NeroTrees' deferred registers through Core's registration seam; this attaches
        // them to our mod event bus.
        RegistrationProvider.attach(modEventBus);
        NeoForgeTreeNetwork.register(modEventBus);
        NeoForgeTreeItems.register(modEventBus);
        NeoForgeTreeCapabilities.register(modEventBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.server.ServerStartedEvent event) ->
                        NeroTreesCommon.onServerStarted(event.getServer()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.RegisterCommandsEvent event) ->
                        NeroTreesCommon.registerCommands(event.getDispatcher()));
        //? if >=1.20.5 {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) ->
                        NeroTreesCommon.onServerTick(event.getServer()));
        //?} else {
        /*// Before 1.20.5 the server tick is one event with a phase.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.TickEvent.ServerTickEvent event) -> {
                    if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                        NeroTreesCommon.onServerTick(event.getServer());
                    }
                });
        *///?}
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.server.ServerStoppingEvent event) ->
                        NeroTreesCommon.onServerStopping(event.getServer()));
        // Client-only wiring; never loaded on a dedicated server.
        //? if >=1.21.9 {
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
        //?} else {
        /*if (FMLEnvironment.dist == Dist.CLIENT) {
        *///?}
            NeoForgeClientSetup.init(modEventBus, modContainer);
        }
    }
}
