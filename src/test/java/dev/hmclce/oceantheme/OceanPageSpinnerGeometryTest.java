package dev.hmclce.oceantheme;

import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Geometry regression for {@link OceanPageSpinner} under the HMCL {@code PluginStorePage} host
 * usage pattern.
 *
 * <p>{@code PluginStorePage} declares {@code loadingSpinner = new JFXSpinner()} and then calls
 * {@code loadingSpinner.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE)} before overlaying
 * it in a {@link StackPane}. {@code USE_PREF_SIZE} pins the control's maximum to whatever its
 * preferred size resolves to, so a control that reports the inherited {@code JFXSpinner} preferred
 * size collapses the shared 230x112 Ocean Theme loading card instead of presenting it. This test asserts
 * the control itself carries the shared card geometry so it matches the other themed loaders
 * installed through {@link OceanLoadingSupport}.</p>
 */
final class OceanPageSpinnerGeometryTest {
    private static final double CARD_MIN_WIDTH = 210.0;
    private static final double CARD_MIN_HEIGHT = 96.0;
    private static final double CARD_PREF_WIDTH = 230.0;
    private static final double CARD_PREF_HEIGHT = 112.0;
    private static final double EPSILON = 0.5;
    private static final long FX_TIMEOUT_SECONDS = 30L;

    @BeforeAll
    static void startToolkit() throws Exception {
        // Keep the pickaxe animation frozen so the layout pass is deterministic and the JVM
        // does not retain a running timeline after the test finishes.
        System.setProperty(OceanMotion.DISABLE_PROPERTY, "true");

        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyRunning) {
            // Another test class already booted the toolkit in this JVM.
            started.countDown();
        }
        assertTrue(started.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS), "JavaFX toolkit did not start");
        Platform.setImplicitExit(false);
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void presentsSharedLoadingCardGeometryWhenHostPinsMaxSizeToPref() throws Exception {
        Geometry geometry = runOnFxThread(() -> {
            OceanPageSpinner spinner = new OceanPageSpinner();
            // Exactly what PluginStorePage's constructor does to its loadingSpinner.
            spinner.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

            StackPane overlay = new StackPane(spinner);
            overlay.getStyleClass().add("ocean-theme-root");
            StackPane root = new StackPane(overlay);
            Scene scene = new Scene(root, 900.0, 600.0);
            scene.getStylesheets().add(stylesheet());

            root.applyCss();
            root.layout();

            Node card = spinner.lookup(".ocean-loading-card");
            Node host = spinner.lookup(".ocean-loading-host");
            return new Geometry(
                    spinner.prefWidth(-1.0),
                    spinner.prefHeight(-1.0),
                    spinner.getLayoutBounds(),
                    card == null ? null : card.getLayoutBounds(),
                    card == null ? null : card.localToScene(card.getLayoutBounds()),
                    spinner.localToScene(spinner.getLayoutBounds()),
                    host != null);
        });

        assertTrue(geometry.prefWidth() >= CARD_PREF_WIDTH - EPSILON,
                () -> "spinner pref width should present the shared 230px Ocean Theme loading card, was "
                        + geometry.prefWidth());
        assertTrue(geometry.prefHeight() >= CARD_PREF_HEIGHT - EPSILON,
                () -> "spinner pref height should present the shared 112px Ocean Theme loading card, was "
                        + geometry.prefHeight());

        assertNotNull(geometry.cardBounds(), "spinner should contain a .ocean-loading-card node");
        assertTrue(geometry.cardBounds().getWidth() >= CARD_MIN_WIDTH - EPSILON,
                () -> "laid out card width should be at least " + CARD_MIN_WIDTH + ", was "
                        + geometry.cardBounds().getWidth());
        assertTrue(geometry.cardBounds().getHeight() >= CARD_MIN_HEIGHT - EPSILON,
                () -> "laid out card height should be at least " + CARD_MIN_HEIGHT + ", was "
                        + geometry.cardBounds().getHeight());

        // The other themed loaders (installed via OceanLoadingSupport) render the card at its full
        // preferred 230x112. Pinning this control to a hard 230x112 would leave only 182x64 of
        // content inside the 24px ".ocean-loading-host" padding and collapse the card to its 210x96
        // minimum, which is the inconsistency this regression guards.
        assertTrue(geometry.cardBounds().getWidth() >= CARD_PREF_WIDTH - EPSILON,
                () -> "card should render at the shared " + CARD_PREF_WIDTH + "px width like the "
                        + "other Ocean Theme loaders, was " + geometry.cardBounds().getWidth()
                        + " (control " + geometry.controlLayoutBounds().getWidth() + ")");
        assertTrue(geometry.cardBounds().getHeight() >= CARD_PREF_HEIGHT - EPSILON,
                () -> "card should render at the shared " + CARD_PREF_HEIGHT + "px height like the "
                        + "other Ocean Theme loaders, was " + geometry.cardBounds().getHeight()
                        + " (control " + geometry.controlLayoutBounds().getHeight() + ")");

        Bounds card = geometry.cardInScene();
        Bounds control = geometry.controlInScene();
        assertTrue(card.getMinX() >= control.getMinX() - EPSILON
                        && card.getMaxX() <= control.getMaxX() + EPSILON
                        && card.getMinY() >= control.getMinY() - EPSILON
                        && card.getMaxY() <= control.getMaxY() + EPSILON,
                () -> "card " + describe(card) + " must fit inside the spinner " + describe(control)
                        + " instead of being clipped");

        assertTrue(geometry.hasLoadingHost(),
                "inner host should carry .ocean-loading-host so the shared loader CSS applies");
    }

    private static String stylesheet() {
        return java.util.Objects.requireNonNull(
                        OceanPageSpinner.class.getResource("ocean-theme.css"),
                        "Missing bundled Ocean Theme stylesheet")
                .toExternalForm();
    }

    private static String describe(Bounds bounds) {
        return "[" + bounds.getMinX() + ", " + bounds.getMinY() + " -> "
                + bounds.getMaxX() + ", " + bounds.getMaxY() + "]";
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

    private record Geometry(
            double prefWidth,
            double prefHeight,
            Bounds controlLayoutBounds,
            Bounds cardBounds,
            Bounds cardInScene,
            Bounds controlInScene,
            boolean hasLoadingHost) {
    }
}
