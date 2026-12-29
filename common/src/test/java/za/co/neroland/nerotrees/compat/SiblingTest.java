package za.co.neroland.nerotrees.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A mod that is missing or that changed never stops a tree. */
class SiblingTest {

    @Test
    void withoutTheModTheAnswerIsThePlainOne() {
        Sibling none = new Sibling("nobody");
        assertEquals(7, none.ask(7, () -> {
            throw new AssertionError("it was asked");
        }));
    }

    @Test
    void aPresentModIsAsked() {
        Sibling there = new Sibling("somebody");
        there.pretend();
        assertEquals(3, there.ask(7, () -> 3));
        assertTrue(there.active());
    }

    @Test
    void oneFailureSwitchesItOff() {
        for (Throwable failure : new Throwable[] {new IllegalStateException("x"), new NoSuchMethodError("x")}) {
            Sibling there = new Sibling("somebody");
            there.pretend();
            assertEquals(7, there.ask(7, () -> {
                if (failure instanceof Error error) {
                    throw error;
                }
                throw (RuntimeException) failure;
            }));
            assertFalse(there.active());
            assertEquals(7, there.ask(7, () -> 3));
        }
    }
}
