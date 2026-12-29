package za.co.neroland.nerotrees.tender;

import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import za.co.neroland.nerolandcore.fluid.NeroFluidStorage;

/** A Tender's water. Pipes fill it; nothing but its trees gets any out. */
final class WaterTank implements NeroFluidStorage {

    private final Runnable changed;
    private int amount;

    WaterTank(Runnable changed) {
        this.changed = changed;
    }

    @Override
    public Fluid getFluid() {
        return amount > 0 ? Fluids.WATER : Fluids.EMPTY;
    }

    @Override
    public long getAmount() {
        return amount;
    }

    @Override
    public long getCapacity() {
        return TenderRules.TANK;
    }

    @Override
    public long fill(Fluid fluid, long more, boolean simulate) {
        long taken = fluid == Fluids.WATER ? Math.max(0, Math.min(more, TenderRules.TANK - amount)) : 0;
        if (taken > 0 && !simulate) {
            set(amount + (int) taken);
            changed.run();
        }
        return taken;
    }

    @Override
    public long drain(long less, boolean simulate) {
        return 0;
    }

    boolean use(int less) {
        if (amount < less) {
            return false;
        }
        amount -= less;
        changed.run();
        return true;
    }

    int amount() {
        return amount;
    }

    void set(int now) {
        amount = Math.max(0, Math.min(TenderRules.TANK, now));
    }
}
