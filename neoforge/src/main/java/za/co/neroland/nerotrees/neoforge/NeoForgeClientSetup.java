package za.co.neroland.nerotrees.neoforge;

//? if >=26.4 {
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
//?} else {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

import za.co.neroland.nerotrees.client.BlockTints;
import za.co.neroland.nerotrees.client.HeartRenderer;
import za.co.neroland.nerotrees.client.MovingTreeRenderer;
import za.co.neroland.nerotrees.client.TreeClient;
import za.co.neroland.nerotrees.registry.content.MoveContent;
import za.co.neroland.nerotrees.client.screen.SettingsScreen;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;

/** NeoForge client wiring: the client tick, the commands and the renderer. Only loaded on a physical client. */
final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    static void init(IEventBus modEventBus, ModContainer container) {
        TreeClient.init();
        // The mod list opens the settings screen.
        //? if >=1.20.5 {
        container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                (net.neoforged.neoforge.client.gui.IConfigScreenFactory) (mod, parent) -> new SettingsScreen(parent));
        //?} else {
        /*container.registerExtensionPoint(net.neoforged.neoforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new net.neoforged.neoforge.client.ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new SettingsScreen(parent)));
        *///?}
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) -> TreeClient.commands(event.getDispatcher()));
        //? if >=1.20.5 {
        NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> TreeClient.tick());
        //?} else {
        /*// Before 1.20.5 the client tick is one event with a phase.
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.TickEvent.ClientTickEvent event) -> {
            if (event.phase == net.neoforged.neoforge.event.TickEvent.Phase.END) {
                TreeClient.tick();
            }
        });
        *///?}
        //? if >=26.4 {
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.BLOCK_ENTITY_RENDERER,
                helper -> helper.register(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(SpeciesContent.HEART.get()),
                        HeartRenderer.provider())));
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.ENTITY_RENDERER,
                helper -> helper.register(BuiltInRegistries.ENTITY_TYPE.getKey(MoveContent.MOVING_TREE.get()),
                        MovingTreeRenderer.provider())));
        //?} else {
        /*modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(
                SpeciesContent.HEART.get(), context -> new HeartRenderer()));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(
                MoveContent.MOVING_TREE.get(), MovingTreeRenderer::new));
        *///?}
        //? if <26.1 {
        /*modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() ->
                za.co.neroland.nerotrees.client.Layers.register(
                        net.minecraft.client.renderer.ItemBlockRenderTypes::setRenderLayer)));
        *///?}
        //? if >=26.1 {
        modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.BlockTintSources event) ->
                BlockTints.register((tint, blocks) -> event.register(java.util.List.of(tint), blocks)));
        //?} else {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) ->
                BlockTints.register(event::register));
        *///?}
        //? if >=26.4 {
        modEventBus.addListener((RegisterEvent event) -> event.register(ClientRegistries.MENU_SCREEN,
                helper -> TreeClient.screens(new TreeClient.Screens() {
                    @Override
                    public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void register(MenuType<M> type,
                            TreeClient.ScreenMaker<M, S> screen) {
                        helper.register(BuiltInRegistries.MENU.getKey(type),
                                (MenuScreens.ScreenConstructor<M, S>) screen::create);
                    }
                })));
        //?} else if >=1.20.4 {
        /*modEventBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
                TreeClient.screens(new TreeClient.Screens() {
                    @Override
                    public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void register(MenuType<M> type,
                            TreeClient.ScreenMaker<M, S> screen) {
                        event.register(type, screen::create);
                    }
                }));
        *///?} else {
        /*modEventBus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(() ->
                TreeClient.screens(new TreeClient.Screens() {
                    @Override
                    public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void register(MenuType<M> type,
                            TreeClient.ScreenMaker<M, S> screen) {
                        net.minecraft.client.gui.screens.MenuScreens.register(type, screen::create);
                    }
                })));
        *///?}
    }
}
