package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Paint;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.construct.Navigator;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Stack;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Verifies plugin lifecycle ownership of theme animation and title-image publication state.
@NotNullByDefault
final class OceanThemeLifecycleTest {
    /// Starts JavaFX before constructing isolated decorator roots and animation timelines.
    @BeforeAll
    static void startToolkit() throws InterruptedException {
        FxTestSupport.startToolkit();
    }

    /// Releases static launcher and animation state after every lifecycle scenario.
    @AfterEach
    void resetSharedState() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OceanThemeService.stopAnimations();
            setTemporaryPaletteActive(false);
            setCurrentDecorator(null);
        });
    }

    /// Verifies disable stops theme 12, rejects a queued tick, and allows a later enable to resume it.
    @Test
    void disableStopsQueuedTickAndReenableRestartsRainbow(@TempDir Path dataDirectory)
            throws InterruptedException {
        OceanThemePlugin plugin = activatePlugin(dataDirectory);
        AtomicReference<@Nullable Timeline> stoppedTimeline = new AtomicReference<>();

        FxTestSupport.onFxThread(() -> {
            Decorator decorator = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(OpenPclThemeEngine.RAINBOW_THEME_ID);
            OceanThemeService.applyToDecorator(decorator);
            Timeline timeline = Objects.requireNonNull(currentTimeline(), "theme 12 did not start");
            assertEquals(Animation.Status.RUNNING, timeline.getStatus());

            plugin.onDisable();

            assertNull(currentTimeline(), "disable must release the service Timeline");
            assertEquals(Animation.Status.STOPPED, timeline.getStatus());
            int stoppedHue = rainbowHue();
            int stoppedStep = rainbowStep();
            String stoppedStyle = decorator.getRoot().getStyle();
            Objects.requireNonNull(timeline.getKeyFrames().get(0).getOnFinished())
                    .handle(new ActionEvent());
            assertEquals(stoppedHue, rainbowHue(), "a queued tick must not advance hue after disable");
            assertEquals(stoppedStyle, decorator.getRoot().getStyle(),
                    "a queued tick must not publish CSS after disable");
            stoppedTimeline.set(timeline);

            plugin.onEnable();
            OceanThemeService.applyToDecorator(decorator);
            Timeline restarted = Objects.requireNonNull(currentTimeline(), "reenable did not restart theme 12");
            assertEquals(stoppedHue, rainbowHue(), "reenable must retain process-level rainbow hue");
            assertEquals(stoppedStep, rainbowStep(), "reenable must retain process-level rainbow step");
            assertNotSame(stoppedTimeline.get(), restarted);
            assertEquals(Animation.Status.RUNNING, restarted.getStatus());
            plugin.onDisable();
            setCurrentDecorator(null);
        });
    }

    /// Verifies unload stops and releases an already running theme-12 Timeline.
    @Test
    void unloadStopsRunningRainbow(@TempDir Path dataDirectory) throws InterruptedException {
        OceanThemePlugin plugin = activatePlugin(dataDirectory);

        FxTestSupport.onFxThread(() -> {
            Decorator decorator = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(OpenPclThemeEngine.RAINBOW_THEME_ID);
            OceanThemeService.applyToDecorator(decorator);
            Timeline timeline = Objects.requireNonNull(currentTimeline(), "theme 12 did not start");

            plugin.onUnload();

            assertNull(currentTimeline(), "unload must release the service Timeline");
            assertEquals(Animation.Status.STOPPED, timeline.getStatus());
        });
    }

    /// Verifies a production rainbow tick bypasses root CSS and stop restores the captured Paint.
    @Test
    void rainbowTickPublishesDirectPaintAndStopRestoresCss(@TempDir Path dataDirectory)
            throws InterruptedException {
        activatePlugin(dataDirectory);

        FxTestSupport.onFxThread(() -> {
            Decorator decorator = createDecoratorWithTitleImage();
            StackPane root = (StackPane) decorator.getRoot();
            Region toolbar = new Region();
            toolbar.getStyleClass().add("jfx-tool-bar");
            toolbar.setStyle("-fx-background-color: -ocean-title-background;");
            root.getChildren().add(toolbar);
            new Scene(root, 320, 180);

            OceanThemeService.applyTheme(OpenPclThemeEngine.RAINBOW_THEME_ID);
            OceanThemeService.applyToDecorator(decorator);
            root.applyCss();

            Timeline timeline = Objects.requireNonNull(currentTimeline(), "theme 12 did not start");
            OceanDynamicPalettePublisher publisher = Objects.requireNonNull(
                    currentPublisher(), "theme 12 did not create a Paint publisher");
            String rootStyle = root.getStyle();
            Paint initialTitle = firstBackgroundPaint(toolbar);

            Objects.requireNonNull(timeline.getKeyFrames().get(0).getOnFinished())
                    .handle(new ActionEvent());

            assertSame(publisher, currentPublisher());
            assertEquals(rootStyle, root.getStyle(), "a production tick must not rewrite root CSS");
            assertNotEquals(initialTitle, firstBackgroundPaint(toolbar));

            OceanThemeService.stopSpecialEffects();

            assertNull(currentTimeline());
            assertNull(currentPublisher());
            assertEquals(initialTitle, firstBackgroundPaint(toolbar));
        });
    }

    /// Verifies a full CSS palette change replaces the publisher whose templates use the old baseline.
    @Test
    void brightnessChangeRestartsRainbowPublisherAgainstNewCssBaseline(@TempDir Path dataDirectory)
            throws InterruptedException {
        activatePlugin(dataDirectory);

        FxTestSupport.onFxThread(() -> {
            Decorator decorator = createDecoratorWithTitleImage();
            StackPane root = (StackPane) decorator.getRoot();
            Region colorOneSurface = new Region();
            colorOneSurface.setStyle("-fx-background-color: -ocean-color-1;");
            root.getChildren().add(colorOneSurface);
            new Scene(root, 320, 180);
            setRainbowHue(0);

            OceanThemeService.applyTheme(OpenPclThemeEngine.RAINBOW_THEME_ID);
            root.applyCss();
            Timeline originalTimeline = Objects.requireNonNull(currentTimeline());
            OceanDynamicPalettePublisher originalPublisher = Objects.requireNonNull(currentPublisher());
            Objects.requireNonNull(originalTimeline.getKeyFrames().get(0).getOnFinished())
                    .handle(new ActionEvent());

            OceanThemeService.setDarkMode(false);
            root.applyCss();

            Timeline restartedTimeline = Objects.requireNonNull(currentTimeline());
            OceanDynamicPalettePublisher restartedPublisher = Objects.requireNonNull(currentPublisher());
            Paint beforeNextTick = firstBackgroundPaint(colorOneSurface);
            Objects.requireNonNull(restartedTimeline.getKeyFrames().get(0).getOnFinished())
                    .handle(new ActionEvent());

            assertNotSame(originalTimeline, restartedTimeline,
                    "a CSS baseline change must replace the old rainbow Timeline");
            assertNotSame(originalPublisher, restartedPublisher,
                    "a CSS baseline change must replace the old Paint mapper");
            assertNotEquals(beforeNextTick, firstBackgroundPaint(colorOneSurface),
                    "the replacement publisher must keep Color1 moving after a brightness change");
        });
    }

    /// Verifies old ticks and queued persistent work cannot cross a rapid lifecycle restart.
    @Test
    void queuedOldGenerationWorkCannotCrossRapidReenable(@TempDir Path dataDirectory)
            throws InterruptedException {
        OceanThemePlugin plugin = activatePlugin(dataDirectory);
        AtomicReference<@Nullable Decorator> decorator = new AtomicReference<>();
        AtomicReference<@Nullable Timeline> oldTimeline = new AtomicReference<>();
        AtomicReference<@Nullable String> persistentStyle = new AtomicReference<>();
        AtomicInteger expectedHue = new AtomicInteger();
        FxTestSupport.onFxThread(() -> {
            Decorator current = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(OpenPclThemeEngine.RAINBOW_THEME_ID);
            OceanThemeService.applyToDecorator(current);
            decorator.set(current);
            oldTimeline.set(Objects.requireNonNull(currentTimeline()));
            persistentStyle.set(current.getRoot().getStyle());
            OceanThemeService.stopSpecialEffects();
            assertNull(currentTimeline());
            setRainbowHue((rainbowHue() + 60) % 360);
            expectedHue.set(rainbowHue());
        });

        CountDownLatch fxBlocked = new CountDownLatch(1);
        CountDownLatch releaseFx = new CountDownLatch(1);
        CountDownLatch inspected = new CountDownLatch(1);
        AtomicReference<@Nullable Timeline> timelineBeforeNewApply = new AtomicReference<>();
        AtomicReference<@Nullable String> styleBeforeNewApply = new AtomicReference<>();
        AtomicInteger hueBeforeNewApply = new AtomicInteger();
        blockFxQueue(fxBlocked, releaseFx);
        try {
            assertTrue(fxBlocked.await(10, TimeUnit.SECONDS), "JavaFX queue was not blocked");
            synchronizeSpecialEffects();
            OceanThemeService.applyCurrent();
            plugin.onDisable();
            Platform.runLater(() -> {
                timelineBeforeNewApply.set(currentTimeline());
                styleBeforeNewApply.set(Objects.requireNonNull(decorator.get()).getRoot().getStyle());
                hueBeforeNewApply.set(rainbowHue());
                inspected.countDown();
            });
            OceanThemeService.activate();
            OceanThemeService.applyCurrent();
            Objects.requireNonNull(Objects.requireNonNull(oldTimeline.get())
                            .getKeyFrames().get(0).getOnFinished())
                    .handle(new ActionEvent());
        } finally {
            releaseFx.countDown();
        }

        assertTrue(inspected.await(10, TimeUnit.SECONDS), "old lifecycle work was not inspected");
        assertAll("old generation work must remain inert after rapid reenable",
                () -> assertNull(timelineBeforeNewApply.get(),
                        "old synchronization created a Timeline after reenable"),
                () -> assertEquals(persistentStyle.get(), styleBeforeNewApply.get(),
                        "old applyNow published CSS after reenable"),
                () -> assertEquals(expectedHue.get(), hueBeforeNewApply.get(),
                        "old Timeline tick advanced hue after reenable"));

        FxTestSupport.onFxThread(() -> assertEquals(
                Animation.Status.RUNNING,
                Objects.requireNonNull(currentTimeline(), "new lifecycle did not restore theme 12").getStatus()));
    }

    /// Verifies an old temporary publication cannot survive disable or suppress new persistent state.
    @Test
    void temporaryPreviewDisableAndRapidReenableRestoresThemeTwelve(@TempDir Path dataDirectory)
            throws InterruptedException {
        OceanThemePlugin plugin = activatePlugin(dataDirectory);
        AtomicReference<@Nullable Decorator> decorator = new AtomicReference<>();
        AtomicReference<@Nullable String> persistentStyle = new AtomicReference<>();
        FxTestSupport.onFxThread(() -> {
            Decorator current = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(OpenPclThemeEngine.RAINBOW_THEME_ID);
            OceanThemeService.applyToDecorator(current);
            decorator.set(current);
            persistentStyle.set(current.getRoot().getStyle());
            assertTrue(titleImageUrl(current).endsWith("/themes/12.png"));
            assertEquals(Animation.Status.RUNNING, Objects.requireNonNull(currentTimeline()).getStatus());
        });

        CountDownLatch fxBlocked = new CountDownLatch(1);
        CountDownLatch releaseFx = new CountDownLatch(1);
        CountDownLatch inspected = new CountDownLatch(1);
        AtomicReference<@Nullable String> imageBeforeNewApply = new AtomicReference<>();
        AtomicReference<@Nullable String> styleBeforeNewApply = new AtomicReference<>();
        AtomicBoolean temporaryBeforeNewApply = new AtomicBoolean();
        blockFxQueue(fxBlocked, releaseFx);
        try {
            assertTrue(fxBlocked.await(10, TimeUnit.SECONDS), "JavaFX queue was not blocked");
            OceanThemeService.previewTemporaryPalette(210, 80, 0, false);
            plugin.onDisable();
            Platform.runLater(() -> {
                Decorator current = Objects.requireNonNull(decorator.get());
                imageBeforeNewApply.set(nullableTitleImageUrl(current));
                styleBeforeNewApply.set(current.getRoot().getStyle());
                temporaryBeforeNewApply.set(temporaryPaletteActive());
                inspected.countDown();
            });
            OceanThemeService.activate();
            OceanThemeService.applyCurrent();
        } finally {
            releaseFx.countDown();
        }

        assertTrue(inspected.await(10, TimeUnit.SECONDS), "temporary ownership was not inspected");
        @Nullable String inspectedImage = imageBeforeNewApply.get();
        assertAll("temporary ownership must end at lifecycle disable",
                () -> assertNotNull(inspectedImage,
                        "old temporary apply cleared persistent artwork after reenable"),
                () -> assertTrue(inspectedImage != null && inspectedImage.endsWith("/themes/12.png"),
                        "persistent theme-12 artwork was not retained"),
                () -> assertEquals(persistentStyle.get(), styleBeforeNewApply.get(),
                        "old temporary apply replaced persistent CSS after reenable"),
                () -> assertFalse(temporaryBeforeNewApply.get(),
                        "disable must release temporary palette ownership"));

        FxTestSupport.onFxThread(() -> {
            Decorator current = Objects.requireNonNull(decorator.get());
            assertTrue(titleImageUrl(current).endsWith("/themes/12.png"));
            assertEquals(persistentStyle.get(), current.getRoot().getStyle());
            assertFalse(temporaryPaletteActive());
            assertEquals(Animation.Status.RUNNING,
                    Objects.requireNonNull(currentTimeline(), "theme 12 did not recover after reenable").getStatus());
        });
    }

    /// Verifies a queued custom-preview task cannot create a delay in a later lifecycle generation.
    @Test
    void queuedCustomPreviewCannotEnterReenabledLifecycle(@TempDir Path dataDirectory)
            throws InterruptedException {
        OceanThemePlugin plugin = activatePlugin(dataDirectory);
        CountDownLatch fxBlocked = new CountDownLatch(1);
        CountDownLatch releaseFx = new CountDownLatch(1);
        CountDownLatch inspected = new CountDownLatch(1);
        AtomicReference<@Nullable PauseTransition> previewAfterReenable = new AtomicReference<>();
        blockFxQueue(fxBlocked, releaseFx);
        try {
            assertTrue(fxBlocked.await(10, TimeUnit.SECONDS), "JavaFX queue was not blocked");
            OceanThemeService.previewCustomValue("hue", 240);
            plugin.onDisable();
            Platform.runLater(() -> {
                previewAfterReenable.set(currentCustomPreviewDelay());
                inspected.countDown();
            });
            OceanThemeService.activate();
        } finally {
            releaseFx.countDown();
        }

        assertTrue(inspected.await(10, TimeUnit.SECONDS), "custom preview was not inspected");
        assertNull(previewAfterReenable.get(), "old lifecycle created a custom preview delay after reenable");
    }

    /// Verifies temporary no-image palettes clear artwork and restoration republishes selected metadata.
    @Test
    void temporaryPaletteClearsAndRestoreReinstatesTitleImage(@TempDir Path dataDirectory)
            throws InterruptedException {
        activatePlugin(dataDirectory);

        FxTestSupport.onFxThread(() -> {
            Decorator decorator = createDecoratorWithTitleImage();
            ImageView imageView = titleImage(decorator);
            OceanThemeService.applyTheme(5);
            OceanThemeService.applyToDecorator(decorator);
            Image selectedImage = Objects.requireNonNull(imageView.getImage());
            assertTrue(Objects.requireNonNull(selectedImage.getUrl()).endsWith("/themes/5.png"));

            OceanThemeService.previewTemporaryPalette(210, 80, 0, false);

            assertNull(imageView.getImage(), "temporary no-image metadata must clear stale artwork");
            assertFalse(imageView.isVisible());

            OceanThemeService.restoreSelectedPalette();

            Image restoredImage = Objects.requireNonNull(imageView.getImage());
            assertTrue(Objects.requireNonNull(restoredImage.getUrl()).endsWith("/themes/5.png"));
            assertTrue(imageView.isVisible());
            assertEquals(OceanThemeService.currentTitleImageOpacity(), imageView.getOpacity());
        });
    }

    /// Verifies rebuilt navigation artwork follows decorator-published temporary metadata.
    @Test
    void rebuiltNavigationUsesPublishedTemporaryTitleImageState(@TempDir Path dataDirectory)
            throws InterruptedException {
        activatePlugin(dataDirectory);

        FxTestSupport.onFxThread(() -> {
            Decorator decorator = createShellDecorator();
            OceanThemeService.applyTheme(42);
            OceanThemeService.applyToDecorator(decorator);
            BorderPane originalNavigation = rebuildNavigation(decorator);
            ImageView originalImage = navigationTitleImage(originalNavigation);
            assertTrue(imageUrl(originalImage).endsWith("/themes/42.png"));

            OceanThemeService.previewTemporaryPalette(210, 80, 0, false);
            assertNull(originalImage.getImage());
            assertFalse(originalImage.isVisible());

            BorderPane rebuiltNavigation = rebuildNavigation(decorator);
            ImageView rebuiltImage = navigationTitleImage(rebuiltNavigation);
            assertNull(rebuiltImage.getImage(),
                    "navigation rebuilt during a no-image preview must not resurrect persisted artwork");
            assertFalse(rebuiltImage.isVisible());

            OceanThemeService.restoreSelectedPalette();

            assertTrue(imageUrl(originalImage).endsWith("/themes/42.png"));
            assertTrue(imageUrl(rebuiltImage).endsWith("/themes/42.png"));
            assertTrue(originalImage.isVisible());
            assertTrue(rebuiltImage.isVisible());
            BorderPane restoredNavigation = rebuildNavigation(decorator);
            assertTrue(imageUrl(navigationTitleImage(restoredNavigation)).endsWith("/themes/42.png"));
        });
    }

    /// Verifies navigation created before root publication falls back to persistent metadata.
    @Test
    void navigationWithoutPublishedMetadataUsesPersistentTitleImage(@TempDir Path dataDirectory)
            throws InterruptedException {
        activatePlugin(dataDirectory);

        FxTestSupport.onFxThread(() -> {
            OceanThemeService.applyTheme(42);
            Decorator decorator = createShellDecorator();

            ImageView imageView = navigationTitleImage(rebuildNavigation(decorator));

            assertTrue(imageUrl(imageView).endsWith("/themes/42.png"));
            assertTrue(imageView.isVisible());
            assertEquals(OceanThemeService.currentTitleImageOpacity(), imageView.getOpacity());
        });
    }

    /// Verifies FX-thread disable replaces an already published preview with the persistent palette.
    @Test
    void fxThreadDisableRestoresPublishedTemporaryPalette(@TempDir Path dataDirectory)
            throws InterruptedException {
        OceanThemePlugin plugin = activatePlugin(dataDirectory);

        FxTestSupport.onFxThread(() -> {
            Decorator decorator = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(42);
            OceanThemeService.applyToDecorator(decorator);
            String persistentStyle = decorator.getRoot().getStyle();

            OceanThemeService.previewWhiteoutPalette();
            assertNotEquals(persistentStyle, decorator.getRoot().getStyle());
            assertNull(titleImage(decorator).getImage());

            plugin.onDisable();

            assertEquals(persistentStyle, decorator.getRoot().getStyle());
            assertTrue(titleImageUrl(decorator).endsWith("/themes/42.png"));
            assertNull(currentTimeline(), "disable restoration must not restart special effects");
            assertFalse(temporaryPaletteActive());
        });
    }

    /// Verifies off-FX disable queues exactly one persistent restoration without animation.
    @Test
    void offFxDisableRestoresPublishedTemporaryPalette(@TempDir Path dataDirectory)
            throws InterruptedException {
        OceanThemePlugin plugin = activatePlugin(dataDirectory);
        AtomicReference<@Nullable Decorator> decorator = new AtomicReference<>();
        AtomicReference<@Nullable String> persistentStyle = new AtomicReference<>();
        FxTestSupport.onFxThread(() -> {
            Decorator current = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(42);
            OceanThemeService.applyToDecorator(current);
            persistentStyle.set(current.getRoot().getStyle());
            OceanThemeService.previewWhiteoutPalette();
            assertNull(titleImage(current).getImage());
            decorator.set(current);
        });

        plugin.onDisable();

        FxTestSupport.onFxThread(() -> {
            Decorator current = Objects.requireNonNull(decorator.get());
            assertEquals(persistentStyle.get(), current.getRoot().getStyle());
            assertTrue(titleImageUrl(current).endsWith("/themes/42.png"));
            assertNull(currentTimeline(), "queued disable restoration must leave the Timeline released");
            assertFalse(temporaryPaletteActive());
        });
    }

    /// Verifies a stale disable restoration cannot overwrite a newer lifecycle publication.
    @Test
    void staleDisableRestoreCannotOverwriteNewLifecycleApply(@TempDir Path dataDirectory)
            throws InterruptedException {
        OceanThemePlugin plugin = activatePlugin(dataDirectory);
        AtomicReference<@Nullable Decorator> decorator = new AtomicReference<>();
        FxTestSupport.onFxThread(() -> {
            Decorator current = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(42);
            OceanThemeService.applyToDecorator(current);
            OceanThemeService.previewWhiteoutPalette();
            assertNull(titleImage(current).getImage());
            decorator.set(current);
        });

        CountDownLatch fxBlocked = new CountDownLatch(1);
        CountDownLatch releaseFx = new CountDownLatch(1);
        CountDownLatch inspected = new CountDownLatch(1);
        AtomicReference<@Nullable String> inspectedImage = new AtomicReference<>();
        blockFxQueue(fxBlocked, releaseFx);
        try {
            assertTrue(fxBlocked.await(10, TimeUnit.SECONDS), "JavaFX queue was not blocked");
            Platform.runLater(() -> {
                OceanThemeService.activate();
                OceanThemeService.applyCurrent();
            });
            plugin.onDisable();
            OceanThemeService.applyTheme(5);
            Platform.runLater(() -> {
                inspectedImage.set(nullableTitleImageUrl(Objects.requireNonNull(decorator.get())));
                inspected.countDown();
            });
        } finally {
            releaseFx.countDown();
        }

        assertTrue(inspected.await(10, TimeUnit.SECONDS), "new lifecycle publication was not inspected");
        @Nullable String image = inspectedImage.get();
        assertNotNull(image);
        assertTrue(image != null && image.endsWith("/themes/5.png"),
                "the old theme-42 disable restore overwrote the new lifecycle palette");
        FxTestSupport.onFxThread(() -> assertNull(currentTimeline()));
    }

    /// Verifies initialization invalidates an old temporary lifecycle without restoring its persistent palette.
    @Test
    void initializeDoesNotRestorePreviousLifecyclePalette(@TempDir Path dataDirectory)
            throws InterruptedException {
        activatePlugin(dataDirectory);
        AtomicReference<@Nullable Decorator> decorator = new AtomicReference<>();
        AtomicReference<@Nullable String> whiteoutStyle = new AtomicReference<>();
        FxTestSupport.onFxThread(() -> {
            Decorator current = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(42);
            OceanThemeService.applyToDecorator(current);
            OceanThemeService.previewWhiteoutPalette();
            assertNull(titleImage(current).getImage());
            whiteoutStyle.set(current.getRoot().getStyle());
            decorator.set(current);
        });

        CountDownLatch fxBlocked = new CountDownLatch(1);
        CountDownLatch releaseFx = new CountDownLatch(1);
        blockFxQueue(fxBlocked, releaseFx);
        try {
            assertTrue(fxBlocked.await(10, TimeUnit.SECONDS), "JavaFX queue was not blocked");

            OceanThemeService.initialize(dataDirectory.resolve("next-state"));
            OceanThemeService.applyCurrent();

            assertEquals(0, OceanThemeService.currentThemeId());
            assertFalse(temporaryPaletteActive());
            assertNull(currentTimeline());
        } finally {
            releaseFx.countDown();
        }

        FxTestSupport.onFxThread(() -> {
            Decorator current = Objects.requireNonNull(decorator.get());
            assertEquals(whiteoutStyle.get(), current.getRoot().getStyle(),
                    "initialization must not queue restoration from the previous data directory");
            assertNull(titleImage(current).getImage());
            assertFalse(titleImage(current).isVisible());
            assertNull(currentTimeline());
            assertFalse(temporaryPaletteActive());
        });
    }

    /// Verifies repeated plugin stops retain the first queued persistent restoration.
    @Test
    void repeatedDisableAndUnloadPreserveQueuedRestore(@TempDir Path dataDirectory)
            throws InterruptedException {
        OceanThemePlugin plugin = activatePlugin(dataDirectory);
        AtomicReference<@Nullable Decorator> decorator = new AtomicReference<>();
        AtomicReference<@Nullable String> persistentStyle = new AtomicReference<>();
        FxTestSupport.onFxThread(() -> {
            Decorator current = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(42);
            OceanThemeService.applyToDecorator(current);
            persistentStyle.set(current.getRoot().getStyle());
            OceanThemeService.previewWhiteoutPalette();
            assertNull(titleImage(current).getImage());
            decorator.set(current);
        });

        CountDownLatch fxBlocked = new CountDownLatch(1);
        CountDownLatch releaseFx = new CountDownLatch(1);
        blockFxQueue(fxBlocked, releaseFx);
        try {
            assertTrue(fxBlocked.await(10, TimeUnit.SECONDS), "JavaFX queue was not blocked");
            plugin.onDisable();
            plugin.onUnload();
        } finally {
            releaseFx.countDown();
        }

        FxTestSupport.onFxThread(() -> {
            Decorator current = Objects.requireNonNull(decorator.get());
            assertEquals(persistentStyle.get(), current.getRoot().getStyle());
            assertTrue(titleImageUrl(current).endsWith("/themes/42.png"));
            assertNull(currentTimeline());
            assertFalse(temporaryPaletteActive());
        });
    }

    /// Verifies temporary publication and lifecycle deactivation cannot interleave inside root publication.
    @Test
    void temporaryPublicationIsAtomicWithDeactivate(@TempDir Path dataDirectory)
            throws InterruptedException {
        activatePlugin(dataDirectory);
        AtomicReference<@Nullable Decorator> decorator = new AtomicReference<>();
        AtomicReference<@Nullable String> persistentStyle = new AtomicReference<>();
        CountDownLatch publicationEntered = new CountDownLatch(1);
        CountDownLatch releasePublication = new CountDownLatch(1);
        FxTestSupport.onFxThread(() -> {
            Decorator current = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(42);
            OceanThemeService.applyToDecorator(current);
            persistentStyle.set(current.getRoot().getStyle());
            AtomicBoolean intercept = new AtomicBoolean(true);
            current.getRoot().styleProperty().addListener((observable, oldStyle, newStyle) -> {
                if (intercept.compareAndSet(true, false)) {
                    publicationEntered.countDown();
                    awaitPublicationRelease(releasePublication);
                }
            });
            decorator.set(current);
        });

        OceanThemeService.previewWhiteoutPalette();
        assertTrue(publicationEntered.await(10, TimeUnit.SECONDS), "temporary publication did not enter setStyle");
        AtomicReference<@Nullable Throwable> stopFailure = new AtomicReference<>();
        Thread stopThread = new Thread(() -> {
            try {
                OceanThemeService.stopAnimations();
            } catch (Throwable throwable) {
                stopFailure.set(throwable);
            }
        }, "ocean-test-deactivate");
        stopThread.start();
        try {
            awaitBlockedOrTerminated(stopThread);
        } finally {
            releasePublication.countDown();
        }
        joinLifecycleThread(stopThread);
        assertNull(stopFailure.get());

        FxTestSupport.onFxThread(() -> {
            Decorator current = Objects.requireNonNull(decorator.get());
            assertEquals(persistentStyle.get(), current.getRoot().getStyle(),
                    "deactivation missed a temporary palette published across its ownership check");
            assertTrue(titleImageUrl(current).endsWith("/themes/42.png"));
            assertNull(currentTimeline());
        });
    }

    /// Verifies a lifecycle activation cannot complete in the middle of inactive restore publication.
    @Test
    void restorePublicationIsAtomicWithActivate(@TempDir Path dataDirectory)
            throws InterruptedException {
        activatePlugin(dataDirectory);
        AtomicReference<@Nullable Decorator> decorator = new AtomicReference<>();
        CountDownLatch restoreEntered = new CountDownLatch(1);
        CountDownLatch releaseRestore = new CountDownLatch(1);
        FxTestSupport.onFxThread(() -> {
            Decorator current = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(42);
            OceanThemeService.applyToDecorator(current);
            OceanThemeService.previewWhiteoutPalette();
            assertNull(titleImage(current).getImage());
            AtomicBoolean intercept = new AtomicBoolean(true);
            current.getRoot().styleProperty().addListener((observable, oldStyle, newStyle) -> {
                if (intercept.compareAndSet(true, false)) {
                    restoreEntered.countDown();
                    awaitPublicationRelease(releaseRestore);
                }
            });
            decorator.set(current);
        });

        OceanThemeService.stopAnimations();
        assertTrue(restoreEntered.await(10, TimeUnit.SECONDS), "persistent restore did not enter setStyle");
        AtomicReference<@Nullable Throwable> activateFailure = new AtomicReference<>();
        Thread activateThread = new Thread(() -> {
            try {
                OceanThemeService.activate();
            } catch (Throwable throwable) {
                activateFailure.set(throwable);
            }
        }, "ocean-test-activate");
        activateThread.start();
        Thread.State contenderState;
        try {
            contenderState = awaitBlockedOrTerminated(activateThread);
        } finally {
            releaseRestore.countDown();
        }
        joinLifecycleThread(activateThread);

        assertEquals(Thread.State.BLOCKED, contenderState,
                "activation completed while the previous generation was still publishing its restore");
        assertNull(activateFailure.get());
        FxTestSupport.onFxThread(() -> {
            Decorator current = Objects.requireNonNull(decorator.get());
            assertTrue(titleImageUrl(current).endsWith("/themes/42.png"));
            assertNull(currentTimeline());
        });
    }

    /// Verifies repeated activation retains the current generation and its running Timeline ownership.
    @Test
    void repeatedActivateKeepsCurrentTimelineGeneration(@TempDir Path dataDirectory)
            throws InterruptedException {
        activatePlugin(dataDirectory);

        FxTestSupport.onFxThread(() -> {
            Decorator decorator = createDecoratorWithTitleImage();
            OceanThemeService.applyTheme(OpenPclThemeEngine.RAINBOW_THEME_ID);
            OceanThemeService.applyToDecorator(decorator);
            Timeline timeline = Objects.requireNonNull(currentTimeline());
            int initialHue = rainbowHue();

            long firstRepeatedGeneration = OceanThemeService.activate();
            long secondRepeatedGeneration = OceanThemeService.activate();

            assertEquals(firstRepeatedGeneration, secondRepeatedGeneration);
            assertSame(timeline, currentTimeline());
            Objects.requireNonNull(timeline.getKeyFrames().get(0).getOnFinished())
                    .handle(new ActionEvent());
            assertNotEquals(initialHue, rainbowHue(),
                    "the retained Timeline must still own the active lifecycle generation");
            assertEquals(Animation.Status.RUNNING, timeline.getStatus());
        });
    }

    /// Initializes both services, enables the plugin, and drains its initial apply task.
    private static OceanThemePlugin activatePlugin(Path dataDirectory) throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OceanThemeInstaller.initialize(dataDirectory);
            OceanThemeService.initialize(dataDirectory);
            setCurrentDecorator(null);
        });
        OceanThemePlugin plugin = new OceanThemePlugin();
        plugin.onEnable();
        FxTestSupport.onFxThread(() -> {
            // Drain the enable task before each test installs its isolated decorator.
        });
        return plugin;
    }

    /// Creates an isolated Decorator shell containing only the root state used by palette publication.
    private static Decorator createDecoratorWithTitleImage() {
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            Field singletonField = unsafeClass.getDeclaredField("theUnsafe");
            singletonField.setAccessible(true);
            Object unsafe = Objects.requireNonNull(singletonField.get(null));
            Method allocateInstance = unsafeClass.getMethod("allocateInstance", Class.class);
            Decorator decorator = (Decorator) Objects.requireNonNull(
                    allocateInstance.invoke(unsafe, Decorator.class));
            StackPane root = new StackPane();
            Field rootField = Decorator.class.getDeclaredField("root");
            rootField.setAccessible(true);
            rootField.set(decorator, root);

            ImageView imageView = new ImageView();
            imageView.setId("ocean-title-theme-image");
            root.getChildren().add(imageView);
            setCurrentDecorator(decorator);
            return decorator;
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not create isolated launcher decorator", exception);
        }
    }

    /// Creates an isolated decorator with a real initialized Ocean shell navigator.
    private static Decorator createShellDecorator() {
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            Field singletonField = unsafeClass.getDeclaredField("theUnsafe");
            singletonField.setAccessible(true);
            Object unsafe = Objects.requireNonNull(singletonField.get(null));
            Method allocateInstance = unsafeClass.getMethod("allocateInstance", Class.class);
            Decorator decorator = (Decorator) Objects.requireNonNull(
                    allocateInstance.invoke(unsafe, Decorator.class));
            StackPane root = new StackPane();
            Field rootField = Decorator.class.getDeclaredField("root");
            rootField.setAccessible(true);
            rootField.set(decorator, root);
            Navigator navigator = new Navigator();
            Field stackField = Navigator.class.getDeclaredField("stack");
            stackField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Stack<Node> pages = (Stack<Node>) Objects.requireNonNull(stackField.get(navigator));
            pages.push(new OceanShellPage(
                    OceanSection.LAUNCH, new StackPane(), new StackPane(), 280.0));
            Field navigatorField = Decorator.class.getDeclaredField("navigator");
            navigatorField.setAccessible(true);
            navigatorField.set(decorator, navigator);
            setCurrentDecorator(decorator);
            return decorator;
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not create isolated shell decorator", exception);
        }
    }

    /// Builds and attaches one navigation bar through the production decorator path.
    private static BorderPane rebuildNavigation(Decorator decorator) {
        BorderPane navigation = new BorderPane();
        ((StackPane) decorator.getRoot()).getChildren().add(navigation);
        OceanThemeInstaller.decorateNavigationBar(navigation, decorator, null, null);
        return navigation;
    }

    /// Returns the title artwork created inside one rebuilt navigation bar.
    private static ImageView navigationTitleImage(BorderPane navigation) {
        return (ImageView) Objects.requireNonNull(
                navigation.lookup("#ocean-title-theme-image"),
                "rebuilt navigation has no title image");
    }

    /// Returns the required image URL from one title-artwork view.
    private static String imageUrl(ImageView imageView) {
        return Objects.requireNonNull(
                Objects.requireNonNull(imageView.getImage(), "title artwork is hidden").getUrl());
    }

    /// Returns the title-image node installed in the supplied isolated decorator.
    private static ImageView titleImage(Decorator decorator) {
        return (ImageView) Objects.requireNonNull(
                decorator.getRoot().lookup("#ocean-title-theme-image"),
                "isolated decorator has no title image");
    }

    /// Returns the required title-image URL from one isolated decorator.
    private static String titleImageUrl(Decorator decorator) {
        return Objects.requireNonNull(nullableTitleImageUrl(decorator), "decorator has no title artwork");
    }

    /// Returns the current title-image URL, or `null` when artwork is hidden.
    private static @Nullable String nullableTitleImageUrl(Decorator decorator) {
        @Nullable Image image = titleImage(decorator).getImage();
        return image == null ? null : image.getUrl();
    }

    /// Reads the service Timeline to verify real lifecycle ownership without adding production test hooks.
    private static @Nullable Timeline currentTimeline() {
        try {
            Field field = OceanThemeService.class.getDeclaredField("specialThemeTimeline");
            field.setAccessible(true);
            return (Timeline) field.get(null);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not inspect special-theme Timeline", exception);
        }
    }

    /// Reads the direct Paint publisher paired with the current special-theme Timeline.
    private static @Nullable OceanDynamicPalettePublisher currentPublisher() {
        try {
            Field field = OceanThemeService.class.getDeclaredField("specialThemePublisher");
            field.setAccessible(true);
            return (OceanDynamicPalettePublisher) field.get(null);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not inspect special-theme Paint publisher", exception);
        }
    }

    /// Returns the first background fill used by one lifecycle test surface.
    private static Paint firstBackgroundPaint(Region region) {
        assertFalse(region.getBackground().getFills().isEmpty(), "test surface has no background fill");
        return region.getBackground().getFills().get(0).getFill();
    }

    /// Reads process-level rainbow hue to verify stopped ticks cannot mutate it.
    private static int rainbowHue() {
        try {
            Field field = OceanThemeService.class.getDeclaredField("rainbowHue");
            field.setAccessible(true);
            return field.getInt(null);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not inspect rainbow hue", exception);
        }
    }

    /// Reads process-level rainbow direction to verify lifecycle stops preserve it.
    private static int rainbowStep() {
        try {
            Field field = OceanThemeService.class.getDeclaredField("rainbowStep");
            field.setAccessible(true);
            return field.getInt(null);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not inspect rainbow step", exception);
        }
    }

    /// Sets process-level rainbow hue to make stale CSS publication observable.
    private static void setRainbowHue(int hue) {
        try {
            Field field = OceanThemeService.class.getDeclaredField("rainbowHue");
            field.setAccessible(true);
            field.setInt(null, hue);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not set rainbow hue", exception);
        }
    }

    /// Reads the pending custom preview delay, or `null` when no delay owns publication.
    private static @Nullable PauseTransition currentCustomPreviewDelay() {
        try {
            Field field = OceanThemeService.class.getDeclaredField("customPreviewDelay");
            field.setAccessible(true);
            return (PauseTransition) field.get(null);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not inspect custom preview delay", exception);
        }
    }

    /// Reads whether temporary palette metadata currently owns decorator publication.
    private static boolean temporaryPaletteActive() {
        try {
            Field field = OceanThemeService.class.getDeclaredField("temporaryPaletteActive");
            field.setAccessible(true);
            return field.getBoolean(null);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not inspect temporary palette ownership", exception);
        }
    }

    /// Forces temporary ownership for cleanup without adding a production test hook.
    private static void setTemporaryPaletteActive(boolean active) {
        try {
            Field field = OceanThemeService.class.getDeclaredField("temporaryPaletteActive");
            field.setAccessible(true);
            field.setBoolean(null, active);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not reset temporary palette ownership", exception);
        }
    }

    /// Blocks the JavaFX queue until the supplied release latch is opened.
    private static void blockFxQueue(CountDownLatch blocked, CountDownLatch release) {
        Platform.runLater(() -> {
            blocked.countDown();
            try {
                if (!release.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("test did not release the JavaFX queue");
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("JavaFX queue blocker was interrupted", exception);
            }
        });
    }

    /// Waits inside a synchronous style listener until the test releases publication.
    private static void awaitPublicationRelease(CountDownLatch release) {
        try {
            if (!release.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("test did not release palette publication");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("palette publication was interrupted", exception);
        }
    }

    /// Waits without sleeping until a lifecycle contender reaches the lock or finishes without one.
    private static Thread.State awaitBlockedOrTerminated(Thread thread) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            Thread.State state = thread.getState();
            if (state == Thread.State.BLOCKED || state == Thread.State.TERMINATED) {
                return state;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("lifecycle contender did not reach a deterministic state");
    }

    /// Joins one lifecycle contender and verifies it did not remain blocked after publication release.
    private static void joinLifecycleThread(Thread thread) throws InterruptedException {
        thread.join(TimeUnit.SECONDS.toMillis(10));
        assertFalse(thread.isAlive(), "lifecycle contender did not finish after publication release");
    }

    /// Invokes the real private synchronization path so its queued JavaFX task can be controlled.
    private static void synchronizeSpecialEffects() {
        try {
            Method method = OceanThemeService.class.getDeclaredMethod("synchronizeSpecialEffects");
            method.setAccessible(true);
            method.invoke(null);
        } catch (IllegalAccessException | NoSuchMethodException exception) {
            throw new AssertionError("could not invoke special-theme synchronization", exception);
        } catch (InvocationTargetException exception) {
            throw new AssertionError("special-theme synchronization failed", exception.getCause());
        }
    }

    /// Replaces the host's static decorator reference for an isolated publication scenario.
    private static void setCurrentDecorator(@Nullable Decorator decorator) {
        try {
            Field field = Controllers.class.getDeclaredField("decorator");
            field.setAccessible(true);
            field.set(null, decorator);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not replace launcher decorator", exception);
        }
    }
}
