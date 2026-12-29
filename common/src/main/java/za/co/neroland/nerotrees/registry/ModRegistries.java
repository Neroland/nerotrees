package za.co.neroland.nerotrees.registry;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import za.co.neroland.nerolandcore.registry.PropertiesCompat;
import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.item.TreeBlockItem;

/**
 * The registries every family in {@code registry/content} fills. A family is one class with a static {@code init()} that
 * {@link NeroTreesCommon#init()} calls; it registers blocks, then its block entity types, then items.
 */
public final class ModRegistries {

    public static final RegistrationProvider<Block> BLOCKS =
            RegistrationProvider.get(Registries.BLOCK, NeroTreesCommon.MOD_ID);
    public static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, NeroTreesCommon.MOD_ID);
    public static final RegistrationProvider<BlockEntityType<?>> BLOCK_ENTITIES =
            RegistrationProvider.get(Registries.BLOCK_ENTITY_TYPE, NeroTreesCommon.MOD_ID);

    /** Makes a block entity; the same as Minecraft's own, which is not public on every version. */
    @FunctionalInterface
    public interface Maker<T extends BlockEntity> {
        T make(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state);
    }

    private ModRegistries() {
    }

    public static RegistryEntry<Block> block(String id, Function<BlockBehaviour.Properties, Block> make) {
        return BLOCKS.register(id, key -> make.apply(PropertiesCompat.block(key)));
    }

    /** The item of a block, with the block's name and a tooltip, in the creative tab. */
    public static RegistryEntry<Item> blockItem(String id, Supplier<? extends Block> block) {
        return blockItem(id, block, "");
    }

    /** @param tooltip the key of its grey line, or empty for none */
    public static RegistryEntry<Item> blockItem(String id, Supplier<? extends Block> block, String tooltip) {
        RegistryEntry<Item> entry = ITEMS.register(id, key -> new TreeBlockItem(block.get(),
                PropertiesCompat.item(key).useBlockDescriptionPrefix(), tooltip));
        ModCreativeTab.add(entry::get);
        return entry;
    }

    public static RegistryEntry<Item> item(String id, Function<Item.Properties, Item> make) {
        RegistryEntry<Item> entry = ITEMS.register(id, key -> make.apply(PropertiesCompat.item(key)));
        ModCreativeTab.add(entry::get);
        return entry;
    }

    public static <T extends BlockEntity> RegistryEntry<BlockEntityType<T>> blockEntity(String id, Maker<T> make,
            List<RegistryEntry<Block>> blocks) {
        //? if >=1.21.2 {
        return BLOCK_ENTITIES.register(id, key -> new BlockEntityType<>(make::make, Set.of(all(blocks))));
        //?} else {
        /*return BLOCK_ENTITIES.register(id, key -> BlockEntityType.Builder.of(make::make, all(blocks)).build(null));
        *///?}
    }

    private static Block[] all(List<RegistryEntry<Block>> blocks) {
        return blocks.stream().map(RegistryEntry::get).toArray(Block[]::new);
    }
}
