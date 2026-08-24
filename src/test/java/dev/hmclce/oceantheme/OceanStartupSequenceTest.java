package dev.hmclce.oceantheme;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression coverage for the non-overlapping startup logo sequence. */
final class OceanStartupSequenceTest {
    private static final long FX_TIMEOUT_SECONDS = 30L;
    private static final String STARTUP_LOGO_PROPERTY = "hmcl.startupLogo";

    @BeforeAll
    static void startToolkit() throws Exception {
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
    void windowAnimationHookLeavesTheUnmappedSceneReadyToPaint() throws Exception {
        runOnFxThread(() -> {
            String originalLogo = System.getProperty(STARTUP_LOGO_PROPERTY);
            String originalMotion = System.getProperty(OceanMotion.DISABLE_PROPERTY);
            Stage primaryStage = new Stage();
            StackPane primaryRoot = new StackPane();
            try {
                primaryStage.setOpacity(1.0);
                primaryRoot.setOpacity(1.0);
                primaryStage.setScene(new Scene(primaryRoot));
                System.setProperty(STARTUP_LOGO_PROPERTY, "true");
                System.clearProperty(OceanMotion.DISABLE_PROPERTY);

                assertFalse(primaryStage.isShowing(),
                        "the regression requires the host stage to be prepared before show()");
                assertEquals(3000.0,
                        OceanStartupSequence.firstPaintDelay(Duration.ZERO).toMillis(), 0.0001,
                        "the logo must hold for three seconds before launcher initialization");
                assertFalse(OceanStartupSequence.playHostWindowAnimation(),
                        "the startup logo should own the first window reveal");
                assertEquals(1.0, primaryStage.getOpacity(), 0.0001,
                        "pre-show stage opacity must stay intact for Linux window managers");
                assertEquals(1.0, primaryRoot.getOpacity(), 0.0001,
                        "the unmapped scene must remain paint-ready for Linux window managers");
            } finally {
                OceanStartupSequence.revealPrimaryStage();
                primaryStage.close();
                restoreProperty(STARTUP_LOGO_PROPERTY, originalLogo);
                restoreProperty(OceanMotion.DISABLE_PROPERTY, originalMotion);
            }
        });
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void defersTheNativeStageUntilTheLogoHasClosed() throws Exception {
        CountDownLatch finished = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        AtomicReference<Stage> primaryStageRef = new AtomicReference<>();
        String originalLogo = System.getProperty(STARTUP_LOGO_PROPERTY);
        String originalMotion = System.getProperty(OceanMotion.DISABLE_PROPERTY);

        Platform.runLater(() -> {
            try {
                Stage primaryStage = new Stage();
                StackPane primaryRoot = new StackPane();
                primaryStageRef.set(primaryStage);

                primaryStage.setScene(new Scene(primaryRoot));
                System.setProperty(STARTUP_LOGO_PROPERTY, "true");
                System.clearProperty(OceanMotion.DISABLE_PROPERTY);

                assertEquals(3000.0,
                        OceanStartupSequence.firstPaintDelay(Duration.ZERO).toMillis(), 0.0001);
                assertFalse(OceanStartupSequence.playHostWindowAnimation());
                OceanStartupSequence.showPrimaryStage(primaryStage);
                assertFalse(primaryStage.isShowing(),
                        "the launcher must remain unmapped while the logo is visible");
                assertEquals(1.0, primaryRoot.getOpacity(), 0.0001,
                        "deferral must not make the launcher scene transparent");

                primaryStage.setOpacity(0.0);
                primaryRoot.setOpacity(0.0);
                primaryRoot.setScaleX(0.8);
                primaryRoot.setScaleY(0.8);
                primaryRoot.setScaleZ(0.8);
                OceanStartupSequence.revealPrimaryStage();

                PauseTransition settle = new PauseTransition(Duration.millis(500.0));
                settle.setOnFinished(event -> {
                    try {
                        assertTrue(primaryStage.isShowing(),
                                "the launcher must be mapped after the logo closes");
                        assertEquals(1.0, primaryStage.getOpacity(), 0.0001,
                                "the revealed stage must stay opaque");
                        assertEquals(1.0, primaryRoot.getOpacity(), 0.0001,
                                "the revealed scene root must stay opaque");
                        assertEquals(1.0, primaryRoot.getScaleX(), 0.0001,
                                "the revealed scene root must restore its horizontal scale");
                        assertEquals(1.0, primaryRoot.getScaleY(), 0.0001,
                                "the revealed scene root must restore its vertical scale");
                        assertEquals(1.0, primaryRoot.getScaleZ(), 0.0001,
                                "the revealed scene root must restore its depth scale");
                    } catch (Throwable throwable) {
                        failure.set(throwable);
                    } finally {
                        cleanup(primaryStage, originalLogo, originalMotion);
                        finished.countDown();
                    }
                });
                settle.play();
            } catch (Throwable throwable) {
                failure.set(throwable);
                cleanup(primaryStageRef.get(), originalLogo, originalMotion);
                finished.countDown();
            }
        });

        assertTrue(finished.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS),
                "the startup reveal did not settle");
        if (failure.get() instanceof Exception exception) {
            throw exception;
        }
        if (failure.get() instanceof Error error) {
            throw error;
        }
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void defersTheNativeStageEvenWhenThemeAnimationsAreDisabled() throws Exception {
        AtomicReference<Stage> primaryStageRef = new AtomicReference<>();
        String originalLogo = System.getProperty(STARTUP_LOGO_PROPERTY);
        String originalMotion = System.getProperty(OceanMotion.DISABLE_PROPERTY);

        try {
            runOnFxThread(() -> {
                Stage primaryStage = new Stage();
                primaryStage.setScene(new Scene(new StackPane()));

                primaryStageRef.set(primaryStage);
                System.setProperty(STARTUP_LOGO_PROPERTY, "true");
                System.setProperty(OceanMotion.DISABLE_PROPERTY, "true");

                assertEquals(3000.0,
                        OceanStartupSequence.firstPaintDelay(Duration.ZERO).toMillis(), 0.0001,
                        "the startup ordering must not depend on theme animation settings");
                OceanStartupSequence.showPrimaryStage(primaryStage);
                assertFalse(primaryStage.isShowing(),
                        "reduced motion must not allow the launcher to overlap the logo");

                OceanStartupSequence.revealPrimaryStage();
            });

            // revealPrimaryStage schedules the native mapping with runLater.
            runOnFxThread(() -> assertTrue(primaryStageRef.get().isShowing(),
                    "the launcher must still appear after the logo closes"));
        } finally {
            runOnFxThread(() -> cleanup(primaryStageRef.get(), originalLogo, originalMotion));
        }
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void repeatedRevealOnlyConsumesThePendingStageOnce() throws Exception {
        AtomicReference<Stage> primaryStageRef = new AtomicReference<>();
        String originalLogo = System.getProperty(STARTUP_LOGO_PROPERTY);
        String originalMotion = System.getProperty(OceanMotion.DISABLE_PROPERTY);

        try {
            runOnFxThread(() -> {
                Stage primaryStage = new Stage();
                primaryStage.setScene(new Scene(new StackPane()));
                primaryStageRef.set(primaryStage);
                System.setProperty(STARTUP_LOGO_PROPERTY, "true");
                System.clearProperty(OceanMotion.DISABLE_PROPERTY);

                OceanStartupSequence.firstPaintDelay(Duration.ZERO);
                OceanStartupSequence.showPrimaryStage(primaryStage);
                OceanStartupSequence.revealPrimaryStage();
                OceanStartupSequence.revealPrimaryStage();
            });

            runOnFxThread(() -> assertTrue(primaryStageRef.get().isShowing(),
                    "a repeated close callback must not lose the pending Stage"));
        } finally {
            runOnFxThread(() -> {
                OceanStartupSequence.revealPrimaryStage();
                if (primaryStageRef.get() != null) {
                    primaryStageRef.get().close();
                }
                restoreProperty(STARTUP_LOGO_PROPERTY, originalLogo);
                restoreProperty(OceanMotion.DISABLE_PROPERTY, originalMotion);
            });
        }
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void stageReadyAfterAnEarlyLogoCloseIsShownDirectly() throws Exception {
        AtomicReference<Stage> primaryStageRef = new AtomicReference<>();
        String originalLogo = System.getProperty(STARTUP_LOGO_PROPERTY);
        String originalMotion = System.getProperty(OceanMotion.DISABLE_PROPERTY);

        try {
            runOnFxThread(() -> {
                Stage primaryStage = new Stage();
                primaryStage.setScene(new Scene(new StackPane()));
                primaryStageRef.set(primaryStage);
                System.setProperty(STARTUP_LOGO_PROPERTY, "true");
                System.clearProperty(OceanMotion.DISABLE_PROPERTY);

                OceanStartupSequence.firstPaintDelay(Duration.ZERO);
                OceanStartupSequence.revealPrimaryStage();
                OceanStartupSequence.showPrimaryStage(primaryStage);

                assertTrue(primaryStage.isShowing(),
                        "a Stage prepared after an exceptional logo close must not remain pending");
            });
        } finally {
            runOnFxThread(() -> {
                OceanStartupSequence.revealPrimaryStage();
                if (primaryStageRef.get() != null) {
                    primaryStageRef.get().close();
                }
                restoreProperty(STARTUP_LOGO_PROPERTY, originalLogo);
                restoreProperty(OceanMotion.DISABLE_PROPERTY, originalMotion);
            });
        }
    }

    private static void cleanup(Stage primaryStage, String originalLogo, String originalMotion) {
        if (primaryStage != null) {
            primaryStage.close();
        }
        restoreProperty(STARTUP_LOGO_PROPERTY, originalLogo);
        restoreProperty(OceanMotion.DISABLE_PROPERTY, originalMotion);
    }

    private static void restoreProperty(String name, String value) {
        if (value == null) {
            System.clearProperty(name);
        } else {
            System.setProperty(name, value);
        }
    }

    private static void runOnFxThread(FxRunnable action) throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable throwable) {
                failure.set(throwable);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS),
                "JavaFX action did not complete");
        if (failure.get() instanceof Exception exception) {
            throw exception;
        }
        if (failure.get() instanceof Error error) {
            throw error;
        }
    }

    @FunctionalInterface
    private interface FxRunnable {
        void run() throws Exception;
    }
}
