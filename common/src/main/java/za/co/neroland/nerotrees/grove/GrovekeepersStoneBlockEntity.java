package za.co.neroland.nerotrees.grove;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.registry.content.GroveContent;

/** A stone in the world carries a number and nothing else; whose it is, only {@link GroveStore} knows. */
public class GrovekeepersStoneBlockEntity extends BlockEntity {

    private long id;

    public GrovekeepersStoneBlockEntity(BlockPos pos, BlockState state) {
        super(GroveContent.STONE.get(), pos, state);
    }

    public long id() {
        return id;
    }

    public boolean open() {
        return getBlockState().getValue(GrovekeepersStoneBlock.OPEN);
    }

    @Nullable UUID owner(ServerLevel in) {
        return GroveRecords.owner(in.getServer(), id);
    }

    void claim(ServerPlayer owner) {
        id = GroveRecords.claim(owner);
        setChanged();
    }

    void release(ServerLevel in) {
        GroveRecords.remove(in.getServer(), id);
        id = 0;
    }

    //? if >=1.21.5 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server) {
            release(server);
        }
    }
    //?}

    @Override
    public void setLevel(Level in) {
        super.setLevel(in);
        if (in instanceof ServerLevel server) {
            GroveGuard.joined(server, this);
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level instanceof ServerLevel server) {
            GroveGuard.joined(server, this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel server) {
            GroveGuard.left(server, this);
        }
    }

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        id = input.getLongOr("stone", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("stone", id);
    }
    //?} else {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        id = za.co.neroland.nerotrees.compat.Tags.large(tag, "stone", 0);
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("stone", id);
    }
    *///?}
}
