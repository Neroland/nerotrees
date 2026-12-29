package za.co.neroland.nerotrees.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.4 {
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
*///?}

import za.co.neroland.nerotrees.client.HeartRenderer;
import za.co.neroland.nerotrees.client.MovingTreeRenderer;
import za.co.neroland.nerotrees.client.TreeClient;
import za.co.neroland.nerotrees.registry.content.MoveContent;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;

/** Fabric client entry point: the clientbound payload receivers, the client tick, the commands and the renderer. */
public final class NeroTreesFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricTreeNetwork.registerClient();
        TreeClient.init();
        ClientTickEvents.END_CLIENT_TICK.register(client -> TreeClient.tick());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> TreeClient.commands(dispatcher));
        //? if >=26.4 {
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                ResourceKey.create(ClientRegistries.BLOCK_ENTITY_RENDERER,
                        BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(SpeciesContent.HEART.get())),
                HeartRenderer.provider());
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,
                ResourceKey.create(ClientRegistries.ENTITY_RENDERER,
                        BuiltInRegistries.ENTITY_TYPE.getKey(MoveContent.MOVING_TREE.get())),
                MovingTreeRenderer.provider());
        //?} else {
        /*BlockEntityRendererRegistry.register(SpeciesContent.HEART.get(), context -> new HeartRenderer());
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(MoveContent.MOVING_TREE.get(),
                MovingTreeRenderer::new);
        *///?}
    }
}
