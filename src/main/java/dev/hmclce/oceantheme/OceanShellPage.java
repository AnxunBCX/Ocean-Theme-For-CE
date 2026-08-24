/*
 * Decompiled with CFR 0.152.
 */
package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.OceanSection;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.ui.decorator.DecoratorPage;
import org.jackhuang.hmcl.ui.construct.PageAware;
import org.jetbrains.annotations.NotNullByDefault;

@NotNullByDefault
public final class OceanShellPage
extends BorderPane
implements DecoratorPage, PageAware {
    private final OceanSection section;
    private final ReadOnlyObjectWrapper<DecoratorPage.State> state;

    public OceanShellPage(OceanSection section, Node left, Node right, double leftWidth) {
        this.section = section;
        this.state = new ReadOnlyObjectWrapper<DecoratorPage.State>(new DecoratorPage.State(section.displayName(), null, false, false, true));
        this.getProperties().put("dev.hmclce.oceantheme.section", (Object)section);
        this.getStyleClass().addAll((String[])new String[]{"ocean-shell-page", "ocean-shell-" + section.name().toLowerCase()});
        if (left instanceof Region) {
            Region region = (Region)left;
            region.setMinWidth(0.0);
            region.setPrefWidth(leftWidth);
            region.setMaxWidth(Double.MAX_VALUE);
        }
        // Only the settings/download/tools list sidebars should scroll.  The
        // launcher uses a BorderPane with the same marker class; wrapping it
        // would break its top/center/bottom sizing and account-card layout.
        if (left instanceof VBox && left.getStyleClass().contains("ocean-shell-sidebar")) {
            ScrollPane sidebarScroll = new ScrollPane(left);
            sidebarScroll.getStyleClass().add("ocean-shell-sidebar-scroll");
            sidebarScroll.setFitToWidth(true);
            // A short navigation list must still paint the whole rail.  This
            // also gives the flowing palette one continuous sidebar surface.
            sidebarScroll.setFitToHeight(true);
            sidebarScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            sidebarScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
            sidebarScroll.setMinWidth(0.0);
            sidebarScroll.setPrefWidth(leftWidth);
            sidebarScroll.setMaxWidth(Double.MAX_VALUE);
            this.setLeft(sidebarScroll);
        } else {
            this.setLeft(left);
        }
        this.setCenter(right);
    }

    public OceanSection getSection() {
        return this.section;
    }

    @Override
    public ReadOnlyObjectProperty<DecoratorPage.State> stateProperty() {
        return this.state.getReadOnlyProperty();
    }

    @Override
    public void onPageShown() {
        if (getCenter() instanceof PageAware pageAware) {
            pageAware.onPageShown();
        }
    }

    @Override
    public void onPageHidden() {
        if (getCenter() instanceof PageAware pageAware) {
            pageAware.onPageHidden();
        }
    }
}
