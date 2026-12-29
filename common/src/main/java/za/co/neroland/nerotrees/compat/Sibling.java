package za.co.neroland.nerotrees.compat;

import java.util.function.Supplier;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.platform.Services;

/**
 * One other Neroland mod that may or may not be installed. Every call to it goes through {@link #ask}: without the mod, or
 * after a call to it failed once, the answer is the plain one, and the trees go on without it.
 */
final class Sibling {

    private final String mod;
    private boolean active;
    private boolean failed;

    /** @param mod its mod id */
    Sibling(String mod) {
        this.mod = mod;
    }

    /** Looks for the mod once, during init. */
    void init() {
        active = Services.PLATFORM.isModLoaded(mod);
    }

    boolean active() {
        return active;
    }

    boolean failed() {
        return failed;
    }

    @Override
    public String toString() {
        return mod;
    }

    <T> T ask(T plain, Supplier<T> question) {
        if (!active) {
            return plain;
        }
        try {
            return question.get();
        } catch (RuntimeException | LinkageError failure) {
            active = false;
            failed = true;
            NeroTreesCommon.LOGGER.warn("[NeroTrees] {} answers differently than expected ({}); NeroTrees goes on without it",
                    mod, failure.getClass().getSimpleName());
            return plain;
        }
    }

    /** For tests. */
    void pretend() {
        active = true;
    }
}
