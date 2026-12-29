package za.co.neroland.nerotrees.grove;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import com.mojang.serialization.JsonOps;

import org.junit.jupiter.api.Test;

class GroveTableTest {

    private static final UUID A = new UUID(3, 1);
    private static final UUID B = new UUID(3, 2);

    @Test
    void aNumberIsNeverUsedTwice() {
        GroveTable table = new GroveTable();
        long first = table.claim(A, 10);
        assertTrue(table.remove(first));
        assertNull(table.owner(first));
        long second = table.claim(B, 10);
        assertTrue(second > first && first > 0);
        GroveTable again = new GroveTable(table.rows(), 0);
        assertTrue(again.claim(A, 10) > second, "also when the counter is lost");
    }

    @Test
    void whoeverComesBackKeepsTheirStones() {
        GroveTable table = new GroveTable();
        long mine = table.claim(A, 100);
        long theirs = table.claim(B, 100);
        assertTrue(table.seen(A, 300));
        assertFalse(table.seen(A, 300), "once a day is enough");
        assertTrue(table.sweep(470, 365));
        assertEquals(A, table.owner(mine));
        assertNull(table.owner(theirs));
        assertFalse(table.sweep(470, 365));
    }

    @Test
    void theStoreSurvivesASave() {
        GroveTable table = new GroveTable();
        table.claim(A, 100);
        table.remove(table.claim(B, 100));
        var json = GroveStore.CODEC.encodeStart(JsonOps.INSTANCE, new GroveStore(table)).result().orElseThrow();
        GroveTable read = GroveStore.CODEC.parse(JsonOps.INSTANCE, json).result().orElseThrow().table();
        assertEquals(table.rows(), read.rows());
        assertEquals(table.next(), read.next());
    }
}
