package za.co.neroland.nerotrees.neoforge;

//? if >=1.20.3 {
import net.minecraft.core.Direction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;
import za.co.neroland.nerolandcore.platform.NeoForgeFluidHandlers;
import za.co.neroland.nerolandcore.platform.NeoForgeFluidLookup;
import za.co.neroland.nerotrees.registry.content.GroveContent;

/** The Grove Tender's energy, water and slots, for pipes and machines of any mod. */
final class NeoForgeTreeCapabilities {

    private NeoForgeTreeCapabilities() {
    }

    static void register(IEventBus modEventBus) {
        modEventBus.addListener(NeoForgeTreeCapabilities::tender);
    }

    private static void tender(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(NeoForgeEnergyLookup.ENERGY, GroveContent.TENDER.get(), (be, side) -> be.energy());
        event.registerBlockEntity(NeoForgeFluidLookup.FLUID, GroveContent.TENDER.get(), (be, side) -> be.water());
        //? if >=1.21.9 {
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, GroveContent.TENDER.get(),
                (be, side) -> NeoForgeFluidHandlers.asResourceHandler(be.water()));
        event.registerBlockEntity(Capabilities.Item.BLOCK, GroveContent.TENDER.get(),
                (be, side) -> new net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper(be,
                        side == null ? Direction.UP : side));
        //?} else {
        /*event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, GroveContent.TENDER.get(),
                (be, side) -> NeoForgeFluidHandlers.asResourceHandler(be.water()));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GroveContent.TENDER.get(),
                (be, side) -> new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(be,
                        side == null ? Direction.UP : side));
        *///?}
    }
}
//?} else {
/*import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.capabilities.Capabilities;
import net.neoforged.neoforge.common.capabilities.Capability;
import net.neoforged.neoforge.common.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.common.util.LazyOptional;
import net.neoforged.neoforge.event.AttachCapabilitiesEvent;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.platform.NeoForgeEnergyLookup;
import za.co.neroland.nerolandcore.platform.NeoForgeFluidHandlers;
import za.co.neroland.nerolandcore.platform.NeoForgeFluidLookup;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.tender.GroveTenderBlockEntity;

// NeoForge 20.2: the Forge-style attach system, before the capability rework of 20.3.
final class NeoForgeTreeCapabilities {

    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "grove_tender");

    private NeoForgeTreeCapabilities() {
    }

    static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addGenericListener(BlockEntity.class, NeoForgeTreeCapabilities::attach);
    }

    private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        if (!(event.getObject() instanceof GroveTenderBlockEntity be)) {
            return;
        }
        LazyOptional<?> energy = LazyOptional.of(be::energy);
        LazyOptional<?> water = LazyOptional.of(be::water);
        LazyOptional<?> fluid = LazyOptional.of(() -> NeoForgeFluidHandlers.asResourceHandler(be.water()));
        LazyOptional<?> up = LazyOptional.of(
                () -> new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(be, Direction.UP));
        LazyOptional<?> down = LazyOptional.of(
                () -> new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(be, Direction.DOWN));
        event.addCapability(ID, new ICapabilityProvider() {
            @Override
            public <C> LazyOptional<C> getCapability(Capability<C> cap, @Nullable Direction side) {
                if (cap == Capabilities.ITEM_HANDLER) {
                    return (side == Direction.DOWN ? down : up).cast();
                }
                return cap == NeoForgeEnergyLookup.ENERGY ? energy.cast() : cap == NeoForgeFluidLookup.FLUID ? water.cast()
                        : cap == Capabilities.FLUID_HANDLER ? fluid.cast() : LazyOptional.empty();
            }
        });
        event.addListener(() -> java.util.List.of(energy, water, fluid, up, down).forEach(LazyOptional::invalidate));
    }
}
*///?}
