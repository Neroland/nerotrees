package za.co.neroland.nerotrees.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.tender.GroveTenderBlockEntity;

/**
 * The Grove Tender on Forge. Forge gives every {@code BaseContainerBlockEntity} an item handler of its own that knows
 * no sides and answers before an attached capability is asked, so a hopper below would empty the slots that are only
 * for putting things in. This one answers with the machine's own rules instead.
 */
public final class ForgeGroveTender extends GroveTenderBlockEntity {

    /** Every side follows the same rules, so one handler does for all of them. */
    private LazyOptional<IItemHandler> slots = slots();

    public ForgeGroveTender(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    private LazyOptional<IItemHandler> slots() {
        return LazyOptional.of(() -> new SidedInvWrapper(this, Direction.UP));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && !isRemoved()) {
            return slots.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        slots.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        slots = slots();
    }
}
