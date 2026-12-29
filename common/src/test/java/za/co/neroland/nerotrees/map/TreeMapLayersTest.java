package za.co.neroland.nerotrees.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.map.MapArea;
import za.co.neroland.nerolandcore.map.MapBounds;
import za.co.neroland.nerolandcore.map.MapFieldResult;
import za.co.neroland.nerolandcore.map.MapLayerConformance;
import za.co.neroland.nerolandcore.map.MapLayerRegistry;
import za.co.neroland.nerolandcore.map.MapMarker;
import za.co.neroland.nerolandcore.map.MapQueryResult;
import za.co.neroland.nerolandcore.map.MapViewer;
import za.co.neroland.nerotrees.forest.Forests;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Mood;
import za.co.neroland.nerotrees.roots.Hall;
import za.co.neroland.nerotrees.testkit.Resources;

/** Core's conformance over every layer, and who sees which tree. */
class TreeMapLayersTest {

    //? if <1.20.3 {
    /*static {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }
    *///?}

    private static final ResourceKey<Level> OVERWORLD = world("overworld");
    private static final ResourceKey<Level> END = world("the_end");

    private static ResourceKey<Level> world(String path) {
        return ResourceKey.create(Registries.DIMENSION, Identifier.withDefaultNamespace(path));
    }

    private static MapViewer at(UUID who, int x, int z) {
        return MapViewer.forTest(who, null, OVERWORLD, new BlockPos(x, 64, z));
    }

    private static MapQueryResult query(MapViewer viewer) {
        MapLayerRegistry.register(new TreeMapLayers(new Forests()));
        return MapLayerRegistry.query("nerotrees", viewer, OVERWORLD, MapBounds.around(0, 0, 512));
    }

    @Test
    void passesCoreConformance() {
        MapLayerConformance.create(new TreeMapLayers(new Forests()))
                .viewers(at(Forests.OWNER, 0, 0), at(Forests.STRANGER, 4, 0)).dimensions(OVERWORLD, END)
                .bounds(MapBounds.around(0, 0, 512)).farBounds(MapBounds.around(20_000, 20_000, 64))
                .forbiddenIds(Forests.OWNER, Forests.STRANGER).expectEntitledSees(TreeMapLayers.GROVES, 4)
                .expectEntitledSees(TreeMapLayers.ROOMS, 2).expectEntitledSees(TreeMapLayers.NEARBY, 1).verify();
    }

    @Test
    void aStrangerSeesOnlyTreesThatStandInTheOpen() {
        MapQueryResult seen = query(at(Forests.STRANGER, 0, 0));
        assertEquals(1, seen.markers().size());
        assertEquals(TreeMapLayers.NEARBY, seen.markers().get(0).layer());
        assertTrue(seen.areas().isEmpty());
        assertTrue(query(at(Forests.STRANGER, 400, 0)).markers().isEmpty());
    }

    @Test
    void theOwnersCardNamesTheGroveByItsHandle() {
        List<MapMarker> cards = query(at(Forests.OWNER, 0, 0)).markers().stream().filter(m -> m.card() != null).toList();
        assertEquals(1, cards.size());
        assertEquals("groves", cards.get(0).card().section());
    }

    @Test
    void roomsAreFloorsOfAPlan() {
        List<MapArea> rooms = query(at(Forests.OWNER, 0, 0)).areas().stream()
                .filter(a -> a.layer().equals(TreeMapLayers.ROOMS)).toList();
        assertEquals(2, rooms.size());
        assertTrue(rooms.stream().allMatch(MapArea::hasHeight));
    }

    @Test
    void oreIsTheSameForEverybodyAndOnlyWhatIsKnown() {
        MapLayerRegistry.register(new TreeMapLayers(new Forests()));
        assertTrue(TreeMapLayers.FIELDS.get(0).measuredOnly());
        MapFieldResult mine = MapLayerRegistry.queryField("nerotrees", at(Forests.OWNER, 0, 0), TreeMapLayers.ORE, OVERWORLD,
                new MapBounds(-32, 0, 47, 15));
        MapFieldResult theirs = MapLayerRegistry.queryField("nerotrees", at(Forests.STRANGER, 0, 0), TreeMapLayers.ORE,
                OVERWORLD, new MapBounds(-32, 0, 47, 15));
        assertEquals(3, mine.size());
        assertEquals(3, theirs.size());
        assertFalse(mine.failed());
    }

    @Test
    void everyNameIsInTheLanguageFile() {
        TreeMapLayers.LAYERS.forEach(layer -> assertTrue(Resources.lang().has(layer.titleKey()), layer.titleKey()));
        TreeMapLayers.FIELDS.forEach(field -> assertTrue(Resources.lang().has(field.titleKey()), field.titleKey()));
        for (Hall hall : Hall.values()) {
            assertTrue(Resources.lang().has("map.nerotrees.room." + hall.name().toLowerCase(java.util.Locale.ROOT)), hall.name());
        }
        for (Mood mood : Mood.values()) {
            assertTrue(Resources.lang().has("map.nerotrees.mood." + mood.name().toLowerCase(java.util.Locale.ROOT)), mood.name());
        }
        for (Stage stage : Stage.values()) {
            assertTrue(Resources.lang().has("nerotrees.stage." + stage.name().toLowerCase(java.util.Locale.ROOT)), stage.name());
        }
    }
}
