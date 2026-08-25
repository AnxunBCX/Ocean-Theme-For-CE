package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.Label;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Skin;
import javafx.scene.control.SkinBase;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanSpecialThemeFrameRateTest {
    @BeforeAll
    static void startToolkit() throws InterruptedException {
        FxTestSupport.startToolkit();
    }

    @Test
    void changesARegionsPaintBetweenFramesWithoutRewritingItsInlineStyle() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Region surface = new Region();
            String inlineStyle = "-fx-border-color: #123456; -fx-border-width: 2px;";
            surface.setStyle(inlineStyle);

            OceanThemeService.applyAnimatedPalette(surface, 0.0, false);
            Background firstFrame = surface.getBackground();

            assertEquals(inlineStyle, surface.getStyle(),
                    "the first animated frame must leave the Region's inline CSS untouched");

            OceanThemeService.applyAnimatedPalette(surface, 30.0, false);
            Background secondFrame = surface.getBackground();

            assertNotEquals(firstFrame, secondFrame,
                    "advancing the hue must produce a visibly different Background on the same Region");
            assertEquals(inlineStyle, surface.getStyle(),
                    "later animated frames must update Paint properties instead of rewriting CSS");
        });
    }

    /// Verifies that flowing colors retain the complete remote palette without invalidating all CSS every pulse.
    @Test
    void refreshesTheCompleteRainbowPaletteOnlyAtTheSurfaceScanCadence() throws Exception {
        assertEquals(60, OceanThemeService.specialTargetFramesPerSecond());

        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanThemeService.java"));
        int animationStart = source.indexOf("new AnimationTimer()");
        int animationEnd = source.indexOf("static void applyAnimatedPalette(Region", animationStart);
        String animation = source.substring(animationStart, animationEnd);
        int refreshStart = animation.indexOf("if (now >= specialNextSurfaceRefreshNanos)");
        int refreshEnd = animation.indexOf("AnimatedPalette palette", refreshStart);
        String periodicRefresh = animation.substring(refreshStart, refreshEnd);

        assertTrue(animation.contains("handle(long now)"));
        assertTrue(animation.contains("applyAnimatedPalette(decorator, palette);"));
        assertTrue(periodicRefresh.contains("applyPaletteStyle(decorator, resourcePalette);"),
                "the low-frequency scan must still publish the complete PayCat-compatible palette");
        assertFalse(animation.substring(refreshEnd).contains("applyPaletteStyle(decorator,"),
                "a normal animation pulse must not invalidate CSS for the complete scene graph");
        assertTrue(source.contains("backgroundProperty().set("));
    }

    @Test
    void advancesRainbowHueByElapsedTimeInsteadOfAssumingEveryFrameArrived() {
        assertEquals(25.0 / 60.0,
                OceanThemeService.advanceSpecialHue(0.0, 1_000_000_000L / 60L), 0.0001);
        assertEquals(25.0,
                OceanThemeService.advanceSpecialHue(0.0, 1_000_000_000L), 0.0001);
        assertEquals(10.0,
                OceanThemeService.advanceSpecialHue(350.0, 800_000_000L), 0.0001);
    }

    @Test
    void animatesLaunchSidebarBodyTextAndIconsWithoutChangingSemanticColors() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            VBox sidebar = new VBox();
            sidebar.getStyleClass().add("ocean-launch-left");
            Label sidebarText = new Label("实例选择");
            SVGPath sidebarIcon = squareIcon();
            sidebar.getChildren().addAll(sidebarText, sidebarIcon);

            Label bodyText = new Label("未找到可用的游戏实例");
            SVGPath bodyIcon = squareIcon();
            StackPane body = new StackPane(bodyText, bodyIcon);
            body.getStyleClass().add("ocean-launch-canvas");

            Label warning = new Label("删除实例");
            warning.setTextFill(Color.web("#ff4c4c"));
            warning.getStyleClass().add("ocean-danger-button");
            body.getChildren().add(warning);

            HBox root = new HBox(sidebar, body);
            new javafx.scene.Scene(root, 800.0, 440.0);

            OceanThemeService.refreshAnimatedTreeForTest(root);
            OceanThemeService.applyAnimatedTreeForTest(0.0, false);
            Snapshot first = snapshot(sidebar, sidebarText, sidebarIcon, bodyText, bodyIcon, warning);

            OceanThemeService.applyAnimatedTreeForTest(90.0, false);
            Snapshot second = snapshot(sidebar, sidebarText, sidebarIcon, bodyText, bodyIcon, warning);
            OceanThemeService.restoreAnimatedTreeForTest();

            assertNotEquals(first.sidebarBackground(), second.sidebarBackground(),
                    "the launch sidebar must participate in every rainbow frame");
            assertNotEquals(first.sidebarText(), second.sidebarText());
            assertNotEquals(first.sidebarIcon(), second.sidebarIcon());
            assertNotEquals(first.bodyText(), second.bodyText());
            assertNotEquals(first.bodyIcon(), second.bodyIcon());
            assertEquals(Color.web("#ff4c4c"), first.warningText());
            assertEquals(Color.web("#ff4c4c"), second.warningText(),
                    "danger semantics must remain red while the decorative palette moves");
            assertTrue(contrast(first.sidebarText(), first.sidebarBackground()) >= 4.5);
            assertTrue(contrast(second.sidebarText(), second.sidebarBackground()) >= 4.5);
        });
    }

    @Test
    void animatesTitleBarTextAndIconsWhileKeepingTrueSemanticColorsProtected() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Label title = new Label("HMCL CE");
            SVGPath icon = squareIcon();
            HBox toolbar = new HBox(title, icon);
            toolbar.getStyleClass().add("jfx-tool-bar");
            new javafx.scene.Scene(toolbar, 320.0, 64.0);

            OceanThemeService.refreshAnimatedTreeForTest(toolbar);
            try {
                OceanThemeService.applyAnimatedTreeForTest(0.0, false);
                Paint firstTitle = title.getTextFill();
                Paint firstIcon = icon.getFill();

                OceanThemeService.applyAnimatedTreeForTest(120.0, false);
                assertNotEquals(firstTitle, title.getTextFill(),
                        "ordinary title-bar text must follow the flowing palette");
                assertNotEquals(firstIcon, icon.getFill(),
                        "ordinary title-bar icons must follow the flowing palette");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    @Test
    void discoversForegroundsCreatedByAControlsSkinBeforeCachingTheTree() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            DeferredLabelControl control = new DeferredLabelControl();
            StackPane root = new StackPane(control);
            new javafx.scene.Scene(root, 320.0, 96.0);

            OceanThemeService.refreshAnimatedTreeForTest(root);
            Label title = (Label) control.lookup(".deferred-title");
            assertTrue(title != null, "the refresh must apply CSS before walking skin-created nodes");
            Paint original = title.getTextFill();

            try {
                OceanThemeService.applyAnimatedTreeForTest(180.0, false);
                assertNotEquals(original, title.getTextFill(),
                        "a skin-created label must join the next flowing-palette frame");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    @Test
    void keepsSidebarAndNormalTextHueTravelVisibleInBothBrightnessModes() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            for (boolean dark : new boolean[]{false, true}) {
                VBox sidebar = new VBox();
                sidebar.getStyleClass().add("ocean-launch-left");
                Label text = new Label("实例选择");
                SVGPath icon = squareIcon();
                sidebar.getChildren().addAll(text, icon);
                new javafx.scene.Scene(sidebar, 280.0, 440.0);

                OceanThemeService.refreshAnimatedTreeForTest(sidebar);
                try {
                    OceanThemeService.applyAnimatedTreeForTest(0.0, dark);
                    Color firstBackground = firstBackgroundColor(sidebar);
                    Color firstText = (Color) text.getTextFill();
                    Color firstIcon = (Color) icon.getFill();

                    OceanThemeService.applyAnimatedTreeForTest(120.0, dark);
                    Color secondBackground = firstBackgroundColor(sidebar);
                    Color secondText = (Color) text.getTextFill();
                    Color secondIcon = (Color) icon.getFill();

                    assertTrue(colorDistance(firstBackground, secondBackground) >= 0.08,
                            "the " + (dark ? "dark" : "light")
                                    + " rainbow sidebar must visibly travel through the hue wheel");
                    assertTrue(colorDistance(firstText, secondText) >= 0.08,
                            "the " + (dark ? "dark" : "light")
                                    + " rainbow text must visibly travel through the hue wheel");
                    assertTrue(colorDistance(firstIcon, secondIcon) >= 0.08);
                    assertTrue(contrast(firstText, firstBackground) >= 4.5);
                    assertTrue(contrast(secondText, secondBackground) >= 4.5);
                } finally {
                    OceanThemeService.restoreAnimatedTreeForTest();
                }
            }
        });
    }

    @Test
    void animatesLazilyCreatedControlSurfacesAndKeepsTheBrandWhite() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Label brand = new Label("HMCL CE");
            brand.getStyleClass().add("ocean-brand-label");
            brand.setTextFill(Color.WHITE);
            ComboBox<String> combo = new ComboBox<>();
            combo.setStyle("-fx-background-color: #fefefe;");
            combo.getItems().addAll("默认", "窗口化");
            combo.getSelectionModel().selectFirst();
            VBox root = new VBox(brand, combo);
            new javafx.scene.Scene(root, 360.0, 120.0);

            OceanThemeService.refreshAnimatedTreeForTest(root);
            try {
                OceanThemeService.applyAnimatedTreeForTest(0.0, false);
                Background firstControl = combo.getBackground();
                Paint firstBrand = brand.getTextFill();

                OceanThemeService.applyAnimatedTreeForTest(120.0, false);
                assertNotEquals(firstControl, combo.getBackground(),
                        "a lazily skinned ComboBox must join the flowing palette");
                assertEquals(Color.WHITE, firstBrand);
                assertEquals(Color.WHITE, brand.getTextFill(),
                        "the HMCL CE product mark remains fixed white");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    @Test
    void preservesWhiteInkOnAnimatedAccentButtons() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            javafx.scene.control.Button primary = new javafx.scene.control.Button("启动游戏");
            primary.getStyleClass().add("jfx-button-raised");
            primary.setTextFill(Color.WHITE);
            StackPane root = new StackPane(primary);
            new javafx.scene.Scene(root, 220.0, 80.0);

            OceanThemeService.refreshAnimatedTreeForTest(root);
            try {
                OceanThemeService.applyAnimatedTreeForTest(0.0, false);
                assertEquals(Color.WHITE, primary.getTextFill(),
                        "animated accent buttons retain white semantic foregrounds");
                OceanThemeService.applyAnimatedTreeForTest(180.0, false);
                assertEquals(Color.WHITE, primary.getTextFill());
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    @Test
    void leavesTransparentWindowShadowRootUntouchedWhileAnimatingItsContent() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Background transparent = new Background(new BackgroundFill(Color.TRANSPARENT, null, null));
            StackPane content = new StackPane();
            content.setBackground(new Background(new BackgroundFill(Color.WHITE, null, null)));
            StackPane decoratorRoot = new StackPane(content);
            decoratorRoot.setBackground(transparent);
            new javafx.scene.Scene(decoratorRoot, 336.0, 196.0);

            OceanThemeService.refreshAnimatedTreeForTest(decoratorRoot);
            try {
                OceanThemeService.applyAnimatedTreeForTest(0.0, false);
                Background firstContentFrame = content.getBackground();
                assertEquals(transparent, decoratorRoot.getBackground(),
                        "the transparent decorator root must preserve HMCL CE's shadow inset");

                OceanThemeService.applyAnimatedTreeForTest(120.0, false);
                assertEquals(transparent, decoratorRoot.getBackground(),
                        "rainbow frames must never turn the transparent shadow inset into a solid border");
                assertNotEquals(firstContentFrame, content.getBackground(),
                        "visible content inside the decorator still participates in the flowing palette");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    @Test
    void leavesDialogOverlayTranslucentWhileAnimatingTheDialogCard() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Color overlayColor = Color.rgb(0, 0, 0, 90.0 / 255.0);
            StackPane card = new StackPane();
            card.getStyleClass().addAll("ocean-dialog-card", "ocean-profile-type-dialog");
            card.setBackground(new Background(new BackgroundFill(Color.WHITE, null, null)));

            StackPane overlay = new StackPane(card);
            overlay.getStyleClass().addAll("jfx-dialog-overlay-pane", "ocean-dialog-overlay");
            overlay.setBackground(new Background(new BackgroundFill(overlayColor, null, null)));
            new javafx.scene.Scene(overlay, 816.0, 506.0);

            OceanThemeService.refreshAnimatedTreeForTest(overlay);
            try {
                OceanThemeService.applyAnimatedTreeForTest(120.0, false);
                assertEquals(overlayColor, firstBackgroundColor(overlay),
                        "the rainbow scan must not replace the translucent modal scrim with an opaque card");
                assertNotEquals(Color.WHITE, firstBackgroundColor(card),
                        "the visible dialog card should still participate in the flowing palette");
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    private static final class DeferredLabelControl extends Control {
        @Override
        protected Skin<?> createDefaultSkin() {
            return new DeferredLabelSkin(this);
        }
    }

    private static final class DeferredLabelSkin extends SkinBase<DeferredLabelControl> {
        private DeferredLabelSkin(DeferredLabelControl control) {
            super(control);
            Label title = new Label("动态页面");
            title.getStyleClass().add("deferred-title");
            getChildren().setAll(title);
        }
    }

    @Test
    void leavesBoundForegroundPaintsOwnedByTheirBinding() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            SimpleObjectProperty<Paint> labelSource = new SimpleObjectProperty<>(Color.web("#314159"));
            Label label = new Label("bound label");
            label.textFillProperty().bind(labelSource);

            SimpleObjectProperty<Paint> textSource = new SimpleObjectProperty<>(Color.web("#265358"));
            Text text = new Text("bound text");
            text.fillProperty().bind(textSource);

            SimpleObjectProperty<Paint> iconSource = new SimpleObjectProperty<>(Color.web("#979323"));
            SVGPath icon = squareIcon();
            icon.fillProperty().bind(iconSource);

            StackPane root = new StackPane(label, text, icon);
            new javafx.scene.Scene(root, 320.0, 180.0);

            OceanThemeService.refreshAnimatedTreeForTest(root);
            try {
                assertDoesNotThrow(() -> OceanThemeService.applyAnimatedTreeForTest(0.0, false));

                labelSource.set(Color.web("#112233"));
                textSource.set(Color.web("#445566"));
                iconSource.set(Color.web("#778899"));
                assertDoesNotThrow(() -> OceanThemeService.applyAnimatedTreeForTest(120.0, false));

                assertTrue(label.textFillProperty().isBound());
                assertTrue(text.fillProperty().isBound());
                assertTrue(icon.fillProperty().isBound());
                assertEquals(labelSource.get(), label.getTextFill());
                assertEquals(textSource.get(), text.getFill());
                assertEquals(iconSource.get(), icon.getFill());
            } finally {
                label.textFillProperty().unbind();
                text.fillProperty().unbind();
                icon.fillProperty().unbind();
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    @Test
    void preservesSuccessInfoAndReleaseChannelSemanticPaintsAcrossFrames() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            SemanticForeground success = semanticForeground("#1b7f3a", "hint", "success");
            SemanticForeground info = semanticForeground("#1769aa", "hint", "info");
            SemanticForeground alpha = semanticForeground("#8e24aa", "addon-channel-icon", "alpha");
            SemanticForeground beta = semanticForeground("#ef6c00", "addon-channel-icon", "beta");
            SemanticForeground release = semanticForeground("#2e7d32", "addon-channel-icon", "release");
            SemanticForeground apiSuccess = semanticForeground("#0b8043", "ocean-api-success");
            SemanticForeground apiInfo = semanticForeground("#1565c0", "ocean-api-info");

            VBox root = new VBox(success.container(), info.container(), alpha.container(), beta.container(),
                    release.container(), apiSuccess.container(), apiInfo.container());
            new javafx.scene.Scene(root, 640.0, 480.0);

            OceanThemeService.refreshAnimatedTreeForTest(root);
            try {
                OceanThemeService.applyAnimatedTreeForTest(0.0, false);
                assertSemanticPaintsUnchanged(success, info, alpha, beta, release, apiSuccess, apiInfo);

                OceanThemeService.applyAnimatedTreeForTest(180.0, false);
                assertSemanticPaintsUnchanged(success, info, alpha, beta, release, apiSuccess, apiInfo);
            } finally {
                OceanThemeService.restoreAnimatedTreeForTest();
            }
        });
    }

    private static SVGPath squareIcon() {
        SVGPath icon = new SVGPath();
        icon.setContent("M0 0 L8 0 L8 8 L0 8 Z");
        icon.setFill(Color.web("#234567"));
        icon.getStyleClass().add("svg");
        return icon;
    }

    private static SemanticForeground semanticForeground(String colorValue, String... styleClasses) {
        Color color = Color.web(colorValue);
        Label label = new Label("semantic label");
        label.setTextFill(color);
        Text text = new Text("semantic text");
        text.setFill(color);
        SVGPath icon = squareIcon();
        icon.setFill(color);
        VBox container = new VBox(label, text, icon);
        container.getStyleClass().addAll(styleClasses);
        return new SemanticForeground(container, label, text, icon, color);
    }

    private static void assertSemanticPaintsUnchanged(SemanticForeground... foregrounds) {
        for (SemanticForeground foreground : foregrounds) {
            assertEquals(foreground.original(), foreground.label().getTextFill());
            assertEquals(foreground.original(), foreground.text().getFill());
            assertEquals(foreground.original(), foreground.icon().getFill());
        }
    }

    private static Snapshot snapshot(Region sidebar, Label sidebarText, SVGPath sidebarIcon,
                                     Label bodyText, SVGPath bodyIcon, Label warning) {
        Paint paint = sidebar.getBackground().getFills().get(0).getFill();
        assertTrue(paint instanceof Color, "sidebar animation uses a contrast-testable solid color");
        return new Snapshot((Color) paint, (Color) sidebarText.getTextFill(),
                (Color) sidebarIcon.getFill(), (Color) bodyText.getTextFill(),
                (Color) bodyIcon.getFill(), (Color) warning.getTextFill());
    }

    private static double contrast(Color first, Color second) {
        double lighter = Math.max(luminance(first), luminance(second));
        double darker = Math.min(luminance(first), luminance(second));
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static Color firstBackgroundColor(Region region) {
        Paint paint = region.getBackground().getFills().get(0).getFill();
        assertTrue(paint instanceof Color, "sidebar animation must use a solid color");
        return (Color) paint;
    }

    private static double colorDistance(Color first, Color second) {
        double red = first.getRed() - second.getRed();
        double green = first.getGreen() - second.getGreen();
        double blue = first.getBlue() - second.getBlue();
        return Math.sqrt(red * red + green * green + blue * blue);
    }

    private static double luminance(Color color) {
        return 0.2126 * channel(color.getRed())
                + 0.7152 * channel(color.getGreen())
                + 0.0722 * channel(color.getBlue());
    }

    private static double channel(double value) {
        return value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4);
    }

    private record Snapshot(Color sidebarBackground, Color sidebarText, Color sidebarIcon,
                            Color bodyText, Color bodyIcon, Color warningText) {
    }

    private record SemanticForeground(VBox container, Label label, Text text, SVGPath icon, Color original) {
    }
}
