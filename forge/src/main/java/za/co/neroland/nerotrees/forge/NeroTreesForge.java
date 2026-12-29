package za.co.neroland.nerotrees.forge;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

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
        // Common init created NeroTrees' deferred registers through Core's registration seam; this attaches
        // them to our mod bus group.
        //? if >=1.21.6 {
        RegistrationProvider.attach(context.getModBusGroup());
        //?} else {
        /*RegistrationProvider.attach(context.getModEventBus());
        *///?}
        //? if >=1.21.6 {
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
        *///?}
    }
}
