package dev.hmclce.oceantheme;

import javafx.scene.paint.Color;
import org.jetbrains.annotations.NotNullByDefault;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// Verifies the pure OpenPCL light-theme calculations against upstream fixtures.
@NotNullByDefault
final class OpenPclThemeEngineTest {
    /// Verifies that definitions retain OpenPCL selector order and special-theme metadata.
    @Test
    void definitionsFollowOpenPclSelectorOrder() {
        List<OpenPclThemeEngine.Definition> definitions = OpenPclThemeEngine.definitions();

        assertEquals(List.of(
                definition(0, "龙猫蓝", 210, 85, 0, offsets(0, 0, 0), false, "默认主题"),
                definition(1, "甜柠青", 180, 60, 0, offsets(0, 0, 0), false, ""),
                definition(2, "小草绿", 130, 50, 0, offsets(5, -5, 5), false, ""),
                definition(3, "菠萝黄", 60, 65, 0, offsets(-5, 10, -5), false, ""),
                definition(4, "橡木棕", 20, 50, -5, offsets(-5, 10, -5), false, ""),
                definition(5, "玄素黑", 225, 10, -20, offsets(0, 0, 0), true, "低饱和暗色"),
                definition(6, "铁杆粉", 345, 95, 15, offsets(0, 0, 0), false, ""),
                definition(7, "神秘紫", 270, 70, -5, offsets(15, 0, 15), false, ""),
                definition(8, "秋仪金", 50, 80, 5, offsets(0, 0, 0), false, ""),
                definition(9, "活跃橙", 25, 90, 5, offsets(0, 0, 0), false, ""),
                definition(10, "跳票红", 0, 80, 0, offsets(-10, 10, -10), false, ""),
                definition(11, "极客蓝", 230, 70, -10, offsets(-10, 10, -10), false, ""),
                definition(12, "滑稽彩", 0, 65, 0, offsets(0, 0, 0), true, "彩色顶栏"),
                definition(13, "欧皇彩", 325, 90, 0, offsets(-10, 0, 15), true, "高亮顶栏"),
                definition(14, "自定义", 180, 80, 0, offsets(0, 0, 0), true, "色调、饱和度、明度可调"),
                definition(42, "星空蓝", 225, 60, -25, offsets(0, 0, 0), true, "OpenPCL 主题")
        ), definitions);
    }

    /// Verifies that unknown identifiers resolve to the default definition.
    @Test
    void unknownDefinitionFallsBackToThemeZero() {
        assertSame(OpenPclThemeEngine.definition(0), OpenPclThemeEngine.definition(999));
    }

    /// Verifies exact compensated HSL colors captured from OpenPCL.
    @Test
    void fromHsl2MatchesOpenPclFixtures() {
        assertEquals(Color.web("#333e48"), OpenPclThemeEngine.fromHsl2(210, 17, 25));
        assertEquals(Color.web("#0f64b8"), OpenPclThemeEngine.fromHsl2(210, 85, 45));
        assertEquals(Color.web("#88881d"), OpenPclThemeEngine.fromHsl2(60, 65, 45));
        assertEquals(Color.web("#f31697"), OpenPclThemeEngine.fromHsl2(325, 90, 55));
    }

    /// Verifies OpenPCL's direct grayscale path when saturation is zero.
    @Test
    void fromHsl2UsesDirectGrayscalePath() {
        assertEquals(Color.web("#666666"), OpenPclThemeEngine.fromHsl2(123, 0, 40));
    }

    /// Verifies .NET's ties-to-even byte rounding used by the upstream color conversion.
    @Test
    void fromHsl2RoundsHalfwayChannelsToEven() {
        assertEquals(Color.BLACK, OpenPclThemeEngine.fromHsl2(0, 0, 0.5 / 2.55));
    }

    /// Verifies OpenPCL's exact eight-color default palette and blended backgrounds.
    @Test
    void defaultPaletteMatchesOpenPclFixtures() {
        OpenPclThemeEngine.Palette palette = OpenPclThemeEngine.calculate(request(0));

        assertEquals(0, palette.themeId());
        assertEquals(210, palette.hue());
        assertEquals(85, palette.saturation());
        assertEquals(0, palette.lightAdjust());
        assertEquals(List.of(
                Color.web("#333e48"), Color.web("#0f64b8"), Color.web("#127ae1"), Color.web("#3c96ef"),
                Color.web("#90c3f6"), Color.web("#cde4fb"), Color.web("#e3f0fd"), Color.web("#eef6fe")
        ), palette.colors());
        assertEquals(Color.web("#73abe3"), palette.backgroundAccent());
        assertEquals(Color.rgb(227, 240, 253, 190.0 / 255), palette.backgroundOverlay());
        assertThrows(UnsupportedOperationException.class, () -> palette.colors().add(Color.BLACK));
    }

    /// Verifies that rainbow themes use the requested hue and OpenPCL's four title stops.
    @Test
    void rainbowThemeUsesRequestedHueAndColorfulTitleStops() {
        OpenPclThemeEngine.Palette palette = OpenPclThemeEngine.calculate(
                new OpenPclThemeEngine.Request(12, 180, 80, 20, 90, 100));

        assertEquals(12, palette.themeId());
        assertEquals(100, palette.hue());
        assertStops(palette.titleStops(),
                stop(0, 79, 65, 53),
                stop(0.33, 93, 65, 47),
                stop(0.67, 107, 65, 47),
                stop(1, 121, 65, 53));
        assertStops(palette.pageStops(),
                stop(-0.1, 80, 30, 80),
                stop(0.4, 100, 58.5, 90),
                stop(1.1, 120, 30, 80));
        assertThrows(UnsupportedOperationException.class,
                () -> palette.titleStops().add(new OpenPclThemeEngine.ColorStop(0, Color.BLACK)));
        assertThrows(UnsupportedOperationException.class,
                () -> palette.pageStops().add(new OpenPclThemeEngine.ColorStop(0, Color.BLACK)));
    }

    /// Verifies temporary rainbow previews retain every caller-controlled palette input.
    @Test
    void temporaryRainbowPaletteUsesCallerControlsAndFourTitleStops() {
        OpenPclThemeEngine.Palette palette = OpenPclThemeEngine.calculateTemporary(300, 45, -7, true);

        assertEquals(300, palette.hue());
        assertEquals(45, palette.saturation());
        assertEquals(-7, palette.lightAdjust());
        assertEquals(OpenPclThemeEngine.NO_TITLE_IMAGE_ID, palette.titleImageId());
        assertEquals(0, palette.titleImageOpacity());
        assertEquals(OpenPclThemeEngine.fromHsl2(300, 45, 38), palette.colors().get(1));
        assertEquals(List.of(
                new OpenPclThemeEngine.ColorStop(0, OpenPclThemeEngine.fromHsl2(279, 45, 46)),
                new OpenPclThemeEngine.ColorStop(0.33, OpenPclThemeEngine.fromHsl2(293, 45, 40)),
                new OpenPclThemeEngine.ColorStop(0.67, OpenPclThemeEngine.fromHsl2(307, 45, 40)),
                new OpenPclThemeEngine.ColorStop(1, OpenPclThemeEngine.fromHsl2(321, 45, 46))),
                palette.titleStops());
        assertStops(palette.pageStops(),
                stop(-0.1, 280, 22.5, 80),
                stop(0.4, 300, 40.5, 90),
                stop(1.1, 320, 22.5, 80));
    }

    /// Verifies temporary ordinary previews use three title stops and no image metadata.
    @Test
    void temporaryOrdinaryPaletteUsesCallerControlsAndThreeTitleStops() {
        OpenPclThemeEngine.Palette palette = OpenPclThemeEngine.calculateTemporary(287, 36, 11, false);

        assertEquals(287, palette.hue());
        assertEquals(36, palette.saturation());
        assertEquals(11, palette.lightAdjust());
        assertEquals(OpenPclThemeEngine.NO_TITLE_IMAGE_ID, palette.titleImageId());
        assertEquals(0, palette.titleImageOpacity());
        assertStops(palette.titleStops(),
                stop(0, 287, 36, 59),
                stop(0.5, 287, 36, 65),
                stop(1, 287, 36, 59));
    }

    /// Verifies the dark-theme title branch and ordinary preset hue offsets.
    @Test
    void titleStopsMatchDarkAndOrdinaryOpenPclBranches() {
        OpenPclThemeEngine.Palette dark = OpenPclThemeEngine.calculate(request(5));
        assertStops(dark.titleStops(),
                stop(0, 225, 10, 25),
                stop(0.5, 225, 10, 15),
                stop(1, 225, 10, 25));

        OpenPclThemeEngine.Palette grass = OpenPclThemeEngine.calculate(request(2));
        assertStops(grass.titleStops(),
                stop(0, 135, 50, 48),
                stop(0.5, 125, 50, 54),
                stop(1, 135, 50, 48));
    }

    /// Verifies custom hue, saturation, lightness, and scalar top-bar delta resolution.
    @Test
    void customThemeResolvesAllAdjustableInputs() {
        OpenPclThemeEngine.Palette palette = OpenPclThemeEngine.calculate(
                new OpenPclThemeEngine.Request(14, 300, 45, 37, 120, 0));

        assertEquals(14, palette.themeId());
        assertEquals(300, palette.hue());
        assertEquals(45, palette.saturation());
        assertEquals(17, palette.lightAdjust());
        assertEquals(offsets(-30, 0, 30), palette.titleHueOffsets());
        assertStops(palette.titleStops(),
                stop(0, 270, 45, 65),
                stop(0.5, 300, 45, 71),
                stop(1, 330, 45, 65));
        assertEquals(OpenPclThemeEngine.NO_TITLE_IMAGE_ID, palette.titleImageId());
    }

    /// Verifies image identifiers and opacity for ordinary, highlighted, custom, and OpenPCL themes.
    @Test
    void titleImageMetadataMatchesOpenPcl() {
        assertImage(0, OpenPclThemeEngine.NO_TITLE_IMAGE_ID, 0);
        assertImage(5, 5, 0.5);
        assertImage(12, 12, 0.5);
        assertImage(13, 13, 0.25);
        assertImage(14, OpenPclThemeEngine.NO_TITLE_IMAGE_ID, 0);
        assertImage(42, 42, 0.5);
    }

    /// Verifies that palette calculation applies the same unknown-theme fallback as definition lookup.
    @Test
    void unknownPaletteRequestFallsBackToThemeZero() {
        assertEquals(OpenPclThemeEngine.calculate(request(0)), OpenPclThemeEngine.calculate(request(999)));
    }

    /// Verifies OpenPCL's constants and bidirectional three-degree rainbow wraparound.
    @Test
    void rainbowHueAdvancesAndWrapsInBothDirections() {
        assertEquals(12, OpenPclThemeEngine.RAINBOW_THEME_ID);
        assertEquals(250, OpenPclThemeEngine.RAINBOW_INTERVAL_MILLIS);
        assertEquals(3, OpenPclThemeEngine.RAINBOW_STEP_DEGREES);
        assertEquals(3, OpenPclThemeEngine.advanceRainbowHue(0, 3));
        assertEquals(357, OpenPclThemeEngine.advanceRainbowHue(0, -3));
        assertEquals(0, OpenPclThemeEngine.advanceRainbowHue(357, 3));
    }

    /// Creates a request whose custom controls match OpenPCL defaults.
    private static OpenPclThemeEngine.Request request(int themeId) {
        return new OpenPclThemeEngine.Request(themeId, 180, 80, 20, 90, 0);
    }

    /// Creates an expected gradient stop through the independently fixture-tested HSL conversion.
    private static OpenPclThemeEngine.ColorStop stop(double offset,
                                                     double hue,
                                                     double saturation,
                                                     double lightness) {
        return new OpenPclThemeEngine.ColorStop(
                offset, OpenPclThemeEngine.fromHsl2(hue, saturation, lightness));
    }

    /// Compares a gradient stop list with exact ordered fixtures.
    private static void assertStops(List<OpenPclThemeEngine.ColorStop> actual,
                                    OpenPclThemeEngine.ColorStop... expected) {
        assertEquals(List.of(expected), actual);
    }

    /// Compares title-image metadata for one theme.
    private static void assertImage(int themeId, int imageId, double opacity) {
        OpenPclThemeEngine.Palette palette = OpenPclThemeEngine.calculate(request(themeId));
        assertEquals(imageId, palette.titleImageId());
        assertEquals(opacity, palette.titleImageOpacity());
    }

    /// Creates expected title hue offsets without obscuring definition fixtures.
    private static OpenPclThemeEngine.TitleHueOffsets offsets(double left, double center, double right) {
        return new OpenPclThemeEngine.TitleHueOffsets(left, center, right);
    }

    /// Creates an expected theme definition for an exact record comparison.
    private static OpenPclThemeEngine.Definition definition(int id,
                                                            String name,
                                                            double hue,
                                                            double saturation,
                                                            double lightAdjust,
                                                            OpenPclThemeEngine.TitleHueOffsets offsets,
                                                            boolean hidden,
                                                            String note) {
        return new OpenPclThemeEngine.Definition(
                id, name, hue, saturation, lightAdjust, offsets, hidden, note);
    }
}
