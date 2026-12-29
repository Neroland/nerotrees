package za.co.neroland.nerotrees.registry;

import java.util.Optional;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.item.ItemStack;

//? if >=1.20.5 {
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
*///?}

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.item.SeedTraits;
import za.co.neroland.nerotrees.rings.Reading;

/** The data NeroTrees keeps on items. Before Minecraft 1.20.5 it lies in the item's tag under the same id. */
public final class ModDataComponents {

    //? if >=1.20.5 {
    public static final RegistrationProvider<DataComponentType<?>> COMPONENTS =
            RegistrationProvider.get(Registries.DATA_COMPONENT_TYPE, NeroTreesCommon.MOD_ID);

    /** {@code nerotrees:traits}. */
    private static final RegistryEntry<DataComponentType<SeedTraits>> TRAITS =
            COMPONENTS.register("traits", key -> DataComponentType.<SeedTraits>builder()
                    .persistent(SeedTraits.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(SeedTraits.CODEC))
                    .build());
    /** {@code nerotrees:post}: the Wander Post a Wander Bell was rung at last. */
    private static final RegistryEntry<DataComponentType<GlobalPos>> POST =
            COMPONENTS.register("post", key -> DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC).build());

    /** {@code nerotrees:reading}, what a Ring Slice remembers. */
    private static final RegistryEntry<DataComponentType<Reading>> READING =
            COMPONENTS.register("reading", key -> DataComponentType.<Reading>builder()
                    .persistent(Reading.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Reading.CODEC))
                    .build());
    //?} else {
    /*private static final String TRAITS = NeroTreesCommon.MOD_ID + ":traits";
    private static final String POST = NeroTreesCommon.MOD_ID + ":post";
    private static final String READING = NeroTreesCommon.MOD_ID + ":reading";
    *///?}

    private ModDataComponents() {
    }

    public static SeedTraits traits(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.getOrDefault(TRAITS.get(), SeedTraits.PLAIN);
        //?} else {
        /*CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(TRAITS) ? SeedTraits.PLAIN
                : SeedTraits.CODEC.parse(NbtOps.INSTANCE, tag.get(TRAITS)).result().orElse(SeedTraits.PLAIN);
        *///?}
    }

    public static void setTraits(ItemStack stack, SeedTraits traits) {
        //? if >=1.20.5 {
        stack.set(TRAITS.get(), traits);
        //?} else {
        /*SeedTraits.CODEC.encodeStart(NbtOps.INSTANCE, traits).result()
                .ifPresent(tag -> stack.getOrCreateTag().put(TRAITS, tag));
        *///?}
    }

    public static Optional<GlobalPos> post(ItemStack bell) {
        //? if >=1.20.5 {
        return Optional.ofNullable(bell.get(POST.get()));
        //?} else {
        /*CompoundTag tag = bell.getTag();
        return tag == null || !tag.contains(POST) ? Optional.empty()
                : GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(POST)).result();
        *///?}
    }

    public static void setPost(ItemStack bell, Optional<GlobalPos> post) {
        //? if >=1.20.5 {
        bell.set(POST.get(), post.orElse(null));
        //?} else {
        /*bell.removeTagKey(POST);
        post.flatMap(at -> GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, at).result())
                .ifPresent(tag -> bell.getOrCreateTag().put(POST, tag));
        *///?}
    }

    /** What a Ring Slice remembers; null when it has never been part of a tree. */
    public static @Nullable Reading reading(ItemStack stack) {
        //? if >=1.20.5 {
        return stack.get(READING.get());
        //?} else {
        /*CompoundTag tag = stack.getTag();
        return tag == null || !tag.contains(READING) ? null
                : Reading.CODEC.parse(NbtOps.INSTANCE, tag.get(READING)).result().orElse(null);
        *///?}
    }

    public static void setReading(ItemStack stack, Reading reading) {
        //? if >=1.20.5 {
        stack.set(READING.get(), reading);
        //?} else {
        /*Reading.CODEC.encodeStart(NbtOps.INSTANCE, reading).result()
                .ifPresent(tag -> stack.getOrCreateTag().put(READING, tag));
        *///?}
    }

    /** Forces registration (common init step 3). */
    public static void init() {
    }
}
