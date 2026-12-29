package za.co.neroland.nerotrees.gift;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}

import za.co.neroland.nerotrees.registry.content.GiftContent;

/** The raw ore in one pod. */
public class GeodePodBlockEntity extends BlockEntity {

    private static final String GIVES = "gives";

    private ItemStack content = ItemStack.EMPTY;

    public GeodePodBlockEntity(BlockPos pos, BlockState state) {
        super(GiftContent.GEODE_POD.get(), pos, state);
    }

    public ItemStack content() {
        return content;
    }

    void fill(ItemStack stack) {
        content = stack;
        setChanged();
    }

    ItemStack take() {
        ItemStack out = content;
        content = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    //? if >=1.21.5 {
    /** Its block is going for good: what is in it falls. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server && !content.isEmpty()) {
            Block.popResource(server, pos, take());
        }
    }
    //?}

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        content = input.read(GIVES, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!content.isEmpty()) {
            output.store(GIVES, ItemStack.OPTIONAL_CODEC, content);
        }
    }
    //?} else if >=1.20.5 {
    /*@Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        content = tag.contains(GIVES) ? ItemStack.parse(registries, za.co.neroland.nerotrees.compat.Tags.part(tag, GIVES))
                .orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!content.isEmpty()) {
            tag.put(GIVES, content.save(registries));
        }
    }
    *///?} else {
    /*@Override
    public void load(CompoundTag tag) {
        super.load(tag);
        content = ItemStack.of(tag.getCompound(GIVES));
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!content.isEmpty()) {
            tag.put(GIVES, content.save(new CompoundTag()));
        }
    }
    *///?}
}
