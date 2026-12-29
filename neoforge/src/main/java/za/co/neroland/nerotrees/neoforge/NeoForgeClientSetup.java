package za.co.neroland.nerotrees.neoforge;

//? if >=26.4 {
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
//?} else {
/*import net.neoforged.neoforge.client.event.EntityRenderersEvent;
*///?}
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

import za.co.neroland.nerotrees.client.HeartRenderer;
import za.co.neroland.nerotrees.client.MovingTreeRenderer;
import za.co.neroland.nerotrees.client.TreeClient;
import za.co.neroland.nerotrees.registry.content.MoveContent;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;

/** NeoForge client wiring: the client tick, the commands and the renderer. Only loaded on a physical client. */
final class NeoForgeClientSetup {

    private NeoForgeClientSetup() {
    }

    static void init(IEventBus modEventBus) {
        TreeClient.init();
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
    }
}
