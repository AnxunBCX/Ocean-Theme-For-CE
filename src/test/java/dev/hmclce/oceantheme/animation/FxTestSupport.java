package dev.hmclce.oceantheme.animation;

import javafx.application.Platform;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Minimal JavaFX harness for the animation tests.
 *
 * <p>Animations only interpolate on the JavaFX application thread, and property
 * objects must be created there too, so every assertion has to be marshalled
 * across.  Gradle runs the whole module in one JVM, so the toolkit is started at
 * most once and later callers just reuse it.
 */
public final class FxTestSupport {

    private static boolean started;

    private FxTestSupport() {
    }

    /** Starts the JavaFX toolkit if no other test class has already done so. */
    public static synchronized void startToolkit() throws InterruptedException {
        if (started) {
            return;
        }
        CountDownLatch ready = new CountDownLatch(1);
        try {
            Platform.startup(ready::countDown);
        } catch (IllegalStateException alreadyRunning) {
            // Another test class in this JVM booted the toolkit first.
            ready.countDown();
        }
        if (!ready.await(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException("JavaFX toolkit did not start");
        }
        started = true;
    }

    /**
     * Runs a block on the JavaFX thread and rethrows whatever it threw, so a
     * failed assertion surfaces as a test failure instead of a silent stack
     * trace on the toolkit thread.
     */
    public static void onFxThread(Runnable block) throws InterruptedException {
        startToolkit();
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> thrown = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                block.run();
            } catch (Throwable throwable) {
                thrown.set(throwable);
            } finally {
                done.countDown();
            }
        });
        if (!done.await(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException("JavaFX task did not finish");
        }
        Throwable throwable = thrown.get();
        if (throwable instanceof RuntimeException runtime) {
            throw runtime;
        }
        if (throwable instanceof Error error) {
            throw error;
        }
        if (throwable != null) {
            throw new IllegalStateException(throwable);
        }
    }
}
