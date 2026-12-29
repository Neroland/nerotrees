package za.co.neroland.nerotrees.link;

import java.util.List;

import za.co.neroland.nerolandcore.link.LinkModuleInfo;
import za.co.neroland.nerolandcore.link.NeroLinkRegistry;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.forest.ServerForest;
import za.co.neroland.nerotrees.platform.Services;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/**
 * NeroTrees in the companion app, through Neroland Core's link API; the contract is {@code USING-NEROLINK.md}. A player
 * gets the groves of their own Grovekeeper's Stones and hears when a tree in one is hurt. No place, no world and no other
 * player is ever sent, there is nothing to press, and nothing is stored.
 *
 * <p>Raise {@link #SCHEMA_VERSION} whenever a section changes its shape.
 */
public final class TreeLinkModule {

    public static final String MODULE_ID = NeroTreesCommon.MOD_ID;
    public static final int SCHEMA_VERSION = 1;
    public static final String SECTION_GROVES = "groves";
    public static final List<String> SECTIONS = List.of(SECTION_GROVES);
    /** A grove's handle: the one grove a section should answer about. */
    public static final String PARAM_GROVE = "grove";
    public static final String TOPIC_HURT = "tree_hurt";

    private TreeLinkModule() {
    }

    /** Common init step 7, the last one. Never throws. */
    public static void init() {
        try {
            NeroLinkRegistry.registerSnapshotProvider(new TreeLinkSnapshots(ServerForest.INSTANCE), new LinkModuleInfo(
                    MODULE_ID, Services.PLATFORM.getModVersion(), SCHEMA_VERSION, SECTIONS, List.of()));
        } catch (RuntimeException | LinkageError e) {
            NeroTreesCommon.LOGGER.warn("[NeroTrees] The companion app will not see groves ({}). Trees are not affected.",
                    e.getClass().getSimpleName());
            NeroTreesTelemetry.captureHandledException(e, "link-module", "register");
        }
    }
}
