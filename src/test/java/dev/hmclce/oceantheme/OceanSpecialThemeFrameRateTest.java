package dev.hmclce.oceantheme;

import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        assertTrue(style.contains("-ocean-page-background: linear-gradient(from 90% 0% to 10% 100%,"));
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
