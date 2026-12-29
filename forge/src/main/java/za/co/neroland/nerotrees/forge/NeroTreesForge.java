package za.co.neroland.nerotrees.forge;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;

import za.co.neroland.nerotrees.NeroTreesCommon;

/** MinecraftForge entry point for NeroTrees. */
@Mod(NeroTreesCommon.MOD_ID)
public final class NeroTreesForge {

    //? if >=1.20.5 {
    public NeroTreesForge(FMLJavaModLoadingContext context) {
    //?} else {
    /*public NeroTreesForge() {
        FMLJavaModLoadingContext context = FMLJavaModLoadingContext.get();
    *///?}
        NeroTreesCommon.LOGGER.info("[NeroTrees] Forge bootstrap");
        NeroTreesCommon.init();
        // Forge seals the channel at build(), so the payloads are registered straight after common init.
        ForgeTreeNetwork.register();
        ForgeTreeItems.register();
        ForgeTreeCapabilities.register();
        // Common init created NeroTrees' deferred registers through Core's registration seam; this attaches
        // them to our mod bus group.
        //? if >=1.21.6 {
        RegistrationProvider.attach(context.getModBusGroup());
        //?} else {
        /*RegistrationProvider.attach(context.getModEventBus());
        *///?}
        //? if >=1.21.6 {
        net.minecraftforge.event.RegisterCommandsEvent.BUS.addListener(
                event -> NeroTreesCommon.registerCommands(event.getDispatcher()));
        net.minecraftforge.event.server.ServerStartedEvent.BUS.addListener(
                event -> NeroTreesCommon.onServerStarted(event.getServer()));
        net.minecraftforge.event.server.ServerStoppingEvent.BUS.addListener(
                event -> NeroTreesCommon.onServerStopping(event.getServer()));
        //?} else {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.server.ServerStartedEvent event) ->
                        NeroTreesCommon.onServerStarted(event.getServer()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.server.ServerStoppingEvent event) ->
                        NeroTreesCommon.onServerStopping(event.getServer()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.RegisterCommandsEvent event) ->
                        NeroTreesCommon.registerCommands(event.getDispatcher()));
        *///?}
        // A block of its own: Stonecutter does not open a branch that holds another condition.
        //? if >=1.21.9 {
        net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(
                event -> NeroTreesCommon.onServerTick(event.server()));
        //?} else if >=1.21.6 {
        /*net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(
                event -> NeroTreesCommon.onServerTick(event.getServer()));
        *///?} else if >=1.20.4 {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.TickEvent.ServerTickEvent.Post event) ->
                        NeroTreesCommon.onServerTick(event.getServer()));
        *///?} else {
        /*// Before 1.20.4 (Forge 49.0) the server tick is one event with a phase.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.TickEvent.ServerTickEvent event) -> {
                    if (event.phase == net.minecraftforge.event.TickEvent.Phase.END) {
                        NeroTreesCommon.onServerTick(event.getServer());
                    }
                });
        *///?}
        // Client-only wiring; never loaded on a dedicated server.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientSetup.init(context);
        }
    }
}
