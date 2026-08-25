package dev.hmclce.oceantheme;

import javafx.scene.paint.Color;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;

/// Calculates OpenPCL light-theme colors without launcher or scene-graph state.
@NotNullByDefault
final class OpenPclThemeEngine {
    /// Identifier of OpenPCL's animated rainbow theme.
    static final int RAINBOW_THEME_ID = 12;

    /// Interval between upstream rainbow hue changes.
    static final int RAINBOW_INTERVAL_MILLIS = 250;

    /// Absolute size of one upstream rainbow hue change.
    static final int RAINBOW_STEP_DEGREES = 3;

    /// Sentinel used when a theme has no title image.
    static final int NO_TITLE_IMAGE_ID = -1;

    /// Synthetic identity used by non-persisted preview palettes.
    private static final int TEMPORARY_THEME_ID = -1;

    /// OpenPCL's hue-specific lightness compensation coefficients at 30-degree intervals.
    private static final double @Unmodifiable [] LIGHTNESS_COMPENSATION = {
            0.1, -0.06, -0.3,
            -0.19, -0.15, -0.24,
            -0.32, -0.09, 0.18,
            0.05, -0.12, -0.02,
            0.1, -0.06
    };

    /// OpenPCL theme definitions in selector order.
    private static final @Unmodifiable List<Definition> DEFINITIONS = List.of(
            definition(0, "龙猫蓝", 210, 85, 0, TitleHueOffsets.ZERO, false, "默认主题"),
            definition(1, "甜柠青", 180, 60, 0, TitleHueOffsets.ZERO, false, ""),
            definition(2, "小草绿", 130, 50, 0, offsets(5, -5, 5), false, ""),
            definition(3, "菠萝黄", 60, 65, 0, offsets(-5, 10, -5), false, ""),
            definition(4, "橡木棕", 20, 50, -5, offsets(-5, 10, -5), false, ""),
            definition(5, "玄素黑", 225, 10, -20, TitleHueOffsets.ZERO, true, "低饱和暗色"),
            definition(6, "铁杆粉", 345, 95, 15, TitleHueOffsets.ZERO, false, ""),
            definition(7, "神秘紫", 270, 70, -5, offsets(15, 0, 15), false, ""),
            definition(8, "秋仪金", 50, 80, 5, TitleHueOffsets.ZERO, false, ""),
            definition(9, "活跃橙", 25, 90, 5, TitleHueOffsets.ZERO, false, ""),
            definition(10, "跳票红", 0, 80, 0, offsets(-10, 10, -10), false, ""),
            definition(11, "极客蓝", 230, 70, -10, offsets(-10, 10, -10), false, ""),
            definition(12, "滑稽彩", 0, 65, 0, TitleHueOffsets.ZERO, true, "彩色顶栏"),
            definition(13, "欧皇彩", 325, 90, 0, offsets(-10, 0, 15), true, "高亮顶栏"),
            definition(14, "自定义", 180, 80, 0, TitleHueOffsets.ZERO, true, "色调、饱和度、明度可调"),
            definition(42, "星空蓝", 225, 60, -25, TitleHueOffsets.ZERO, true, "OpenPCL 主题")
    );

    /// Prevents construction of the stateless engine.
    private OpenPclThemeEngine() {
    }

    /// Returns all theme definitions in selector order.
    static @Unmodifiable List<Definition> definitions() {
        return DEFINITIONS;
    }

    /// Returns the requested definition, or theme zero when the identifier is unknown.
    static Definition definition(int id) {
        for (Definition definition : DEFINITIONS) {
            if (definition.id() == id) {
                return definition;
            }
        }
        return DEFINITIONS.get(0);
    }

    /// Converts compensated OpenPCL HSL values to an opaque JavaFX color.
    static Color fromHsl2(double hue, double saturation, double lightness) {
        return fromHsl2Raw(hue, saturation, lightness).toColor();
    }

    /// Calculates compensated OpenPCL HSL values without prematurely rounding their channels.
    private static RawColor fromHsl2Raw(double hue, double saturation, double lightness) {
        if (saturation == 0) {
            double gray = lightness * 2.55;
            return new RawColor(255, gray, gray, gray);
        }

        double normalizedHue = (hue + 3_600_000) % 360;
        double centerPosition = normalizedHue / 30.0;
        int centerIndex = (int) Math.floor(centerPosition);
        double center = 50 - ((1 - centerPosition + centerIndex) * LIGHTNESS_COMPENSATION[centerIndex]
                + (centerPosition - centerIndex) * LIGHTNESS_COMPENSATION[centerIndex + 1]) * saturation;
        double compensatedLightness = (lightness < center
                ? lightness / center
                : 1 + (lightness - center) / (100 - center)) * 50;
        return fromHslRaw(normalizedHue, saturation, compensatedLightness);
    }

    /// Resolves a request and calculates its complete OpenPCL light-theme palette.
    static Palette calculate(Request request) {
        Definition definition = definition(request.themeId());
        int themeId = definition.id();
        double hue = themeId == RAINBOW_THEME_ID ? request.rainbowHue() : definition.hue();
        double saturation = definition.saturation();
        double lightAdjust = definition.lightAdjust();
        TitleHueOffsets titleHueOffsets = definition.titleHueOffsets();

        if (themeId == 14) {
            hue = request.customHue();
            saturation = request.customSaturation();
            lightAdjust = request.customLight() - 20;
            double delta = request.customDelta() - 90;
            titleHueOffsets = new TitleHueOffsets(-delta, 0, delta);
        }

        boolean hasTitleImage = themeId >= 5 && themeId != 14;
        int titleImageId = hasTitleImage ? themeId : NO_TITLE_IMAGE_ID;
        double titleImageOpacity = hasTitleImage ? (themeId == 13 ? 0.25 : 0.5) : 0;
        return calculateResolved(
                themeId,
                hue,
                saturation,
                lightAdjust,
                titleHueOffsets,
                themeId == RAINBOW_THEME_ID,
                titleImageId,
                titleImageOpacity);
    }

    /// Calculates a non-persisted palette from caller controls with no title-image metadata.
    static Palette calculateTemporary(double hue,
                                      double saturation,
                                      double lightAdjust,
                                      boolean rainbowTitle) {
        return calculateResolved(
                TEMPORARY_THEME_ID,
                hue,
                saturation,
                lightAdjust,
                TitleHueOffsets.ZERO,
                rainbowTitle,
                NO_TITLE_IMAGE_ID,
                0);
    }

    /// Calculates palette colors and gradients after theme selection has resolved every input.
    private static Palette calculateResolved(int themeId,
                                             double hue,
                                             double saturation,
                                             double lightAdjust,
                                             TitleHueOffsets titleHueOffsets,
                                             boolean rainbowTitle,
                                             int titleImageId,
                                             double titleImageOpacity) {

        @Unmodifiable List<RawColor> rawColors = List.of(
                fromHsl2Raw(hue, saturation * 0.2, 25 + lightAdjust * 0.3),
                fromHsl2Raw(hue, saturation, 45 + lightAdjust),
                fromHsl2Raw(hue, saturation, 55 + lightAdjust),
                fromHsl2Raw(hue, saturation, 65 + lightAdjust),
                fromHsl2Raw(hue, saturation, 80 + lightAdjust * 0.4),
                fromHsl2Raw(hue, saturation, 91 + lightAdjust * 0.1),
                fromHsl2Raw(hue, saturation, 95),
                fromHsl2Raw(hue, saturation, 97));
        @Unmodifiable List<Color> colors = rawColors.stream().map(RawColor::toColor).toList();
        Color backgroundAccent = blend(rawColors.get(3), 0.4, rawColors.get(4), 0.4,
                new RawColor(255, 166, 166, 166), 0.2).toColor();
        RawColor color7 = rawColors.get(6);
        Color backgroundOverlay = new RawColor(190, color7.red(), color7.green(), color7.blue()).toColor();

        return new Palette(
                themeId,
                hue,
                saturation,
                lightAdjust,
                titleHueOffsets,
                colors,
                backgroundAccent,
                backgroundOverlay,
                titleStops(themeId, hue, saturation, lightAdjust, titleHueOffsets, rainbowTitle),
                pageStops(hue, saturation),
                titleImageId,
                titleImageOpacity);
    }

    /// Advances a rainbow hue by a signed fixed step and normalizes it to 0 through 359.
    static int advanceRainbowHue(int currentHue, int stepDegrees) {
        return Math.floorMod(currentHue + stepDegrees, 360);
    }

    /// Converts ordinary HSL values with OpenPCL's original hue interpolation thresholds.
    private static RawColor fromHslRaw(double hue, double saturation, double lightness) {
        if (saturation == 0) {
            double gray = lightness * 2.55;
            return new RawColor(255, gray, gray, gray);
        }

        double normalizedHue = hue / 360;
        double normalizedSaturation = saturation / 100;
        double normalizedLightness = lightness / 100;
        double upper = normalizedLightness < 0.5
                ? normalizedSaturation * normalizedLightness + normalizedLightness
                : normalizedSaturation * (1 - normalizedLightness) + normalizedLightness;
        double lower = 2 * normalizedLightness - upper;
        return new RawColor(
                255,
                255 * hueChannel(lower, upper, normalizedHue + 1.0 / 3),
                255 * hueChannel(lower, upper, normalizedHue),
                255 * hueChannel(lower, upper, normalizedHue - 1.0 / 3));
    }

    /// Interpolates one RGB channel from OpenPCL's HSL hue position.
    private static double hueChannel(double lower, double upper, double hue) {
        double normalizedHue = hue;
        if (normalizedHue < 0) {
            normalizedHue += 1;
        }
        if (normalizedHue > 1) {
            normalizedHue -= 1;
        }
        if (normalizedHue < 0.16667) {
            return lower + (upper - lower) * 6 * normalizedHue;
        }
        if (normalizedHue < 0.5) {
            return upper;
        }
        if (normalizedHue < 0.66667) {
            return lower + (upper - lower) * (4 - normalizedHue * 6);
        }
        return lower;
    }

    /// Rounds and clamps a floating-point OpenPCL color channel to one byte.
    private static int clampToByte(double value) {
        return (int) Math.rint(Math.max(0, Math.min(255, value)));
    }

    /// Builds the title gradient for the dark, rainbow, or ordinary upstream branch.
    private static @Unmodifiable List<ColorStop> titleStops(int themeId,
                                                            double hue,
                                                            double saturation,
                                                            double lightAdjust,
                                                            TitleHueOffsets offsets,
                                                            boolean rainbowTitle) {
        if (themeId == 5) {
            return List.of(
                    colorStop(0, hue, saturation, 25),
                    colorStop(0.5, hue, saturation, 15),
                    colorStop(1, hue, saturation, 25));
        }
        if (rainbowTitle) {
            return List.of(
                    colorStop(0, hue - 21, saturation, 53 + lightAdjust),
                    colorStop(0.33, hue - 7, saturation, 47 + lightAdjust),
                    colorStop(0.67, hue + 7, saturation, 47 + lightAdjust),
                    colorStop(1, hue + 21, saturation, 53 + lightAdjust));
        }
        return List.of(
                colorStop(0, hue + offsets.left(), saturation, 48 + lightAdjust),
                colorStop(0.5, hue + offsets.center(), saturation, 54 + lightAdjust),
                colorStop(1, hue + offsets.right(), saturation, 48 + lightAdjust));
    }

    /// Builds OpenPCL's colorful page-background gradient stops.
    private static @Unmodifiable List<ColorStop> pageStops(double hue, double saturation) {
        double edgeSaturation = Math.min(60, saturation) * 0.5;
        return List.of(
                colorStop(-0.1, hue - 20, edgeSaturation, 80),
                colorStop(0.4, hue, saturation * 0.9, 90),
                colorStop(1.1, hue + 20, edgeSaturation, 80));
    }

    /// Creates one gradient stop from compensated HSL values.
    private static ColorStop colorStop(double offset, double hue, double saturation, double lightness) {
        return new ColorStop(offset, fromHsl2(hue, saturation, lightness));
    }

    /// Blends three colors with independent weights, including their opacity channels.
    private static RawColor blend(RawColor first,
                                  double firstWeight,
                                  RawColor second,
                                  double secondWeight,
                                  RawColor third,
                                  double thirdWeight) {
        return new RawColor(
                first.alpha() * firstWeight + second.alpha() * secondWeight + third.alpha() * thirdWeight,
                first.red() * firstWeight + second.red() * secondWeight + third.red() * thirdWeight,
                first.green() * firstWeight + second.green() * secondWeight + third.green() * thirdWeight,
                first.blue() * firstWeight + second.blue() * secondWeight + third.blue() * thirdWeight);
    }

    /// Creates a theme definition while keeping the declaration table compact.
    private static Definition definition(int id,
                                         String name,
                                         double hue,
                                         double saturation,
                                         double lightAdjust,
                                         TitleHueOffsets titleHueOffsets,
                                         boolean hidden,
                                         String note) {
        return new Definition(id, name, hue, saturation, lightAdjust, titleHueOffsets, hidden, note);
    }

    /// Creates title hue offsets while keeping the declaration table compact.
    private static TitleHueOffsets offsets(double left, double center, double right) {
        return new TitleHueOffsets(left, center, right);
    }

    /// Describes one selectable or hidden OpenPCL theme.
    @NotNullByDefault
    record Definition(
            /// Persistent OpenPCL theme identifier.
            int id,
            /// Display name shown by the theme selector.
            String name,
            /// Base hue in degrees.
            double hue,
            /// Base saturation percentage.
            double saturation,
            /// Lightness adjustment applied by palette formulas.
            double lightAdjust,
            /// Per-stop title-bar hue offsets.
            TitleHueOffsets titleHueOffsets,
            /// Whether the theme is hidden until unlocked.
            boolean hidden,
            /// Concise theme-specific note, or an empty string when no note is needed.
            String note) {
    }

    /// Stores left, center, and right title-gradient hue offsets.
    @NotNullByDefault
    record TitleHueOffsets(
            /// Left gradient-stop offset in degrees.
            double left,
            /// Center gradient-stop offset in degrees.
            double center,
            /// Right gradient-stop offset in degrees.
            double right) {
        /// Reusable zero-offset value for themes without hue variation.
        static final TitleHueOffsets ZERO = new TitleHueOffsets(0, 0, 0);
    }

    /// Supplies preset selection and adjustable values without reading launcher settings.
    @NotNullByDefault
    record Request(
            /// Requested OpenPCL theme identifier.
            int themeId,
            /// Custom-theme hue in degrees.
            double customHue,
            /// Custom-theme saturation percentage.
            double customSaturation,
            /// Custom-theme light control value before OpenPCL's subtraction.
            double customLight,
            /// Custom-theme title delta control value before OpenPCL's subtraction.
            double customDelta,
            /// Current hue supplied for the rainbow theme.
            double rainbowHue) {
    }

    /// Pairs a gradient offset with its calculated color.
    @NotNullByDefault
    record ColorStop(
            /// Gradient offset, including OpenPCL's stops outside zero through one.
            double offset,
            /// Color at the gradient offset.
            Color color) {
    }

    /// Carries a fully resolved OpenPCL light-theme palette and rendering metadata.
    @NotNullByDefault
    record Palette(
            /// Resolved theme identifier after fallback.
            int themeId,
            /// Resolved hue in degrees.
            double hue,
            /// Resolved saturation percentage.
            double saturation,
            /// Resolved palette lightness adjustment.
            double lightAdjust,
            /// Resolved title-gradient hue offsets, including custom-theme delta.
            TitleHueOffsets titleHueOffsets,
            /// Immutable ordered list containing Color1 through Color8.
            @Unmodifiable List<Color> colors,
            /// Blended ColorBg0 accent.
            Color backgroundAccent,
            /// ColorBg1 overlay using Color7 RGB and OpenPCL opacity.
            Color backgroundOverlay,
            /// Immutable title-gradient stops.
            @Unmodifiable List<ColorStop> titleStops,
            /// Immutable colorful page-gradient stops.
            @Unmodifiable List<ColorStop> pageStops,
            /// Theme image identifier, or `NO_TITLE_IMAGE_ID` when absent.
            int titleImageId,
            /// Theme image opacity, or zero when no image is present.
            double titleImageOpacity) {
        /// Defensively copies all list inputs to preserve palette immutability.
        Palette {
            colors = List.copyOf(colors);
            titleStops = List.copyOf(titleStops);
            pageStops = List.copyOf(pageStops);
        }
    }

    /// Preserves OpenPCL's floating-point color channels until platform-color conversion.
    @NotNullByDefault
    private record RawColor(
            /// Alpha channel on OpenPCL's zero-through-255 scale.
            double alpha,
            /// Red channel on OpenPCL's zero-through-255 scale.
            double red,
            /// Green channel on OpenPCL's zero-through-255 scale.
            double green,
            /// Blue channel on OpenPCL's zero-through-255 scale.
            double blue) {
        /// Converts channels using OpenPCL's byte rounding and clamping behavior.
        private Color toColor() {
            return Color.rgb(
                    clampToByte(red),
                    clampToByte(green),
                    clampToByte(blue),
                    clampToByte(alpha) / 255.0);
        }
    }
}
