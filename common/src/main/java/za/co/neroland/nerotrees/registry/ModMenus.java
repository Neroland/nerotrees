package za.co.neroland.nerotrees.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

import za.co.neroland.nerolandcore.registry.RegistrationProvider;
import za.co.neroland.nerolandcore.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.hollow.RootHollowMenu;
import za.co.neroland.nerotrees.tender.TenderMenu;

/** NeroTrees' menu types. Each loader registers the matching screens in its client setup. */
public final class ModMenus {

    public static final RegistrationProvider<MenuType<?>> MENUS =
            RegistrationProvider.get(Registries.MENU, NeroTreesCommon.MOD_ID);

    public static final RegistryEntry<MenuType<RootHollowMenu>> ROOT_HOLLOW =
            MENUS.register("root_hollow", key -> new MenuType<>(RootHollowMenu::new, FeatureFlags.VANILLA_SET));
    public static final RegistryEntry<MenuType<TenderMenu>> GROVE_TENDER =
            MENUS.register("grove_tender", key -> new MenuType<>(TenderMenu::new, FeatureFlags.VANILLA_SET));

    private ModMenus() {
    }

    public static void init() {
    }
}
