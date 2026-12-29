package za.co.neroland.nerotrees.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerotrees.testkit.Resources;

/** Every species has one colour in the palette, called as its leaves are. */
class LeafFinishesTest {

    @Test
    void everySpeciesHasAColour() {
        Set<String> species = Resources.jsonFiles(Resources.data().resolve("nerotrees/species")).stream()
                .map(p -> p.getFileName().toString().replace(".json", "")).collect(Collectors.toSet());
        assertEquals(species, LeafFinishes.COLOURS.keySet());
    }

    @Test
    void theNameIsThatOfTheBlock() {
        for (String species : LeafFinishes.COLOURS.keySet()) {
            assertEquals(Resources.lang().get("block.nerotrees." + species + "_leaves").getAsString(),
                    LeafFinishes.name(species));
        }
    }
}
