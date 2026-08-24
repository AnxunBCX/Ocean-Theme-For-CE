package dev.hmclce.oceantheme;

import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import org.jackhuang.hmcl.ui.construct.PageAware;
import org.jetbrains.annotations.NotNullByDefault;

/** Scrollable toolbox content that forwards page lifecycle to interactive cards. */
@NotNullByDefault
final class OceanToolboxPage extends ScrollPane implements PageAware {
    private final OceanCavePane cavePane;

    OceanToolboxPage(Node content, OceanCavePane cavePane) {
        super(content);
        this.cavePane = cavePane;
        getStyleClass().addAll("ocean-shell-scroll", "ocean-tools-scroll");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
    }

    @Override
    public void onPageShown() {
        cavePane.onPageShown();
    }

    @Override
    public void onPageHidden() {
        cavePane.onPageHidden();
    }
}
