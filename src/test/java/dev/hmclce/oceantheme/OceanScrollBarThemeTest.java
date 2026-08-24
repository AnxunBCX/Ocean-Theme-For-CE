package dev.hmclce.oceantheme;

import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.control.SkinBase;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanScrollBarThemeTest {
    private static final long FX_TIMEOUT_SECONDS = 30L;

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
    void replacesLegacySkinsAndRemovesTheWhiteScrollbarLaneInLightAndDarkOceanPages() throws Exception {
        for (String brightness : new String[]{"ocean-light", "ocean-dark"}) {
            for (Orientation orientation : Orientation.values()) {
                ScrollBarSnapshot floatSkin = runOnFxThread(
                        () -> renderFloatScrollBar(brightness, orientation));
                ScrollBarSnapshot standardSkin = runOnFxThread(
                        () -> renderStandardScrollBar(brightness, orientation));

                String mode = brightness + " " + orientation;
                assertTransparentLane(floatSkin, mode + " Ocean replacement for HMCL CE FloatScrollBarSkin");
                assertTransparentLane(standardSkin, mode + " standard ScrollBarSkin");
            }
        }
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void rainbowSidebarDoesNotHideItsAnimatedParentBehindStaticViewports() throws Exception {
        SidebarLayers layers = runOnFxThread(() -> {
            StackPane sidebarContent = new StackPane();
            sidebarContent.getStyleClass().add("advanced-list-box-content");
            ScrollPane sidebar = new ScrollPane(sidebarContent);
            sidebar.getStyleClass().addAll("ocean-sidebar", "ocean-shell-sidebar-scroll");

            StackPane root = themedRoot(sidebar, "ocean-light");
            root.getStyleClass().add("ocean-palette-12");
            Scene scene = styledScene(root);
            root.applyCss();
            root.layout();

            Region viewport = (Region) sidebar.lookup(".viewport");
            assertNotNull(viewport);
            return new SidebarLayers(firstBackground(viewport), firstBackground(sidebarContent));
        });

        assertTransparent(layers.viewport(), "rainbow sidebar viewport");
        assertTransparent(layers.content(), "rainbow sidebar content");
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void oceanScrollBarSupportsWheelAndTrackPaging() throws Exception {
        ScrollInteractionSnapshot snapshot = runOnFxThread(() -> {
            ScrollBar bar = new ScrollBar();
            bar.setOrientation(Orientation.VERTICAL);
            bar.setMin(0.0);
            bar.setMax(100.0);
            bar.setVisibleAmount(20.0);
            bar.setBlockIncrement(20.0);
            bar.setValue(50.0);

            StackPane root = themedRoot(bar, "ocean-dark");
            Scene scene = styledScene(root);
            root.applyCss();
            root.layout();

            assertEquals("dev.hmclce.oceantheme.OceanScrollBarSkin",
                    bar.getSkin().getClass().getName());

            bar.fireEvent(scrollEvent(-40.0));
            double afterWheel = bar.getValue();

            Node track = bar.lookup(".track");
            assertNotNull(track);
            track.fireEvent(mousePressed(track, 2.0, Math.max(2.0, track.getBoundsInLocal().getHeight() - 2.0)));
            return new ScrollInteractionSnapshot(afterWheel, bar.getValue());
        });

        assertTrue(snapshot.afterWheel() > 50.0,
                "wheel-down over the scrollbar must move toward its maximum");
        assertTrue(snapshot.afterTrackClick() > snapshot.afterWheel(),
                "clicking below the thumb must page toward the scrollbar maximum");
    }

    private static ScrollBarSnapshot renderFloatScrollBar(String brightness,
                                                           Orientation orientation) {
        ScrollBar bar = new ScrollBar();
        bar.setOrientation(orientation);
        bar.setMin(0.0);
        bar.setMax(100.0);
        bar.setVisibleAmount(25.0);
        bar.setSkin(new RectangleScrollBarSkin(bar));

        StackPane root = themedRoot(bar, brightness);
        Scene scene = styledScene(root);
        root.applyCss();
        root.layout();
        assertEquals(OceanScrollBarSkin.class, bar.getSkin().getClass(),
                "Ocean CSS must replace HMCL CE's drag-only scrollbar skin");
        return snapshot(bar, false);
    }

    private static ScrollBarSnapshot renderStandardScrollBar(String brightness,
                                                              Orientation orientation) {
        ScrollBar bar = new ScrollBar();
        bar.setOrientation(orientation);
        bar.setMin(0.0);
        bar.setMax(100.0);
        bar.setVisibleAmount(25.0);

        StackPane root = themedRoot(bar, brightness);
        Scene scene = styledScene(root);
        root.applyCss();
        root.layout();
        return snapshot(bar, false);
    }

    private static StackPane themedRoot(Node content, String brightness) {
        StackPane root = new StackPane(content);
        root.getStyleClass().addAll("ocean-theme-root", brightness, "ocean-palette-active");
        root.setStyle("-ocean-text: #203246; -ocean-card: #ffffff;"
                + " -ocean-sidebar: #f9fcff; -ocean-color-4: #63a7e7;"
                + " -fx-accent: #2f86df; -monet-surface-tint: #2f86df;");
        return root;
    }

    private static Scene styledScene(StackPane root) {
        Scene scene = new Scene(root, 120.0, 360.0);
        scene.getStylesheets().add(oceanStylesheet());
        return scene;
    }

    private static ScrollBarSnapshot snapshot(ScrollBar bar, boolean expectFloatSkin) {
        Node track = bar.lookup(".track");
        Node trackBackground = bar.lookup(".track-background");
        Node thumb = bar.lookup(".thumb");
        Node increment = bar.lookup(".increment-button");
        Node decrement = bar.lookup(".decrement-button");

        assertNotNull(track, "HMCL CE FloatScrollBarSkin should expose its track");
        assertNotNull(thumb, "HMCL CE FloatScrollBarSkin should expose its thumb");
        if (expectFloatSkin) {
            assertTrue(track instanceof Shape,
                    "HMCL CE ScrollPane should use the Rectangle-based FloatScrollBarSkin");
        }

        return new ScrollBarSnapshot(
                firstBackground(bar),
                firstBackground(trackBackground),
                shapeFill(track),
                firstBackground(increment),
                firstBackground(decrement),
                isVisiblePaint(shapeFill(thumb)) || isVisiblePaint(firstBackground(thumb)));
    }

    private static void assertTransparentLane(ScrollBarSnapshot snapshot, String message) {
        assertNotWhite(snapshot.barBackground(), message + " scrollbar background");
        assertNotWhite(snapshot.trackBackground(), message + " track background");
        assertNotWhite(snapshot.trackFill(), message + " track fill");
        assertNotWhite(snapshot.incrementBackground(), message + " increment button");
        assertNotWhite(snapshot.decrementBackground(), message + " decrement button");
        assertTrue(snapshot.thumbVisible(), message + " thumb must stay visible");
    }

    private static Paint firstBackground(Node node) {
        if (!(node instanceof javafx.scene.layout.Region region)
                || region.getBackground() == null
                || region.getBackground().getFills().isEmpty()) {
            return Color.TRANSPARENT;
        }
        return region.getBackground().getFills().get(0).getFill();
    }

    private static Paint shapeFill(Node node) {
        return node instanceof Shape shape ? shape.getFill() : Color.TRANSPARENT;
    }

    private static boolean isVisiblePaint(Paint paint) {
        return !(paint instanceof Color color) || color.getOpacity() > 0.02;
    }

    private static void assertTransparent(Paint paint, String message) {
        assertTrue(paint instanceof Color color && color.getOpacity() <= 0.02,
                message + " must expose the animated parent background, was " + paint);
    }

    private static void assertNotWhite(Paint paint, String message) {
        if (paint instanceof Color color) {
            assertFalse(color.getOpacity() > 0.02
                            && color.getRed() > 0.94
                            && color.getGreen() > 0.94
                            && color.getBlue() > 0.94,
                    message + " must not render an opaque white strip");
        }
    }

    private static String oceanStylesheet() {
        return Objects.requireNonNull(
                        OceanScrollBarThemeTest.class.getResource("ocean-theme.css"),
                        "Missing bundled Ocean Theme stylesheet")
                .toExternalForm();
    }

    private static ScrollEvent scrollEvent(double deltaY) {
        return new ScrollEvent(ScrollEvent.SCROLL, 2.0, 2.0, 2.0, 2.0,
                false, false, false, false, false, false,
                0.0, deltaY, 0.0, deltaY,
                ScrollEvent.HorizontalTextScrollUnits.NONE, 0.0,
                ScrollEvent.VerticalTextScrollUnits.NONE, 0.0,
                0, null);
    }

    private static MouseEvent mousePressed(Node source, double x, double y) {
        MouseEvent event = new MouseEvent(MouseEvent.MOUSE_PRESSED,
                x, y, x, y, MouseButton.PRIMARY, 1,
                false, false, false, false,
                true, false, false, true, false, false, null);
        return event.copyFor(source, source);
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

    private record ScrollBarSnapshot(Paint barBackground,
                                     Paint trackBackground,
                                     Paint trackFill,
                                     Paint incrementBackground,
                                     Paint decrementBackground,
                                     boolean thumbVisible) {
    }

    private record SidebarLayers(Paint viewport, Paint content) {
    }

    private record ScrollInteractionSnapshot(double afterWheel, double afterTrackClick) {
    }

    private static final class RectangleScrollBarSkin extends SkinBase<ScrollBar> {
        private RectangleScrollBarSkin(ScrollBar bar) {
            super(bar);
            Rectangle track = new Rectangle(6.0, 340.0);
            track.getStyleClass().add("track");
            Rectangle thumb = new Rectangle(6.0, 84.0);
            thumb.getStyleClass().add("thumb");
            getChildren().addAll(track, thumb);
        }
    }
}
