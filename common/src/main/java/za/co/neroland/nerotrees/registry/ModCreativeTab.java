package za.co.neroland.nerotrees.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;

import za.co.neroland.nerotrees.NeroTreesCommon;

/**
 * NeroTrees' own creative tab, registered cross-loader through Neroland Core's {@link RegistrationProvider} over
 * the vanilla {@code CREATIVE_MODE_TAB} registry. Every Nero mod owns its tab; nothing is added to Core's
 * "Neroland" tab, which lists Core's own items only.
 *
 * <p>The icon is vanilla's cherry sapling until the first living tree exists; the game hides the tab while it is empty.
 */
public final class ModCreativeTab {

    public static final RegistrationProvider<CreativeModeTab> TABS =
            RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, NeroTreesCommon.MOD_ID);

    /** Item suppliers in display order, drained into the tab when it is built. */
    private static final List<Supplier<? extends ItemLike>> CONTENTS = new ArrayList<>();

    // NOTE: vanilla CreativeModeTab.builder takes (Row, column); the no-arg overload and withTabsBefore/After are
    // NeoForge-only extensions, so they are avoided here (common = raw vanilla).
    public static final RegistryEntry<CreativeModeTab> NEROTREES = TABS.register("nerotrees",
            key -> CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.nerotrees"))
                    .icon(() -> new ItemStack(Items.CHERRY_SAPLING))
                    .displayItems((params, output) -> CONTENTS.forEach(s -> {
                        ItemLike item = resolve(s);
                        if (item != null) {
                            output.accept(item);
                        }
                    }))
                    .build());

    /** Set once the "entries not registered" warning has been logged, so a session logs it a single time. */
    private static final AtomicBoolean UNBOUND_LOGGED = new AtomicBoolean();

    private ModCreativeTab() {
    }

    /**
     * The supplier's item, or {@code null} while this mod's registry entries are unbound. Forge unbinds them on a
     * client joined to a server without this mod, and a throw here would crash the creative inventory for every tab.
     */
    private static @Nullable ItemLike resolve(Supplier<? extends ItemLike> supplier) {
        try {
            return supplier.get();
        } catch (RuntimeException e) {
            if (UNBOUND_LOGGED.compareAndSet(false, true)) {
                NeroTreesCommon.LOGGER.warn("[NeroTrees] Skipping creative-tab entries that are not registered in this session "
                        + "(is the server running without NeroTrees?)");
            }
            return null;
        }
    }

    /** Append an item to the NeroTrees tab. Call during common init, before tabs are built. */
    public static void add(Supplier<? extends ItemLike> item) {
        CONTENTS.add(item);
    }

    /** Forces the tab registration (common init step 3, last). Items queue themselves with {@link #add}. */
    public static void init() {
        NeroTreesCommon.LOGGER.debug("[NeroTrees] creative tab registered ({} item(s))", CONTENTS.size());
    }
}
