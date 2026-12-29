package za.co.neroland.nerotrees;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The scaffold's smoke test: the mod id every manifest, registry and channel name is built from. */
class NeroTreesCommonTest {

    @Test
    void modIdIsNerotrees() {
        assertEquals("nerotrees", NeroTreesCommon.MOD_ID);
    }
}
