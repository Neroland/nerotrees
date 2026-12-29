package za.co.neroland.nerotrees.fabric;

import net.fabricmc.api.ClientModInitializer;

/** Fabric client entry point: the clientbound payload receivers. Screens and renderers join here with the first living tree. */
public final class NeroTreesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricTreeNetwork.registerClient();
    }
}
