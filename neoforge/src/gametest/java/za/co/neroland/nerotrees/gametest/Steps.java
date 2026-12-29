package za.co.neroland.nerotrees.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.gametest.framework.GameTestHelper;

/**
 * A test as a list of steps, asked once a tick: a step answers {@code true} when it is done, and the next one runs in
 * the same tick. The clean-up runs once, whether the test passes or a check fails.
 */
final class Steps {

    private final GameTestHelper helper;
    private final Runnable cleanup;
    private final List<BooleanSupplier> steps = new ArrayList<>();
    private int at;
    private boolean over;
    private int waited;
    private long since;

    Steps(GameTestHelper helper, Runnable cleanup) {
        this.helper = helper;
        this.cleanup = cleanup;
    }

    Steps then(BooleanSupplier step) {
        steps.add(step);
        return this;
    }

    /** A step that is done at once. */
    Steps now(Runnable step) {
        return then(() -> {
            step.run();
            return true;
        });
    }

    void start() {
        helper.onEachTick(this::tick);
    }

    private void tick() {
        if (over) {
            return;
        }
        try {
            while (at < steps.size() && steps.get(at).getAsBoolean()) {
                at++;
                waited = 0;
                since = System.nanoTime();
            }
            if (++waited > 8000) {
                // Says where it hangs, which a test that runs out of time does not.
                throw new IllegalStateException("step " + at + " of " + steps.size() + " waits since " + waited + " ticks, "
                        + (System.nanoTime() - since) / 1_000_000 + " ms");
            }
        } catch (RuntimeException | Error e) {
            over = true;
            cleanup.run();
            throw e;
        }
        if (at == steps.size()) {
            over = true;
            cleanup.run();
            helper.succeed();
        }
    }
}
