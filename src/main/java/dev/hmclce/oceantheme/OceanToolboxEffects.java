package dev.hmclce.oceantheme;

import javafx.application.Platform;
import org.jetbrains.annotations.NotNullByDefault;

/** Shared lifecycle for toolbox effects that can outlive a page node. */
@NotNullByDefault
final class OceanToolboxEffects {
    private static final OceanDontClickController DONT_CLICK = new OceanDontClickController();

    private OceanToolboxEffects() {
    }

    static OceanDontClickController dontClick() {
        return DONT_CLICK;
    }

    static void stopAll() {
        Runnable stop = DONT_CLICK::stop;
        try {
            if (Platform.isFxApplicationThread()) {
                stop.run();
            } else {
                Platform.runLater(stop);
            }
        } catch (IllegalStateException ignored) {
            // JavaFX is not running, so no active visual effect can remain.
        }
    }
}
