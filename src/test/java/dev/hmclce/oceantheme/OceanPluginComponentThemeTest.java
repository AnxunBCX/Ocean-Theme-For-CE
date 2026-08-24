package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanPluginComponentThemeTest {
    @BeforeAll
    static void startToolkit() throws Exception {
        FxTestSupport.startToolkit();
    }

    @Test
    void legacyPluginComponentsUseOceanStyleClassesInsteadOfFixedLightColors() throws Exception {
        OceanComponentFactoryImpl factory = new OceanComponentFactoryImpl();

        assertStyleClass(factory.createCard("Card"), "ocean-api-card");
        assertStyleClass(factory.createPrimaryButton("Primary"), "ocean-api-primary-button");
        assertStyleClass(factory.createSecondaryButton("Secondary"), "ocean-api-secondary-button");
        assertStyleClass(factory.createTextField("Field"), "ocean-api-field");
        assertStyleClass(factory.createTextArea("Area"), "ocean-api-field");
        assertStyleClass(factory.createComboBox("Choice"), "ocean-api-field");
        assertStyleClass(factory.createWarningBox("Warning"), "ocean-api-warning");
        assertStyleClass(factory.createInfoBox("Info"), "ocean-api-info");
        assertStyleClass(factory.createSuccessBox("Success"), "ocean-api-success");

        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanComponentFactoryImpl.java"));
        assertFalse(source.contains("#F5F0EB"));
        assertFalse(source.contains("OCEAN_CARD_BACKGROUND"));
        assertFalse(source.contains("setOnMouseEntered"));
    }

    @Test
    void pluginPageWrapperUsesTheInheritedOceanSurface() throws Exception {
        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanThemeServiceImpl.java"));

        assertTrue(source.contains("getStyleClass().add(\"ocean-api-page\")"));
        assertFalse(source.contains("setStyle(\"-fx-background-color: #F5F0EB;\")"));
    }

    @Test
    void stylesheetDefinesThemeAwareLegacyPluginComponents() throws Exception {
        String css = Files.readString(Path.of("src", "main", "resources", "dev", "hmclce",
                "oceantheme", "ocean-theme.css"));

        assertTrue(css.contains(".ocean-theme-root .ocean-api-page"));
        assertTrue(css.contains(".ocean-theme-root .ocean-api-card"));
        assertTrue(css.contains(".ocean-theme-root .ocean-api-primary-button"));
        assertTrue(css.contains(".ocean-theme-root .ocean-api-secondary-button"));
        assertTrue(css.contains(".ocean-theme-root .ocean-api-message"));
        assertTrue(css.contains("-fx-background-color: -ocean-card"));
        assertTrue(css.contains("-fx-text-fill: -ocean-text"));
    }

    @Test
    void existingPluginComponentsRecomputeWhenTheOceanPaletteChanges() throws Exception {
        FxTestSupport.onFxThread(() -> {
            OceanComponentFactoryImpl factory = new OceanComponentFactoryImpl();
            VBox card = (VBox) factory.createCard("Card");
            Label title = (Label) card.getChildren().get(0);
            VBox message = (VBox) factory.createInfoBox("Info");
            StackPane root = new StackPane(card, message);
            root.getStyleClass().add("ocean-theme-root");
            root.getStylesheets().add(OceanPluginComponentThemeTest.class.getResource(
                    "/dev/hmclce/oceantheme/ocean-theme.css").toExternalForm());
            new Scene(root, 420, 240);

            root.setStyle(palette("#f8fbff", "#203246", "#edf6fc", "#d9ebf8"));
            root.applyCss();
            assertEquals(Color.web("#f8fbff"), fill(card));
            assertEquals(Color.web("#203246"), title.getTextFill());
            assertEquals(Color.web("#edf6fc"), fill(message));

            root.setStyle(palette("#252a31", "#edf3fb", "#1f242b", "#353d47"));
            root.applyCss();
            assertEquals(Color.web("#252a31"), fill(card));
            assertEquals(Color.web("#edf3fb"), title.getTextFill());
            assertEquals(Color.web("#1f242b"), fill(message));
        });
    }

    private static void assertStyleClass(Region region, String styleClass) {
        assertTrue(region.getStyleClass().contains(styleClass),
                () -> region.getClass().getSimpleName() + " should contain " + styleClass);
        assertFalse(region.getStyle().contains("#"),
                () -> region.getClass().getSimpleName() + " should not freeze a color inline");
        Parent parent = region;
        parent.getChildrenUnmodifiable().forEach(child ->
                assertFalse(child.getStyle().contains("#"),
                        () -> child.getClass().getSimpleName() + " should not freeze a color inline"));
    }

    private static Color fill(Region region) {
        BackgroundFill fill = region.getBackground().getFills().get(0);
        return (Color) fill.getFill();
    }

    private static String palette(String card, String text, String color7, String color6) {
        return "-ocean-card: " + card + ";"
                + "-ocean-text: " + text + ";"
                + "-ocean-color-7: " + color7 + ";"
                + "-ocean-color-6: " + color6 + ";"
                + "-ocean-color-5: #90a0b0;"
                + "-ocean-accent-transparent-10: rgba(47, 134, 223, 0.10);"
                + "-fx-accent: #2f86df;";
    }
}
