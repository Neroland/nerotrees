package za.co.neroland.nerotrees.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.data.ErasureConformance;

import za.co.neroland.nerotrees.grove.GroveRecords;
import za.co.neroland.nerotrees.grove.GroveStore;

/** Core's erasure conformance over the one store that names players, and the export that goes with it. */
class TreePlayerDataTest {

    private static final UUID OWNER = new UUID(12, 1);
    private static final UUID OTHER = new UUID(12, 2);

    private static GroveStore seeded() {
        GroveStore store = new GroveStore();
        store.table().claim(OWNER, 20_000);
        store.table().claim(OTHER, 20_001);
        store.table().claim(OWNER, 20_002);
        return store;
    }

    @Test
    void coreErasureConformancePasses() {
        GroveStore store = seeded();
        TreePlayerData.init();
        GroveRecords.useDetachedForTest(store);
        try {
            ErasureConformance.create().probe("nerotrees:grovekeepers", store.table()::mentions).verify(null, OWNER);
            assertFalse(store.table().mentions(OWNER));
            assertEquals(1, store.table().of(OTHER).size(), "a bystander keeps their stone");
        } finally {
            GroveRecords.useDetachedForTest(null);
        }
    }

    @Test
    void exportHoldsOnlyTheRequestersRows() {
        GroveRecords.useDetachedForTest(seeded());
        try {
            String json = String.valueOf(GroveRecords.export(null, OWNER));
            assertTrue(json.contains("2024-10-04"), json);
            assertEquals(2, json.split("last_online", -1).length - 1);
            assertFalse(json.contains(OTHER.toString()));
            assertNull(GroveRecords.export(null, new UUID(12, 3)));
        } finally {
            GroveRecords.useDetachedForTest(null);
        }
    }
}
