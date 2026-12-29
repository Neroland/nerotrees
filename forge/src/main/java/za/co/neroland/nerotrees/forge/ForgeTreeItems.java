package za.co.neroland.nerotrees.forge;

import java.util.EnumMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
//? if <1.21.6 {
/*import net.minecraftforge.common.MinecraftForge;
*///?}
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.hollow.RootHollowBlockEntity;

/** The Root Hollow with Forge's standard item handler: anything may take from it, nothing puts anything in. */
public final class ForgeTreeItems {

    private static final Identifier KEY = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "items");

    private ForgeTreeItems() {
    }

    public static void register() {
        //? if >=1.21.6 {
        AttachCapabilitiesEvent.BlockEntities.BUS.addListener(ForgeTreeItems::onAttach);
        //?} else {
        /*MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, ForgeTreeItems::onAttach);
        *///?}
    }

    //? if >=1.21.6 {
    private static void onAttach(AttachCapabilitiesEvent.BlockEntities event) {
    //?} else {
    /*private static void onAttach(AttachCapabilitiesEvent<BlockEntity> event) {
    *///?}
        BlockEntity be = event.getObject();
        if (be instanceof RootHollowBlockEntity hollow) {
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
            if (cap != net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER) {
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
