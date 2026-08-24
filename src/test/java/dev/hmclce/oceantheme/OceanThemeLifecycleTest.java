package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import org.jackhuang.hmcl.ui.Controllers;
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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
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
