package za.co.neroland.nerotrees.neoforge;

//? if >=1.20.3 {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
//? if >=1.21.9 {
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
//?} else {
/*import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
*///?}

import za.co.neroland.nerotrees.registry.content.GiftContent;

/** The Root Hollow on NeoForge's standard item capability: anything may take from it, nothing puts anything in. */
public final class NeoForgeTreeItems {

    private NeoForgeTreeItems() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(NeoForgeTreeItems::onRegisterCapabilities);
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        //? if >=1.21.9 {
        event.registerBlockEntity(Capabilities.Item.BLOCK, GiftContent.HOLLOW.get(),
                (be, side) -> side != null ? new WorldlyContainerWrapper(be, side) : VanillaContainerWrapper.of(be));
        //?} else {
        /*event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GiftContent.HOLLOW.get(),
                (be, side) -> side != null ? new SidedInvWrapper(be, side) : new InvWrapper(be));
        *///?}
    }
}
//?} else {
/*import java.util.EnumMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.capabilities.Capability;
import net.neoforged.neoforge.common.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.common.util.LazyOptional;
import net.neoforged.neoforge.event.AttachCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.hollow.RootHollowBlockEntity;

public final class NeoForgeTreeItems {

    private static final ResourceLocation KEY = new ResourceLocation(NeroTreesCommon.MOD_ID, "items");

    private NeoForgeTreeItems() {
    }

    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addGenericListener(BlockEntity.class, NeoForgeTreeItems::onAttach);
    }

    private static void onAttach(AttachCapabilitiesEvent<BlockEntity> event) {
        if (event.getObject() instanceof RootHollowBlockEntity hollow) {
            Caps caps = new Caps(hollow);
            event.addCapability(KEY, caps);
            event.addListener(caps::invalidate);
        }
    }

    private static final class Caps implements ICapabilityProvider {
        private final RootHollowBlockEntity container;
        private final LazyOptional<IItemHandler> unsided;
        private final EnumMap<Direction, LazyOptional<IItemHandler>> sided = new EnumMap<>(Direction.class);

        Caps(RootHollowBlockEntity container) {
            this.container = container;
            this.unsided = LazyOptional.of(() -> new InvWrapper(container));
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            if (cap != net.neoforged.neoforge.common.capabilities.Capabilities.ITEM_HANDLER) {
                return LazyOptional.empty();
            }
            if (side == null) {
                return this.unsided.cast();
            }
            return this.sided.computeIfAbsent(side, d -> LazyOptional.of(() -> new SidedInvWrapper(this.container, d)))
                    .cast();
        }

        void invalidate() {
            this.unsided.invalidate();
            this.sided.values().forEach(LazyOptional::invalidate);
        }
    }
}
*///?}
