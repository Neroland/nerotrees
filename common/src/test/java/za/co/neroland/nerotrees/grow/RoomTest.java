package za.co.neroland.nerotrees.grow;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import org.junit.jupiter.api.Test;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.species.SpeciesParser;
import za.co.neroland.nerotrees.testkit.Resources;

/** The rooms in a Hollowheart as it ships. */
class RoomTest {

    private static final int[] NOTHING = {};

    private static Plan plan(int seed, Stage stage) throws IOException {
        Shape shape = SpeciesParser.parse(Identifier.fromNamespaceAndPath("nerotrees", "hollowheart"), Files.readString(
                Resources.data().resolve(SpeciesCatalog.FOLDER).resolve("hollowheart.json"))).shape();
        return Grower.plan(Body.of(seed, shape), stage.growth());
    }

    @Test
    void aGrownOneHasRoomInside() throws IOException {
        for (int seed = 0; seed < 12; seed++) {
            assertTrue(new Room(1, NOTHING).open(plan(seed, Stage.MATURE)).size() >= 3 * Room.SMALLEST, "mature " + seed);
            Plan elder = plan(seed, Stage.ELDER);
            assertTrue(!Room.storey(elder, 0).isEmpty() && !Room.storey(elder, 1).isEmpty(), "elder " + seed);
            int foot = Room.shaft(elder, 0, Cells.at(3, 1, 0));
            assertNotEquals(Integer.MIN_VALUE, foot, "no place for a ladder in " + seed);
            int[] wall = Room.wall(Room.storey(elder, 0), Room.storey(elder, 1), foot);
            int post = Cells.move(foot, wall[0], 0, wall[1]);
            IntOpenHashSet open = new Room(2, NOTHING).withPost(post).open(elder);
            for (int up = 0; up <= Room.STOREY; up++) {
                int beside = Cells.move(post, 0, up, 0);
                assertTrue(!open.contains(beside) && elder.has(beside), "nothing to lean on at " + up);
            }
        }
    }

    @Test
    void aDoorGoesOutWithItsWall() throws IOException {
        int doors = 0;
        for (int seed = 0; seed < 100; seed++) {
            Plan young = plan(seed, Stage.MATURE);
            Plan elder = plan(seed, Stage.ELDER);
            Room room = new Room(1, NOTHING);
            int outside = 9;
            while (outside > 0 && !(young.has(Cells.at(outside, 1, 0)) && young.has(Cells.at(outside, 2, 0)))) {
                outside--;
            }
            int[] low = room.through(young, Cells.at(outside, 1, 0), -1, 0);
            int[] high = room.through(young, Cells.at(outside, 2, 0), -1, 0);
            if (low == null || high == null || low[low.length - 1] != Cells.move(high[high.length - 1], 0, -1, 0)) {
                continue;
            }
            Room open = room.with(low, -1, 0).with(high, -1, 0);
            assertEquals(1, open.opening(high[high.length - 1]));
            assertEquals(low[low.length - 1], open.follow(young, 0, 1).openings()[0], "nothing has grown yet in " + seed);
            Room later = open.follow(young, 0, 1).follow(elder, 0, 1);
            assertEquals(later, later.follow(elder, 0, 1), "it moves once in " + seed);
            int door = later.openings()[0];
            IntOpenHashSet free = later.open(elder);
            assertTrue(Cells.x(door) > Cells.x(low[low.length - 1]), "it stays behind in " + seed);
            assertTrue(free.contains(Cells.move(door, -1, 0, 0)), "it leads nowhere in " + seed);
            for (int side = -1; side <= 1; side += 2) {
                for (int up = 0; up < 2; up++) {
                    int beside = Cells.move(door, 0, up, side);
                    assertTrue(elder.has(beside) && !free.contains(beside), "a gap beside the door of " + seed);
                }
            }
            int above = Cells.move(door, 0, 2, 0);
            assertTrue(elder.has(above) && !free.contains(above), "a gap above the door of " + seed);
            doors++;
        }
        assertTrue(doors > 20, "only " + doors + " doors");
    }

    @Test
    void theHeartStaysInWood() throws IOException {
        for (int seed = 0; seed < 12; seed++) {
            assertTrue(!new Room(Room.MOST_FLOORS, NOTHING).open(plan(seed, Stage.ELDER)).contains(Cells.at(0, 0, 0)));
        }
    }

    @Test
    void aDoorOpensTheWall() throws IOException {
        Plan plan = plan(3, Stage.ELDER);
        Room room = new Room(1, NOTHING);
        int outside = Integer.MIN_VALUE;
        for (int x = 9; x > 0 && outside == Integer.MIN_VALUE; x--) {
            int voxel = plan.voxel(Cells.at(x, 1, 0));
            outside = voxel >= 0 && Voxel.part(voxel).wooden() ? Cells.at(x, 1, 0) : outside;
        }
        int[] way = room.through(plan, outside, -1, 0);
        assertNotNull(way);
        Room open = room.with(way, -1, 0);
        IntOpenHashSet cells = open.open(plan);
        for (int cell : way) {
            assertTrue(cells.contains(cell));
        }
        assertEquals(new Room(1, NOTHING).open(plan).size() + way.length, cells.size());
        assertNull(room.through(plan, Cells.at(0, 30, 9), 0, -1));
        assertArrayEquals(open.openings(), new Room(1, open.openings().clone()).openings());
        assertEquals(open, new Room(1, open.openings().clone()));
    }
}
