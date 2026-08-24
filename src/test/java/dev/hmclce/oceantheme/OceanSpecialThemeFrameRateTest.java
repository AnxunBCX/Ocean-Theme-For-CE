package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.scene.Scene;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Verifies that the rainbow theme publishes complete OpenPCL CSS palettes at its native cadence.
@NotNullByDefault
final class OceanSpecialThemeFrameRateTest {
    /// Matches every serialized gradient stop percentage.
    private static final Pattern STOP_PERCENTAGE = Pattern.compile("(?:^|\\s)(-?\\d+(?:\\.\\d+)?%)");

    /// Matches a gradient that incorrectly rebuilds Paint from legacy single-color variables.
    private static final Pattern LEGACY_LOOKED_UP_GRADIENT = Pattern.compile(
            "linear-gradient\\([^)]*-(?:ocean-bg-(?:start|end)|"
                    + "ocean-title-(?:left|mid-left|mid-right|right))",
            Pattern.DOTALL);

    /// Temporary directory used to verify persisted theme identifiers.
    @TempDir
    Path dataDirectory;

    /// Starts JavaFX for real CSS parsing and scene-graph ownership regressions.
    @BeforeAll
    static void startToolkit() throws InterruptedException {
        FxTestSupport.startToolkit();
    }

    /// Verifies that special-theme refreshes use OpenPCL's 250 millisecond cadence.
    @Test
    void refreshesRainbowAtOpenPclCadence() {
        assertEquals(250, OceanThemeService.specialRefreshIntervalMillis());
        assertEquals(OpenPclThemeEngine.RAINBOW_INTERVAL_MILLIS,
                OceanThemeService.specialRefreshIntervalMillis());
    }

    /// Verifies that the implementation uses one CSS-publishing Timeline and no direct Paint ownership.
    @Test
    void usesTimelineWithoutLegacySceneGraphAnimation() throws Exception {
        String source = serviceSource();

        assertTrue(source.contains("Timeline specialThemeTimeline"));
        assertTrue(source.contains("Duration.millis(OpenPclThemeEngine.RAINBOW_INTERVAL_MILLIS)"));
        assertTrue(source.contains("setCycleCount(Animation.INDEFINITE)"));
        assertTrue(source.contains("OpenPclThemeEngine.advanceRainbowHue(rainbowHue, rainbowStep)"));
        assertTrue(source.contains("OpenPclThemeEngine.calculateTemporary("));
        assertTrue(source.contains("applyNow();"));
        assertTrue(source.contains("private static int rainbowHue;"));
        assertTrue(source.contains("private static int rainbowStep;"));
        assertTrue(source.contains("private static boolean rainbowInitialized;"));

        for (String forbidden : List.of(
                "AnimationTimer", "specialTargetFramesPerSecond", "advanceSpecialHue",
                "refreshSpecialSurfaces", "applyAnimated", "AnimatedSurface",
                "AnimatedForeground", "AnimatedPalette", "SurfaceRole", "ForegroundRole",
                "StyleableProperty", "backgroundProperty().set(", "textFillProperty().set(",
                "fillProperty().set(", "setBackground(", "setTextFill(", "setFill(",
                "getChildrenUnmodifiable()", "collectAnimatedNodes", "SPECIAL_SURFACE",
                "SPECIAL_FOREGROUND", "SPECIAL_TARGET_FPS", "SPECIAL_HUE_DEGREES_PER_SECOND",
                "lookupAll(", ".lookup(")) {
            assertFalse(source.contains(forbidden), () -> "legacy animation token remains: " + forbidden);
        }
    }

    /// Verifies that OpenPCL theme 42 survives persistence and service reinitialization.
    @Test
    void persistsAndReloadsOpenPclThemeFortyTwo() throws Exception {
        OceanThemeService.initialize(dataDirectory);
        OceanThemeService.applyTheme(42);

        Properties stored = savedState();
        assertEquals("42", stored.getProperty("themeId"));
        OceanThemeService.initialize(dataDirectory);

        assertEquals(42, OceanThemeService.currentThemeId());
        assertTrue(OceanThemeService.themes().stream()
                .anyMatch(theme -> theme.id() == 42 && "星空蓝".equals(theme.name())));
    }

    /// Verifies exact stop counts, offsets, and directions through the production gradient serializer.
    @Test
    void serializesOpenPclTitleAndPageGradientsWithoutChangingStops() {
        OpenPclThemeEngine.Palette themeFive = palette(5, 0);
        OpenPclThemeEngine.Palette rainbow = palette(12, 100);

        String themeFiveTitle = OceanThemeService.cssLinearGradient("to right", themeFive.titleStops());
        String rainbowTitle = OceanThemeService.cssLinearGradient("to right", rainbow.titleStops());
        String page = OceanThemeService.cssLinearGradient(
                "from 90% 0% to 10% 100%", rainbow.pageStops());

        assertTrue(themeFiveTitle.startsWith("linear-gradient(to right,"));
        assertEquals(List.of("0%", "50%", "100%"), stopPercentages(themeFiveTitle));
        assertEquals(3, themeFive.titleStops().size());
        assertTrue(rainbowTitle.startsWith("linear-gradient(to right,"));
        assertEquals(List.of("0%", "33%", "67%", "100%"), stopPercentages(rainbowTitle));
        assertEquals(4, rainbow.titleStops().size());
        assertTrue(page.startsWith("linear-gradient(from 90% 0% to 10% 100%,"));
        assertEquals(List.of("-10%", "40%", "110%"), stopPercentages(page));
        assertEquals(3, rainbow.pageStops().size());
    }

    /// Verifies title-image refresh state changes only for first or changed metadata.
    @Test
    void titleImageStateChangesOnlyWhenMetadataChanges() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            StackPane root = new StackPane();

            assertTrue(OceanThemeService.updateTitleImageState(root, 5, 0.5));
            assertFalse(OceanThemeService.updateTitleImageState(root, 5, 0.5));
            assertTrue(OceanThemeService.updateTitleImageState(root, 5, 0.25));

            OceanThemeService.clearPaletteState(root);
            assertTrue(OceanThemeService.updateTitleImageState(root, 5, 0.25),
                    "clearing a decorator must remove its title-image state");
        });
    }

    /// Verifies repeated palette publication preserves and can restore the host inline style.
    @Test
    void paletteMergePreservesAndRestoresHostInlineStyle() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            StackPane root = new StackPane();
            String hostStyle = "-host-owned-color: #123456; -fx-opacity: 0.91;";
            root.setStyle(hostStyle);

            OceanThemeService.mergePaletteStyle(root, "-ocean-first: #abcdef;");
            assertTrue(root.getStyle().contains(hostStyle));
            assertTrue(root.getStyle().contains("-ocean-first: #abcdef;"));

            OceanThemeService.mergePaletteStyle(root, "-ocean-second: #fedcba;");
            assertTrue(root.getStyle().contains(hostStyle));
            assertFalse(root.getStyle().contains("-ocean-first"));
            assertTrue(root.getStyle().contains("-ocean-second: #fedcba;"));

            OceanThemeService.clearPaletteState(root);
            assertEquals(hostStyle, root.getStyle());
        });
    }

    /// Verifies general out-of-range gradient stops are interpolated at JavaFX's visible boundaries.
    @Test
    void javaFxRenderableStopsInterpolateAndFreezeVisibleRange() {
        @Unmodifiable List<OpenPclThemeEngine.ColorStop> source = List.of(
                new OpenPclThemeEngine.ColorStop(-0.5, Color.RED),
                new OpenPclThemeEngine.ColorStop(0.5, Color.GREEN),
                new OpenPclThemeEngine.ColorStop(1.5, Color.BLUE));

        @Unmodifiable List<OpenPclThemeEngine.ColorStop> renderable =
                OceanThemeService.javaFxRenderableStops(source);

        assertEquals(List.of(0.0, 0.5, 1.0), renderable.stream()
                .map(OpenPclThemeEngine.ColorStop::offset).toList());
        assertEquals(Color.RED.interpolate(Color.GREEN, 0.5), renderable.get(0).color());
        assertEquals(Color.GREEN, renderable.get(1).color());
        assertEquals(Color.GREEN.interpolate(Color.BLUE, 0.5), renderable.get(2).color());
        assertThrows(UnsupportedOperationException.class,
                () -> renderable.add(new OpenPclThemeEngine.ColorStop(0.75, Color.WHITE)));
    }

    /// Verifies exact repeated boundary stops retain their order and hard color transitions.
    @Test
    void javaFxRenderableStopsPreserveRepeatedExactBoundaries() {
        @Unmodifiable List<OpenPclThemeEngine.ColorStop> source = List.of(
                new OpenPclThemeEngine.ColorStop(-0.5, Color.BLACK),
                new OpenPclThemeEngine.ColorStop(0, Color.RED),
                new OpenPclThemeEngine.ColorStop(0, Color.ORANGE),
                new OpenPclThemeEngine.ColorStop(0.5, Color.GREEN),
                new OpenPclThemeEngine.ColorStop(1, Color.BLUE),
                new OpenPclThemeEngine.ColorStop(1, Color.WHITE),
                new OpenPclThemeEngine.ColorStop(1.5, Color.PURPLE));

        assertEquals(source.subList(1, 6), OceanThemeService.javaFxRenderableStops(source));
    }

    /// Verifies JavaFX resolves the render-equivalent page gradient while raw OpenPCL stops remain published.
    @Test
    void javaFxParsesRenderablePageGradientWithInterpolatedBoundaries() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette palette = palette(0, 0);
            String style = OceanThemeService.paletteStyle(palette, false);
            String rawGradient = variable(style, "-ocean-page-background-openpcl");
            assertEquals(List.of("-10%", "40%", "110%"), stopPercentages(rawGradient));

            Region surface = new Region();
            surface.setStyle("-fx-background-color: -ocean-page-background;");
            StackPane root = new StackPane(surface);
            root.setStyle(style);
            new Scene(root, 320, 180);
            root.applyCss();

            BackgroundFill fill = surface.getBackground().getFills().get(0);
            assertTrue(fill.getFill() instanceof LinearGradient);
            LinearGradient gradient = (LinearGradient) fill.getFill();
            assertEquals(List.of(0.0, 0.4, 1.0), gradient.getStops().stream()
                    .map(javafx.scene.paint.Stop::getOffset).toList());
            assertColorClose(
                    palette.pageStops().get(0).color().interpolate(palette.pageStops().get(1).color(), 0.2),
                    gradient.getStops().get(0).getColor());
            assertColorClose(
                    palette.pageStops().get(1).color().interpolate(
                            palette.pageStops().get(2).color(), 6.0 / 7.0),
                    gradient.getStops().get(2).getColor());
        });
    }

    /// Verifies the stylesheet-only fallback preserves raw stops while rendering interpolated boundaries.
    @Test
    void defaultStylesheetPageGradientRendersMathematicalOpenPclBoundaries() throws Exception {
        FxTestSupport.onFxThread(() -> {
            Region surface = new Region();
            surface.getStyleClass().add("jfx-decorator-content-container");
            StackPane root = new StackPane(surface);
            root.getStyleClass().add("ocean-theme-root");
            root.getStylesheets().add(Objects.requireNonNull(OceanSpecialThemeFrameRateTest.class.getResource(
                    "/dev/hmclce/oceantheme/ocean-theme.css")).toExternalForm());
            new Scene(root, 320, 180);
            root.applyCss();

            BackgroundFill fill = surface.getBackground().getFills().get(0);
            assertTrue(fill.getFill() instanceof LinearGradient);
            LinearGradient gradient = (LinearGradient) fill.getFill();
            assertEquals(List.of(0.0, 0.4, 1.0), gradient.getStops().stream()
                    .map(javafx.scene.paint.Stop::getOffset).toList());
            assertColorClose(Color.web("#caeaf5").interpolate(Color.web("#dbe2f8"), 0.2),
                    gradient.getStops().get(0).getColor());
            assertColorClose(Color.web("#dbe2f8"), gradient.getStops().get(1).getColor());
            assertColorClose(Color.web("#dbe2f8"), gradient.getStops().get(2).getColor());
        });

        String rootRule = ruleContaining(stylesheet(), ".ocean-theme-root");
        String rawGradient = variable(rootRule, "-ocean-page-background-openpcl");
        String renderableGradient = variable(rootRule, "-ocean-page-background");
        assertEquals(List.of("-10%", "40%", "110%"), stopPercentages(rawGradient));
        assertEquals(List.of("0%", "40%", "100%"), stopPercentages(renderableGradient));
    }

    /// Verifies production calls guard title-image refresh and reuse root ownership helpers.
    @Test
    void decoratorPublicationUsesStateAndOwnershipGuards() throws Exception {
        String source = serviceSource();

        assertTrue(source.contains("mergePaletteStyle(root, paletteStyle(palette));"));
        assertTrue(source.contains(
                "if (updateTitleImageState(root, palette.titleImageId(), palette.titleImageOpacity()))"));
        assertTrue(source.contains("clearPaletteState(root);"));
    }

    /// Verifies that shell surfaces consume complete published gradients instead of rebuilding two-stop ones.
    @Test
    void cssConsumesCompletePublishedGradients() throws Exception {
        String css = stylesheet();

        String toolbar = ruleContaining(css,
                ".ocean-theme-root.ocean-palette-active .jfx-tool-bar");
        String decorator = ruleContaining(css,
                ".ocean-theme-root.ocean-palette-active .jfx-decorator-content-container");
        String shellPage = ruleContaining(css,
                ".ocean-theme-root.ocean-palette-active .ocean-shell-page");
        String shellContent = ruleContaining(css,
                ".ocean-theme-root.ocean-palette-active .ocean-shell-content");
        String launchCanvas = ruleContaining(css,
                ".ocean-theme-root .ocean-launch-canvas,");

        assertTrue(toolbar.contains("-fx-background-color: -ocean-title-background;"));
        assertFalse(toolbar.contains("-ocean-title-left"));
        assertTrue(decorator.contains("-fx-background-color: -ocean-page-background;"));
        assertFalse(decorator.contains("-ocean-bg-start"));
        assertTrue(shellPage.contains("-fx-background-color: -ocean-page-background;"));
        assertFalse(shellPage.contains("-ocean-bg-start"));
        assertFalse(shellPage.contains("-ocean-bg-end"));
        assertFalse(shellPage.contains("linear-gradient"));
        assertTrue(shellContent.contains("-fx-background-color: -ocean-page-background;"));
        assertFalse(shellContent.contains("linear-gradient"));
        assertTrue(launchCanvas.contains("-fx-background-color: -ocean-page-background;"));
        assertFalse(launchCanvas.contains("-ocean-bg-start"));
        assertFalse(LEGACY_LOOKED_UP_GRADIENT.matcher(css).find(),
                "CSS must consume complete Paint variables instead of rebuilding gradients");
    }

    /// Verifies that complete gradients augment rather than replace the public per-color variables.
    @Test
    void publishesCompleteAndCompatibilityPaletteVariables() {
        String style = OceanThemeService.paletteStyle(palette(12, 100), false);

        assertTrue(style.contains("-ocean-title-background: linear-gradient(to right,"));
        String rawPage = variable(style, "-ocean-page-background-openpcl");
        String renderablePage = variable(style, "-ocean-page-background");
        assertTrue(rawPage.startsWith("linear-gradient(from 90% 0% to 10% 100%,"));
        assertEquals(List.of("-10%", "40%", "110%"), stopPercentages(rawPage));
        assertTrue(renderablePage.startsWith("linear-gradient(from 90% 0% to 10% 100%,"));
        assertEquals(List.of("0%", "40%", "100%"), stopPercentages(renderablePage));
        String lightMetadataStyle = OceanThemeService.paletteStyle(palette(0, 0), false);
        assertTrue(lightMetadataStyle.contains("-ocean-color-bg0: #73abe3;"));
        assertTrue(lightMetadataStyle.contains(
                "-ocean-color-bg1: rgba(227, 240, 253, 0.7450980392156863);"));
        String darkStyle = OceanThemeService.paletteStyle(palette(0, 0), true);
        assertTrue(darkStyle.contains("-ocean-color-bg0: #73abe3;"));
        assertTrue(darkStyle.contains("-ocean-color-bg1: rgba(227, 240, 253, 0.7450980392156863);"));
        for (String variable : List.of(
                "-fx-accent", "-fx-focus-color", "-fx-faint-focus-color",
                "-ocean-accent", "-ocean-accent-dark", "-ocean-accent-light",
                "-ocean-sidebar", "-ocean-card", "-ocean-text",
                "-ocean-accent-transparent-04", "-ocean-accent-transparent-10",
                "-ocean-accent-transparent-50", "-ocean-card-transparent-50",
                "-ocean-card-transparent-80", "-ocean-text-transparent-38",
                "-ocean-text-transparent-62", "-ocean-text-transparent-78",
                "-ocean-color-6-transparent-50", "-ocean-color-6-transparent-80",
                "-ocean-color-7-transparent-80", "-ocean-color-8-transparent-01",
                "-ocean-color-8-transparent-20", "-ocean-color-8-transparent-47",
                "-ocean-title-left", "-ocean-title-mid-left", "-ocean-title-mid-right",
                "-ocean-title-right", "-ocean-bg-start", "-ocean-bg-end")) {
            assertTrue(style.contains(variable + ": "),
                    () -> "missing compatibility variable " + variable);
        }
        for (int index = 1; index <= 8; index++) {
            assertTrue(style.contains("-ocean-color-" + index + ": "),
                    "missing compatibility color " + index);
        }
    }

    /// Resolves one real OpenPCL light palette for serializer tests.
    private static OpenPclThemeEngine.Palette palette(int themeId, int rainbowHue) {
        return OpenPclThemeEngine.calculate(
                new OpenPclThemeEngine.Request(themeId, 180, 80, 20, 90, rainbowHue));
    }

    /// Extracts all gradient stop percentages while ignoring percentages in the direction vector.
    private static @Unmodifiable List<String> stopPercentages(String gradient) {
        int stopsStart = gradient.indexOf(',');
        Matcher matcher = STOP_PERCENTAGE.matcher(gradient.substring(stopsStart + 1));
        return matcher.results().map(result -> result.group(1)).toList();
    }

    /// Extracts one serialized looked-up variable value from a complete palette style.
    private static String variable(String style, String name) {
        int start = style.indexOf(name + ": ");
        assertTrue(start >= 0, () -> "missing CSS variable: " + name);
        int valueStart = start + name.length() + 2;
        int end = style.indexOf(';', valueStart);
        assertTrue(end >= 0, () -> "unterminated CSS variable: " + name);
        return style.substring(valueStart, end);
    }

    /// Compares RGB and opacity channels within one half-byte of CSS serialization precision.
    private static void assertColorClose(Color expected, Color actual) {
        double tolerance = 0.5 / 255.0 + 1.0e-12;
        assertEquals(expected.getRed(), actual.getRed(), tolerance);
        assertEquals(expected.getGreen(), actual.getGreen(), tolerance);
        assertEquals(expected.getBlue(), actual.getBlue(), tolerance);
        assertEquals(expected.getOpacity(), actual.getOpacity(), tolerance);
    }

    /// Returns the complete CSS rule containing the requested selector.
    private static String ruleContaining(String css, String selector) {
        int selectorStart = css.indexOf(selector);
        assertTrue(selectorStart >= 0, () -> "missing CSS selector: " + selector);
        int declarationStart = css.indexOf('{', selectorStart);
        int ruleEnd = css.indexOf('}', declarationStart);
        assertTrue(declarationStart >= 0 && ruleEnd >= 0, () -> "incomplete CSS rule: " + selector);
        return css.substring(selectorStart, ruleEnd + 1);
    }

    /// Reads the production service source used by implementation-contract assertions.
    private static String serviceSource() throws Exception {
        return Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanThemeService.java"));
    }

    /// Reads the Ocean stylesheet used by gradient-consumer assertions.
    private static String stylesheet() throws Exception {
        return Files.readString(Path.of("src", "main", "resources", "dev", "hmclce",
                "oceantheme", "ocean-theme.css"));
    }

    /// Reads the persisted theme state from the temporary plugin directory.
    private Properties savedState() throws Exception {
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(dataDirectory.resolve("theme.properties"))) {
            properties.load(reader);
        }
        return properties;
    }
}
