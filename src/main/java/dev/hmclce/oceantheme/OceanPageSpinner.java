package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXSpinner;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Skin;
import javafx.scene.control.SkinBase;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** A JFXSpinner-compatible node backed by the shared Ocean Theme MyLoading view. */
public final class OceanPageSpinner extends JFXSpinner {
    private static final double CARD_MIN_WIDTH = 210.0;
    private static final double CARD_MIN_HEIGHT = 96.0;
    private static final double CARD_PREF_WIDTH = 230.0;
    private static final double CARD_PREF_HEIGHT = 112.0;

    public OceanPageSpinner() {
        getStyleClass().add("ocean-page-spinner");
        // Include the shared host padding in the computed size instead of stretching to fill an overlay.
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
    }

    @Override
    protected Skin<?> createDefaultSkin() {
        return new SkinBase<OceanPageSpinner>(this) {
            {
                OceanLoadingIndicator indicator = new OceanLoadingIndicator();
                Label text = new Label("正在加载，请稍候…");
                text.getStyleClass().add("ocean-loading-text");
                VBox card = new VBox(10.0, indicator, text);
                card.setAlignment(Pos.CENTER);
                card.setPadding(new Insets(14.0, 22.0, 15.0, 22.0));
                card.setMinSize(CARD_MIN_WIDTH, CARD_MIN_HEIGHT);
                card.setPrefSize(CARD_PREF_WIDTH, CARD_PREF_HEIGHT);
                card.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
                card.getStyleClass().add("ocean-loading-card");
                StackPane host = new StackPane(card);
                host.getStyleClass().add("ocean-loading-host");
                getChildren().setAll(host);
            }
        };
    }
}
