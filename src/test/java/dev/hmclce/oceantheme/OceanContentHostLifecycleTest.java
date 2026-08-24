package dev.hmclce.oceantheme;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import org.jackhuang.hmcl.ui.construct.PageAware;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanContentHostLifecycleTest {
    private static final long FX_TIMEOUT_SECONDS = 30L;

    @BeforeAll
    static void startToolkit() throws Exception {
        System.setProperty(OceanMotion.DISABLE_PROPERTY, "true");

        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyRunning) {
            started.countDown();
        }
        assertTrue(started.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS),
                "JavaFX toolkit did not start");
        Platform.setImplicitExit(false);
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void activatesPageSelectedAfterHostWasAttached() throws Exception {
        Lifecycle lifecycle = runOnFxThread(() -> {
            OceanContentHost host = new OceanContentHost();
            StackPane toolbox = new StackPane();
            TestPage lobby = new TestPage();
            host.setContent(toolbox);

            StackPane root = new StackPane(host);
            new Scene(root, 900.0, 600.0);
            root.applyCss();
            root.layout();

            host.setContent(lobby);
            return new Lifecycle(lobby.shownCount, lobby.hiddenCount, lobby,
                    host.getChildren().get(0));
        });

        assertEquals(1, lifecycle.shownCount(),
                "the lobby must receive onPageShown when selected in a visible shell");
        assertEquals(0, lifecycle.hiddenCount());
        assertSame(lifecycle.page(), lifecycle.visibleNode());
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void doesNotActivatePageWhileHostIsDetached() throws Exception {
        Lifecycle lifecycle = runOnFxThread(() -> {
            OceanContentHost host = new OceanContentHost();
            TestPage lobby = new TestPage();
            host.setContent(lobby);
            return new Lifecycle(lobby.shownCount, lobby.hiddenCount, lobby,
                    host.getChildren().get(0));
        });

        assertEquals(0, lifecycle.shownCount());
        assertEquals(0, lifecycle.hiddenCount());
        assertSame(lifecycle.page(), lifecycle.visibleNode());
    }

    private static <T> T runOnFxThread(FxSupplier<T> supplier) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(supplier.get());
            } catch (Throwable throwable) {
                failure.set(throwable);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS),
                "JavaFX action did not complete within " + FX_TIMEOUT_SECONDS + "s");
        Throwable throwable = failure.get();
        if (throwable instanceof Exception exception) {
            throw exception;
        }
        if (throwable != null) {
            throw new AssertionError(throwable);
        }
        return result.get();
    }

    @FunctionalInterface
    private interface FxSupplier<T> {
        T get() throws Exception;
    }

    private static final class TestPage extends StackPane implements PageAware {
        private int shownCount;
        private int hiddenCount;

        @Override
        public void onPageShown() {
            shownCount++;
        }

        @Override
        public void onPageHidden() {
            hiddenCount++;
        }
    }

    private record Lifecycle(int shownCount, int hiddenCount, TestPage page,
                             javafx.scene.Node visibleNode) {
    }
}
