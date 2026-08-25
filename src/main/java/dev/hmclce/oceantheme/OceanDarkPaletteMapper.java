package dev.hmclce.oceantheme;

import javafx.scene.paint.Color;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;

/// Maps resolved OpenPCL theme values into Ocean Theme's isolated dark palette.
@NotNullByDefault
final class OceanDarkPaletteMapper {
    /// Fixed readable foreground used by Ocean dark surfaces.
    private static final Color TEXT = Color.web("#edf3fb");

    /// Prevents construction of the stateless mapper.
    private OceanDarkPaletteMapper() {
    }

    /// Creates an immutable dark palette without modifying the supplied light palette.
    static Palette map(OpenPclThemeEngine.Palette light) {
        double hue = light.hue();
        double saturation = light.saturation();
        double lightAdjust = light.lightAdjust();
        @Unmodifiable List<Color> colors = List.of(
                OpenPclThemeEngine.fromHsl2(hue, saturation * 0.6, 35 + lightAdjust * 0.2),
                OpenPclThemeEngine.fromHsl2(hue, saturation * 0.7, 40 + lightAdjust * 0.5),
                OpenPclThemeEngine.fromHsl2(hue, saturation * 0.8, 48 + lightAdjust * 0.5),
                OpenPclThemeEngine.fromHsl2(hue, saturation * 0.8, 55 + lightAdjust * 0.5),
                OpenPclThemeEngine.fromHsl2(hue, saturation * 0.5, 30),
                OpenPclThemeEngine.fromHsl2(hue, saturation * 0.4, 22),
                OpenPclThemeEngine.fromHsl2(hue, saturation * 0.3, 16),
                OpenPclThemeEngine.fromHsl2(hue, saturation * 0.2, 12));

        return new Palette(
                light.themeId(),
                hue,
                saturation,
                lightAdjust,
                colors,
                light.backgroundAccent(),
                light.backgroundOverlay(),
                TEXT,
                colors.get(6),
                colors.get(5),
                titleStops(light),
                pageStops(hue, saturation),
                light.titleImageId(),
                light.titleImageOpacity());
    }

    /// Creates dark title stops while retaining each OpenPCL theme's offsets and hue structure.
    private static @Unmodifiable List<OpenPclThemeEngine.ColorStop> titleStops(
            OpenPclThemeEngine.Palette light) {
        double hue = light.hue();
        double saturation = light.saturation();
        @Unmodifiable List<OpenPclThemeEngine.ColorStop> sourceStops = light.titleStops();

        if (sourceStops.size() == 4) {
            return List.of(
                    stop(sourceStops.get(0).offset(), hue - 21, saturation, 25),
                    stop(sourceStops.get(1).offset(), hue - 7, saturation, 25),
                    stop(sourceStops.get(2).offset(), hue + 7, saturation, 25),
                    stop(sourceStops.get(3).offset(), hue + 21, saturation, 25));
        }

        OpenPclThemeEngine.TitleHueOffsets offsets = light.titleHueOffsets();
        return List.of(
                stop(sourceStops.get(0).offset(), hue + offsets.left(), saturation, 25),
                stop(sourceStops.get(1).offset(), hue + offsets.center(), saturation, 22),
                stop(sourceStops.get(2).offset(), hue + offsets.right(), saturation, 25));
    }

    /// Creates Ocean's dark page gradient with OpenPCL offsets and saturation weighting.
    private static @Unmodifiable List<OpenPclThemeEngine.ColorStop> pageStops(double hue,
                                                                              double saturation) {
        double edgeSaturation = Math.min(60, saturation) * 0.5;
        return List.of(
                stop(-0.1, hue - 20, edgeSaturation, 12),
                stop(0.4, hue, saturation * 0.9, 10),
                stop(1.1, hue + 20, edgeSaturation, 9));
    }

    /// Creates one gradient stop through OpenPCL's compensated HSL conversion.
    private static OpenPclThemeEngine.ColorStop stop(double offset,
                                                     double hue,
                                                     double saturation,
                                                     double lightness) {
        return new OpenPclThemeEngine.ColorStop(
                offset, OpenPclThemeEngine.fromHsl2(hue, saturation, lightness));
    }

    /// Carries an immutable Ocean dark palette and its preserved OpenPCL metadata.
    @NotNullByDefault
    record Palette(
            /// Resolved OpenPCL theme identifier.
            int themeId,
            /// Resolved hue in degrees.
            double hue,
            /// Resolved saturation percentage.
            double saturation,
            /// Resolved lightness adjustment used by the dark color formulas.
            double lightAdjust,
            /// Immutable ordered list containing dark Color1 through Color8.
            @Unmodifiable List<Color> colors,
            /// Preserved upstream ColorBg0 accent.
            Color backgroundAccent,
            /// Preserved upstream ColorBg1 overlay including its alpha channel.
            Color backgroundOverlay,
            /// Readable foreground for dark surfaces.
            Color text,
            /// Sidebar surface mapped to Color7.
            Color sidebar,
            /// Card surface mapped to Color6.
            Color card,
            /// Immutable dark title-gradient stops.
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> titleStops,
            /// Immutable dark page-gradient stops.
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> pageStops,
            /// Preserved title-image identifier.
            int titleImageId,
            /// Preserved title-image opacity.
            double titleImageOpacity) {
        /// Defensively copies list inputs so callers cannot mutate palette state.
        Palette {
            colors = List.copyOf(colors);
            titleStops = List.copyOf(titleStops);
            pageStops = List.copyOf(pageStops);
        }
    }
}
