package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.control.RadioButton;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanPersonalizationThemeSelectorTest {
    @BeforeAll
    static void startToolkit() throws InterruptedException {
        FxTestSupport.startToolkit();
    }

    @Test
    void hidesTheHiddenThemeCaptionWithoutRemovingItsSelectableThemes() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Node selector = createThemeSelector();
            List<Node> nodes = descendants(selector);

            assertFalse(nodes.stream()
                            .filter(Labeled.class::isInstance)
                            .map(Labeled.class::cast)
                            .anyMatch(label -> "隐藏主题".equals(label.getText())),
                    "the personalization page must not expose a hidden-theme caption");

            List<RadioButton> choices = nodes.stream()
                    .filter(RadioButton.class::isInstance)
                    .map(RadioButton.class::cast)
                    .toList();
            assertEquals(15, choices.size(), "removing the caption must not remove theme choices");

            Set<Integer> themeIds = choices.stream()
                    .map(RadioButton::getUserData)
                    .map(Integer.class::cast)
                    .collect(Collectors.toSet());
            assertTrue(themeIds.containsAll(Set.of(5, 12, 13)),
                    "the existing hidden themes must remain available in the selector");
            choices.forEach(choice -> assertNotNull(choice.getOnAction(),
                    "every retained theme must remain selectable: " + choice.getText()));
        });
    }

    private static Node createThemeSelector() {
        try {
            Method method = OceanShellPages.class.getDeclaredMethod("createCrkThemeSelector");
            method.setAccessible(true);
            return (Node) method.invoke(null);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("could not construct the personalization theme selector", exception);
        }
    }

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
