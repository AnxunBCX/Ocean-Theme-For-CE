package dev.hmclce.oceantheme;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/** Installs the shared MyLoading control into full-page HMCL SpinnerPanes. */
public final class OceanLoadingSupport {
    private static final String PREFIX = OceanLoadingSupport.class.getName() + ".";
    private static final String ORIGINAL_CHILDREN_KEY = PREFIX + "originalChildren";
    private static final String INDICATOR_KEY = PREFIX + "indicator";

    private OceanLoadingSupport() {
    }

    public static void install(StackPane spinnerPane) {
        if (spinnerPane.getProperties().containsKey(ORIGINAL_CHILDREN_KEY)) {
            return;
        }

        spinnerPane.getProperties().put(ORIGINAL_CHILDREN_KEY, List.copyOf(spinnerPane.getChildren()));
        OceanLoadingIndicator indicator = new OceanLoadingIndicator();
        Label text = new Label("正在加载，请稍候…");
        text.getStyleClass().add("ocean-loading-text");
        VBox card = new VBox(10.0, indicator, text);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(14.0, 22.0, 15.0, 22.0));
        card.setMinSize(210.0, 96.0);
        card.setPrefSize(230.0, 112.0);
        card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        card.getStyleClass().add("ocean-loading-card");
        spinnerPane.getProperties().put(INDICATOR_KEY, indicator);
        spinnerPane.getStyleClass().add("ocean-loading-host");
        spinnerPane.getChildren().setAll(card);
    }

    public static void restore(StackPane spinnerPane) {
        Object indicator = spinnerPane.getProperties().remove(INDICATOR_KEY);
        if (indicator instanceof OceanLoadingIndicator loading) {
            loading.stop();
        }
        Object original = spinnerPane.getProperties().remove(ORIGINAL_CHILDREN_KEY);
        if (original instanceof List<?> list) {
            spinnerPane.getChildren().setAll(list.stream()
                    .filter(Node.class::isInstance)
                    .map(Node.class::cast)
                    .toList());
        }
        spinnerPane.getStyleClass().remove("ocean-loading-host");
    }

    public static void restoreTree(Node node) {
        if (node instanceof StackPane pane && pane.getProperties().containsKey(ORIGINAL_CHILDREN_KEY)) {
            restore(pane);
        }
        if (node instanceof Parent parent) {
            for (Node child : List.copyOf(parent.getChildrenUnmodifiable())) {
                restoreTree(child);
            }
        }
    }
}
