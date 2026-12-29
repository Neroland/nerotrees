package za.co.neroland.nerotrees.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.species.SpeciesNames;
import za.co.neroland.nerotrees.testkit.Resources;

/** The gallery leaves nothing out and nothing stands in something else. */
class GalleryLayoutTest {

    private static Set<String> names(String folder) {
        return Resources.jsonFiles(Resources.assets().resolve(folder)).stream().map(Path::getFileName).map(Path::toString)
                .map(name -> name.substring(0, name.length() - ".json".length()))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> blocks() {
        Set<String> out = new TreeSet<>();
        GalleryLayout.SPOTS.forEach(spot -> out.add(spot.block()));
        // Every elder has its Heart.
        GalleryLayout.TREES.forEach(tree -> out.add(tree.species() + "_heart"));
        return out;
    }

    @Test
    void everyBlockIsShown() {
        assertEquals(names("blockstates"), blocks());
    }

    @Test
    void everyItemIsShown() {
        Set<String> missing = names("items");
        missing.removeAll(blocks());
        missing.removeAll(GalleryLayout.ITEMS);
        assertEquals(Set.of(), missing);
        assertTrue(GalleryLayout.ITEMS.size() <= GalleryLayout.WALL_WIDE * GalleryLayout.WALL_HIGH);
    }

    @Test
    void everySpeciesStandsThereAsAnElder() {
        Set<String> elders = GalleryLayout.TREES.stream().filter(tree -> tree.stage() == Stage.ELDER)
                .map(GalleryLayout.Tree::species).collect(Collectors.toSet());
        assertEquals(new HashSet<>(SpeciesNames.ALL), elders);
    }

    @Test
    void nothingStandsInSomethingElse() {
        Set<List<Integer>> taken = new HashSet<>();
        for (GalleryLayout.Spot spot : GalleryLayout.SPOTS) {
            assertTrue(taken.add(List.of(spot.x(), spot.y(), spot.z())), spot.toString());
        }
        List<GalleryLayout.Tree> big = GalleryLayout.TREES.stream().filter(tree -> tree.stage() == Stage.ELDER).toList();
        for (GalleryLayout.Tree one : big) {
            for (GalleryLayout.Tree other : big) {
                assertTrue(one == other || Math.max(Math.abs(one.x() - other.x()), Math.abs(one.z() - other.z()))
                        > 2 * GalleryLayout.REACH, one + " and " + other);
            }
            for (GalleryLayout.Spot spot : GalleryLayout.SPOTS) {
                assertTrue(Math.max(Math.abs(one.x() - spot.x()), Math.abs(one.z() - spot.z())) > GalleryLayout.REACH,
                        one + " and " + spot);
            }
        }
    }
}
