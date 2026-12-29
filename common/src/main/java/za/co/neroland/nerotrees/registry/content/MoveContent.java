package za.co.neroland.nerotrees.registry.content;

import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?} else {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.item.TreeBlockItem;
import za.co.neroland.nerotrees.move.MovingTree;
import za.co.neroland.nerotrees.move.WanderBellItem;
import za.co.neroland.nerotrees.move.WanderPostBlock;
import za.co.neroland.nerotrees.move.WanderPostBlockEntity;
import za.co.neroland.nerotrees.registry.ModRegistries;

/** Trees that move: the entity they are meanwhile, the Wander Bell and the Wander Post. */
public final class MoveContent {

    private static final RegistrationProvider<EntityType<?>> ENTITIES =
            RegistrationProvider.get(Registries.ENTITY_TYPE, NeroTreesCommon.MOD_ID);

    public static final RegistryEntry<EntityType<MovingTree>> MOVING_TREE = ENTITIES.register("moving_tree",
            key -> EntityType.Builder.<MovingTree>of(MovingTree::new, MobCategory.MISC)
                    .sized(1, 1).noSummon().fireImmune().clientTrackingRange(10).updateInterval(20)
                    //? if >=1.21.2 {
                    .build(key));
                    //?} else {
                    /*.build("moving_tree"));
                    *///?}

    public static final RegistryEntry<Block> WANDER_POST = ModRegistries.block("wander_post",
            properties -> new WanderPostBlock(properties.mapColor(MapColor.WOOD).strength(2, 3)
                    //? if >=26.4 {
                    .sound(BlockSoundSets.WOOD)
                    //?} else {
                    /*.sound(SoundType.WOOD)
                    *///?}
                    .noOcclusion().pushReaction(PushReaction.IMMOVEABLE)
                    .lightLevel(state -> state.getValue(WanderPostBlock.LIT) ? 12 : 5)));

    public static final RegistryEntry<BlockEntityType<WanderPostBlockEntity>> POST =
            ModRegistries.blockEntity("wander_post", WanderPostBlockEntity::new, List.of(WANDER_POST));

    public static final RegistryEntry<Item> WANDER_BELL = ModRegistries.item("wander_bell",
            properties -> new WanderBellItem(properties.stacksTo(1)));
    public static final RegistryEntry<Item> WANDER_POST_ITEM = ModRegistries.item("wander_post",
            properties -> new TreeBlockItem(WANDER_POST.get(), properties.useBlockDescriptionPrefix(),
                    "block.nerotrees.wander_post.tooltip"));

    private MoveContent() {
    }

    public static void init() {
    }
}
