package za.co.neroland.nerotrees.map;

import java.util.List;
import java.util.Objects;

import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapArea;
import za.co.neroland.nerolandcore.map.MapAreaStyle;
import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapCard;
import za.co.neroland.nerolandcore.map.MapFieldInfo;
import za.co.neroland.nerolandcore.map.MapFieldSink;
import za.co.neroland.nerolandcore.map.MapLabel;
import za.co.neroland.nerolandcore.map.MapLayerInfo;
import za.co.neroland.nerolandcore.map.MapLayerProvider;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapLayerSink;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapScope;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.forest.ForestSource;
import za.co.neroland.nerotrees.forest.GroveHandles;
import za.co.neroland.nerotrees.forest.GroveView;
import za.co.neroland.nerotrees.forest.RoomView;
import za.co.neroland.nerotrees.forest.ServerForest;
import za.co.neroland.nerotrees.forest.TreeView;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.link.TreeLinkModule;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/**
 * NeroTrees on a map, through Neroland Core's map API: a player's own groves, the grown trees near them, the rooms below
 * an Ancestor that they have been in, and how much ore roots would find. No player is ever named, and nothing is stored.
 */
public final class TreeMapLayers implements MapLayerProvider {

    /** Own groves, wherever the player is. */
    public static final Identifier GROVES = id("groves");
    /** Trees that anybody can see by walking there. */
    public static final Identifier NEARBY = id("trees_nearby");
    /** Rooms below an Ancestor, for whoever has been in them. */
    public static final Identifier ROOMS = id("ancestor_rooms");
    /** Ore for roots, for whoever has read the ground there. */
    public static final Identifier ORE = id("ore_for_roots");

    static final int NEAR = 64;
    private static final int GREEN = 0xFF6FBF5A;
    private static final int HURT = 0xFFE8564A;
    private static final int THIRSTY = 0xFFE0A93A;
    private static final int ROOT = 0xFFE3B778;

    static final List<MapLayerInfo> LAYERS = List.of(
            MapLayerInfo.of(GROVES, "map.nerotrees.groves", id("grove"), MapScope.OWNER),
            MapLayerInfo.proximityBuilt(NEARBY, "map.nerotrees.trees_nearby", id("tree")).withProximityRadius(NEAR),
            MapLayerInfo.of(ROOMS, "map.nerotrees.ancestor_rooms", id("root_room"), MapScope.DISCOVERED));
    static final List<MapFieldInfo> FIELDS = List.of(
            MapFieldInfo.of(ORE, "map.nerotrees.ore_for_roots", 0, 64, MapFieldInfo.Ramp.RESOURCE).withMeasuredOnly(true));

    private final ForestSource source;

    TreeMapLayers(ForestSource source) {
        this.source = Objects.requireNonNull(source);
    }

    /** Registers the layers with Core. A failure is logged and never stops the mod. */
    public static void register() {
        try {
            MapLayerRegistry.register(new TreeMapLayers(ServerForest.INSTANCE));
        } catch (RuntimeException | LinkageError e) {
            NeroTreesCommon.LOGGER.warn("[NeroTrees] map layers not registered: {}", e.getClass().getSimpleName());
            NeroTreesTelemetry.captureHandledException(e, "map", "register");
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path);
    }

    @Override
    public String modId() {
        return NeroTreesCommon.MOD_ID;
    }

    @Override
    public List<MapLayerInfo> layers() {
        return LAYERS;
    }

    @Override
    public List<MapFieldInfo> fields() {
        return FIELDS;
    }

    @Override
    public void query(MapViewer viewer, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        String world = dimension.identifier().toString();
        for (GroveView grove : source.groves()) {
            if (grove.owner().equals(viewer.id()) && grove.dimension().equals(world)) {
                grove(grove, dimension, bounds, sink);
            }
        }
        for (RoomView room : source.visited(viewer.id(), world)) {
            room(room, dimension, bounds, sink);
        }
        if (viewer.dimension().filter(dimension::equals).isPresent()) {
            for (TreeView tree : source.trees(world)) {
                MapBounds at = at(tree.x(), tree.z());
                if (!sink.isFull(NEARBY) && at.intersects(bounds) && viewer.within(dimension, at, NEAR)) {
                    sink.marker(tree(tree, NEARBY, dimension));
                }
            }
        }
    }

    private static MapBounds at(int x, int z) {
        return new MapBounds(x, z, x, z);
    }

    private void grove(GroveView grove, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        int r = GroveGuard.REACH;
        if (!new MapBounds(grove.x() - r, grove.z() - r, grove.x() + r, grove.z() + r).intersects(bounds)) {
            return;
        }
        String handle = GroveHandles.of(grove);
        int colour = grove.hurt() > 0 ? HURT : GREEN;
        if (!sink.isFull(GROVES) && at(grove.x(), grove.z()).intersects(bounds)) {
            MapMarker.Builder marker = MapMarker.builder("grove/" + handle, GROVES, dimension, grove.x(), grove.y(), grove.z())
                    .icon(id("grove")).label(MapLabel.translatable("map.nerotrees.grove")).argb(colour)
                    .detail(MapLabel.translatable("map.nerotrees.grove.trees", Integer.toString(grove.trees().size())))
                    .detail(MapLabel.translatable("map.nerotrees.ripe", Integer.toString(grove.ripe())))
                    .detail(MapLabel.translatable(grove.open() ? "map.nerotrees.grove.open" : "map.nerotrees.grove.closed"));
            if (grove.hurt() > 0) {
                marker.detail(MapLabel.translatable("map.nerotrees.grove.hurt", Integer.toString(grove.hurt())));
            }
            if (source.linkEnabled()) {
                marker.card(MapCard.of(TreeLinkModule.MODULE_ID, TreeLinkModule.SECTION_GROVES)
                        .withParam(TreeLinkModule.PARAM_GROVE, handle));
            }
            sink.marker(marker.build());
        }
        if (!sink.isFull(GROVES)) {
            sink.area(new MapArea.Circle("grove_area/" + handle, GROVES, dimension,
                    MapAreaStyle.of(colour & 0x30FFFFFF, colour), grove.x(), grove.z(), r));
        }
        for (TreeView tree : grove.trees()) {
            if (!sink.isFull(GROVES) && at(tree.x(), tree.z()).intersects(bounds)) {
                sink.marker(tree(tree, GROVES, dimension));
            }
        }
    }

    private static MapMarker tree(TreeView tree, Identifier layer, ResourceKey<Level> dimension) {
        int colour = switch (tree.mood()) {
            case WOUNDED -> HURT;
            case THIRSTY -> THIRSTY;
            default -> GREEN;
        };
        return MapMarker.builder("tree/" + tree.x() + "_" + tree.y() + "_" + tree.z(), layer, dimension, tree.x(), tree.y(),
                tree.z()).icon(id("tree")).label(MapLabel.translatable(tree.nameKey())).argb(colour)
                .detail(MapLabel.translatable("nerotrees.stage." + tree.stage().name().toLowerCase(java.util.Locale.ROOT)))
                .detail(MapLabel.translatable("map.nerotrees.mood." + tree.mood().name().toLowerCase(java.util.Locale.ROOT)))
                .detail(MapLabel.translatable("map.nerotrees.ripe", Integer.toString(tree.ripe()))).build();
    }

    private static void room(RoomView room, ResourceKey<Level> dimension, MapBounds bounds, MapLayerSink sink) {
        int r = room.radius();
        if (sink.isFull(ROOMS)
                || !new MapBounds(room.x() - r, room.z() - r, room.x() + r, room.z() + r).intersects(bounds)) {
            return;
        }
        sink.area(new MapArea.Rect("room/" + Long.toHexString(room.tree()) + "/" + room.number(), ROOMS, dimension,
                MapAreaStyle.of(ROOT & 0x60FFFFFF, ROOT).withLabel(MapLabel.translatable("map.nerotrees.room."
                        + room.kind().name().toLowerCase(java.util.Locale.ROOT))), room.x() - r, room.z() - r, room.x() + r,
                room.z() + r).withHeight(room.floor(), room.ceiling()));
    }

    /** The same for everybody: it is about the ground, and Core shows each viewer only where they have read it. */
    @Override
    public void queryField(MapViewer viewer, Identifier field, ResourceKey<Level> dimension, MapBounds bounds,
            MapFieldSink sink) {
        if (!ORE.equals(field)) {
            return;
        }
        String world = dimension.identifier().toString();
        for (int x = bounds.minX() >> 4; x <= bounds.maxX() >> 4; x++) {
            for (int z = bounds.minZ() >> 4; z <= bounds.maxZ() >> 4; z++) {
                if (sink.isFull()) {
                    return;
                }
                int ores = source.ore(world, x, z);
                if (ores >= 0) {
                    sink.chunk(x, z, ores);
                }
            }
        }
    }
}
