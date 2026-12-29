package za.co.neroland.nerotrees.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=26.4 {
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
//?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
*///?}

import za.co.neroland.nerotrees.client.BlockTints;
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
        //? if >=1.21.6 <26.1 {
        /*za.co.neroland.nerotrees.client.Layers.register(
                net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap::putBlock);
        *///?} else if <1.21.6 {
        /*za.co.neroland.nerotrees.client.Layers.register(
                net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE::putBlock);
        *///?}
        TreeClient.screens(new TreeClient.Screens() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void register(MenuType<M> type,
                    TreeClient.ScreenMaker<M, S> screen) {
                //? if >=26.4 {
                MenuScreens.ScreenConstructor<M, S> maker = screen::create;
                Registry.register(BuiltInClientRegistries.MENU_SCREEN, ResourceKey.create(ClientRegistries.MENU_SCREEN,
                        BuiltInRegistries.MENU.getKey(type)), maker);
                //?} else {
                /*MenuScreens.register(type, screen::create);
                *///?}
            }
        });
        //? if >=26.1 {
        BlockTints.register((tint, blocks) -> net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry
                .register(java.util.List.of(tint), blocks));
        //?} else {
        /*BlockTints.register(net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry.BLOCK::register);
        *///?}
    }
}
