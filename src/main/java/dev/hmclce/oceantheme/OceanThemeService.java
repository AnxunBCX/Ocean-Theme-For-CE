package dev.hmclce.oceantheme;

import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.css.StyleOrigin;
import javafx.css.StyleableProperty;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * PayCat-inspired palette system for the JavaFX Ocean Theme shell.
 *
 * <p>The original PayCat implementation writes a graduated HSL palette into
 * Ocean Theme's WPF resource dictionary.  HMCL exposes a different theme API, so this
 * service keeps the same preset data and HSL model, then publishes the result
 * through JavaFX looked-up colors on the decorator.  The CSS overrides in
 * {@code ocean-theme.css} consume those values and therefore update already
 * constructed controls without rebuilding the page.</p>
 */
final class OceanThemeService {
    private static final String FILE_NAME = "theme.properties";
    private static final String STATE_VERSION_KEY = "stateVersion";
    private static final int STATE_VERSION = 4;
    private static final String THEME_STYLE_KEY = OceanThemeService.class.getName() + ".style";
    private static final String THEME_CLASS_PREFIX = "ocean-palette-";
    private static final String PALETTE_ACTIVE_CLASS = "ocean-palette-active";
    private static final int CUSTOM_DELTA_NEUTRAL = 90;
    private static final int CUSTOM_LIGHT_NEUTRAL = 20;
    private static final Duration CUSTOM_PREVIEW_DELAY = Duration.millis(50.0);
    private static final int SPECIAL_THEME_ID = 12;
    private static final int SPECIAL_TARGET_FPS = 60;
    private static final double SPECIAL_HUE_DEGREES_PER_SECOND = 25.0;
    private static final long SPECIAL_SURFACE_REFRESH_NANOS = 250_000_000L;
    private static final String SPECIAL_SURFACE_STYLE_KEY = OceanThemeService.class.getName() + ".specialSurfaceStyle";
    private static final String SPECIAL_FOREGROUND_STYLE_KEY = OceanThemeService.class.getName() + ".specialForegroundStyle";
    private static final String SPECIAL_SURFACE_SELECTOR = ".jfx-tool-bar, .jfx-decorator-content-container, "
            + ".ocean-shell-page, .ocean-shell-content, .ocean-launch-canvas";

    /* Keep this list in ID order.  The Ocean Theme UI deliberately lays the radio
     * buttons out in another order, but persisted values are the stable
     * original IDs and must never depend on a display index. */
    private static final List<Theme> THEMES = List.of(
            new Theme(0, "龙猫蓝", 210, 85, 0, false, "默认主题"),
            new Theme(1, "甜柠青", 180, 50, 0, false, ""),
            new Theme(2, "小草绿", 130, 40, 0, false, ""),
            new Theme(3, "菠萝黄", 75, 50, 0, false, ""),
            new Theme(4, "橡木棕", 35, 30, 0, false, ""),
            new Theme(5, "玄素黑", 225, 10, -20, true, "低饱和暗色"),
            new Theme(6, "铁杆粉", 345, 70, 15, false, ""),
            new Theme(7, "神秘紫", 285, 50, 0, false, ""),
            new Theme(8, "秋仪金", 50, 65, 10, false, ""),
            new Theme(9, "活跃橙", 25, 75, 5, false, ""),
            new Theme(10, "跳票红", 5, 70, -5, false, ""),
            new Theme(11, "极客蓝", 230, 60, -5, false, ""),
            new Theme(12, "滑稽彩", 0, 45, 0, true, "彩色顶栏"),
            new Theme(13, "欧皇彩", 290, 50, 0, true, "高亮顶栏"),
            new Theme(14, "自定义", 180, 80, 0, true, "色调、饱和度、明度可调")
    );

    private static Path dataDirectory;
    private static Path stateFile;
    private static int themeId;
    private static int customHue = 180;
    private static int customSaturation = 80;
    private static int customDelta = CUSTOM_DELTA_NEUTRAL;
    private static int customLight = CUSTOM_LIGHT_NEUTRAL;
    private static boolean autoApply = true;
    private static boolean darkMode = true;
    @Nullable
    private static AnimationTimer specialThemeAnimation;
    @Nullable
    private static Stage specialThemeStage;
    @Nullable
    private static PauseTransition customPreviewDelay;
    private static final Map<Region, AnimatedSurface> specialAnimatedSurfaces = new IdentityHashMap<>();
    private static final Map<Node, AnimatedForeground> specialAnimatedForegrounds = new IdentityHashMap<>();
    private static final ChangeListener<Boolean> SPECIAL_WINDOW_STATE_LISTENER =
            (observable, oldValue, newValue) -> restartSpecialPlayback();
    private static double specialHueOffset;
    private static long specialLastFrameNanos;
    private static long specialNextSurfaceRefreshNanos;
    private static boolean temporaryPaletteActive;

    private OceanThemeService() {
    }

    static void initialize(Path directory) {
        stopCustomPreview();
        stopSpecialEffects();
        temporaryPaletteActive = false;
        dataDirectory = directory;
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

    static List<Theme> themes() {
        return THEMES;
    }

    static int currentThemeId() {
        return themeId;
    }

    static int customHue() {
        return customHue;
    }

    static int customSaturation() {
        return customSaturation;
    }

    static int customDelta() {
        return customDelta;
    }

    static int customLight() {
        return customLight;
    }

    /** Compatibility alias for the first palette editor, which exposed the
     * stored light value as a signed adjustment around PayCat's neutral 20. */
    static int customLightAdjust() {
        return customLight - CUSTOM_LIGHT_NEUTRAL;
    }

    static boolean autoApply() {
        return autoApply;
    }

    static boolean isDarkMode() {
        return darkMode;
    }

    /** Returns the minimum render target for the flowing rainbow theme. */
    static int specialTargetFramesPerSecond() {
        return SPECIAL_TARGET_FPS;
    }

    /** Advances the flowing hue using real elapsed time so dropped pulses do
     * not slow the animation down. */
    static double advanceSpecialHue(double currentHue, long elapsedNanos) {
        double elapsedSeconds = Math.max(0L, elapsedNanos) / 1_000_000_000.0;
        return (currentHue + SPECIAL_HUE_DEGREES_PER_SECOND * elapsedSeconds) % 360.0;
    }

    static void setDarkMode(boolean dark) {
        if (darkMode == dark) {
            return;
        }
        darkMode = dark;
        save();
        applyNow();
    }

    static void setAutoApply(boolean value) {
        // CRK persists and restores the selected theme unconditionally. Keep
        // this compatibility API for older page builds, but do not allow an
        // obsolete hidden flag to make the new selector appear ineffective.
        autoApply = true;
        save();
    }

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

    /** Updates the in-memory custom palette while a slider is being dragged.
     * The scene preview is coalesced to one update per short interval and no
     * filesystem write occurs until {@link #setCustomValue(String, int)} is
     * called when the drag ends. */
    static void previewCustomValue(String key, int value) {
        if (!updateCustomValue(key, value)) {
            return;
        }
        stopSpecialEffects();
        themeId = 14;
        autoApply = true;
        Runnable preview = () -> {
            if (customPreviewDelay == null) {
                PauseTransition delay = new PauseTransition(CUSTOM_PREVIEW_DELAY);
                customPreviewDelay = delay;
                delay.setOnFinished(event -> {
                    if (customPreviewDelay == delay) {
                        customPreviewDelay = null;
                        applyNow();
                    }
                });
                delay.play();
            }
        };
        if (Platform.isFxApplicationThread()) {
            preview.run();
        } else {
            Platform.runLater(preview);
        }
    }

    static void applyTheme(int id) {
        stopCustomPreview();
        themeId = themeById(id).id();
        autoApply = true;
        if (themeId != SPECIAL_THEME_ID) {
            stopSpecialEffects();
        }
        save();
        applyNow();
    }

    /** Applies a temporary palette without changing or persisting the selected theme. */
    static void previewTemporaryPalette(int hue, int saturation, int lightAdjust,
                                        boolean rainbowTitle) {
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }
        Palette palette = Palette.from(new Theme(
                rainbowTitle ? SPECIAL_THEME_ID : -1,
                "临时效果",
                clamp(hue, 0, 360),
                clamp(saturation, 0, 100),
                lightAdjust,
                true,
                ""), darkMode);
        applyTemporaryPalette(palette, rainbowTitle);
    }

    /** Applies PayCat's recoverable all-white palette in either brightness mode. */
    static void previewWhiteoutPalette() {
        applyTemporaryPalette(Palette.whiteout(), false);
    }

    private static void applyTemporaryPalette(Palette palette, boolean rainbowTitle) {
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }
        temporaryPaletteActive = true;
        Runnable action = () -> {
            if (!temporaryPaletteActive || !OceanThemeInstaller.isOceanMode()) {
                return;
            }
            stopSpecialEffects();
            Decorator decorator = currentDecorator();
            if (decorator == null) {
                return;
            }
            applyPaletteStyle(decorator, palette);
        };
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    /** Restores the persisted selection after a temporary palette effect. */
    static void restoreSelectedPalette() {
        temporaryPaletteActive = false;
        applyNow();
    }

    static void applyCurrent() {
        if (!OceanThemeInstaller.isOceanMode()) {
            stopSpecialEffects();
            return;
        }
        applyNow();
    }

    private static void applyNow() {
        if (!OceanThemeInstaller.isOceanMode()) {
            stopSpecialEffects();
            return;
        }
        Runnable action = () -> {
            Decorator decorator = currentDecorator();
            if (decorator != null) {
                applyToDecorator(decorator);
            }
        };
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    static void applyToDecorator(Decorator decorator) {
        if (!OceanThemeInstaller.isOceanMode()) {
            stopSpecialEffects();
            return;
        }
        // Direct animated backgrounds have USER style origin while running.
        // Restore them before changing the stable CSS palette so JavaFX can
        // take ownership again when brightness or theme selection changes.
        stopSpecialEffects();
        Theme theme = currentTheme();
        Parent root = decorator.getRoot();

        OceanThemeInstaller.updateBrightnessClass(decorator, darkMode);

        OceanThemeInstaller.addStyleClass(root, THEME_CLASS_PREFIX + theme.id());
        for (String style : List.copyOf(root.getStyleClass())) {
            if (style.startsWith(THEME_CLASS_PREFIX)
                    && !style.equals(THEME_CLASS_PREFIX + theme.id())
                    && !style.equals(PALETTE_ACTIVE_CLASS)) {
                root.getStyleClass().remove(style);
            }
        }
        OceanThemeInstaller.addStyleClass(root, PALETTE_ACTIVE_CLASS);

        applyPaletteStyle(decorator, Palette.from(theme, darkMode));
        OceanThemeInstaller.refreshTitleThemeImages(decorator, theme.id());
        updateSpecialEffects(theme.id());
    }

    /** Applies the stable looked-up colors for the whole scene graph. */
    private static void applyPaletteStyle(Decorator decorator, Palette palette) {
        Parent root = decorator.getRoot();
        Object original = root.getProperties().get(THEME_STYLE_KEY);
        if (original == null) {
            root.getProperties().put(THEME_STYLE_KEY, root.getStyle());
        }
        String base = original instanceof String ? (String) original : "";
        root.setStyle(base + ";"
                + "-fx-accent: " + palette.accent() + ";"
                + "-fx-focus-color: " + palette.accent() + ";"
                + "-fx-faint-focus-color: " + rgba(palette.accent(), 0.13) + ";"
                + "-ocean-accent: " + palette.accent() + ";"
                + "-ocean-accent-dark: " + palette.accentDark() + ";"
                + "-ocean-accent-light: " + palette.accentLight() + ";"
                + "-ocean-bg-start: " + palette.backgroundStart() + ";"
                + "-ocean-bg-end: " + palette.backgroundEnd() + ";"
                + "-ocean-sidebar: " + palette.sidebar() + ";"
                + "-ocean-card: " + palette.card() + ";"
                + "-ocean-text: " + palette.text() + ";"
                + "-ocean-accent-transparent-04: " + rgba(palette.accent(), 0.04) + ";"
                + "-ocean-accent-transparent-10: " + rgba(palette.accent(), 0.10) + ";"
                + "-ocean-accent-transparent-50: " + rgba(palette.accent(), 0.50) + ";"
                + "-ocean-card-transparent-50: " + rgba(palette.card(), 0.50) + ";"
                + "-ocean-card-transparent-80: " + rgba(palette.card(), 0.80) + ";"
                + "-ocean-text-transparent-38: " + rgba(palette.text(), 0.38) + ";"
                + "-ocean-color-1: " + palette.color1() + ";"
                + "-ocean-color-2: " + palette.color2() + ";"
                + "-ocean-color-3: " + palette.color3() + ";"
                + "-ocean-color-4: " + palette.color4() + ";"
                + "-ocean-color-5: " + palette.color5() + ";"
                + "-ocean-color-6: " + palette.color6() + ";"
                + "-ocean-color-7: " + palette.color7() + ";"
                + "-ocean-color-8: " + palette.color8() + ";"
                 + "-ocean-color-6-transparent-50: " + rgba(palette.color6(), 0.50) + ";"
                 + "-ocean-color-6-transparent-80: " + rgba(palette.color6(), 0.80) + ";"
                 + "-ocean-color-7-transparent-80: " + rgba(palette.color7(), 0.80) + ";"
                 + "-ocean-color-8-transparent-01: " + rgba(palette.color8(), 1.0 / 255.0) + ";"
                 + "-ocean-color-8-transparent-20: " + rgba(palette.color8(), 50.0 / 255.0) + ";"
                 + "-ocean-color-8-transparent-47: " + rgba(palette.color8(), 120.0 / 255.0) + ";"
                 + "-ocean-title-left: " + palette.titleLeft() + ";"
                + "-ocean-title-mid-left: " + palette.titleMidLeft() + ";"
                + "-ocean-title-mid-right: " + palette.titleMidRight() + ";"
                + "-ocean-title-right: " + palette.titleRight() + ";");
    }

    static void clearDecorator(Decorator decorator) {
        stopSpecialEffects();
        Parent root = decorator.getRoot();
        for (String style : List.copyOf(root.getStyleClass())) {
            if (style.startsWith(THEME_CLASS_PREFIX)) {
                root.getStyleClass().remove(style);
            }
        }
        Object original = root.getProperties().remove(THEME_STYLE_KEY);
        if (original instanceof String style) {
            root.setStyle(style);
        }
    }

    static String displayName(Theme theme) {
        return theme.name() + (theme.note().isBlank() ? "" : "（" + theme.note() + "）");
    }

    static String previewHex(Theme theme) {
        return Palette.from(theme, false).accent();
    }

    /** Stop the special-theme animation and release its JavaFX timeline. */
    static void stopSpecialEffects() {
        AnimationTimer animation = specialThemeAnimation;
        Stage stage = specialThemeStage;
        List<AnimatedSurface> surfaces = List.copyOf(specialAnimatedSurfaces.values());
        List<AnimatedForeground> foregrounds = List.copyOf(specialAnimatedForegrounds.values());
        specialThemeAnimation = null;
        specialThemeStage = null;
        specialAnimatedSurfaces.clear();
        specialAnimatedForegrounds.clear();
        specialHueOffset = 0;
        specialLastFrameNanos = 0L;
        specialNextSurfaceRefreshNanos = 0L;
        if (animation == null && stage == null && surfaces.isEmpty() && foregrounds.isEmpty()) {
            return;
        }
        Runnable stop = () -> {
            if (animation != null) {
                animation.stop();
            }
            if (stage != null) {
                stage.showingProperty().removeListener(SPECIAL_WINDOW_STATE_LISTENER);
                stage.iconifiedProperty().removeListener(SPECIAL_WINDOW_STATE_LISTENER);
            }
            for (AnimatedSurface surface : surfaces) {
                surface.restore();
            }
            for (AnimatedForeground foreground : foregrounds) {
                foreground.restore();
            }
        };
        try {
            if (Platform.isFxApplicationThread()) {
                stop.run();
            } else {
                Platform.runLater(stop);
            }
        } catch (IllegalStateException ignored) {
            // JavaFX may already be shutting down.  Dropping our reference is
            // enough to make a queued frame a no-op.
        }
    }

    /** Compatibility name used by lifecycle callers in older plugin builds. */
    static void stopAnimations() {
        stopSpecialEffects();
    }

    private static void updateSpecialEffects(int activeThemeId) {
        if (activeThemeId != SPECIAL_THEME_ID) {
            stopSpecialEffects();
            return;
        }
        if (specialThemeAnimation != null) {
            return;
        }
        specialHueOffset = 0;
        Runnable start = () -> {
            if (specialThemeAnimation != null || themeId != SPECIAL_THEME_ID
                    || !OceanThemeInstaller.isOceanMode()) {
                return;
            }
            Decorator decorator = currentDecorator();
            if (decorator == null) {
                stopSpecialEffects();
                return;
            }
            Stage stage = decorator.getStage();
            if (stage == null) {
                stopSpecialEffects();
                return;
            }
            Parent root = decorator.getRoot();
            root.applyCss();
            refreshSpecialSurfaces(decorator);
            specialNextSurfaceRefreshNanos = System.nanoTime() + SPECIAL_SURFACE_REFRESH_NANOS;
            String styleBeforeAnimation = root.getStyle();

            AnimationTimer animation = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (specialThemeAnimation != this || themeId != SPECIAL_THEME_ID
                            || !OceanThemeInstaller.isOceanMode()) {
                        stopSpecialEffects();
                        return;
                    }
                    if (specialLastFrameNanos == 0L) {
                        specialLastFrameNanos = now;
                        return;
                    }
                    long elapsedNanos = now - specialLastFrameNanos;
                    specialLastFrameNanos = now;
                    if (temporaryPaletteActive) {
                        return;
                    }
                    specialHueOffset = advanceSpecialHue(specialHueOffset, elapsedNanos);
                    if (now >= specialNextSurfaceRefreshNanos) {
                        refreshSpecialSurfaces(decorator);
                        specialNextSurfaceRefreshNanos = now + SPECIAL_SURFACE_REFRESH_NANOS;
                    }
                    // PayCat's flowing theme rewrites the complete ColorBrush1-8
                    // resource set each tick.  Updating only a handful of
                    // discovered Regions leaves lazily-created buttons,
                    // ComboBox skins and native settings controls stuck on a
                    // previous colour.  Publish the whole looked-up palette
                    // first, then retain the direct Paint pass for controls
                    // whose host CSS contains hard-coded backgrounds.
                    Palette resourcePalette = Palette.from(currentTheme(), darkMode, specialHueOffset);
                    applyPaletteStyle(decorator, resourcePalette);
                    AnimatedPalette palette = AnimatedPalette.from(darkMode, specialHueOffset);
                    applyAnimatedPalette(decorator, palette);
                }
            };
            specialThemeAnimation = animation;
            specialThemeStage = stage;
            stage.showingProperty().addListener(SPECIAL_WINDOW_STATE_LISTENER);
            stage.iconifiedProperty().addListener(SPECIAL_WINDOW_STATE_LISTENER);
            updateSpecialPlayback();
        };
        try {
            if (Platform.isFxApplicationThread()) {
                start.run();
            } else {
                Platform.runLater(start);
            }
        } catch (IllegalStateException ignored) {
            // No JavaFX toolkit (for example during headless state tests).
        }
    }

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

    private static void stopCustomPreview() {
        PauseTransition preview = customPreviewDelay;
        customPreviewDelay = null;
        if (preview == null) {
            return;
        }
        Runnable stop = preview::stop;
        if (Platform.isFxApplicationThread()) {
            stop.run();
        } else {
            try {
                Platform.runLater(stop);
            } catch (IllegalStateException ignored) {
                // JavaFX may not be initialized during headless state tests.
            }
        }
    }

    private static void updateSpecialPlayback() {
        AnimationTimer animation = specialThemeAnimation;
        Stage stage = specialThemeStage;
        if (animation == null || stage == null) {
            return;
        }
        if (themeId != SPECIAL_THEME_ID || !OceanThemeInstaller.isOceanMode()) {
            stopSpecialEffects();
        } else if (stage.isShowing() && !stage.isIconified()) {
            specialLastFrameNanos = 0L;
            animation.start();
        } else {
            animation.stop();
        }
    }

    /** Updates one test or preview surface without touching its inline CSS. */
    static void applyAnimatedPalette(Region region, double hueOffset, boolean dark) {
        AnimatedPalette palette = AnimatedPalette.from(dark, hueOffset);
        Background background = backgroundWithPaint(region.getBackground(), palette.diagonal());
        region.backgroundProperty().set(background);
    }

    /** Applies the already-discovered surface paints. No CSS lookup or string
     * generation is allowed on this per-pulse path. */
    private static void applyAnimatedPalette(Decorator decorator, AnimatedPalette palette) {
        for (AnimatedSurface surface : specialAnimatedSurfaces.values()) {
            Region region = surface.region();
            if (region.getScene() != null && region.isVisible()) {
                surface.apply(palette.paint(surface.role()));
            }
        }
        for (AnimatedForeground foreground : specialAnimatedForegrounds.values()) {
            Node node = foreground.node();
            if (node.getScene() != null && node.isVisible()) {
                foreground.apply(palette.paint(foreground.role()));
            }
        }
    }

    /** Discovers dynamic page surfaces at a low cadence. Existing frames only
     * touch the cached regions, so normal pulses never traverse the scene. */
    private static void refreshSpecialSurfaces(Decorator decorator) {
        refreshAnimatedTree(decorator.getRoot());
    }

    private static void refreshAnimatedTree(Parent root) {
        // Controls such as AdvancedListItem create their visible labels in the
        // Skin during CSS. Run that low-frequency work before walking the tree
        // so pages created after startup join the next animated frame.
        root.applyCss();
        Map<Region, SurfaceRole> candidates = new IdentityHashMap<>();
        Map<Node, ForegroundRole> foregroundCandidates = new IdentityHashMap<>();
        collectAnimatedNodes(root, candidates, foregroundCandidates, false);

        for (Region region : List.copyOf(specialAnimatedSurfaces.keySet())) {
            if (!candidates.containsKey(region)) {
                AnimatedSurface removed = specialAnimatedSurfaces.remove(region);
                if (removed != null) {
                    removed.restore();
                }
            }
        }

        candidates.forEach((region, role) -> {
            if (!specialAnimatedSurfaces.containsKey(region)) {
                AnimatedSurface surface = AnimatedSurface.capture(region, role);
                if (surface != null) {
                    specialAnimatedSurfaces.put(region, surface);
                }
            }
        });

        for (Node node : List.copyOf(specialAnimatedForegrounds.keySet())) {
            if (!foregroundCandidates.containsKey(node)) {
                AnimatedForeground removed = specialAnimatedForegrounds.remove(node);
                if (removed != null) {
                    removed.restore();
                }
            }
        }
        foregroundCandidates.forEach((node, role) -> {
            if (!specialAnimatedForegrounds.containsKey(node)) {
                AnimatedForeground foreground = AnimatedForeground.capture(node, role);
                if (foreground != null) {
                    specialAnimatedForegrounds.put(node, foreground);
                }
            }
        });
    }

    private static void collectAnimatedNodes(Node node, Map<Region, SurfaceRole> surfaces,
                                             Map<Node, ForegroundRole> foregrounds,
                                             boolean protectedPaint) {
        boolean protectChildren = protectedPaint || protectsSemanticPaint(node);
        if (node instanceof Region region) {
            SurfaceRole role = SurfaceRole.forNode(region);
            if (role != null && !region.backgroundProperty().isBound()) {
                surfaces.put(region, role);
            }
        }
        if (!protectChildren) {
            ForegroundRole role = ForegroundRole.forNode(node);
            if (role != null) {
                foregrounds.put(node, role);
            }
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collectAnimatedNodes(child, surfaces, foregrounds, protectChildren);
            }
        }
    }

    private static boolean protectsSemanticPaint(Node node) {
        for (String styleClass : node.getStyleClass()) {
            String normalized = styleClass.toLowerCase(Locale.ROOT);
            // The product name is a fixed white window-brand mark.  It must
            // never be recolored by the animated "滑稽彩" foreground pass.
            if (normalized.equals("ocean-brand-label")
                    || normalized.equals("ocean-brand")) {
                return true;
            }
            if (normalized.contains("danger") || normalized.contains("warning")
                    || normalized.contains("error") || normalized.contains("success")
                    || normalized.equals("info") || normalized.endsWith("-info")
                    || normalized.equals("alpha") || normalized.equals("beta")
                    || normalized.equals("release")
                    // These controls carry a semantic white foreground over
                    // an animated accent surface.  Recolouring their child
                    // text on every rainbow pulse creates low-contrast ink.
                    || normalized.equals("accent-button") || normalized.equals("jfx-button-raised")
                    || normalized.equals("ocean-jfx-primary") || normalized.equals("ocean-dialog-primary")
                    || normalized.equals("ocean-launch-login-tab-active")
                    || normalized.equals("ocean-interface-mode-button")
                    || normalized.equals("ocean-api-primary-button")) {
                return true;
            }
        }
        return false;
    }

    static void refreshAnimatedTreeForTest(Parent root) {
        restoreAnimatedTreeForTest();
        refreshAnimatedTree(root);
    }

    static void applyAnimatedTreeForTest(double hueOffset, boolean dark) {
        AnimatedPalette palette = AnimatedPalette.from(dark, hueOffset);
        for (AnimatedSurface surface : specialAnimatedSurfaces.values()) {
            surface.apply(palette.paint(surface.role()));
        }
        for (AnimatedForeground foreground : specialAnimatedForegrounds.values()) {
            foreground.apply(palette.paint(foreground.role()));
        }
    }

    static void restoreAnimatedTreeForTest() {
        for (AnimatedSurface surface : List.copyOf(specialAnimatedSurfaces.values())) {
            surface.restore();
        }
        for (AnimatedForeground foreground : List.copyOf(specialAnimatedForegrounds.values())) {
            foreground.restore();
        }
        specialAnimatedSurfaces.clear();
        specialAnimatedForegrounds.clear();
    }

    private static Background backgroundWithPaint(@Nullable Background template, Paint paint) {
        if (template == null || template.getFills().isEmpty()) {
            return new Background(new BackgroundFill(paint, CornerRadii.EMPTY, Insets.EMPTY));
        }
        List<BackgroundFill> fills = new ArrayList<>(template.getFills());
        BackgroundFill first = fills.get(0);
        fills.set(0, new BackgroundFill(paint, first.getRadii(), first.getInsets()));
        List<BackgroundImage> images = template.getImages();
        return new Background(fills, images);
    }

    /** Restarts the pulse clock after a window visibility change so time spent
     * minimized is not interpreted as one giant animation frame. */
    private static void restartSpecialPlayback() {
        AnimationTimer animation = specialThemeAnimation;
        Stage stage = specialThemeStage;
        if (animation == null || stage == null) {
            return;
        }
        animation.stop();
        specialLastFrameNanos = 0L;
        if (themeId != SPECIAL_THEME_ID || !OceanThemeInstaller.isOceanMode()) {
            stopSpecialEffects();
        } else if (stage.isShowing() && !stage.isIconified()) {
            animation.start();
        }
    }

    /**
     * Returns the main decorator when HMCL CE has completed window initialization.
     *
     * <p>The plugin can receive lifecycle callbacks before HMCL CE installs its
     * decorator. In that interval, palette work is simply deferred until the
     * next lifecycle refresh.</p>
     *
     * @return the current decorator, or {@code null} before initialization
     */
    @Nullable
    private static Decorator currentDecorator() {
        try {
            return Controllers.getDecorator();
        } catch (NullPointerException ignored) {
            return null;
        }
    }

    private static Theme currentTheme() {
        if (themeId == 14) {
            return new Theme(14, "自定义", customHue, customSaturation,
                    customLight - CUSTOM_LIGHT_NEUTRAL, true,
                    "色调、饱和度、明度可调");
        }
        return themeById(themeId);
    }

    private static Theme themeById(int id) {
        for (Theme theme : THEMES) {
            if (theme.id() == id) {
                return theme;
            }
        }
        return THEMES.get(0);
    }

    private static void resetState() {
        themeId = 0;
        customHue = 180;
        customSaturation = 80;
        customDelta = CUSTOM_DELTA_NEUTRAL;
        customLight = CUSTOM_LIGHT_NEUTRAL;
        autoApply = true;
        darkMode = true;
    }

    private static boolean load() throws IOException {
        if (!Files.isRegularFile(stateFile)) {
            return false;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(stateFile, StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        boolean migrated = parse(properties.getProperty(STATE_VERSION_KEY), 0) < STATE_VERSION;
        String themeValue = first(properties, "themeId", "UiLauncherTheme", "theme", "selectedTheme");
        themeId = themeById(clamp(parse(themeValue, 0), 0, 14)).id();

        String hueValue = first(properties, "customHue", "UiLauncherHue", "hue");
        String saturationValue = first(properties, "customSaturation", "UiLauncherSat", "saturation");
        String deltaValue = first(properties, "customDelta", "UiLauncherDelta", "delta");
        String lightValue = first(properties, "customLight", "UiLauncherLight", "light");
        customHue = clamp(parse(hueValue, customHue), 0, 360);
        customSaturation = clamp(parse(saturationValue, customSaturation), 0, 100);
        if (deltaValue == null) {
            customDelta = CUSTOM_DELTA_NEUTRAL;
            migrated = true;
        } else {
            customDelta = clamp(parse(deltaValue, CUSTOM_DELTA_NEUTRAL), 0, 180);
        }
        if (lightValue == null) {
            String legacyAdjust = first(properties, "customLightAdjust", "lightAdjust");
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
        String brightnessValue = properties.getProperty("brightnessMode");
        if (brightnessValue == null) {
            darkMode = true;
            migrated = true;
        } else {
            darkMode = !"light".equalsIgnoreCase(brightnessValue.trim());
        }
        if (properties.getProperty("themeId") == null || properties.getProperty("customHue") == null
                || properties.getProperty("customSaturation") == null || properties.getProperty("customLight") == null
                || properties.getProperty("customDelta") == null) {
            migrated = true;
        }
        return migrated;
    }

    private static void save() {
        if (stateFile == null) {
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
            Files.createDirectories(stateFile.getParent());
            try (Writer writer = Files.newBufferedWriter(stateFile, StandardCharsets.UTF_8)) {
                properties.store(writer, "Ocean Theme state");
            }
        } catch (IOException | RuntimeException exception) {
            System.err.println("[Ocean Theme] Could not save palette state: " + exception);
        }
    }

    @Nullable
    private static String first(Properties properties, String... keys) {
        for (String key : keys) {
            String value = properties.getProperty(key);
            if (value != null && !value.trim().isEmpty()) {
                return value;
            }
        }
        return null;
    }

    private static int parse(@Nullable String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    record Theme(int id, String name, int hue, int saturation, int lightAdjust, boolean hidden, String note) {
    }

    private enum SurfaceRole {
        TITLE,
        SIDEBAR,
        DIAGONAL,
        SOLID_END,
        CARD,
        ACCENT;

        @Nullable
        private static SurfaceRole forNode(Region region) {
            List<String> classes = region.getStyleClass();
            // This Region is the translucent modal scrim. Treating any
            // visible fill as a CARD turns it opaque on the next rainbow
            // refresh and makes the whole launcher appear white.
            if (classes.contains("ocean-dialog-overlay")
                    || classes.contains("jfx-dialog-overlay-pane")) {
                return null;
            }
            if (classes.contains("jfx-tool-bar")) {
                return TITLE;
            }
            if (classes.contains("ocean-launch-left") || classes.contains("ocean-sidebar")
                    || classes.contains("ocean-shell-sidebar")) {
                return SIDEBAR;
            }
            if (classes.contains("jfx-decorator-content-container")
                    || classes.contains("ocean-shell-content")
                    || classes.contains("ocean-launch-canvas")) {
                return DIAGONAL;
            }
            if (classes.contains("ocean-shell-page")) {
                return SOLID_END;
            }
            if (hasAny(classes,
                    "jfx-button-raised", "accent-button", "ocean-launch-login-tab-active",
                    "ocean-offline-create-button", "ocean-dialog-primary")) {
                return ACCENT;
            }
            if (hasAny(classes,
                    "card", "card-no-padding", "card-non-transparent", "installer-item-wrapper",
                    "ocean-settings-card", "ocean-shell-card", "ocean-shell-accordion",
                    "options-list-item", "text-field", "combo-box", "choice-box",
                    "ocean-shell-field", "ocean-shell-combo", "list-cell", "jfx-list-cell",
                    "md-list-cell", "ocean-account-row", "ocean-profile-add-button",
                    "ocean-launch-main-button", "ocean-outline-button")) {
                return CARD;
            }
            // HMCL creates several regular JavaFX controls lazily.  Their
            // concrete style classes vary by page and JavaFX version, but a
            // visible Region with a real background is still a palette
            // surface.  This is the JavaFX equivalent of PayCat refreshing
            // every global colour brush rather than maintaining a whitelist.
            if (hasVisibleBackgroundFill(region.getBackground())) {
                return CARD;
            }
            return null;
        }

        private static boolean hasVisibleBackgroundFill(@Nullable Background background) {
            if (background == null) {
                return false;
            }
            for (BackgroundFill fill : background.getFills()) {
                Paint paint = fill.getFill();
                if (!(paint instanceof Color color) || color.getOpacity() > 0.0) {
                    return true;
                }
            }
            return false;
        }

        private static boolean hasAny(List<String> classes, String... candidates) {
            for (String candidate : candidates) {
                if (classes.contains(candidate)) {
                    return true;
                }
            }
            return false;
        }
    }

    private enum ForegroundRole {
        TEXT;

        @Nullable
        private static ForegroundRole forNode(Node node) {
            if (node instanceof Labeled || node instanceof Text || node instanceof SVGPath) {
                return TEXT;
            }
            return null;
        }
    }

    private static final class AnimatedSurface {
        private final Region region;
        private final SurfaceRole role;
        private final Background originalBackground;
        @Nullable
        private final StyleOrigin originalOrigin;
        private final StyleableProperty<Background> property;
        private final Object ownershipMarker = new Object();

        private AnimatedSurface(Region region, SurfaceRole role,
                                Background originalBackground,
                                @Nullable StyleOrigin originalOrigin,
                                StyleableProperty<Background> property) {
            this.region = region;
            this.role = role;
            this.originalBackground = originalBackground;
            this.originalOrigin = originalOrigin;
            this.property = property;
        }

        @Nullable
        @SuppressWarnings("unchecked")
        private static AnimatedSurface capture(Region region, SurfaceRole role) {
            if (!(region.backgroundProperty() instanceof StyleableProperty<?> rawProperty)) {
                return null;
            }
            StyleableProperty<Background> property = (StyleableProperty<Background>) rawProperty;
            AnimatedSurface surface = new AnimatedSurface(
                    region, role, region.getBackground(), property.getStyleOrigin(), property);
            region.getProperties().put(SPECIAL_SURFACE_STYLE_KEY, surface.ownershipMarker);
            return surface;
        }

        private Region region() {
            return region;
        }

        private SurfaceRole role() {
            return role;
        }

        private void apply(Paint paint) {
            if (region.getProperties().get(SPECIAL_SURFACE_STYLE_KEY) == ownershipMarker) {
                region.backgroundProperty().set(backgroundWithPaint(originalBackground, paint));
            }
        }

        private void restore() {
            if (region.getProperties().get(SPECIAL_SURFACE_STYLE_KEY) != ownershipMarker) {
                return;
            }
            region.getProperties().remove(SPECIAL_SURFACE_STYLE_KEY);
            property.applyStyle(originalOrigin, originalBackground);
        }
    }

    private static final class AnimatedForeground {
        private final Node node;
        private final ForegroundRole role;
        private final Paint originalPaint;
        @Nullable
        private final StyleOrigin originalOrigin;
        private final StyleableProperty<Paint> property;
        private final Object ownershipMarker = new Object();

        private AnimatedForeground(Node node, ForegroundRole role, Paint originalPaint,
                                   @Nullable StyleOrigin originalOrigin,
                                   StyleableProperty<Paint> property) {
            this.node = node;
            this.role = role;
            this.originalPaint = originalPaint;
            this.originalOrigin = originalOrigin;
            this.property = property;
        }

        @Nullable
        @SuppressWarnings("unchecked")
        private static AnimatedForeground capture(Node node, ForegroundRole role) {
            Object rawProperty;
            Paint paint;
            if (node instanceof Labeled labeled) {
                if (labeled.textFillProperty().isBound()) {
                    return null;
                }
                rawProperty = labeled.textFillProperty();
                paint = labeled.getTextFill();
            } else if (node instanceof Text text) {
                if (text.fillProperty().isBound()) {
                    return null;
                }
                rawProperty = text.fillProperty();
                paint = text.getFill();
            } else if (node instanceof SVGPath svg) {
                if (svg.fillProperty().isBound()) {
                    return null;
                }
                rawProperty = svg.fillProperty();
                paint = svg.getFill();
            } else {
                return null;
            }
            if (!(rawProperty instanceof StyleableProperty<?> rawStyleable)) {
                return null;
            }
            StyleableProperty<Paint> property = (StyleableProperty<Paint>) rawStyleable;
            AnimatedForeground foreground = new AnimatedForeground(
                    node, role, paint, property.getStyleOrigin(), property);
            node.getProperties().put(SPECIAL_FOREGROUND_STYLE_KEY, foreground.ownershipMarker);
            return foreground;
        }

        private Node node() {
            return node;
        }

        private ForegroundRole role() {
            return role;
        }

        private void apply(Paint paint) {
            if (node.getProperties().get(SPECIAL_FOREGROUND_STYLE_KEY) == ownershipMarker
                    && !isPropertyBound()) {
                property.setValue(paint);
            }
        }

        private void restore() {
            if (node.getProperties().get(SPECIAL_FOREGROUND_STYLE_KEY) != ownershipMarker) {
                return;
            }
            node.getProperties().remove(SPECIAL_FOREGROUND_STYLE_KEY);
            if (!isPropertyBound()) {
                property.applyStyle(originalOrigin, originalPaint);
            }
        }

        private boolean isPropertyBound() {
            if (node instanceof Labeled labeled) {
                return labeled.textFillProperty().isBound();
            }
            if (node instanceof Text text) {
                return text.fillProperty().isBound();
            }
            return node instanceof SVGPath svg && svg.fillProperty().isBound();
        }
    }

    private record AnimatedPalette(Paint title, Paint sidebar, Paint diagonal,
                                   Paint solidEnd, Paint card, Paint accent, Paint text) {
        private static AnimatedPalette from(boolean dark, double hueOffset) {
            double hue = hueOffset;
            double saturation = THEMES.get(SPECIAL_THEME_ID).saturation();
            double backgroundLight = dark ? 12.0 : 91.0;
            double titleLight = dark ? 25.0 : 50.0;

            Color backgroundStart = hslDegrees(hue - 15.0, saturation * 0.8, backgroundLight);
            Color backgroundEnd = hslDegrees(hue + 15.0, saturation * 0.8,
                    dark ? 9.0 : backgroundLight);
            Color sidebar = hslDegrees(hue - 18.0, saturation * (dark ? 0.82 : 1.15),
                    dark ? 13.0 : 92.0);
            Color text = hslDegrees(hue + 8.0, dark ? 68.0 : 72.0,
                    dark ? 91.0 : 19.0);
            LinearGradient diagonal = new LinearGradient(
                    0.0, 0.0, 1.0, 1.0, true, CycleMethod.NO_CYCLE,
                    new Stop(0.0, backgroundStart), new Stop(1.0, backgroundEnd));

            LinearGradient title = new LinearGradient(
                    0.0, 0.0, 1.0, 0.0, true, CycleMethod.NO_CYCLE,
                    new Stop(0.0, hslDegrees(hue - 21.0, saturation, titleLight)),
                    new Stop(0.33, hslDegrees(hue - 7.0, saturation, titleLight)),
                    new Stop(0.67, hslDegrees(hue + 7.0, saturation, titleLight)),
                    new Stop(1.0, hslDegrees(hue + 21.0, saturation, titleLight)));
            Color card = hslDegrees(hue + 9.0, saturation * (dark ? 0.36 : 0.24),
                    dark ? 21.0 : 94.0);
            Color accent = hslDegrees(hue + 180.0, saturation * 0.82, dark ? 52.0 : 44.0);
            return new AnimatedPalette(title, sidebar, diagonal, backgroundEnd, card, accent, text);
        }

        private Paint paint(SurfaceRole role) {
            return switch (role) {
                case TITLE -> title;
                case SIDEBAR -> sidebar;
                case DIAGONAL -> diagonal;
                case SOLID_END -> solidEnd;
                case CARD -> card;
                case ACCENT -> accent;
            };
        }

        private Paint paint(ForegroundRole role) {
            return switch (role) {
                case TEXT -> text;
            };
        }
    }

    private record Palette(String accent, String accentDark, String accentLight,
                           String backgroundStart, String backgroundEnd,
                           String sidebar, String card, String text,
                           String color1, String color2, String color3, String color4,
                           String color5, String color6, String color7, String color8,
                           String titleLeft, String titleMidLeft,
                           String titleMidRight, String titleRight) {
        static Palette whiteout() {
            return new Palette(
                    "#ffffff", "#f4f4f4", "#ffffff",
                    "#ffffff", "#ffffff", "#ffffff", "#ffffff", "#ffffff",
                    "#ffffff", "#ffffff", "#ffffff", "#ffffff",
                    "#ffffff", "#ffffff", "#ffffff", "#ffffff",
                    "#ffffff", "#ffffff", "#ffffff", "#ffffff");
        }

        static Palette from(Theme theme, boolean dark) {
            return from(theme, dark, 0.0);
        }

        static Palette from(Theme theme, boolean dark, double hueOffset) {
            double hue = theme.hue() + (theme.id() == SPECIAL_THEME_ID ? hueOffset : 0.0);
            double saturation = clamp(theme.saturation(), 0, 100);
            double lightAdjust = theme.lightAdjust();

            Color c1;
            Color c2;
            Color c3;
            Color c4;
            Color c5;
            Color c6;
            Color c7;
            Color c8;
            if (dark) {
                // The referenced PCL Nex dark adaptation keeps the selected hue
                // for controls while moving the background levels into a true
                // dark range instead of merely tinting the light palette.
                c1 = hslDegrees(hue, saturation * 0.6, 35.0 + lightAdjust * 0.2);
                c2 = hslDegrees(hue, saturation * 0.7, 40.0 + lightAdjust * 0.5);
                c3 = hslDegrees(hue, saturation * 0.8, 48.0 + lightAdjust * 0.5);
                c4 = hslDegrees(hue, saturation * 0.8, 55.0 + lightAdjust * 0.5);
                c5 = hslDegrees(hue, saturation * 0.5, 30.0);
                c6 = hslDegrees(hue, saturation * 0.4, 22.0);
                c7 = hslDegrees(hue, saturation * 0.3, 16.0);
                c8 = hslDegrees(hue, saturation * 0.2, 12.0);
            } else {
                // Original PayCat/Ocean Theme ColorBrush1..8 formula.
                c1 = hslDegrees(hue, saturation * 0.2, 25.0 + lightAdjust * 0.3);
                c2 = hslDegrees(hue, saturation, 45.0 + lightAdjust);
                c3 = hslDegrees(hue, saturation, 55.0 + lightAdjust);
                c4 = hslDegrees(hue, saturation, 65.0 + lightAdjust);
                c5 = hslDegrees(hue, saturation, 80.0 + lightAdjust * 0.4);
                c6 = hslDegrees(hue, saturation, 91.0 + lightAdjust * 0.1);
                c7 = hslDegrees(hue, saturation, 95.0);
                c8 = hslDegrees(hue, saturation, 97.0);
            }
            Color accentColor = c3;
            // PayCat's flowing theme uses ColorBrush3 as its accent exactly
            // like every other palette.  The former 0.5% lightness override
            // turned the accent almost black, which was most obvious on
            // light-mode buttons, borders and ComboBox arrow cells.

            double baseLight = dark ? 18.0 : 48.0;
            double middleLight = dark ? 22.0 : 54.0;
            double leftHue = hue;
            double midLeftHue = hue;
            double midRightHue = hue;
            double rightHue = hue;
            double leftLight = baseLight + lightAdjust;
            double midLeftLight = middleLight + lightAdjust;
            double midRightLight = middleLight + lightAdjust;
            double rightLight = baseLight + lightAdjust;

            switch (theme.id()) {
                case 2 -> {
                    // 小草绿 uses PayCat's subtle +5/-5/+5 title shift.
                    leftHue = hue + 5.0;
                    midLeftHue = hue - 5.0;
                    midRightHue = hue - 5.0;
                    rightHue = hue + 5.0;
                }
                case 5 -> {
                    // 玄素黑 has its own low-light title bar.
                    leftLight = 25.0;
                    midLeftLight = 15.0;
                    midRightLight = 15.0;
                    rightLight = 25.0;
                }
                case 12 -> {
                    // Four-stop flowing rainbow from the PayCat implementation.
                    double rainbowLight = (dark ? 25.0 : 50.0) + lightAdjust;
                    leftHue = hue - 21.0;
                    midLeftHue = hue - 7.0;
                    midRightHue = hue + 7.0;
                    rightHue = hue + 21.0;
                    leftLight = midLeftLight = midRightLight = rightLight = rainbowLight;
                }
                case 13 -> {
                    leftHue = hue - 30.0;
                    midLeftHue = hue + 10.0;
                    midRightHue = hue + 10.0;
                    rightHue = hue + 50.0;
                }
                case 14 -> {
                    double delta = customDelta - CUSTOM_DELTA_NEUTRAL;
                    leftHue = hue - delta;
                    rightHue = hue + delta;
                }
                default -> {
                }
            }

            Color titleLeft = hslDegrees(leftHue, saturation, leftLight);
            Color titleMidLeft = hslDegrees(midLeftHue, saturation, midLeftLight);
            Color titleMidRight = hslDegrees(midRightHue, saturation, midRightLight);
            Color titleRight = hslDegrees(rightHue, saturation, rightLight);

            Color bgStart;
            Color bgEnd;
            Color sidebar;
            Color card;
            if (dark) {
                bgStart = c8;
                bgEnd = hslDegrees(hue + 15.0, saturation * 0.22, 9.0);
                sidebar = c7;
                card = c6;
            } else {
                // PayCat's colorful background uses hue +/- 15, 80% of the
                // theme saturation and a fixed lightness of 91.
                bgStart = hslDegrees(hue - 15.0, saturation * 0.8, 91.0);
                bgEnd = hslDegrees(hue + 15.0, saturation * 0.8, 91.0);
                sidebar = c8;
                card = mix(c4, 0.08, c8, 0.92);
            }

            return new Palette(
                    hex(accentColor), hex(c2), hex(c5),
                    hex(bgStart), hex(bgEnd), hex(sidebar), hex(card),
                    dark ? "#edf3fb" : hex(c1),
                    hex(c1), hex(c2), hex(c3), hex(c4),
                    hex(c5), hex(c6), hex(c7), hex(c8),
                    hex(titleLeft), hex(titleMidLeft),
                    hex(titleMidRight), hex(titleRight));
        }
    }

    private static Color hslDegrees(double hue, double saturation, double lightness) {
        return hsl(normalizeHue(hue), clampUnit(saturation / 100.0), clampUnit(lightness / 100.0));
    }

    private static double normalizeHue(double hue) {
        double normalized = hue % 360.0;
        if (normalized < 0.0) normalized += 360.0;
        return normalized / 360.0;
    }

    private static double clampUnit(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static Color mix(Color first, double firstWeight, Color second, double secondWeight) {
        double total = firstWeight + secondWeight;
        if (total <= 0.0) {
            return Color.TRANSPARENT;
        }
        return Color.color(
                clampUnit((first.getRed() * firstWeight + second.getRed() * secondWeight) / total),
                clampUnit((first.getGreen() * firstWeight + second.getGreen() * secondWeight) / total),
                clampUnit((first.getBlue() * firstWeight + second.getBlue() * secondWeight) / total));
    }

    private static Color hsl(double h, double s, double l) {
        if (s == 0) {
            return Color.color(l, l, l);
        }
        double q = l < 0.5 ? l * (1 + s) : l + s - l * s;
        double p = 2 * l - q;
        return Color.color(hueToRgb(p, q, h + 1.0 / 3.0), hueToRgb(p, q, h), hueToRgb(p, q, h - 1.0 / 3.0));
    }

    private static double hueToRgb(double p, double q, double t) {
        if (t < 0) t += 1;
        if (t > 1) t -= 1;
        if (t < 1.0 / 6) return p + (q - p) * 6 * t;
        if (t < 1.0 / 2) return q;
        if (t < 2.0 / 3) return p + (q - p) * (2.0 / 3 - t) * 6;
        return p;
    }

    private static String hex(Color color) {
        int r = (int) Math.round(color.getRed() * 255);
        int g = (int) Math.round(color.getGreen() * 255);
        int b = (int) Math.round(color.getBlue() * 255);
        return String.format("#%02x%02x%02x", r, g, b);
    }

    private static String rgba(String hex, double opacity) {
        int rgb = Integer.parseInt(hex.substring(1), 16);
        return String.format(Locale.ROOT, "rgba(%d, %d, %d, %.2f)",
                (rgb >> 16) & 0xff,
                (rgb >> 8) & 0xff,
                rgb & 0xff,
                clampUnit(opacity));
    }
}
