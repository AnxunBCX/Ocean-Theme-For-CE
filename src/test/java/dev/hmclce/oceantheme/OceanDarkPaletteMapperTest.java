package dev.hmclce.oceantheme;

import javafx.scene.paint.Color;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Verifies that Ocean dark-palette derivation remains isolated from OpenPCL light palettes.
@NotNullByDefault
final class OceanDarkPaletteMapperTest {
    /// Verifies mapping leaves every source value and source list untouched.
    @Test
    void mapsDarkColorsWithoutMutatingTheOpenPclLightPalette() {
        OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculate(request(0));
        OpenPclThemeEngine.Palette before = copyOf(light);
        @Unmodifiable List<Color> colors = light.colors();
        @Unmodifiable List<OpenPclThemeEngine.ColorStop> titleStops = light.titleStops();
        @Unmodifiable List<OpenPclThemeEngine.ColorStop> pageStops = light.pageStops();

        OceanDarkPaletteMapper.map(light);

        assertEquals(before, light);
        assertSame(colors, light.colors());
        assertSame(titleStops, light.titleStops());
        assertSame(pageStops, light.pageStops());
    }

    /// Verifies default dark text remains readable on card and page-gradient surfaces.
    @Test
    void defaultDarkTextMeetsWcagContrastOnPrimarySurfaces() {
        OceanDarkPaletteMapper.Palette dark = OceanDarkPaletteMapper.map(
                OpenPclThemeEngine.calculate(request(0)));

        assertTrue(contrast(dark.text(), dark.card()) >= 4.5);
        assertTrue(contrast(dark.text(), dark.pageStops().get(1).color()) >= 4.5);
    }

    /// Verifies resolved identity, background colors, and title-image metadata are copied exactly.
    @Test
    void preservesResolvedThemeMetadata() {
        OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculate(request(42));

        OceanDarkPaletteMapper.Palette dark = OceanDarkPaletteMapper.map(light);

        assertEquals(42, dark.themeId());
        assertEquals(225, dark.hue());
        assertEquals(60, dark.saturation());
        assertEquals(-25, dark.lightAdjust());
        assertSame(light.backgroundAccent(), dark.backgroundAccent());
        assertSame(light.backgroundOverlay(), dark.backgroundOverlay());
        assertEquals(42, dark.titleImageId());
        assertEquals(0.5, dark.titleImageOpacity());
    }

    /// Verifies the eight Ocean colors, semantic surfaces, and a literal default fixture.
    @Test
    void defaultDarkColorsFollowOceanFormulas() {
        OceanDarkPaletteMapper.Palette dark = OceanDarkPaletteMapper.map(
                OpenPclThemeEngine.calculate(request(0)));

        assertEquals(List.of(
                color(210, 51, 35),
                color(210, 59.5, 40),
                color(210, 68, 48),
                color(210, 68, 55),
                color(210, 42.5, 30),
                color(210, 34, 22),
                color(210, 25.5, 16),
                color(210, 17, 12)
        ), dark.colors());
        assertEquals(Color.web("#233547"), dark.colors().get(5));
        assertEquals(Color.web("#edf3fb"), dark.text());
        assertSame(dark.colors().get(6), dark.sidebar());
        assertSame(dark.colors().get(5), dark.card());
    }

    /// Verifies dark page stops retain OpenPCL offsets and edge/center saturation formulas.
    @Test
    void darkPageStopsRetainOpenPclGeometryAndHueTravel() {
        OceanDarkPaletteMapper.Palette dark = OceanDarkPaletteMapper.map(
                OpenPclThemeEngine.calculate(request(0)));

        assertEquals(List.of(
                stop(-0.1, 190, 30, 12),
                stop(0.4, 210, 76.5, 10),
                stop(1.1, 230, 30, 9)
        ), dark.pageStops());
    }

    /// Verifies ordinary and low-saturation themes use three dark title stops.
    @Test
    void ordinaryAndThemeFiveTitleStopsRetainTheirHueStructures() {
        OceanDarkPaletteMapper.Palette ordinary = OceanDarkPaletteMapper.map(
                OpenPclThemeEngine.calculate(request(2)));
        OceanDarkPaletteMapper.Palette themeFive = OceanDarkPaletteMapper.map(
                OpenPclThemeEngine.calculate(request(5)));

        assertEquals(List.of(
                stop(0, 135, 50, 25),
                stop(0.5, 125, 50, 22),
                stop(1, 135, 50, 25)
        ), ordinary.titleStops());
        assertEquals(List.of(
                stop(0, 225, 10, 25),
                stop(0.5, 225, 10, 22),
                stop(1, 225, 10, 25)
        ), themeFive.titleStops());
    }

    /// Verifies custom title delta survives dark mapping through the resolved source-stop hues.
    @Test
    void customTitleStopsRetainResolvedHueStructure() {
        OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculate(
                new OpenPclThemeEngine.Request(14, 300, 45, 37, 120, 0));

        OceanDarkPaletteMapper.Palette dark = OceanDarkPaletteMapper.map(light);

        assertEquals(List.of(
                stop(0, 270, 45, 25),
                stop(0.5, 300, 45, 22),
                stop(1, 330, 45, 25)
        ), dark.titleStops());
    }

    /// Verifies preset title hues do not drift through rounded source RGB colors.
    @Test
    void presetTitleStopsKeepConceptualHues() {
        OceanDarkPaletteMapper.Palette themeSix = OceanDarkPaletteMapper.map(
                OpenPclThemeEngine.calculate(request(6)));
        OceanDarkPaletteMapper.Palette themeEleven = OceanDarkPaletteMapper.map(
                OpenPclThemeEngine.calculate(request(11)));

        assertAll(
                () -> assertEquals(Color.web("#870324"), themeSix.titleStops().get(0).color()),
                () -> assertEquals(Color.web("#13316c"), themeEleven.titleStops().get(0).color()));
    }

    /// Verifies the rainbow title retains four offsets and symmetric hue travel at dark lightness.
    @Test
    void rainbowTitleStopsRetainFourStopHueStructure() {
        OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculate(
                new OpenPclThemeEngine.Request(12, 180, 80, 20, 90, 100));

        OceanDarkPaletteMapper.Palette dark = OceanDarkPaletteMapper.map(light);

        assertEquals(List.of(
                stop(0, 79, 65, 25),
                stop(0.33, 93, 65, 25),
                stop(0.67, 107, 65, 25),
                stop(1, 121, 65, 25)
        ), dark.titleStops());
    }

    /// Verifies a temporary four-stop title remains rainbow without a persistent theme-12 identity.
    @Test
    void temporaryRainbowTitleStopsRetainFourStopHueStructure() {
        OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculateTemporary(100, 45, -4, true);

        OceanDarkPaletteMapper.Palette dark = OceanDarkPaletteMapper.map(light);

        assertEquals(List.of(
                stop(0, 79, 45, 25),
                stop(0.33, 93, 45, 25),
                stop(0.67, 107, 45, 25),
                stop(1, 121, 45, 25)
        ), dark.titleStops());
    }

    /// Verifies palette list inputs are defensively copied and exposed as immutable values.
    @Test
    void paletteDefensivelyCopiesAndFreezesLists() {
        OceanDarkPaletteMapper.Palette mapped = OceanDarkPaletteMapper.map(
                OpenPclThemeEngine.calculate(request(0)));
        List<Color> colors = new ArrayList<>(mapped.colors());
        List<OpenPclThemeEngine.ColorStop> titleStops = new ArrayList<>(mapped.titleStops());
        List<OpenPclThemeEngine.ColorStop> pageStops = new ArrayList<>(mapped.pageStops());
        OceanDarkPaletteMapper.Palette copied = new OceanDarkPaletteMapper.Palette(
                mapped.themeId(), mapped.hue(), mapped.saturation(), mapped.lightAdjust(),
                colors, mapped.backgroundAccent(), mapped.backgroundOverlay(),
                mapped.text(), mapped.sidebar(), mapped.card(), titleStops, pageStops,
                mapped.titleImageId(), mapped.titleImageOpacity());

        colors.clear();
        titleStops.clear();
        pageStops.clear();

        assertEquals(8, copied.colors().size());
        assertEquals(3, copied.titleStops().size());
        assertEquals(3, copied.pageStops().size());
        assertThrows(UnsupportedOperationException.class, () -> copied.colors().add(Color.BLACK));
        assertThrows(UnsupportedOperationException.class,
                () -> copied.titleStops().add(new OpenPclThemeEngine.ColorStop(0, Color.BLACK)));
        assertThrows(UnsupportedOperationException.class,
                () -> copied.pageStops().add(new OpenPclThemeEngine.ColorStop(0, Color.BLACK)));
    }

    /// Creates a standard request whose custom controls match OpenPCL defaults.
    private static OpenPclThemeEngine.Request request(int themeId) {
        return new OpenPclThemeEngine.Request(themeId, 180, 80, 20, 90, 0);
    }

    /// Creates an independent immutable snapshot of a light palette.
    private static OpenPclThemeEngine.Palette copyOf(OpenPclThemeEngine.Palette palette) {
        return new OpenPclThemeEngine.Palette(
                palette.themeId(), palette.hue(), palette.saturation(), palette.lightAdjust(),
                palette.titleHueOffsets(), palette.colors(), palette.backgroundAccent(), palette.backgroundOverlay(),
                palette.titleStops(), palette.pageStops(), palette.titleImageId(), palette.titleImageOpacity());
    }

    /// Converts one expected dark HSL fixture with OpenPCL compensation.
    private static Color color(double hue, double saturation, double lightness) {
        return OpenPclThemeEngine.fromHsl2(hue, saturation, lightness);
    }

    /// Creates one expected gradient fixture with OpenPCL compensation.
    private static OpenPclThemeEngine.ColorStop stop(double offset,
                                                     double hue,
                                                     double saturation,
                                                     double lightness) {
        return new OpenPclThemeEngine.ColorStop(offset, color(hue, saturation, lightness));
    }

    /// Calculates WCAG contrast for two opaque colors.
    private static double contrast(Color first, Color second) {
        double lighter = Math.max(luminance(first), luminance(second));
        double darker = Math.min(luminance(first), luminance(second));
        return (lighter + 0.05) / (darker + 0.05);
    }

    /// Calculates WCAG relative luminance for one opaque color.
    private static double luminance(Color color) {
        return 0.2126 * linear(color.getRed())
                + 0.7152 * linear(color.getGreen())
                + 0.0722 * linear(color.getBlue());
    }

    /// Converts one sRGB channel to linear light for WCAG contrast calculation.
    private static double linear(double channel) {
        return channel <= 0.04045
                ? channel / 12.92
                : Math.pow((channel + 0.055) / 1.055, 2.4);
    }
}
