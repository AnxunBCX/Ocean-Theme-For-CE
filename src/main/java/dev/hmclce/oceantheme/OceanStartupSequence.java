package dev.hmclce.oceantheme;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.animation.AnimationUtils;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import static org.jackhuang.hmcl.util.logging.Logger.LOG;

/** Coordinates the startup logo and the first visible Ocean Theme window frame. */
@NotNullByDefault
public final class OceanStartupSequence {
    /** Keeps the startup logo on screen while the launcher is prepared off-screen. */
    static final Duration FIRST_PAINT_DELAY = Duration.seconds(3.0);
    /** The three-second logo-only phase already provides the hold before dismissal. */
    static final Duration DISPLAY_DURATION = Duration.ZERO;
    private static final String STARTUP_LOGO_PROPERTY = "hmcl.startupLogo";

    private static boolean logoSequenceRunning;

    @Nullable
    private static Stage pendingPrimaryStage;

    private OceanStartupSequence() {
    }

    public static Duration firstPaintDelay(Duration original) {
        if (!isActive()) {
            return original;
        }

        // StartupLogo only constructs this delay after its Stage was shown.
        // This is therefore the reliable signal that a later primary-stage
        // show must be deferred until the logo closes.
        if (!logoSequenceRunning) {
            LOG.info("[Ocean Theme] startup logo sequence armed; hold=3000ms");
            logoSequenceRunning = true;
        }
        return FIRST_PAINT_DELAY;
    }

    public static Duration displayDuration(Duration original) {
        return isActive() ? DISPLAY_DURATION : original;
    }

    /**
     * Suppresses the host's initial scale transition while the logo owns the
     * first reveal. The primary Stage is mapped in its settled state instead.
     */
    public static boolean playHostWindowAnimation() {
        if (logoSequenceRunning) {
            return false;
        }
        return AnimationUtils.playWindowAnimation();
    }

    /** Defers the host's first native window mapping while the logo is visible. */
    public static void showPrimaryStage(Stage stage) {
        if (logoSequenceRunning) {
            if (pendingPrimaryStage == null) {
                LOG.info("[Ocean Theme] primary Stage deferred until startup logo closes");
            }
            pendingPrimaryStage = stage;
        } else {
            stage.show();
        }
    }

    /** Maps the settled home page only after the logo window has closed. */
    public static void revealPrimaryStage() {
        logoSequenceRunning = false;
        Stage stage = pendingPrimaryStage;
        pendingPrimaryStage = null;
        if (stage == null) {
            return;
        }

        // Let the transparent logo Stage finish closing before the primary
        // Stage is mapped. This avoids compositor-specific transparent-window
        // repaint behavior and guarantees the two native windows never overlap.
        Platform.runLater(() -> {
            stage.setOpacity(1.0);
            Node root = stage.getScene() == null
                    ? null
                    : stage.getScene().getRoot();
            settleWindowRoot(root);
            if (!stage.isShowing()) {
                stage.show();
            }
            LOG.info("[Ocean Theme] primary Stage revealed after startup logo closed");
        });
    }

    private static void settleWindowRoot(@Nullable Node root) {
        if (root == null) {
            return;
        }

        root.setOpacity(1.0);
        root.setScaleX(1.0);
        root.setScaleY(1.0);
        root.setScaleZ(1.0);
    }

    private static boolean isActive() {
        return OceanThemeInstaller.isOceanMode()
                && Boolean.getBoolean(STARTUP_LOGO_PROPERTY);
    }
}
