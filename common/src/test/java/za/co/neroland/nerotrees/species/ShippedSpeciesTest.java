package za.co.neroland.nerotrees.species;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrees.client.mesh.SwayMesh;
import za.co.neroland.nerotrees.grow.Body;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.testkit.Resources;

/** The twelve species as they ship, and the hidden one of Luna: they can be read, they grow, and what moves on them stays within its budget. */
class ShippedSpeciesTest {

    private static List<Species> all() throws IOException {
        List<Species> out = new ArrayList<>();
        for (Path file : Resources.jsonFiles(Resources.data().resolve(SpeciesCatalog.FOLDER))) {
            String name = file.getFileName().toString().replace(".json", "");
            out.add(SpeciesParser.parse(Identifier.fromNamespaceAndPath("nerotrees", name), Files.readString(file)));
        }
        return out;
    }

    @Test
    void thereAreTwelveAndTheMoonwheelAndEachHasAName() throws IOException {
        assertEquals(13, all().size());
        for (Species species : all()) {
            assertTrue(Resources.lang().has(species.nameKey()), species.nameKey());
        }
    }

    @Test
    void whatMovesStaysWithinItsBudget() throws IOException {
        for (Species species : all()) {
            for (int seed = 0; seed < 4; seed++) {
                Plan plan = Grower.plan(Body.of(seed, species.shape()), Stage.GROWN);
                SwayMesh mesh = SwayMesh.of(plan, seed);
                String who = species.id() + " " + seed;
                assertTrue(mesh.quads() > 100, who + " hardly moves: " + mesh.quads());
                assertTrue(mesh.quads() * 4 <= SwayMesh.MOST_VERTICES, who + " has " + mesh.quads());
                assertTrue(mesh.pivots().length <= SwayMesh.PIVOTS * 3, who);
                for (int i = 0; i < mesh.quads(); i++) {
                    assertTrue(plan.has(mesh.cell(i)), who);
                    assertTrue(mesh.pivot(i) < mesh.pivots().length / 3, who);
                    assertTrue(mesh.picture(i) < mesh.pictures().size(), who);
                }
            }
        }
    }

    @Test
    void nonsenseIsRefused() {
        Identifier id = Identifier.fromNamespaceAndPath("nerotrees", "nonsense");
        assertThrows(RuntimeException.class, () -> SpeciesParser.parse(id, "[]"));
        assertThrows(RuntimeException.class, () -> SpeciesParser.parse(id, "{"));
        assertThrows(RuntimeException.class, () -> SpeciesParser.parse(id, " ".repeat(SpeciesParser.LONGEST + 1)));
    }
}
