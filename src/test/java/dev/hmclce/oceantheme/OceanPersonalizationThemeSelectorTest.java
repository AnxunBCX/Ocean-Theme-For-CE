package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Labeled;
import javafx.scene.control.RadioButton;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Verifies the complete OpenPCL theme selector and its selection-dependent controls.
@NotNullByDefault
final class OceanPersonalizationThemeSelectorTest {
    /// Exact persistent identifiers exposed by the ordinary selector.
    private static final @Unmodifiable Set<Integer> EXPECTED_THEME_IDS =
            Set.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 42);

    /// Isolated persisted theme state for selection tests.
    @TempDir
    Path dataDirectory;

    /// Starts the JavaFX toolkit once before constructing selector controls.
    @BeforeAll
    static void startToolkit() throws InterruptedException {
        FxTestSupport.startToolkit();
    }

    /// Verifies all OpenPCL choices remain actionable without exposing a hidden-theme caption.
    @Test
    void presentsEveryOpenPclThemeInAnExactFourByFourGrid() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Node selector = createThemeSelector();
            List<Node> nodes = descendants(selector);

            assertFalse(nodes.stream()
                            .filter(Labeled.class::isInstance)
                            .map(Labeled.class::cast)
                            .anyMatch(label -> "隐藏主题".equals(label.getText())),
                    "the personalization page must not expose a hidden-theme caption");

            @Unmodifiable List<RadioButton> choices = nodes.stream()
                    .filter(RadioButton.class::isInstance)
                    .map(RadioButton.class::cast)
                    .toList();
            assertEquals(16, choices.size());

            @Unmodifiable Set<Integer> themeIds = choices.stream()
                    .map(RadioButton::getUserData)
                    .map(Integer.class::cast)
                    .collect(Collectors.toUnmodifiableSet());
            assertEquals(EXPECTED_THEME_IDS, themeIds);
            assertEquals("星空蓝", radioById(choices, 42).getText());
            choices.forEach(choice -> assertNotNull(choice.getOnAction(),
                    "every theme must remain selectable: " + choice.getText()));

            GridPane grid = nodes.stream()
                    .filter(GridPane.class::isInstance)
                    .map(GridPane.class::cast)
                    .filter(candidate -> candidate.getStyleClass().contains("ocean-crk-theme-grid"))
                    .findFirst()
                    .orElseThrow();
            assertEquals(4, grid.getColumnConstraints().size());
            assertEquals(4, grid.getRowConstraints().size());

            int @Unmodifiable [] @Unmodifiable [] expectedRows = {
                    {0, 1, 2, 3},
                    {4, 5, 12, 6},
                    {7, 13, 8, 9},
                    {10, 11, 42, 14}
            };
            for (int row = 0; row < expectedRows.length; row++) {
                for (int column = 0; column < expectedRows[row].length; column++) {
                    RadioButton choice = radioById(choices, expectedRows[row][column]);
                    assertEquals(row, GridPane.getRowIndex(choice));
                    assertEquals(column, GridPane.getColumnIndex(choice));
                }
            }
        });
    }

    /// Verifies persisted theme 42 is selected directly rather than clamped to custom theme 14.
    @Test
    void selectsPersistedOpenPclThemeFortyTwo() throws InterruptedException {
        OceanThemeService.initialize(dataDirectory);
        OceanThemeService.applyTheme(42);

        FxTestSupport.onFxThread(() -> {
            @Unmodifiable List<RadioButton> choices = descendants(createThemeSelector()).stream()
                    .filter(RadioButton.class::isInstance)
                    .map(RadioButton.class::cast)
                    .toList();

            assertTrue(radioById(choices, 42).isSelected());
            assertFalse(radioById(choices, 14).isSelected());
        });
    }

    /// Verifies selecting custom theme 14 still reveals its dedicated slider panel.
    @Test
    void customThemeStillRevealsItsControlPanel() throws InterruptedException {
        OceanThemeService.initialize(dataDirectory);
        OceanThemeService.applyTheme(14);

        FxTestSupport.onFxThread(() -> {
            Node selector = createThemeSelector();
            Node customPanel = descendants(selector).stream()
                    .filter(node -> node.getStyleClass().contains("ocean-crk-custom-panel"))
                    .findFirst()
                    .orElseThrow();

            assertTrue(customPanel.isVisible());
            assertTrue(customPanel.isManaged());
        });
    }

    /// Verifies the styled fourth selector row stays inside its grid and above the custom controls.
    @Test
    void fourthThemeRowDoesNotOverlapTheCustomPanel() throws InterruptedException {
        OceanThemeService.initialize(dataDirectory);
        OceanThemeService.applyTheme(14);

        FxTestSupport.onFxThread(() -> {
            Node selector = createThemeSelector();
            StackPane root = new StackPane(selector);
            root.getStyleClass().add("ocean-theme-root");
            root.getStylesheets().add(Objects.requireNonNull(
                    OceanPersonalizationThemeSelectorTest.class.getResource(
                            "/dev/hmclce/oceantheme/ocean-theme.css")).toExternalForm());
            new Scene(root, 720, 300);
            root.applyCss();
            selector.autosize();
            root.autosize();
            root.layout();

            @Unmodifiable List<Node> nodes = descendants(selector).stream().toList();
            GridPane grid = nodes.stream()
                    .filter(GridPane.class::isInstance)
                    .map(GridPane.class::cast)
                    .filter(candidate -> candidate.getStyleClass().contains("ocean-crk-theme-grid"))
                    .findFirst()
                    .orElseThrow();
            Node customPanel = nodes.stream()
                    .filter(node -> node.getStyleClass().contains("ocean-crk-custom-panel"))
                    .findFirst()
                    .orElseThrow();
            @Unmodifiable List<RadioButton> fourthRow = nodes.stream()
                    .filter(RadioButton.class::isInstance)
                    .map(RadioButton.class::cast)
                    .filter(button -> Integer.valueOf(3).equals(GridPane.getRowIndex(button)))
                    .toList();

            assertEquals(4, fourthRow.size());
            Bounds gridBounds = Objects.requireNonNull(grid.localToScene(grid.getLayoutBounds()));
            Bounds customBounds = Objects.requireNonNull(
                    customPanel.localToScene(customPanel.getBoundsInLocal()));
            for (RadioButton button : fourthRow) {
                Bounds buttonBounds = Objects.requireNonNull(button.localToScene(button.getBoundsInLocal()));
                assertTrue(gridBounds.contains(buttonBounds),
                        () -> button.getText() + " exceeds grid " + gridBounds + " with " + buttonBounds);
                assertTrue(buttonBounds.getMaxY() <= customBounds.getMinY(),
                        () -> button.getText() + " overlaps custom panel: " + buttonBounds + " vs " + customBounds);
            }
        });
    }

    /// Constructs the private production selector through its page factory entry point.
    private static Node createThemeSelector() {
        try {
            Method method = OceanShellPages.class.getDeclaredMethod("createCrkThemeSelector");
            method.setAccessible(true);
            return assertInstanceOf(Node.class, method.invoke(null));
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not construct the personalization theme selector", exception);
        }
    }

    /// Returns the radio button carrying one required persistent theme identifier.
    private static RadioButton radioById(List<RadioButton> choices, int themeId) {
        return choices.stream()
                .filter(choice -> Integer.valueOf(themeId).equals(choice.getUserData()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing theme " + themeId));
    }

    /// Flattens a JavaFX subtree into document order for structural assertions.
    private static List<Node> descendants(Node root) {
        List<Node> nodes = new ArrayList<>();
        nodes.add(root);
        if (root instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                nodes.addAll(descendants(child));
            }
        }
        return nodes;
    }
}
