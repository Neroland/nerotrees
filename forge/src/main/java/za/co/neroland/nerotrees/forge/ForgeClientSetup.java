package za.co.neroland.nerotrees.forge;

//? if >=26.4 {
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import net.minecraftforge.client.event.EntityRenderersEvent;
*///?}
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import za.co.neroland.nerotrees.client.BlockTints;
import za.co.neroland.nerotrees.client.HeartRenderer;
import za.co.neroland.nerotrees.client.MovingTreeRenderer;
import za.co.neroland.nerotrees.client.TreeClient;
import za.co.neroland.nerotrees.registry.content.MoveContent;
import za.co.neroland.nerotrees.client.screen.SettingsScreen;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;

/**
 * Forge client wiring: the client tick, the commands and the renderer. Forge 26.4 freezes the client registries before
 * mods load and fires no register event for them, so they are opened just long enough to add ours, as Neroland Core
 * does. Only loaded on a physical client.
 */
final class ForgeClientSetup {

    private ForgeClientSetup() {
    }

    static void init(FMLJavaModLoadingContext context) {
        TreeClient.init();
        //? if >=26.1 {
        net.minecraftforge.client.event.RegisterColorHandlersEvent.Block.BUS.addListener(event -> BlockTints.register(
                (tint, blocks) -> event.getBlockColors().register(java.util.List.of(tint), blocks)));
        //?} else if >=1.21.9 {
        /*net.minecraftforge.client.event.RegisterColorHandlersEvent.Block.BUS.addListener(
                event -> BlockTints.register(event::register));
        *///?} else if >=1.21.6 {
        /*net.minecraftforge.client.event.RegisterColorHandlersEvent.Block.getBus(context.getModBusGroup()).addListener(
                event -> BlockTints.register(event::register));
        *///?} else {
        /*context.getModEventBus().addListener(
                (net.minecraftforge.client.event.RegisterColorHandlersEvent.Block event) ->
                        BlockTints.register(event::register));
        *///?}
        // The mod list opens the settings screen.
        //? if >=1.20.5 {
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
        //?} else {
        /*net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
        *///?}
                () -> new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new SettingsScreen(parent)));
        //? if >=1.21.6 {
        RegisterClientCommandsEvent.BUS.addListener(event -> TreeClient.commands(event.getDispatcher()));
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> TreeClient.tick());
        //?} else {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (RegisterClientCommandsEvent event) -> TreeClient.commands(event.getDispatcher()));
        *///?}
        // Separate blocks rather than nested ones: Stonecutter does not open a branch that holds a nested condition.
        //? if >=1.20.4 <1.21.6 {
        /*net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (TickEvent.ClientTickEvent.Post event) -> TreeClient.tick());
        *///?} else if <1.20.4 {
        /*// Before 1.20.4 (Forge 49.0) the client tick is one event with a phase.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                TreeClient.tick();
            }
        });
        *///?}
        //? if >=26.4 {
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(
                event -> event.enqueueWork(ForgeClientSetup::register));
        //?} else if >=1.21.9 {
        /*EntityRenderersEvent.RegisterRenderers.BUS.addListener(ForgeClientSetup::renderers);
        *///?} else if >=1.21.6 {
        /*// Before 1.21.9 the renderer event is on the mod bus group.
        EntityRenderersEvent.RegisterRenderers.getBus(context.getModBusGroup()).addListener(ForgeClientSetup::renderers);
        *///?} else {
        /*context.getModEventBus().addListener(ForgeClientSetup::renderers);
        *///?}
        // The layers of the lines before 26.1.
        //? if <1.21.6 {
        /*context.getModEventBus().addListener((FMLClientSetupEvent event) -> event.enqueueWork(() ->
                za.co.neroland.nerotrees.client.Layers.register(
                        net.minecraft.client.renderer.ItemBlockRenderTypes::setRenderLayer)));
        *///?} else if <26.1 {
        /*FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(event -> event.enqueueWork(() ->
                za.co.neroland.nerotrees.client.Layers.register(
                        net.minecraft.client.renderer.ItemBlockRenderTypes::setRenderLayer)));
        *///?}
        // The screens of the lines before 26.4.
        //? if <1.21.6 {
        /*context.getModEventBus().addListener(
                (FMLClientSetupEvent event) -> event.enqueueWork(ForgeClientSetup::register));
        *///?} else if <26.4 {
        /*FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(
                event -> event.enqueueWork(ForgeClientSetup::register));
        *///?}
    }

    //? if >=26.4 {
    private static void register() {
        add(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(SpeciesContent.HEART.get()), HeartRenderer.provider());
        add(BuiltInClientRegistries.ENTITY_RENDERER,
                BuiltInRegistries.ENTITY_TYPE.getKey(MoveContent.MOVING_TREE.get()), MovingTreeRenderer.provider());
        TreeClient.screens(new TreeClient.Screens() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void register(MenuType<M> type,
                    TreeClient.ScreenMaker<M, S> screen) {
                add(BuiltInClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type),
                                (MenuScreens.ScreenConstructor<M, S>) screen::create);
            }
        });
    }

    private static <T> void add(Registry<T> registry, net.minecraft.resources.Identifier id, T value) {
        MappedRegistry<T> mapped = (MappedRegistry<T>) registry;
        mapped.unfreeze();
        try {
            Registry.register(mapped, id, value);
        } finally {
            mapped.freeze();
        }
    }
    //?} else {
    /*private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SpeciesContent.HEART.get(), context -> new HeartRenderer());
        event.registerEntityRenderer(MoveContent.MOVING_TREE.get(), MovingTreeRenderer::new);
    }

    private static void register() {
        TreeClient.screens(new TreeClient.Screens() {
            @Override
            public <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void register(MenuType<M> type,
                    TreeClient.ScreenMaker<M, S> screen) {
                net.minecraft.client.gui.screens.MenuScreens.register(type, screen::create);
            }
        });
    }
    *///?}
}
