package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXTextField;
import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.CssMetaData;
import javafx.css.PseudoClass;
import javafx.css.Styleable;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.jetbrains.annotations.UnmodifiableView;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Verifies complete OpenPCL rainbow publication without per-frame root CSS invalidation.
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

    /// Verifies animated OpenPCL frames change Paint values without invalidating root CSS or warning colors.
    @Test
    void updatesRainbowPaintsWithoutRewritingRootStyleOrSemanticWarnings() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Region toolbar = new Region();
            toolbar.getStyleClass().add("jfx-tool-bar");
            toolbar.setStyle("-fx-background-color: -ocean-title-background;");
            Region page = new Region();
            page.getStyleClass().add("ocean-shell-content");
            page.setStyle("-fx-background-color: -ocean-page-background;");
            Region warning = new Region();
            warning.getStyleClass().add("ocean-warning-notice");
            warning.setStyle("-fx-background-color: #fff5c2; -fx-border-color: #d39b00;");

            StackPane root = new StackPane(toolbar, page, warning);
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            String rootStyle = root.getStyle();
            Paint initialTitle = firstBackgroundPaint(toolbar);
            Paint initialPage = firstBackgroundPaint(page);
            Paint initialWarning = firstBackgroundPaint(warning);
            Paint initialWarningBorder = firstBorderPaint(warning);

            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);

                assertEquals(rootStyle, root.getStyle(),
                        "a rainbow tick must not replace the decorator root style");
                assertNotEquals(initialTitle, firstBackgroundPaint(toolbar));
                assertNotEquals(initialPage, firstBackgroundPaint(page));
                assertEquals(initialWarning, firstBackgroundPaint(warning),
                        "the fixed yellow warning frame must remain semantic");
                assertEquals(initialWarningBorder, firstBorderPaint(warning),
                        "the fixed yellow warning border must remain semantic");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }

            assertEquals(initialTitle, firstBackgroundPaint(toolbar));
            assertEquals(initialPage, firstBackgroundPaint(page));
            assertEquals(initialWarning, firstBackgroundPaint(warning));
            assertEquals(initialWarningBorder, firstBorderPaint(warning));
        });
    }

    /// Verifies routine pseudo-class CSS pulses cannot replace the currently published rainbow frame.
    @Test
    void keepsPublishedRainbowFrameAcrossRoutineCssPulses() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Region toolbar = new Region();
            toolbar.getStyleClass().add("jfx-tool-bar");
            Region field = new Region();
            field.getStyleClass().add("ocean-shell-field");
            Label accentTitle = new Label("Accent");
            accentTitle.getStyleClass().add("ocean-shell-card-title");
            StackPane root = new StackPane(toolbar, field, accentTitle);
            root.getStyleClass().addAll("ocean-theme-root", "ocean-palette-active");
            root.getStylesheets().add(Objects.requireNonNull(
                    OceanSpecialThemeFrameRateTest.class.getResource(
                            "/dev/hmclce/oceantheme/ocean-theme.css")).toExternalForm());
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            Paint initialTitle = firstBackgroundPaint(toolbar);
            Paint initialBorder = firstBorderPaint(field);
            Paint initialForeground = accentTitle.getTextFill();
            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);
                assertFalse(toolbar.backgroundProperty().isBound(),
                        "dynamic palette ownership must not freeze CSS pseudo-class backgrounds");
                assertFalse(field.borderProperty().isBound(),
                        "dynamic palette ownership must not freeze CSS pseudo-class borders");
                assertFalse(accentTitle.textFillProperty().isBound(),
                        "dynamic palette ownership must not freeze CSS pseudo-class foregrounds");
                Paint publishedTitle = firstBackgroundPaint(toolbar);
                Paint publishedBorder = firstBorderPaint(field);
                Paint publishedForeground = accentTitle.getTextFill();
                assertNotEquals(initialTitle, publishedTitle);
                assertNotEquals(initialBorder, publishedBorder);
                assertNotEquals(initialForeground, publishedForeground);

                toolbar.pseudoClassStateChanged(PseudoClass.getPseudoClass("hover"), true);
                field.pseudoClassStateChanged(PseudoClass.getPseudoClass("hover"), true);
                accentTitle.pseudoClassStateChanged(PseudoClass.getPseudoClass("hover"), true);
                root.applyCss();

                assertEquals(publishedTitle, firstBackgroundPaint(toolbar),
                        "CSS interaction pulses must not restore a stale palette between rainbow ticks");
                assertEquals(publishedBorder, firstBorderPaint(field),
                        "CSS interaction pulses must not restore a stale palette border");
                assertEquals(publishedForeground, accentTitle.getTextFill(),
                        "CSS interaction pulses must not restore a stale palette foreground");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies a newly attached page receives the current rainbow frame before its first visible CSS pulse.
    @Test
    void mapsNewPageToCurrentRainbowFrameBeforeFirstDisplay() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 230);
            OpenPclThemeEngine.Palette currentPalette = palette(12, 40);

            Region previousPage = new Region();
            previousPage.setStyle("-fx-background-color: -ocean-accent;");
            StackPane contentHost = new StackPane(previousPage);
            StackPane root = new StackPane(contentHost);
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(currentPalette, false);

                Region nextPage = new Region();
                nextPage.setStyle("-fx-background-color: -ocean-accent;");
                contentHost.getChildren().setAll(nextPage);

                assertEquals(currentPalette.colors().get(2), firstBackgroundPaint(nextPage),
                        "a new page must not render the stale root CSS palette before discovery");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies transition-hidden pages are current before they become visible between rainbow ticks.
    @Test
    void mapsHiddenNewPageBeforeTransitionReveal() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 230);
            OpenPclThemeEngine.Palette currentPalette = palette(12, 40);

            StackPane contentHost = new StackPane(new Region());
            StackPane root = new StackPane(contentHost);
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(currentPalette, false);

                Region nextPage = new Region();
                nextPage.setVisible(false);
                nextPage.setStyle("-fx-background-color: -ocean-accent;");
                contentHost.getChildren().setAll(nextPage);
                nextPage.setVisible(true);

                assertEquals(currentPalette.colors().get(2), firstBackgroundPaint(nextPage),
                        "a transition-hidden page must not reveal the stale root CSS palette");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies a page attached by a mapped-Paint listener is drained within the same frame transaction.
    @Test
    void drainsReentrantPageAttachmentBeforeCompletingCurrentFrame() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 230);
            OpenPclThemeEngine.Palette currentPalette = palette(12, 40);

            StackPane paintedHost = new StackPane();
            for (int index = 0; index < 8; index++) {
                Region trigger = new Region();
                trigger.setStyle("-fx-background-color: -ocean-accent;");
                paintedHost.getChildren().add(trigger);
            }
            StackPane contentHost = new StackPane();
            StackPane root = new StackPane(paintedHost, contentHost);
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            AtomicBoolean attached = new AtomicBoolean();
            AtomicReference<@Nullable Region> attachedPage = new AtomicReference<>();
            for (javafx.scene.Node child : paintedHost.getChildren()) {
                Region trigger = (Region) child;
                trigger.backgroundProperty().addListener((observable, oldValue, newValue) -> {
                    if (attached.compareAndSet(false, true)) {
                        Region nextPage = new Region();
                        nextPage.setStyle("-fx-background-color: -ocean-accent;");
                        attachedPage.set(nextPage);
                        contentHost.getChildren().add(nextPage);
                    }
                });
            }
            try {
                assertDoesNotThrow(
                        () -> OceanThemeService.applyAnimatedTreeForTest(currentPalette, false),
                        "reentrant page attachment must not invalidate the active frame iteration");
                Region nextPage = Objects.requireNonNull(attachedPage.get());
                assertEquals(currentPalette.colors().get(2), firstBackgroundPaint(nextPage),
                        "a reentrant page attachment must receive the current frame before publication returns");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies one child attachment does not rediscover CSS metadata on unchanged sibling nodes.
    @Test
    void discoversOnlyChangedSubtreeForChildMutation() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 230);
            OpenPclThemeEngine.Palette currentPalette = palette(12, 40);

            CssMetadataProbeRegion unchangedSibling = new CssMetadataProbeRegion();
            unchangedSibling.setStyle("-fx-background-color: -ocean-accent;");
            StackPane contentHost = new StackPane(unchangedSibling);
            StackPane root = new StackPane(contentHost);
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(currentPalette, false);
                unchangedSibling.resetMetadataReads();

                Region nextPage = new Region();
                nextPage.setStyle("-fx-background-color: -ocean-accent;");
                contentHost.getChildren().add(nextPage);

                assertEquals(0, unchangedSibling.metadataReads(),
                        "an unrelated page node must not be rediscovered for one child attachment");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies animated colors follow computed CSS Paint roles instead of guessed style-class roles.
    @Test
    void mapsComputedCssPaintRolesWithoutRecoloringFixedPaints() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Region fixedCard = new Region();
            fixedCard.getStyleClass().add("card");
            fixedCard.setStyle("-fx-background-color: orange;");
            Region colorFourSurface = new Region();
            colorFourSurface.setStyle("-fx-background-color: -ocean-color-4;");
            Region colorSixBorder = new Region();
            colorSixBorder.setStyle("-fx-border-color: -ocean-color-6;");
            Label fixedAccentClass = new Label("Fixed");
            fixedAccentClass.getStyleClass().add("ocean-shell-card-title");
            fixedAccentClass.setStyle("-fx-text-fill: orange;");
            Label colorTwoText = new Label("Color2");
            colorTwoText.setStyle("-fx-text-fill: -ocean-color-2;");

            StackPane root = new StackPane(
                    fixedCard, colorFourSurface, colorSixBorder, fixedAccentClass, colorTwoText);
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            Paint fixedCardPaint = firstBackgroundPaint(fixedCard);
            Paint fixedTextPaint = fixedAccentClass.getTextFill();
            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);

                assertEquals(fixedCardPaint, firstBackgroundPaint(fixedCard));
                assertEquals(laterPalette.colors().get(3), firstBackgroundPaint(colorFourSurface));
                assertEquals(laterPalette.colors().get(5), firstBorderPaint(colorSixBorder));
                assertEquals(fixedTextPaint, fixedAccentClass.getTextFill());
                assertEquals(laterPalette.colors().get(1), colorTwoText.getTextFill());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies every derived palette percentage used by Ocean CSS follows the current frame.
    @Test
    void mapsDerivedPalettePercentagesUsedByOceanStylesheets() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Region animatedColorFive26 = derivedSurface("derive(-ocean-color-5, 26%)");
            Region animatedAccent74 = derivedSurface("derive(-ocean-accent, 74%)");
            Region animatedFxAccent76 = derivedSurface("derive(-fx-accent, 76%)");
            StackPane animatedRoot = new StackPane(
                    animatedColorFive26, animatedAccent74, animatedFxAccent76);
            animatedRoot.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(animatedRoot, 320, 180);
            animatedRoot.applyCss();

            Region expectedColorFive26 = derivedSurface("derive(-ocean-color-5, 26%)");
            Region expectedAccent74 = derivedSurface("derive(-ocean-accent, 74%)");
            Region expectedFxAccent76 = derivedSurface("derive(-fx-accent, 76%)");
            StackPane expectedRoot = new StackPane(
                    expectedColorFive26, expectedAccent74, expectedFxAccent76);
            expectedRoot.setStyle(OceanThemeService.paletteStyle(laterPalette, false));
            new Scene(expectedRoot, 320, 180);
            expectedRoot.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(animatedRoot, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);

                assertEquals(firstBackgroundPaint(expectedColorFive26),
                        firstBackgroundPaint(animatedColorFive26));
                assertEquals(firstBackgroundPaint(expectedAccent74),
                        firstBackgroundPaint(animatedAccent74));
                assertEquals(firstBackgroundPaint(expectedFxAccent76),
                        firstBackgroundPaint(animatedFxAccent76));
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies JavaFX-interpolated page-gradient boundaries follow the same current frame as its center.
    @Test
    void mapsInterpolatedJavaFxPageGradientBoundaries() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Region animatedPage = derivedSurface("-ocean-page-background");
            StackPane animatedRoot = new StackPane(animatedPage);
            animatedRoot.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(animatedRoot, 320, 180);
            animatedRoot.applyCss();

            Region expectedPage = derivedSurface("-ocean-page-background");
            StackPane expectedRoot = new StackPane(expectedPage);
            expectedRoot.setStyle(OceanThemeService.paletteStyle(laterPalette, false));
            new Scene(expectedRoot, 320, 180);
            expectedRoot.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(animatedRoot, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);

                assertLinearGradientEquals(
                        firstBackgroundPaint(expectedPage), firstBackgroundPaint(animatedPage));
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies non-foreground styleable Paint properties used by JFoenix follow the current frame.
    @Test
    void mapsJfoenixFocusAndRipplePaintProperties() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            JFXTextField animatedField = new JFXTextField();
            animatedField.setStyle(
                    "-jfx-focus-color: -ocean-accent; -jfx-unfocus-color: -ocean-color-5;");
            JFXButton animatedButton = new JFXButton("Action");
            animatedButton.setStyle("-jfx-rippler-fill: -ocean-accent-transparent-10;");
            StackPane animatedRoot = new StackPane(animatedField, animatedButton);
            animatedRoot.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(animatedRoot, 320, 180);
            animatedRoot.applyCss();

            JFXTextField expectedField = new JFXTextField();
            expectedField.setStyle(
                    "-jfx-focus-color: -ocean-accent; -jfx-unfocus-color: -ocean-color-5;");
            JFXButton expectedButton = new JFXButton("Action");
            expectedButton.setStyle("-jfx-rippler-fill: -ocean-accent-transparent-10;");
            StackPane expectedRoot = new StackPane(expectedField, expectedButton);
            expectedRoot.setStyle(OceanThemeService.paletteStyle(laterPalette, false));
            new Scene(expectedRoot, 320, 180);
            expectedRoot.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(animatedRoot, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);

                assertEquals(expectedField.getFocusColor(), animatedField.getFocusColor());
                assertEquals(expectedField.getUnFocusColor(), animatedField.getUnFocusColor());
                assertEquals(expectedButton.getRipplerFill(), animatedButton.getRipplerFill());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies palette-active dialog actions do not inherit the fixed-white foreground exemption.
    @Test
    void mapsDialogPrimaryPaletteForeground() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            JFXButton animatedAction = new JFXButton("Confirm");
            animatedAction.getStyleClass().add("ocean-dialog-primary");
            animatedAction.setStyle("-fx-text-fill: -ocean-text;");
            StackPane animatedRoot = new StackPane(animatedAction);
            animatedRoot.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(animatedRoot, 320, 180);
            animatedRoot.applyCss();

            JFXButton expectedAction = new JFXButton("Confirm");
            expectedAction.getStyleClass().add("ocean-dialog-primary");
            expectedAction.setStyle("-fx-text-fill: -ocean-text;");
            StackPane expectedRoot = new StackPane(expectedAction);
            expectedRoot.setStyle(OceanThemeService.paletteStyle(laterPalette, false));
            new Scene(expectedRoot, 320, 180);
            expectedRoot.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(animatedRoot, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);

                assertEquals(expectedAction.getTextFill(), animatedAction.getTextFill());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies palette-colored CSS shadows follow the current frame without changing their geometry.
    @Test
    void mapsDropShadowColorsUsedByOceanStylesheets() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Region animatedCard = new Region();
            animatedCard.setStyle(
                    "-fx-effect: dropshadow(gaussian, -ocean-color-5, 12, 0.10, 0, 2);");
            StackPane animatedRoot = new StackPane(animatedCard);
            animatedRoot.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(animatedRoot, 320, 180);
            animatedRoot.applyCss();

            Region expectedCard = new Region();
            expectedCard.setStyle(
                    "-fx-effect: dropshadow(gaussian, -ocean-color-5, 12, 0.10, 0, 2);");
            StackPane expectedRoot = new StackPane(expectedCard);
            expectedRoot.setStyle(OceanThemeService.paletteStyle(laterPalette, false));
            new Scene(expectedRoot, 320, 180);
            expectedRoot.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(animatedRoot, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);

                assertDropShadowEquals(expectedCard.getEffect(), animatedCard.getEffect());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies a hover-only CSS shadow is mapped immediately when its resting effect is null.
    @Test
    void mapsPseudoClassEffectCreatedAfterRainbowPublication() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Region animatedCard = new Region();
            animatedCard.getStyleClass().addAll("ocean-shell-card", "ocean-plugin-card");
            StackPane animatedRoot = new StackPane(animatedCard);
            animatedRoot.getStyleClass().addAll("ocean-theme-root", "ocean-palette-active");
            animatedRoot.getStylesheets().add(Objects.requireNonNull(
                    OceanSpecialThemeFrameRateTest.class.getResource(
                            "/dev/hmclce/oceantheme/ocean-theme.css")).toExternalForm());
            animatedRoot.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(animatedRoot, 320, 180);
            animatedRoot.applyCss();
            assertNull(animatedCard.getEffect());

            Region expectedCard = new Region();
            expectedCard.getStyleClass().addAll("ocean-shell-card", "ocean-plugin-card");
            StackPane expectedRoot = new StackPane(expectedCard);
            expectedRoot.getStyleClass().addAll("ocean-theme-root", "ocean-palette-active");
            expectedRoot.getStylesheets().add(Objects.requireNonNull(
                    OceanSpecialThemeFrameRateTest.class.getResource(
                            "/dev/hmclce/oceantheme/ocean-theme.css")).toExternalForm());
            expectedRoot.setStyle(OceanThemeService.paletteStyle(laterPalette, false));
            new Scene(expectedRoot, 320, 180);

            OceanThemeService.refreshAnimatedTreeForTest(animatedRoot, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);
                animatedCard.pseudoClassStateChanged(PseudoClass.getPseudoClass("hover"), true);
                animatedRoot.applyCss();
                expectedCard.pseudoClassStateChanged(PseudoClass.getPseudoClass("hover"), true);
                expectedRoot.applyCss();

                assertDropShadowEquals(expectedCard.getEffect(), animatedCard.getEffect());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies CSS pseudo classes can change palette roles without exposing the stale root palette.
    @Test
    void tracksPseudoClassPaintRolesWithinTheCurrentRainbowFrame() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Label title = new Label("Card title");
            title.getStyleClass().add("ocean-shell-card-title");
            StackPane card = new StackPane(title);
            card.getStyleClass().add("ocean-shell-card");
            StackPane root = new StackPane(card);
            root.getStyleClass().addAll("ocean-theme-root", "ocean-palette-active");
            root.getStylesheets().add(Objects.requireNonNull(
                    OceanSpecialThemeFrameRateTest.class.getResource(
                            "/dev/hmclce/oceantheme/ocean-theme.css")).toExternalForm());
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);
                assertEquals(laterPalette.colors().get(0), title.getTextFill());

                card.pseudoClassStateChanged(PseudoClass.getPseudoClass("hover"), true);
                root.applyCss();
                assertEquals(laterPalette.colors().get(1), title.getTextFill());

                card.pseudoClassStateChanged(PseudoClass.getPseudoClass("hover"), false);
                root.applyCss();
                assertEquals(laterPalette.colors().get(0), title.getTextFill());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    /// Verifies direct rainbow publication leaves bound background and foreground properties untouched.
    @Test
    void leavesBoundPaintPropertiesUntouched() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Background boundBackground = new Background(
                    new BackgroundFill(Color.MAGENTA, CornerRadii.EMPTY, Insets.EMPTY));
            SimpleObjectProperty<Background> backgroundSource =
                    new SimpleObjectProperty<>(boundBackground);
            Region boundSurface = new Region();
            boundSurface.getStyleClass().add("card");
            boundSurface.backgroundProperty().bind(backgroundSource);

            Paint boundTextPaint = Color.ORANGE;
            SimpleObjectProperty<Paint> textSource = new SimpleObjectProperty<>(boundTextPaint);
            Label boundText = new Label("Bound");
            boundText.textFillProperty().bind(textSource);

            StackPane root = new StackPane(boundSurface, boundText);
            root.setStyle(OceanThemeService.paletteStyle(palette(12, 0), false));
            new Scene(root, 320, 180);

            OceanThemeService.refreshAnimatedTreeForTest(root, palette(12, 0), false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(palette(12, 120), false);

                assertEquals(boundBackground, boundSurface.getBackground());
                assertEquals(boundTextPaint, boundText.getTextFill());
                assertTrue(boundSurface.backgroundProperty().isBound());
                assertTrue(boundText.textFillProperty().isBound());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }

            assertEquals(boundBackground, boundSurface.getBackground());
            assertEquals(boundTextPaint, boundText.getTextFill());
        });
    }

    /// Verifies semantic foregrounds stay fixed while ordinary text follows and restores the palette.
    @Test
    void preservesSemanticForegroundsAndRestoresOrdinaryText() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Label ordinaryText = new Label("Ordinary");
            ordinaryText.setStyle("-fx-text-fill: -ocean-text;");
            Label warningText = new Label("Warning");
            warningText.setStyle("-fx-text-fill: #6d4c00;");
            StackPane warning = new StackPane(warningText);
            warning.getStyleClass().add("ocean-warning-notice");

            StackPane root = new StackPane(ordinaryText, warning);
            root.setStyle(OceanThemeService.paletteStyle(palette(12, 0), false));
            new Scene(root, 320, 180);
            root.applyCss();

            Paint initialOrdinary = ordinaryText.getTextFill();
            Paint initialWarning = warningText.getTextFill();
            OceanThemeService.refreshAnimatedTreeForTest(root, palette(12, 0), false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(palette(12, 120), false);

                assertNotEquals(initialOrdinary, ordinaryText.getTextFill());
                assertEquals(initialWarning, warningText.getTextFill());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }

            assertEquals(initialOrdinary, ordinaryText.getTextFill());
            assertEquals(initialWarning, warningText.getTextFill());
        });
    }

    /// Verifies accent backgrounds, borders, and text all follow one direct rainbow frame.
    @Test
    void updatesAccentBackgroundsBordersAndForegroundsTogether() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Region selectedDot = new Region();
            selectedDot.getStyleClass().add("dot");
            selectedDot.setStyle("-fx-background-color: -ocean-accent;");
            Region field = new Region();
            field.getStyleClass().add("ocean-shell-field");
            field.setStyle("-fx-background-color: -ocean-card; -fx-border-color: -ocean-accent;");
            Label accentTitle = new Label("Accent");
            accentTitle.getStyleClass().add("ocean-shell-card-title");
            accentTitle.setStyle("-fx-text-fill: -ocean-accent;");

            StackPane root = new StackPane(selectedDot, field, accentTitle);
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            Paint initialDot = firstBackgroundPaint(selectedDot);
            Paint initialBorder = firstBorderPaint(field);
            Paint initialTitle = accentTitle.getTextFill();
            Paint expectedAccent = laterPalette.colors().get(2);
            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);

                assertEquals(expectedAccent, firstBackgroundPaint(selectedDot));
                assertEquals(expectedAccent, firstBorderPaint(field));
                assertEquals(expectedAccent, accentTitle.getTextFill());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }

            assertEquals(initialDot, firstBackgroundPaint(selectedDot));
            assertEquals(initialBorder, firstBorderPaint(field));
            assertEquals(initialTitle, accentTitle.getTextFill());
        });
    }

    /// Verifies slider tracks and thumbs retain their distinct Color5, card, and accent roles.
    @Test
    void updatesSliderTrackThumbSurfaceAndThumbBorderTogether() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OpenPclThemeEngine.Palette initialPalette = palette(12, 0);
            OpenPclThemeEngine.Palette laterPalette = palette(12, 120);

            Region track = new Region();
            track.getStyleClass().add("track");
            track.setStyle("-fx-background-color: -ocean-color-5;");
            Region thumb = new Region();
            thumb.getStyleClass().add("thumb");
            thumb.setStyle("-fx-background-color: -ocean-card; -fx-border-color: -ocean-accent;");
            StackPane slider = new StackPane(track, thumb);
            slider.getStyleClass().add("slider");
            StackPane root = new StackPane(slider);
            root.setStyle(OceanThemeService.paletteStyle(initialPalette, false));
            new Scene(root, 320, 180);
            root.applyCss();

            Paint initialTrack = firstBackgroundPaint(track);
            Paint initialThumb = firstBackgroundPaint(thumb);
            Paint initialThumbBorder = firstBorderPaint(thumb);
            OceanThemeService.refreshAnimatedTreeForTest(root, initialPalette, false);
            try {
                OceanThemeService.applyAnimatedTreeForTest(laterPalette, false);

                assertEquals(laterPalette.colors().get(4), firstBackgroundPaint(track));
                assertEquals(laterPalette.colors().get(7), firstBackgroundPaint(thumb));
                assertEquals(laterPalette.colors().get(2), firstBorderPaint(thumb));
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }

            assertEquals(initialTrack, firstBackgroundPaint(track));
            assertEquals(initialThumb, firstBackgroundPaint(thumb));
            assertEquals(initialThumbBorder, firstBorderPaint(thumb));
        });
    }

    /// Verifies that the Timeline publishes cached Paint frames instead of invalidating root CSS.
    @Test
    void usesTimelineWithDirectPaintFramesAndNoRootCssTick() throws Exception {
        String source = serviceSource();

        assertTrue(source.contains("Timeline specialThemeTimeline"));
        assertTrue(source.contains("OceanDynamicPalettePublisher specialThemePublisher"));
        assertTrue(source.contains("Duration.millis(OpenPclThemeEngine.RAINBOW_INTERVAL_MILLIS)"));
        assertTrue(source.contains("setCycleCount(Animation.INDEFINITE)"));
        assertTrue(source.contains("OpenPclThemeEngine.advanceRainbowHue(rainbowHue, rainbowStep)"));
        assertTrue(source.contains("OpenPclThemeEngine.calculateTemporary("));
        assertTrue(source.contains("applyNow();"));
        assertTrue(source.contains("private static int rainbowHue;"));
        assertTrue(source.contains("private static int rainbowStep;"));
        assertTrue(source.contains("private static boolean rainbowInitialized;"));

        int timelineStart = source.indexOf("Timeline timeline = new Timeline();");
        int timelineEnd = source.indexOf("timeline.setCycleCount", timelineStart);
        assertTrue(timelineStart >= 0 && timelineEnd > timelineStart);
        String timelineBody = source.substring(timelineStart, timelineEnd);
        assertTrue(timelineBody.contains("publishRainbowFrame(generation, timeline, publisher);"));
        assertFalse(timelineBody.contains("applyNow(generation);"),
                "a rainbow tick must not rewrite the root inline style");

        for (String forbidden : List.of(
                "AnimationTimer", "specialTargetFramesPerSecond", "advanceSpecialHue",
                "SPECIAL_TARGET_FPS", "SPECIAL_HUE_DEGREES_PER_SECOND", "lookupAll(", ".lookup(")) {
            assertFalse(source.contains(forbidden), () -> "legacy animation token remains: " + forbidden);
        }
    }

    /// Verifies periodic lazy-node discovery does not force a whole-tree JavaFX CSS pass.
    @Test
    void periodicDiscoverySkipsForcedCssRecalculation() throws Exception {
        String source = publisherSource();
        assertTrue(source.contains("refreshNodes(nextRoot, true);"));

        int publishStart = source.indexOf("void publish(Parent nextRoot,");
        int publishEnd = source.indexOf("/// Publishes one test frame", publishStart);
        assertTrue(publishStart >= 0 && publishEnd > publishStart);
        String publishBody = source.substring(publishStart, publishEnd);
        assertTrue(publishBody.contains("refreshNodes(nextRoot, false);"));

        int refreshStart = source.indexOf(
                "private void refreshNodes(Parent activeRoot, boolean forceCss)");
        int refreshEnd = source.indexOf("/// Recursively discovers", refreshStart);
        assertTrue(refreshStart >= 0 && refreshEnd > refreshStart);
        String refreshBody = source.substring(refreshStart, refreshEnd);
        assertTrue(refreshBody.contains("if (forceCss)"));
        assertTrue(refreshBody.contains("activeRoot.applyCss();"));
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

    /// Counts CSS metadata reads caused by dynamic-palette scene-graph discovery.
    @NotNullByDefault
    private static final class CssMetadataProbeRegion extends Region {
        /// Number of metadata reads since the last reset.
        private final AtomicInteger metadataReads = new AtomicInteger();

        /// Records one metadata read before returning JavaFX's immutable metadata view.
        @Override
        public @UnmodifiableView List<CssMetaData<? extends Styleable, ?>> getCssMetaData() {
            metadataReads.incrementAndGet();
            return super.getCssMetaData();
        }

        /// Clears the metadata-read counter after initial CSS and publisher capture.
        private void resetMetadataReads() {
            metadataReads.set(0);
        }

        /// Returns the number of metadata reads since the last reset.
        private int metadataReads() {
            return metadataReads.get();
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

    /// Compares every rendered field of two linear-gradient Paints.
    private static void assertLinearGradientEquals(Paint expectedPaint, Paint actualPaint) {
        assertTrue(expectedPaint instanceof LinearGradient, "expected CSS did not resolve a linear gradient");
        assertTrue(actualPaint instanceof LinearGradient, "animated CSS did not retain a linear gradient");
        LinearGradient expected = (LinearGradient) expectedPaint;
        LinearGradient actual = (LinearGradient) actualPaint;
        assertEquals(expected.getStartX(), actual.getStartX());
        assertEquals(expected.getStartY(), actual.getStartY());
        assertEquals(expected.getEndX(), actual.getEndX());
        assertEquals(expected.getEndY(), actual.getEndY());
        assertEquals(expected.isProportional(), actual.isProportional());
        assertEquals(expected.getCycleMethod(), actual.getCycleMethod());
        assertEquals(expected.getStops().size(), actual.getStops().size());
        for (int index = 0; index < expected.getStops().size(); index++) {
            assertEquals(expected.getStops().get(index).getOffset(), actual.getStops().get(index).getOffset());
            assertColorClose(
                    expected.getStops().get(index).getColor(), actual.getStops().get(index).getColor());
        }
    }

    /// Compares the color and geometry of two CSS-resolved drop shadows.
    private static void assertDropShadowEquals(javafx.scene.effect.Effect expectedEffect,
                                               javafx.scene.effect.Effect actualEffect) {
        assertTrue(expectedEffect instanceof DropShadow, "expected CSS did not resolve a drop shadow");
        assertTrue(actualEffect instanceof DropShadow, "animated CSS did not retain a drop shadow");
        DropShadow expected = (DropShadow) expectedEffect;
        DropShadow actual = (DropShadow) actualEffect;
        assertEquals(expected.getBlurType(), actual.getBlurType());
        assertEquals(expected.getRadius(), actual.getRadius());
        assertEquals(expected.getSpread(), actual.getSpread());
        assertEquals(expected.getOffsetX(), actual.getOffsetX());
        assertEquals(expected.getOffsetY(), actual.getOffsetY());
        assertColorClose(expected.getColor(), actual.getColor());
    }

    /// Returns the first background fill used by one test surface.
    private static Paint firstBackgroundPaint(Region region) {
        assertFalse(region.getBackground().getFills().isEmpty(), "test surface has no background fill");
        return region.getBackground().getFills().get(0).getFill();
    }

    /// Returns the top stroke Paint from the first border used by one test surface.
    private static Paint firstBorderPaint(Region region) {
        assertFalse(region.getBorder().getStrokes().isEmpty(), "test surface has no border stroke");
        return region.getBorder().getStrokes().get(0).getTopStroke();
    }

    /// Creates one Region whose first background fill is resolved from the supplied CSS Paint expression.
    private static Region derivedSurface(String paintExpression) {
        Region region = new Region();
        region.setStyle("-fx-background-color: " + paintExpression + ";");
        return region;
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

    /// Reads the dynamic-publisher source used by hot-path implementation assertions.
    private static String publisherSource() throws Exception {
        return Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanDynamicPalettePublisher.java"));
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
