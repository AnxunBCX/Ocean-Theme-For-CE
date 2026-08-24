package dev.hmclce.oceantheme;

import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import org.jackhuang.hmcl.ui.construct.PageAware;
import org.jetbrains.annotations.Nullable;

/**
 * Animated shell content host that preserves HMCL's {@link PageAware}
 * contract for embedded native pages.
 */
final class OceanContentHost extends StackPane implements PageAware {
    private @Nullable Node content;
    private @Nullable PageAware activePage;
    private boolean shown;

    void setContent(Node next) {
        if (content == next) {
            OceanAnimations.swapContent(this, next);
            return;
        }

        if (shown && activePage != null) {
            activePage.onPageHidden();
        }

        content = next;
        activePage = next instanceof PageAware pageAware ? pageAware : null;
        OceanAnimations.swapContent(this, next);

        if (isPageVisible() && activePage != null) {
            shown = true;
            activePage.onPageShown();
        }
    }

    private boolean isPageVisible() {
        if (shown) {
            return true;
        }
        for (Node node = this; node != null; node = node.getParent()) {
            if (!node.isVisible()) {
                return false;
            }
        }
        return getScene() != null;
    }

    @Override
    public void onPageShown() {
        if (shown) {
            return;
        }
        shown = true;
        if (activePage != null) {
            activePage.onPageShown();
        }
    }

    @Override
    public void onPageHidden() {
        if (!shown) {
            return;
        }
        if (activePage != null) {
            activePage.onPageHidden();
        }
        shown = false;
    }
}
