package za.co.neroland.nerotrees.forge;

import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
//? if <1.21.6 {
/*import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
*///?}
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.fluid.NeroFluidStorage;
import za.co.neroland.nerolandcore.platform.ForgeEnergyLookup;
import za.co.neroland.nerolandcore.platform.ForgeFluidHandlers;
import za.co.neroland.nerolandcore.platform.ForgeFluidLookup;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.tender.GroveTenderBlockEntity;

/** The Grove Tender's energy, water and slots, for pipes and machines of any mod. */
final class ForgeTreeCapabilities {

    private static final Identifier ID = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "grove_tender");

    private ForgeTreeCapabilities() {
    }

    static void register() {
        //? if >=1.21.6 {
        AttachCapabilitiesEvent.BlockEntities.BUS.addListener(ForgeTreeCapabilities::attach);
        //?} else {
        /*MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, ForgeTreeCapabilities::attach);
        *///?}
    }

    //? if >=1.21.6 {
    private static void attach(AttachCapabilitiesEvent.BlockEntities event) {
    //?} else {
    /*private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
    *///?}
        if (event.getObject() instanceof GroveTenderBlockEntity be) {
            Caps caps = new Caps(be);
            event.addCapability(ID, caps);
            event.addListener(caps::invalidate);
        }
    }

    private static final class Caps implements ICapabilityProvider {

        private final LazyOptional<NeroEnergyStorage> energy;
        private final LazyOptional<NeroFluidStorage> water;
        private final LazyOptional<IFluidHandler> fluid;
        private final LazyOptional<IItemHandler> in;
        private final LazyOptional<IItemHandler> out;

        Caps(GroveTenderBlockEntity be) {
            energy = LazyOptional.of(be::energy);
            water = LazyOptional.of(be::water);
            fluid = LazyOptional.of(() -> ForgeFluidHandlers.asFluidHandler(be.water()));
            in = LazyOptional.of(() -> new SidedInvWrapper(be, Direction.UP));
            out = LazyOptional.of(() -> new SidedInvWrapper(be, Direction.DOWN));
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            if (cap == ForgeCapabilities.ITEM_HANDLER) {
                return (side == Direction.DOWN ? out : in).cast();
            }
            return cap == ForgeEnergyLookup.ENERGY ? energy.cast() : cap == ForgeFluidLookup.FLUID ? water.cast()
                    : cap == ForgeCapabilities.FLUID_HANDLER ? fluid.cast() : LazyOptional.empty();
        }

        void invalidate() {
            List.of(energy, water, fluid, in, out).forEach(LazyOptional::invalidate);
        }
    }
}
