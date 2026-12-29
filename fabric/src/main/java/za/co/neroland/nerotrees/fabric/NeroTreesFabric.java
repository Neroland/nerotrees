package za.co.neroland.nerotrees.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.world.level.levelgen.GenerationStep;
import za.co.neroland.nerolandcore.platform.FabricEnergyLookup;
import za.co.neroland.nerolandcore.platform.FabricFluidHandlers;
import za.co.neroland.nerolandcore.platform.FabricFluidLookup;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.registry.content.AncestorContent;
import za.co.neroland.nerotrees.registry.content.GiftContent;
import za.co.neroland.nerotrees.registry.content.GroveContent;
import za.co.neroland.nerotrees.registry.content.WildContent;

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
        BiomeModifications.addFeature(BiomeSelectors.tag(AncestorContent.ROOTS_REACH), GenerationStep.Decoration.FLUID_SPRINGS,
                AncestorContent.WILD_ANCESTOR);
        tender();
        BiomeModifications.addFeature(BiomeSelectors.tag(WildContent.GROWS_WILD), GenerationStep.Decoration.FLUID_SPRINGS,
                WildContent.WILD_TREE);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                NeroTreesCommon.registerCommands(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(NeroTreesCommon::onServerStarted);
        ServerTickEvents.END_SERVER_TICK.register(NeroTreesCommon::onServerTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(NeroTreesCommon::onServerStopping);
    }

    /** The Grove Tender's energy, water and slots, for pipes and machines of any mod. */
    private static void tender() {
        FabricEnergyLookup.ENERGY.registerForBlockEntity((be, side) -> be.energy(), GroveContent.TENDER.get());
        FabricFluidLookup.FLUID.registerForBlockEntity((be, side) -> be.water(), GroveContent.TENDER.get());
        FluidStorage.SIDED.registerForBlockEntity((be, side) -> FabricFluidHandlers.asFluidStorage(be.water()),
                GroveContent.TENDER.get());
        ItemStorage.SIDED.registerForBlockEntity((be, side) -> ContainerStorage.of(be, side), GroveContent.TENDER.get());
    }
}
