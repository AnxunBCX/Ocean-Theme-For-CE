package dev.hmclce.oceantheme;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/// Publishes OpenPCL theme-engine palettes as JavaFX looked-up CSS colors.
@NotNullByDefault
final class OceanThemeService {
    /// File containing the persisted Ocean theme selection.
    private static final String FILE_NAME = "theme.properties";

    /// Property containing the persisted state schema version.
    private static final String STATE_VERSION_KEY = "stateVersion";

    /// Current persisted state schema version.
    private static final int STATE_VERSION = 4;

    /// Root-property key used to preserve the inline style owned by the host launcher.
    private static final String THEME_STYLE_KEY = OceanThemeService.class.getName() + ".style";

    /// Root-property key storing the last published immutable title-image metadata.
    private static final String TITLE_IMAGE_STATE_KEY = OceanThemeService.class.getName() + ".titleImageState";

    /// Prefix applied to the selected palette's root style class.
    private static final String THEME_CLASS_PREFIX = "ocean-palette-";

    /// Root style class indicating that Ocean palette variables are available.
    private static final String PALETTE_ACTIVE_CLASS = "ocean-palette-active";

    /// Stored custom delta whose resolved title offset is zero.
    private static final int CUSTOM_DELTA_NEUTRAL = 90;

    /// Stored custom light value whose resolved light adjustment is zero.
    private static final int CUSTOM_LIGHT_NEUTRAL = 20;

    /// Delay used to coalesce custom-slider previews.
    private static final Duration CUSTOM_PREVIEW_DELAY = Duration.millis(50.0);

    /// Display metadata mapped directly from the OpenPCL definition table.
    private static final @Unmodifiable List<Theme> THEMES = OpenPclThemeEngine.definitions().stream()
            .map(Theme::from)
            .toList();

    /// Path to the persisted theme state, or `null` before initialization.
    @Nullable
    private static Path stateFile;

    /// Persisted OpenPCL theme identifier.
    private static int themeId;

    /// Stored custom hue in degrees.
    private static int customHue = 180;

    /// Stored custom saturation percentage.
    private static int customSaturation = 80;

    /// Stored custom title delta control value.
    private static int customDelta = CUSTOM_DELTA_NEUTRAL;

    /// Stored custom light control value.
    private static int customLight = CUSTOM_LIGHT_NEUTRAL;

    /// Compatibility preference retained for older selector callers.
    private static boolean autoApply = true;

    /// Whether the isolated Ocean dark mapper is active.
    private static boolean darkMode = true;

    /// Coalesced custom preview, or `null` when no slider update is pending.
    @Nullable
    private static volatile PauseTransition customPreviewDelay;

    /// OpenPCL-cadence rainbow publisher, or `null` when theme 12 is inactive.
    @Nullable
    private static volatile Timeline specialThemeTimeline;

    /// Direct Paint publisher paired with the active special-theme Timeline.
    @Nullable
    private static volatile OceanDynamicPalettePublisher specialThemePublisher;

    /// Whether lifecycle-owned palette publication and animations may run.
    private static volatile boolean lifecycleActive;

    /// Serializes lifecycle identity, temporary ownership, and decorator palette publication.
    private static final Object LIFECYCLE_LOCK = new Object();

    /// Monotonic identity separating callbacks queued by different plugin activations.
    private static final AtomicLong LIFECYCLE_GENERATION = new AtomicLong();

    /// Sentinel used when no lifecycle generation owns temporary publication.
    private static final long NO_GENERATION = -1L;

    /// Process-level rainbow hue retained across timeline stops.
    private static int rainbowHue;

    /// Process-level signed OpenPCL rainbow step retained across timeline stops.
    private static int rainbowStep;

    /// Whether the process-level rainbow state has been initialized.
    private static boolean rainbowInitialized;

    /// Whether a non-persisted preview currently owns the published CSS palette.
    private static volatile boolean temporaryPaletteActive;

    /// Lifecycle generation that currently owns temporary palette requests.
    private static long temporaryPaletteGeneration = NO_GENERATION;

    /// Lifecycle generation whose temporary palette has reached the decorator root.
    private static long temporaryPalettePublishedGeneration = NO_GENERATION;

    /// Inactive-generation restoration queued on JavaFX, or `null` when none is pending.
    @Nullable
    private static PendingPaletteRestore pendingPaletteRestore;

    /// Direct Paint publisher used only by isolated JavaFX behavior tests.
    private static @Nullable OceanDynamicPalettePublisher testDynamicPalettePublisher;

    /// Prevents construction of the static theme service.
    private OceanThemeService() {
    }

    /// Initializes persisted state for one plugin data directory.
    static void initialize(Path directory) {
        deactivate(false);
        stateFile = directory.resolve(FILE_NAME);
        resetState();
        try {
            Files.createDirectories(directory);
            if (load()) {
                save();
            }
        } catch (IOException | RuntimeException exception) {
            System.err.println("[Ocean Theme] Could not load palette state: " + exception);
        }
    }

    /// Returns immutable OpenPCL display metadata in selector order.
    static @Unmodifiable List<Theme> themes() {
        return THEMES;
    }

    /// Returns the selected persistent OpenPCL theme identifier.
    static int currentThemeId() {
        return themeId;
    }

    /// Returns the engine-resolved title-image opacity for the current palette.
    static double currentTitleImageOpacity() {
        return OpenPclThemeEngine.calculate(currentRequest()).titleImageOpacity();
    }

    /// Returns the stored custom hue.
    static int customHue() {
        return customHue;
    }

    /// Returns the stored custom saturation.
    static int customSaturation() {
        return customSaturation;
    }

    /// Returns the stored custom title delta.
    static int customDelta() {
        return customDelta;
    }

    /// Returns the stored custom light control value.
    static int customLight() {
        return customLight;
    }

    /// Returns the legacy signed custom light adjustment.
    static int customLightAdjust() {
        return customLight - CUSTOM_LIGHT_NEUTRAL;
    }

    /// Returns the compatibility auto-apply preference.
    static boolean autoApply() {
        return autoApply;
    }

    /// Returns whether Ocean's isolated dark palette is active.
    static boolean isDarkMode() {
        return darkMode;
    }

    /// Returns OpenPCL's rainbow CSS publication interval in milliseconds.
    static int specialRefreshIntervalMillis() {
        return OpenPclThemeEngine.RAINBOW_INTERVAL_MILLIS;
    }

    /// Changes Ocean brightness, persists it, and republishes the current palette.
    static void setDarkMode(boolean dark) {
        if (darkMode == dark) {
            return;
        }
        darkMode = dark;
        save();
        applyNow();
    }

    /// Retains the compatibility setter while keeping theme selections immediately effective.
    static void setAutoApply(boolean value) {
        autoApply = true;
        save();
    }

    /// Stores one custom control, selects theme 14, and publishes it immediately.
    static void setCustomValue(String key, int value) {
        if (!updateCustomValue(key, value)) {
            return;
        }
        stopCustomPreview();
        stopSpecialEffects();
        themeId = 14;
        autoApply = true;
        save();
        applyNow();
    }

    /// Updates one custom control in memory and coalesces the live preview.
    static void previewCustomValue(String key, int value) {
        long generation = currentLifecycleGeneration();
        if (!isActiveGeneration(generation)) {
            return;
        }
        if (!updateCustomValue(key, value)) {
            return;
        }
        stopSpecialEffects();
        themeId = 14;
        autoApply = true;
        runOnFxThread(() -> {
            synchronized (LIFECYCLE_LOCK) {
                if (!isActiveGenerationLocked(generation) || customPreviewDelay != null) {
                    return;
                }
                PauseTransition delay = new PauseTransition(CUSTOM_PREVIEW_DELAY);
                customPreviewDelay = delay;
                delay.setOnFinished(event -> {
                    boolean applyPreview;
                    synchronized (LIFECYCLE_LOCK) {
                        applyPreview = customPreviewDelay == delay
                                && isActiveGenerationLocked(generation);
                        if (customPreviewDelay == delay) {
                            customPreviewDelay = null;
                        }
                    }
                    if (applyPreview) {
                        applyNow(generation);
                    }
                });
                delay.play();
            }
        });
    }

    /// Selects and persists a known OpenPCL theme, falling back to theme zero when unknown.
    static void applyTheme(int id) {
        stopCustomPreview();
        themeId = themeById(id).id();
        autoApply = true;
        if (themeId == OpenPclThemeEngine.RAINBOW_THEME_ID) {
            initializeRainbowOnce();
        } else {
            stopSpecialEffects();
        }
        save();
        applyNow();
    }

    /// Publishes an engine-calculated temporary custom or rainbow preview without persistence.
    static void previewTemporaryPalette(int hue, int saturation, int lightAdjust,
                                        boolean rainbowTitle) {
        long generation = currentLifecycleGeneration();
        if (!isActiveGeneration(generation)) {
            return;
        }
        if (!OceanThemeInstaller.isOceanMode()) {
            stopSpecialEffects();
            return;
        }
        OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculateTemporary(
                clamp(hue, 0, 360),
                clamp(saturation, 0, 100),
                clamp(lightAdjust, -CUSTOM_LIGHT_NEUTRAL, CUSTOM_LIGHT_NEUTRAL),
                rainbowTitle);
        applyTemporaryPalette(publishedPalette(light, darkMode), generation);
    }

    /// Publishes a recoverable all-white preview without changing selected state.
    static void previewWhiteoutPalette() {
        long generation = currentLifecycleGeneration();
        applyTemporaryPalette(PublishedPalette.whiteout(), generation);
    }

    /// Publishes one temporary palette on the JavaFX application thread.
    private static void applyTemporaryPalette(PublishedPalette palette, long generation) {
        if (!OceanThemeInstaller.isOceanMode()) {
            stopSpecialEffects();
            return;
        }
        synchronized (LIFECYCLE_LOCK) {
            if (!isActiveGenerationLocked(generation)) {
                return;
            }
            temporaryPaletteActive = true;
            temporaryPaletteGeneration = generation;
            stopSpecialEffects();
        }
        runOnFxThread(() -> {
            synchronized (LIFECYCLE_LOCK) {
                if (!isActiveGenerationLocked(generation)
                        || !temporaryPaletteOwnedByLocked(generation)
                        || !OceanThemeInstaller.isOceanMode()) {
                    return;
                }
                @Nullable Decorator decorator = currentDecorator();
                if (decorator != null) {
                    publishPalette(decorator, palette);
                    temporaryPalettePublishedGeneration = generation;
                }
            }
        });
    }

    /// Restores the persisted selection after a temporary palette preview.
    static void restoreSelectedPalette() {
        long generation;
        synchronized (LIFECYCLE_LOCK) {
            generation = currentLifecycleGeneration();
            clearTemporaryPaletteLocked();
        }
        applyNow(generation);
    }

    /// Republishes the current theme when Ocean mode is active.
    static void applyCurrent() {
        applyCurrent(currentLifecycleGeneration());
    }

    /// Republishes the current theme only for the captured lifecycle generation.
    static void applyCurrent(long generation) {
        if (!isActiveGeneration(generation)) {
            return;
        }
        if (!OceanThemeInstaller.isOceanMode()) {
            stopSpecialEffects();
            return;
        }
        applyNow(generation);
    }

    /// Applies the current palette to the active decorator on the JavaFX thread.
    private static void applyNow() {
        applyNow(currentLifecycleGeneration());
    }

    /// Applies the current palette only while the captured lifecycle generation remains active.
    private static void applyNow(long generation) {
        if (!isActiveGeneration(generation)) {
            return;
        }
        if (!OceanThemeInstaller.isOceanMode()) {
            stopSpecialEffects();
            return;
        }
        runOnFxThread(() -> {
            if (!isActiveGeneration(generation) || !OceanThemeInstaller.isOceanMode()) {
                return;
            }
            @Nullable Decorator decorator = currentDecorator();
            if (decorator != null) {
                applyToDecorator(decorator, generation);
            }
        });
    }

    /// Calculates, maps, and atomically publishes the complete current CSS palette.
    static void applyToDecorator(Decorator decorator) {
        applyToDecorator(decorator, currentLifecycleGeneration());
    }

    /// Publishes to one decorator only while the captured lifecycle generation remains active.
    private static void applyToDecorator(Decorator decorator, long generation) {
        synchronized (LIFECYCLE_LOCK) {
            if (!isActiveGenerationLocked(generation)) {
                return;
            }
            if (!OceanThemeInstaller.isOceanMode()
                    || temporaryPaletteOwnedByLocked(generation)) {
                stopSpecialEffects();
                return;
            }
            if (themeId == OpenPclThemeEngine.RAINBOW_THEME_ID) {
                initializeRainbowOnce();
            }
            OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculate(currentRequest());
            PublishedPalette palette = publishedPalette(light, darkMode);
            Parent root = decorator.getRoot();

            OceanDynamicPalettePublisher publisher = specialThemePublisher;
            if (themeId == OpenPclThemeEngine.RAINBOW_THEME_ID
                    && publisher != null
                    && !publisher.usesBaseline(palette)) {
                stopSpecialEffects();
            }

            OceanThemeInstaller.updateBrightnessClass(decorator, darkMode);
            OceanThemeInstaller.addStyleClass(root, THEME_CLASS_PREFIX + light.themeId());
            for (String style : List.copyOf(root.getStyleClass())) {
                if (style.startsWith(THEME_CLASS_PREFIX)
                        && !style.equals(THEME_CLASS_PREFIX + light.themeId())
                        && !style.equals(PALETTE_ACTIVE_CLASS)) {
                    root.getStyleClass().remove(style);
                }
            }
            OceanThemeInstaller.addStyleClass(root, PALETTE_ACTIVE_CLASS);

            publishPalette(decorator, palette);
            synchronizeSpecialEffects(generation);
        }
    }

    /// Publishes CSS and title-image metadata as one decorator-local state change under the lifecycle lock.
    private static void publishPalette(Decorator decorator, PublishedPalette palette) {
        applyPaletteStyle(decorator, palette);
        Parent root = decorator.getRoot();
        if (updateTitleImageState(root, palette.titleImageId(), palette.titleImageOpacity())) {
            OceanThemeInstaller.refreshTitleThemeImages(
                    decorator, palette.titleImageId(), palette.titleImageOpacity());
        }
    }

    /// Publishes all looked-up palette variables through one root inline-style replacement.
    private static void applyPaletteStyle(Decorator decorator, PublishedPalette palette) {
        Parent root = decorator.getRoot();
        mergePaletteStyle(root, paletteStyle(palette));
    }

    /// Serializes a resolved engine palette through the same publication adapter used by decorators.
    static String paletteStyle(OpenPclThemeEngine.Palette light, boolean dark) {
        return paletteStyle(publishedPalette(light, dark));
    }

    /// Serializes every complete and compatibility palette variable.
    private static String paletteStyle(PublishedPalette palette) {
        @Unmodifiable List<Color> colors = palette.colors();
        StringBuilder style = new StringBuilder();
        appendColor(style, "-fx-accent", palette.accent());
        appendColor(style, "-fx-focus-color", palette.accent());
        appendValue(style, "-fx-faint-focus-color", rgba(palette.accent(), 0.13));
        appendColor(style, "-ocean-accent", palette.accent());
        appendColor(style, "-ocean-accent-dark", palette.accentDark());
        appendColor(style, "-ocean-accent-light", palette.accentLight());
        appendColor(style, "-ocean-bg-start", palette.backgroundStart());
        appendColor(style, "-ocean-bg-end", palette.backgroundEnd());
        appendColor(style, "-ocean-sidebar", palette.sidebar());
        appendColor(style, "-ocean-card", palette.card());
        appendColor(style, "-ocean-text", palette.text());
        appendColor(style, "-ocean-color-bg0", palette.backgroundAccent());
        appendColor(style, "-ocean-color-bg1", palette.backgroundOverlay());
        appendValue(style, "-ocean-accent-transparent-04", rgba(palette.accent(), 0.04));
        appendValue(style, "-ocean-accent-transparent-10", rgba(palette.accent(), 0.10));
        appendValue(style, "-ocean-accent-transparent-50", rgba(palette.accent(), 0.50));
        appendValue(style, "-ocean-card-transparent-50", rgba(palette.card(), 0.50));
        appendValue(style, "-ocean-card-transparent-80", rgba(palette.card(), 0.80));
        appendValue(style, "-ocean-text-transparent-38", rgba(palette.text(), 0.38));
        appendValue(style, "-ocean-text-transparent-62", rgba(palette.text(), 0.62));
        appendValue(style, "-ocean-text-transparent-78", rgba(palette.text(), 0.78));
        for (int index = 0; index < colors.size(); index++) {
            appendColor(style, "-ocean-color-" + (index + 1), colors.get(index));
        }
        appendValue(style, "-ocean-color-6-transparent-50", rgba(colors.get(5), 0.50));
        appendValue(style, "-ocean-color-6-transparent-80", rgba(colors.get(5), 0.80));
        appendValue(style, "-ocean-color-7-transparent-80", rgba(colors.get(6), 0.80));
        appendValue(style, "-ocean-color-8-transparent-01", rgba(colors.get(7), 1.0 / 255.0));
        appendValue(style, "-ocean-color-8-transparent-20", rgba(colors.get(7), 50.0 / 255.0));
        appendValue(style, "-ocean-color-8-transparent-47", rgba(colors.get(7), 120.0 / 255.0));
        appendColor(style, "-ocean-title-left", palette.titleLeft());
        appendColor(style, "-ocean-title-mid-left", palette.titleMidLeft());
        appendColor(style, "-ocean-title-mid-right", palette.titleMidRight());
        appendColor(style, "-ocean-title-right", palette.titleRight());
        appendValue(style, "-ocean-title-background",
                cssLinearGradient("to right", palette.titleStops()));
        appendValue(style, "-ocean-page-background-openpcl",
                cssLinearGradient("from 90% 0% to 10% 100%", palette.pageStops()));
        appendValue(style, "-ocean-page-background",
                cssLinearGradient("from 90% 0% to 10% 100%",
                        javaFxRenderableStops(palette.pageStops())));
        return style.toString();
    }

    /// Appends one CSS color variable.
    private static void appendColor(StringBuilder target, String name, Color color) {
        appendValue(target, name, cssColor(color));
    }

    /// Appends one arbitrary CSS looked-up variable.
    private static void appendValue(StringBuilder target, String name, String value) {
        target.append(name).append(": ").append(value).append(';');
    }

    /// Serializes a JavaFX linear gradient without clamping or changing its ordered stops.
    static String cssLinearGradient(String direction,
                                    @Unmodifiable List<OpenPclThemeEngine.ColorStop> stops) {
        StringBuilder css = new StringBuilder("linear-gradient(").append(direction);
        for (OpenPclThemeEngine.ColorStop stop : stops) {
            css.append(", ")
                    .append(cssColor(stop.color()))
                    .append(' ')
                    .append(percentage(stop.offset()));
        }
        return css.append(')').toString();
    }

    /// Clips ordered stops to JavaFX's visible range while interpolating only missing boundaries.
    static @Unmodifiable List<OpenPclThemeEngine.ColorStop> javaFxRenderableStops(
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> stops) {
        if (stops.isEmpty()) {
            return List.of();
        }
        List<OpenPclThemeEngine.ColorStop> renderable = new ArrayList<>();
        boolean hasStart = stops.stream().anyMatch(stop -> stop.offset() == 0);
        boolean hasEnd = stops.stream().anyMatch(stop -> stop.offset() == 1);
        if (!hasStart) {
            renderable.add(new OpenPclThemeEngine.ColorStop(0, interpolatedColorAt(stops, 0)));
        }
        for (OpenPclThemeEngine.ColorStop stop : stops) {
            if (stop.offset() >= 0 && stop.offset() <= 1) {
                renderable.add(stop);
            }
        }
        if (!hasEnd) {
            renderable.add(new OpenPclThemeEngine.ColorStop(1, interpolatedColorAt(stops, 1)));
        }
        return List.copyOf(renderable);
    }

    /// Captures one test scene graph against the CSS palette currently published on its root.
    static void refreshAnimatedTreeForTest(Parent root,
                                           OpenPclThemeEngine.Palette baseline,
                                           boolean dark) {
        restoreAnimatedTreeForTest();
        OceanDynamicPalettePublisher publisher =
                new OceanDynamicPalettePublisher(publishedPalette(baseline, dark));
        publisher.capture(root);
        testDynamicPalettePublisher = publisher;
    }

    /// Publishes one resolved test palette without rewriting the captured root style.
    static void applyAnimatedTreeForTest(OpenPclThemeEngine.Palette light, boolean dark) {
        OceanDynamicPalettePublisher publisher = testDynamicPalettePublisher;
        if (publisher != null) {
            publisher.publishCaptured(publishedPalette(light, dark));
        }
    }

    /// Restores every direct Paint property owned by the current test publisher.
    static void restoreAnimatedTreeForTest() {
        OceanDynamicPalettePublisher publisher = testDynamicPalettePublisher;
        testDynamicPalettePublisher = null;
        if (publisher != null) {
            publisher.stop();
        }
    }

    /// Interpolates one color at an offset from an ordered stop list.
    private static Color interpolatedColorAt(
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> stops,
            double offset) {
        OpenPclThemeEngine.ColorStop first = stops.get(0);
        if (offset <= first.offset()) {
            return first.color();
        }
        for (int index = 1; index < stops.size(); index++) {
            OpenPclThemeEngine.ColorStop lower = stops.get(index - 1);
            OpenPclThemeEngine.ColorStop upper = stops.get(index);
            if (offset <= upper.offset()) {
                double span = upper.offset() - lower.offset();
                if (span <= 0) {
                    return upper.color();
                }
                return lower.color().interpolate(upper.color(), (offset - lower.offset()) / span);
            }
        }
        return stops.get(stops.size() - 1).color();
    }

    /// Captures the host inline style once and merges one complete palette publication into it.
    static void mergePaletteStyle(Parent root, String publishedStyle) {
        @Nullable Object captured = root.getProperties().get(THEME_STYLE_KEY);
        String base;
        if (captured instanceof String style) {
            base = style;
        } else {
            base = root.getStyle();
            root.getProperties().put(THEME_STYLE_KEY, base);
        }
        root.setStyle(base + ";" + publishedStyle);
    }

    /// Restores host style ownership and removes all decorator-local palette metadata.
    static void clearPaletteState(Parent root) {
        @Nullable Object original = root.getProperties().remove(THEME_STYLE_KEY);
        root.getProperties().remove(TITLE_IMAGE_STATE_KEY);
        if (original instanceof String style) {
            root.setStyle(style);
        }
    }

    /// Stores title-image metadata and reports whether a decorator refresh is required.
    static boolean updateTitleImageState(Parent root, int imageId, double opacity) {
        TitleImageState next = new TitleImageState(imageId, opacity);
        @Nullable Object current = root.getProperties().get(TITLE_IMAGE_STATE_KEY);
        if (next.equals(current)) {
            return false;
        }
        root.getProperties().put(TITLE_IMAGE_STATE_KEY, next);
        return true;
    }

    /// Returns immutable title-image metadata published on one decorator root, or `null` before publication.
    static @Nullable TitleImageState publishedTitleImageState(Parent root) {
        @Nullable Object state = root.getProperties().get(TITLE_IMAGE_STATE_KEY);
        return state instanceof TitleImageState titleImageState ? titleImageState : null;
    }

    /// Serializes one gradient offset as an unclamped percentage.
    private static String percentage(double offset) {
        return BigDecimal.valueOf(offset)
                .multiply(BigDecimal.valueOf(100))
                .stripTrailingZeros()
                .toPlainString() + "%";
    }

    /// Serializes a JavaFX color with stable channels and necessary opacity.
    private static String cssColor(Color color) {
        int red = colorChannel(color.getRed());
        int green = colorChannel(color.getGreen());
        int blue = colorChannel(color.getBlue());
        int alpha = colorChannel(color.getOpacity());
        if (alpha >= 255) {
            return String.format(Locale.ROOT, "#%02x%02x%02x", red, green, blue);
        }
        return "rgba(" + red + ", " + green + ", " + blue + ", "
                + decimal(alpha / 255.0) + ")";
    }

    /// Converts a normalized JavaFX color channel to one byte.
    private static int colorChannel(double channel) {
        return (int) Math.round(channel * 255.0);
    }

    /// Serializes an alpha value without locale-specific decimal punctuation.
    private static String decimal(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    /// Serializes a color with the requested replacement opacity.
    private static String rgba(Color color, double opacity) {
        return "rgba(" + colorChannel(color.getRed()) + ", "
                + colorChannel(color.getGreen()) + ", "
                + colorChannel(color.getBlue()) + ", "
                + decimal(Math.max(0.0, Math.min(1.0, opacity))) + ")";
    }

    /// Removes Ocean palette classes and restores the host-owned root style.
    static void clearDecorator(Decorator decorator) {
        stopSpecialEffects();
        Parent root = decorator.getRoot();
        for (String style : List.copyOf(root.getStyleClass())) {
            if (style.startsWith(THEME_CLASS_PREFIX)) {
                root.getStyleClass().remove(style);
            }
        }
        clearPaletteState(root);
    }

    /// Returns one selector label with its optional OpenPCL note.
    static String displayName(Theme theme) {
        return theme.name() + (theme.note().isBlank() ? "" : "（" + theme.note() + "）");
    }

    /// Returns the engine-calculated light accent used by selector previews.
    static String previewHex(Theme theme) {
        OpenPclThemeEngine.Palette palette = OpenPclThemeEngine.calculate(request(theme.id(), rainbowHue));
        return cssColor(palette.colors().get(2));
    }

    /// Safely stops and releases the special-theme Timeline without resetting rainbow state.
    static void stopSpecialEffects() {
        @Nullable Timeline timeline;
        @Nullable OceanDynamicPalettePublisher publisher;
        synchronized (LIFECYCLE_LOCK) {
            timeline = specialThemeTimeline;
            specialThemeTimeline = null;
            publisher = specialThemePublisher;
            specialThemePublisher = null;
        }
        if (timeline == null && publisher == null) {
            return;
        }
        runOnFxThread(() -> {
            if (timeline != null) {
                timeline.stop();
            }
            if (publisher != null) {
                publisher.stop();
            }
        });
    }

    /// Disables lifecycle-owned publication and releases previews and theme animations.
    static void stopAnimations() {
        deactivate(true);
    }

    /// Invalidates lifecycle work and optionally restores a temporary publication without reactivating effects.
    private static void deactivate(boolean restorePublishedPalette) {
        @Nullable PendingPaletteRestore restoreToSchedule = null;
        synchronized (LIFECYCLE_LOCK) {
            if (!restorePublishedPalette || lifecycleActive) {
                long previousGeneration = currentLifecycleGeneration();
                lifecycleActive = false;
                long inactiveGeneration = LIFECYCLE_GENERATION.incrementAndGet();
                pendingPaletteRestore = null;
                if (restorePublishedPalette
                        && temporaryPaletteOwnedByLocked(previousGeneration)
                        && temporaryPalettePublishedGeneration == previousGeneration
                        && OceanThemeInstaller.isOceanMode()) {
                    restoreToSchedule = new PendingPaletteRestore(
                            inactiveGeneration,
                            publishedPalette(OpenPclThemeEngine.calculate(currentRequest()), darkMode));
                    pendingPaletteRestore = restoreToSchedule;
                }
                clearTemporaryPaletteLocked();
            }
            stopCustomPreview();
            stopSpecialEffects();
        }
        if (restoreToSchedule != null) {
            restoreAfterDeactivate(restoreToSchedule);
        }
    }

    /// Restores persistent CSS and artwork only while the captured inactive generation still owns shutdown.
    private static void restoreAfterDeactivate(PendingPaletteRestore restore) {
        runOnFxThread(() -> {
            synchronized (LIFECYCLE_LOCK) {
                if (pendingPaletteRestore != restore
                        || !isInactiveGenerationLocked(restore.generation())
                        || !OceanThemeInstaller.isOceanMode()) {
                    return;
                }
                @Nullable Decorator decorator = currentDecorator();
                if (decorator != null) {
                    publishPalette(decorator, restore.palette());
                }
                if (pendingPaletteRestore == restore) {
                    pendingPaletteRestore = null;
                }
            }
        });
    }

    /// Allows lifecycle-owned publication and returns its new generation token.
    static long activate() {
        synchronized (LIFECYCLE_LOCK) {
            if (lifecycleActive) {
                return currentLifecycleGeneration();
            }
            pendingPaletteRestore = null;
            long generation = LIFECYCLE_GENERATION.incrementAndGet();
            lifecycleActive = true;
            return generation;
        }
    }

    /// Starts or stops the singleton OpenPCL-cadence rainbow Timeline for current state.
    private static void synchronizeSpecialEffects() {
        synchronizeSpecialEffects(currentLifecycleGeneration());
    }

    /// Synchronizes theme animation only for the captured lifecycle generation.
    private static void synchronizeSpecialEffects(long generation) {
        synchronized (LIFECYCLE_LOCK) {
            if (!isActiveGenerationLocked(generation)) {
                return;
            }
            if (themeId != OpenPclThemeEngine.RAINBOW_THEME_ID
                    || temporaryPaletteOwnedByLocked(generation)
                    || !OceanThemeInstaller.isOceanMode()) {
                stopSpecialEffects();
                return;
            }
            initializeRainbowOnce();
            if (specialThemeTimeline != null) {
                return;
            }
        }
        runOnFxThread(() -> {
            synchronized (LIFECYCLE_LOCK) {
                if (!isActiveGenerationLocked(generation)
                        || specialThemeTimeline != null
                        || themeId != OpenPclThemeEngine.RAINBOW_THEME_ID
                        || temporaryPaletteOwnedByLocked(generation)
                        || !OceanThemeInstaller.isOceanMode()) {
                    return;
                }
                Timeline timeline = new Timeline();
                PublishedPalette baseline = publishedPalette(
                        OpenPclThemeEngine.calculate(currentRequest()), darkMode);
                OceanDynamicPalettePublisher publisher = new OceanDynamicPalettePublisher(baseline);
                timeline.getKeyFrames().add(new KeyFrame(
                        Duration.millis(OpenPclThemeEngine.RAINBOW_INTERVAL_MILLIS), event -> {
                    publishRainbowFrame(generation, timeline, publisher);
                }));
                timeline.setCycleCount(Animation.INDEFINITE);
                specialThemeTimeline = timeline;
                specialThemePublisher = publisher;
                timeline.play();
            }
        });
    }

    /// Publishes one rainbow frame directly to cached JavaFX Paint properties.
    private static void publishRainbowFrame(
            long generation,
            Timeline timeline,
            OceanDynamicPalettePublisher publisher) {
        synchronized (LIFECYCLE_LOCK) {
            if (!isActiveGenerationLocked(generation)
                    || specialThemeTimeline != timeline
                    || specialThemePublisher != publisher
                    || themeId != OpenPclThemeEngine.RAINBOW_THEME_ID
                    || temporaryPaletteOwnedByLocked(generation)
                    || !OceanThemeInstaller.isOceanMode()) {
                return;
            }
            @Nullable Decorator decorator = currentDecorator();
            if (decorator == null) {
                return;
            }
            rainbowHue = OpenPclThemeEngine.advanceRainbowHue(rainbowHue, rainbowStep);
            OpenPclThemeEngine.Palette light = OpenPclThemeEngine.calculate(currentRequest());
            publisher.publish(
                    decorator.getRoot(),
                    publishedPalette(light, darkMode),
                    System.nanoTime());
        }
    }

    /// Returns the currently visible lifecycle generation token.
    private static long currentLifecycleGeneration() {
        return LIFECYCLE_GENERATION.get();
    }

    /// Reports whether one captured generation still owns lifecycle callbacks.
    static boolean isActiveGeneration(long generation) {
        synchronized (LIFECYCLE_LOCK) {
            return isActiveGenerationLocked(generation);
        }
    }

    /// Reports active lifecycle ownership while the caller holds the lifecycle lock.
    private static boolean isActiveGenerationLocked(long generation) {
        return currentLifecycleGeneration() == generation
                && lifecycleActive
                && currentLifecycleGeneration() == generation;
    }

    /// Reports inactive lifecycle ownership while the caller holds the lifecycle lock.
    private static boolean isInactiveGenerationLocked(long generation) {
        return currentLifecycleGeneration() == generation
                && !lifecycleActive
                && currentLifecycleGeneration() == generation;
    }

    /// Reports temporary ownership for one active generation while the caller holds the lifecycle lock.
    private static boolean temporaryPaletteOwnedByLocked(long generation) {
        return temporaryPaletteActive && temporaryPaletteGeneration == generation;
    }

    /// Clears all temporary ownership while the caller holds the lifecycle lock.
    private static void clearTemporaryPaletteLocked() {
        temporaryPaletteActive = false;
        temporaryPaletteGeneration = NO_GENERATION;
        temporaryPalettePublishedGeneration = NO_GENERATION;
    }

    /// Initializes process-level rainbow hue and direction exactly once.
    private static void initializeRainbowOnce() {
        if (rainbowInitialized) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        rainbowHue = random.nextInt(360);
        rainbowStep = random.nextBoolean()
                ? OpenPclThemeEngine.RAINBOW_STEP_DEGREES
                : -OpenPclThemeEngine.RAINBOW_STEP_DEGREES;
        rainbowInitialized = true;
    }

    /// Builds the current engine request from persisted controls and process rainbow state.
    private static OpenPclThemeEngine.Request currentRequest() {
        return request(themeId, rainbowHue);
    }

    /// Builds one engine request without carrying theme formulas in the service.
    private static OpenPclThemeEngine.Request request(int requestedThemeId, int requestedRainbowHue) {
        return new OpenPclThemeEngine.Request(
                requestedThemeId,
                customHue,
                customSaturation,
                customLight,
                customDelta,
                requestedRainbowHue);
    }

    /// Adapts an exact engine light palette or the dedicated dark mapper for CSS publication.
    private static PublishedPalette publishedPalette(OpenPclThemeEngine.Palette light, boolean dark) {
        if (dark) {
            return PublishedPalette.fromDark(OceanDarkPaletteMapper.map(light));
        }
        return PublishedPalette.fromLight(light);
    }

    /// Updates one stored custom control after applying its supported range.
    private static boolean updateCustomValue(String key, int value) {
        switch (key) {
            case "hue" -> customHue = clamp(value, 0, 360);
            case "saturation" -> customSaturation = clamp(value, 0, 100);
            case "delta" -> customDelta = clamp(value, 0, 180);
            case "light" -> customLight = clamp(value, 0, 40);
            case "lightAdjust" -> customLight = clamp(value + CUSTOM_LIGHT_NEUTRAL, 0, 40);
            default -> {
                return false;
            }
        }
        return true;
    }

    /// Stops and releases a pending custom slider preview.
    private static void stopCustomPreview() {
        @Nullable PauseTransition preview;
        synchronized (LIFECYCLE_LOCK) {
            preview = customPreviewDelay;
            customPreviewDelay = null;
        }
        if (preview != null) {
            runOnFxThread(preview::stop);
        }
    }

    /// Runs JavaFX work immediately or queues it, tolerating absent and closing toolkits.
    private static void runOnFxThread(Runnable action) {
        try {
            if (Platform.isFxApplicationThread()) {
                action.run();
            } else {
                Platform.runLater(action);
            }
        } catch (IllegalStateException ignored) {
            // State-only tests and shutdown callbacks may run without an available toolkit.
        }
    }

    /// Returns the launcher decorator, or `null` before window initialization.
    @Nullable
    private static Decorator currentDecorator() {
        try {
            return Controllers.getDecorator();
        } catch (NullPointerException ignored) {
            return null;
        }
    }

    /// Resolves one display theme by persistent identifier with theme-zero fallback.
    private static Theme themeById(int id) {
        for (Theme theme : THEMES) {
            if (theme.id() == id) {
                return theme;
            }
        }
        return THEMES.get(0);
    }

    /// Restores default persisted controls while retaining process-level rainbow state.
    private static void resetState() {
        themeId = 0;
        customHue = 180;
        customSaturation = 80;
        customDelta = CUSTOM_DELTA_NEUTRAL;
        customLight = CUSTOM_LIGHT_NEUTRAL;
        autoApply = true;
        darkMode = true;
    }

    /// Loads persisted state and reports whether it requires migration output.
    private static boolean load() throws IOException {
        @Nullable Path file = stateFile;
        if (file == null || !Files.isRegularFile(file)) {
            return false;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        boolean migrated = parse(properties.getProperty(STATE_VERSION_KEY), 0) < STATE_VERSION;
        @Nullable String themeValue = first(properties, "themeId", "UiLauncherTheme", "theme", "selectedTheme");
        themeId = themeById(parse(themeValue, 0)).id();

        @Nullable String hueValue = first(properties, "customHue", "UiLauncherHue", "hue");
        @Nullable String saturationValue = first(properties, "customSaturation", "UiLauncherSat", "saturation");
        @Nullable String deltaValue = first(properties, "customDelta", "UiLauncherDelta", "delta");
        @Nullable String lightValue = first(properties, "customLight", "UiLauncherLight", "light");
        customHue = clamp(parse(hueValue, customHue), 0, 360);
        customSaturation = clamp(parse(saturationValue, customSaturation), 0, 100);
        if (deltaValue == null) {
            customDelta = CUSTOM_DELTA_NEUTRAL;
            migrated = true;
        } else {
            customDelta = clamp(parse(deltaValue, CUSTOM_DELTA_NEUTRAL), 0, 180);
        }
        if (lightValue == null) {
            @Nullable String legacyAdjust = first(properties, "customLightAdjust", "lightAdjust");
            if (legacyAdjust != null) {
                customLight = clamp(parse(legacyAdjust, 0) + CUSTOM_LIGHT_NEUTRAL, 0, 40);
                migrated = true;
            } else {
                customLight = CUSTOM_LIGHT_NEUTRAL;
            }
        } else {
            customLight = clamp(parse(lightValue, CUSTOM_LIGHT_NEUTRAL), 0, 40);
        }
        if (!Boolean.parseBoolean(properties.getProperty("autoApply", "true"))) {
            migrated = true;
        }
        autoApply = true;
        @Nullable String brightnessValue = properties.getProperty("brightnessMode");
        if (brightnessValue == null) {
            darkMode = true;
            migrated = true;
        } else {
            darkMode = !"light".equalsIgnoreCase(brightnessValue.trim());
        }
        if (properties.getProperty("themeId") == null
                || properties.getProperty("customHue") == null
                || properties.getProperty("customSaturation") == null
                || properties.getProperty("customLight") == null
                || properties.getProperty("customDelta") == null) {
            migrated = true;
        }
        return migrated;
    }

    /// Writes the current persistent theme state when initialization has supplied a path.
    private static void save() {
        @Nullable Path file = stateFile;
        if (file == null) {
            return;
        }
        Properties properties = new Properties();
        properties.setProperty(STATE_VERSION_KEY, Integer.toString(STATE_VERSION));
        properties.setProperty("themeId", Integer.toString(themeId));
        properties.setProperty("customHue", Integer.toString(customHue));
        properties.setProperty("customSaturation", Integer.toString(customSaturation));
        properties.setProperty("customDelta", Integer.toString(customDelta));
        properties.setProperty("customLight", Integer.toString(customLight));
        properties.setProperty("autoApply", Boolean.toString(autoApply));
        properties.setProperty("brightnessMode", darkMode ? "dark" : "light");
        try {
            @Nullable Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                properties.store(writer, "Ocean Theme state");
            }
        } catch (IOException | RuntimeException exception) {
            System.err.println("[Ocean Theme] Could not save palette state: " + exception);
        }
    }

    /// Returns the first nonblank property among compatible keys.
    @Nullable
    private static String first(Properties properties, String... keys) {
        for (String key : keys) {
            @Nullable String value = properties.getProperty(key);
            if (value != null && !value.trim().isEmpty()) {
                return value;
            }
        }
        return null;
    }

    /// Parses an integer or returns the supplied fallback.
    private static int parse(@Nullable String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    /// Clamps an integer to an inclusive range.
    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /// Provides selector display metadata mapped from one OpenPCL definition.
    @NotNullByDefault
    record Theme(
            /// Persistent OpenPCL identifier.
            int id,
            /// Display name.
            String name,
            /// Definition hue retained for compatibility consumers.
            int hue,
            /// Definition saturation retained for compatibility consumers.
            int saturation,
            /// Definition light adjustment retained for compatibility consumers.
            int lightAdjust,
            /// Whether the definition is hidden from ordinary selector presentation.
            boolean hidden,
            /// Optional display note.
            String note) {
        /// Maps display metadata without duplicating theme calculations.
        private static Theme from(OpenPclThemeEngine.Definition definition) {
            return new Theme(
                    definition.id(),
                    definition.name(),
                    (int) Math.round(definition.hue()),
                    (int) Math.round(definition.saturation()),
                    (int) Math.round(definition.lightAdjust()),
                    definition.hidden(),
                    definition.note());
        }
    }

    /// Adapts resolved palette fields for CSS publication without theme color calculations.
    @NotNullByDefault
    record PublishedPalette(
            /// Ordered Color1 through Color8 values.
            @Unmodifiable List<Color> colors,
            /// Primary accent.
            Color accent,
            /// Dark accent compatibility value.
            Color accentDark,
            /// Light accent compatibility value.
            Color accentLight,
            /// First page-gradient compatibility color.
            Color backgroundStart,
            /// Last page-gradient compatibility color.
            Color backgroundEnd,
            /// Sidebar surface color.
            Color sidebar,
            /// Card surface color.
            Color card,
            /// Primary text color.
            Color text,
            /// Exact upstream ColorBg0 accent.
            Color backgroundAccent,
            /// Exact upstream ColorBg1 overlay including alpha.
            Color backgroundOverlay,
            /// Complete ordered title-gradient stops.
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> titleStops,
            /// Complete ordered page-gradient stops.
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> pageStops,
            /// OpenPCL title-image identifier, or the no-image sentinel.
            int titleImageId,
            /// OpenPCL title-image opacity.
            double titleImageOpacity) {
        /// Defensively copies all published lists.
        PublishedPalette {
            colors = List.copyOf(colors);
            titleStops = List.copyOf(titleStops);
            pageStops = List.copyOf(pageStops);
        }

        /// Adapts the exact OpenPCL light palette without recoloring it.
        private static PublishedPalette fromLight(OpenPclThemeEngine.Palette palette) {
            @Unmodifiable List<Color> colors = palette.colors();
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> pageStops = palette.pageStops();
            return new PublishedPalette(
                    colors,
                    colors.get(2),
                    colors.get(1),
                    colors.get(4),
                    pageStops.get(0).color(),
                    pageStops.get(pageStops.size() - 1).color(),
                    colors.get(7),
                    colors.get(7),
                    colors.get(0),
                    palette.backgroundAccent(),
                    palette.backgroundOverlay(),
                    palette.titleStops(),
                    pageStops,
                    palette.titleImageId(),
                    palette.titleImageOpacity());
        }

        /// Adapts the dedicated Ocean dark mapper without further recoloring it.
        private static PublishedPalette fromDark(OceanDarkPaletteMapper.Palette palette) {
            @Unmodifiable List<Color> colors = palette.colors();
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> pageStops = palette.pageStops();
            return new PublishedPalette(
                    colors,
                    colors.get(2),
                    colors.get(1),
                    colors.get(4),
                    pageStops.get(0).color(),
                    pageStops.get(pageStops.size() - 1).color(),
                    palette.sidebar(),
                    palette.card(),
                    palette.text(),
                    palette.backgroundAccent(),
                    palette.backgroundOverlay(),
                    palette.titleStops(),
                    pageStops,
                    palette.titleImageId(),
                    palette.titleImageOpacity());
        }

        /// Creates the temporary whiteout adapter without introducing theme formulas.
        private static PublishedPalette whiteout() {
            Color white = Color.WHITE;
            @Unmodifiable List<Color> colors = List.of(
                    white, white, white, white, white, white, white, white);
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> titleStops = List.of(
                    new OpenPclThemeEngine.ColorStop(0, white),
                    new OpenPclThemeEngine.ColorStop(0.5, white),
                    new OpenPclThemeEngine.ColorStop(1, white));
            @Unmodifiable List<OpenPclThemeEngine.ColorStop> pageStops = List.of(
                    new OpenPclThemeEngine.ColorStop(-0.1, white),
                    new OpenPclThemeEngine.ColorStop(0.4, white),
                    new OpenPclThemeEngine.ColorStop(1.1, white));
            return new PublishedPalette(
                    colors, white, white, white, white, white, white, white, white,
                    white, white, titleStops, pageStops,
                    OpenPclThemeEngine.NO_TITLE_IMAGE_ID, 0);
        }

        /// Returns the left title compatibility color.
        private Color titleLeft() {
            return titleStops.get(0).color();
        }

        /// Returns the first middle title compatibility color.
        private Color titleMidLeft() {
            return titleStops.get(1).color();
        }

        /// Returns the second middle title compatibility color, duplicating a three-stop center.
        private Color titleMidRight() {
            return titleStops.get(titleStops.size() == 4 ? 2 : 1).color();
        }

        /// Returns the right title compatibility color.
        private Color titleRight() {
            return titleStops.get(titleStops.size() - 1).color();
        }
    }

    /// Immutable title-image metadata stored on one decorator root.
    @NotNullByDefault
    static record TitleImageState(
            /// OpenPCL image identifier, or the no-image sentinel.
            int imageId,
            /// OpenPCL title-image opacity.
            double opacity) {
    }

    /// Immutable persistent-palette snapshot owned by one inactive lifecycle generation.
    @NotNullByDefault
    private record PendingPaletteRestore(
            /// Inactive generation allowed to publish the restoration.
            long generation,
            /// Complete persistent palette captured before temporary ownership was cleared.
            PublishedPalette palette) {
    }
}
