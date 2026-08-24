package dev.hmclce.oceantheme;

import javafx.scene.control.ScrollBar;
import javafx.scene.control.skin.ScrollBarSkin;

/**
 * Keeps JavaFX's complete scrollbar interaction model under Ocean Theme.
 * HMCL CE's floating skin only implements thumb dragging; the standard skin
 * also handles wheel input, track paging and the keyboard accessibility path.
 */
public final class OceanScrollBarSkin extends ScrollBarSkin {
    public OceanScrollBarSkin(ScrollBar scrollBar) {
        super(scrollBar);
    }
}
