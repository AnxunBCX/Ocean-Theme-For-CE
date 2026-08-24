package dev.hmclce.oceantheme;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.PauseTransition;
import javafx.animation.Transition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Affine;
import javafx.scene.transform.Rotate;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * JavaFX port of PCL Nex's {@code MyLoading} pickaxe animation.
 *
 * <p>The drawing and timing deliberately keep the original 60 x 47 coordinate system. The
 * animation starts with the pickaxe at 55 degrees, waits for 250 ms, strikes to -20 degrees in
 * 350 ms, then combines the original +50 degree Fluent and +25 degree Elastic motions over the
 * same 900 ms recovery period. The two fragments are emitted exactly when the strike lands.</p>
 */
public final class OceanLoadingIndicator extends Pane {
    public static final double INDICATOR_WIDTH = 60.0;
    public static final double INDICATOR_HEIGHT = 47.0;

    private static final double REST_ANGLE = 55.0;
    private static final double IMPACT_ANGLE = -20.0;
    private static final double PICKAXE_SIZE = 35.0;
    private static final String ACCENT_FILL = "-fx-fill: -fx-accent;";
    private static final String PICKAXE_STYLE = "-fx-fill: transparent; -fx-stroke: -fx-accent;";
    private static final String PICKAXE_DATA =
            "M 963.6 858.2 410.816 305.504 C 508.116 213.304 609.204 196.8 "
                    + "711.104 128.6 837.11367 49.573762 879.34045 50.334062 751.5 49.5 "
                    + "611.3 52 471.8 96.2 353.3 182.4 309.8 155.7 252.1 161.2 "
                    + "214.5 198.9 176.9 236.6 171.3 294.2 198 337.7 111.8 456.3 "
                    + "67.6 595.8 65.1 735.9 63.315254 883.82034 65.077966 837.29308 "
                    + "144.2 695.488 212.4 593.588 228.888 492.4 321.088 395.2 "
                    + "L 873.9 948 c 0.60001 0.59999 1.6 0.6 2.2 0 l 87.5 -87.5 "
                    + "c 0.6 -0.7 0.6 -1.6 0 -2.3 z";
    private static final String FRAGMENT_DATA = "M0,0 L2,0 L1,4";

    private static final Interpolator IN_BACK_WEAK = new FormulaInterpolator() {
        @Override
        protected double curveFormula(double value) {
            double t = clamp(value);
            // AniEaseInBack(Weak): p = 3 - Weak(2) * 0.5 = 2.
            return t * t * Math.cos(1.5 * Math.PI * (1.0 - t));
        }
    };
    private static final Interpolator OUT_FLUENT = new FormulaInterpolator() {
        @Override
        protected double curveFormula(double value) {
            double t = clamp(value);
            return 1.0 - Math.pow(1.0 - t, 3.0);
        }
    };
    private static final Interpolator OUT_ELASTIC_WEAK = new FormulaInterpolator() {
        @Override
        protected double curveFormula(double value) {
            // AniEaseOutElastic(Weak): p = Weak(2) + 4 = 6.
            double remaining = 1.0 - clamp(value);
            return 1.0 - Math.pow(remaining, 1.25)
                    * Math.cos(2.5 * Math.PI * Math.pow(1.0 - remaining, 1.5));
        }
    };

    private final Rotate pickaxeRotation = new Rotate(REST_ANGLE, 30.0, 30.0);
    private final Pane leftFragment = createFragment(7.0, -45.0);
    private final Pane rightFragment = createFragment(14.0, 45.0);
    private final ChangeListener<Scene> sceneListener =
            (observable, oldScene, newScene) -> attachScene(newScene);
    private final ChangeListener<Window> windowListener =
            (observable, oldWindow, newWindow) -> attachWindow(newWindow);
    private final ChangeListener<Boolean> stateListener =
            (observable, oldValue, newValue) -> updatePlayback();
    private final ChangeListener<Parent> parentListener =
            (observable, oldParent, newParent) -> rebuildAncestorListeners();
    private final ChangeListener<Boolean> ancestorVisibilityListener =
            (observable, oldValue, newValue) -> updatePlayback();
    private final ChangeListener<Parent> ancestorParentListener =
            (observable, oldParent, newParent) -> rebuildAncestorListeners();
    private final List<Node> observedAncestors = new ArrayList<>();

    private Scene observedScene;
    private Window observedWindow;
    private Animation activePhase;
    private boolean runRequested = true;

    public OceanLoadingIndicator() {
        setManaged(true);
        setMouseTransparent(true);
        setMinSize(INDICATOR_WIDTH, INDICATOR_HEIGHT);
        setPrefSize(INDICATOR_WIDTH, INDICATOR_HEIGHT);
        setMaxSize(INDICATOR_WIDTH, INDICATOR_HEIGHT);

        Pane pickaxe = createPickaxe();
        Rectangle ground = new Rectangle(25.0, 2.0);
        ground.setManaged(false);
        ground.setLayoutX(0.0);
        ground.setLayoutY(45.0);
        ground.setFill(Color.TRANSPARENT);
        ground.setStyle(ACCENT_FILL);

        getChildren().setAll(pickaxe, leftFragment, rightFragment, ground);
        resetVisualState();

        sceneProperty().addListener(sceneListener);
        visibleProperty().addListener(stateListener);
        parentProperty().addListener(parentListener);
        rebuildAncestorListeners();
        attachScene(getScene());
    }

    /** Requests animation playback whenever this node is attached and visible. */
    public void start() {
        runOnFxThread(() -> {
            runRequested = true;
            updatePlayback();
        });
    }

    /** Stops the current phase immediately and restores the non-animated resting frame. */
    public void stop() {
        runOnFxThread(() -> {
            runRequested = false;
            stopAndReset();
        });
    }

    public boolean isRunning() {
        return activePhase != null && activePhase.getStatus() == Animation.Status.RUNNING;
    }

    private Pane createPickaxe() {
        SVGPath shape = new SVGPath();
        shape.setContent(PICKAXE_DATA);

        // WPF's Path Height includes its two-pixel stroke. Fit the geometry into 33 x 33 and
        // compensate the source-coordinate stroke width so the final rendered size stays 35 px.
        Bounds source = shape.getBoundsInLocal();
        double innerSize = PICKAXE_SIZE - 2.0;
        double scale = Math.min(innerSize / source.getWidth(), innerSize / source.getHeight());
        double offsetX = 1.0 + (innerSize - source.getWidth() * scale) / 2.0
                - source.getMinX() * scale;
        double offsetY = 1.0 + (innerSize - source.getHeight() * scale) / 2.0
                - source.getMinY() * scale;
        shape.getTransforms().setAll(new Affine(scale, 0.0, offsetX, 0.0, scale, offsetY));
        shape.setFill(Color.TRANSPARENT);
        shape.setStrokeWidth(2.0 / scale);
        shape.setStyle(PICKAXE_STYLE);
        shape.setManaged(false);

        Pane box = new Pane(shape);
        box.setManaged(false);
        box.resize(PICKAXE_SIZE, PICKAXE_SIZE);
        box.setMinSize(PICKAXE_SIZE, PICKAXE_SIZE);
        box.setPrefSize(PICKAXE_SIZE, PICKAXE_SIZE);
        box.setMaxSize(PICKAXE_SIZE, PICKAXE_SIZE);
        box.setLayoutX(10.0);
        box.setLayoutY(6.0);
        box.getTransforms().setAll(pickaxeRotation);
        return box;
    }

    private static Pane createFragment(double x, double angle) {
        SVGPath shape = new SVGPath();
        shape.setContent(FRAGMENT_DATA);
        shape.setFill(Color.TRANSPARENT);
        shape.setStyle(ACCENT_FILL);
        shape.setManaged(false);
        // Stretch=Uniform into the original 3 x 5 Path bounds.
        shape.getTransforms().setAll(new Affine(1.25, 0.0, 0.25, 0.0, 1.25, 0.0));

        Pane box = new Pane(shape);
        box.setManaged(false);
        box.resize(3.0, 5.0);
        box.setMinSize(3.0, 5.0);
        box.setPrefSize(3.0, 5.0);
        box.setMaxSize(3.0, 5.0);
        box.setLayoutX(x);
        box.setLayoutY(41.0);
        box.getTransforms().setAll(new Rotate(angle, 1.5, 2.5));
        return box;
    }

    private void attachScene(Scene scene) {
        if (observedScene == scene) {
            attachWindow(scene == null ? null : scene.getWindow());
            updatePlayback();
            return;
        }
        if (observedScene != null) {
            observedScene.windowProperty().removeListener(windowListener);
        }
        observedScene = scene;
        if (observedScene != null) {
            observedScene.windowProperty().addListener(windowListener);
        }
        attachWindow(observedScene == null ? null : observedScene.getWindow());
    }

    private void attachWindow(Window window) {
        if (observedWindow == window) {
            updatePlayback();
            return;
        }
        if (observedWindow != null) {
            observedWindow.showingProperty().removeListener(stateListener);
        }
        observedWindow = window;
        if (observedWindow != null) {
            observedWindow.showingProperty().addListener(stateListener);
        }
        updatePlayback();
    }

    private void rebuildAncestorListeners() {
        for (Node ancestor : observedAncestors) {
            ancestor.visibleProperty().removeListener(ancestorVisibilityListener);
            ancestor.parentProperty().removeListener(ancestorParentListener);
        }
        observedAncestors.clear();
        for (Parent ancestor = getParent(); ancestor != null; ancestor = ancestor.getParent()) {
            observedAncestors.add(ancestor);
            ancestor.visibleProperty().addListener(ancestorVisibilityListener);
            ancestor.parentProperty().addListener(ancestorParentListener);
        }
        updatePlayback();
    }

    private boolean shouldAnimate() {
        if (!runRequested || getScene() == null || observedWindow == null || !observedWindow.isShowing()
                || !OceanMotion.isEnabled()) {
            return false;
        }
        for (Node node = this; node != null; node = node.getParent()) {
            if (!node.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private void updatePlayback() {
        if (shouldAnimate()) {
            if (activePhase == null) {
                beginCycle();
            }
        } else {
            stopAndReset();
        }
    }

    private void beginCycle() {
        if (!shouldAnimate() || activePhase != null) {
            return;
        }
        resetVisualState();

        PauseTransition wait = new PauseTransition(Duration.millis(250.0));
        wait.setOnFinished(event -> {
            if (!shouldAnimate()) {
                activePhase = null;
                resetVisualState();
                return;
            }
            Transition strike = new StrikeTransition();
            activePhase = strike;
            strike.setOnFinished(strikeEvent -> beginRecovery());
            strike.play();
        });
        activePhase = wait;
        wait.play();
    }

    private void beginRecovery() {
        if (!shouldAnimate()) {
            activePhase = null;
            resetVisualState();
            return;
        }

        // The original AaCode is released by the same "after" barrier as both recovery rotations.
        // Therefore fragments appear at impact, not after the 900 ms rebound.
        leftFragment.setOpacity(1.0);
        leftFragment.setTranslateX(0.0);
        leftFragment.setTranslateY(0.0);
        rightFragment.setOpacity(1.0);
        rightFragment.setTranslateX(0.0);
        rightFragment.setTranslateY(0.0);

        RecoveryTransition recovery = new RecoveryTransition();
        activePhase = recovery;
        recovery.setOnFinished(event -> {
            activePhase = null;
            if (shouldAnimate()) {
                beginCycle();
            } else {
                resetVisualState();
            }
        });
        recovery.play();
    }

    private void stopAndReset() {
        Animation phase = activePhase;
        activePhase = null;
        if (phase != null) {
            phase.setOnFinished(null);
            phase.stop();
        }
        resetVisualState();
    }

    private void resetVisualState() {
        pickaxeRotation.setAngle(REST_ANGLE);
        resetFragment(leftFragment);
        resetFragment(rightFragment);
    }

    private static void resetFragment(Pane fragment) {
        fragment.setOpacity(0.0);
        fragment.setTranslateX(0.0);
        fragment.setTranslateY(0.0);
    }

    private static void runOnFxThread(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private final class StrikeTransition extends Transition {
        private StrikeTransition() {
            setCycleDuration(Duration.millis(350.0));
            setInterpolator(Interpolator.LINEAR);
        }

        @Override
        protected void interpolate(double fraction) {
            double progress = IN_BACK_WEAK.interpolate(0.0, 1.0, fraction);
            pickaxeRotation.setAngle(REST_ANGLE + (IMPACT_ANGLE - REST_ANGLE) * progress);
        }
    }

    private final class RecoveryTransition extends Transition {
        private RecoveryTransition() {
            setCycleDuration(Duration.millis(900.0));
            setInterpolator(Interpolator.LINEAR);
        }

        @Override
        protected void interpolate(double fraction) {
            double elapsed = fraction * 900.0;
            double fluent = OUT_FLUENT.interpolate(0.0, 1.0, fraction);
            double elastic = OUT_ELASTIC_WEAK.interpolate(0.0, 1.0, fraction);
            pickaxeRotation.setAngle(IMPACT_ANGLE + 50.0 * fluent + 25.0 * elastic);

            double fragmentProgress = OUT_FLUENT.interpolate(0.0, 1.0, clamp(elapsed / 180.0));
            leftFragment.setTranslateX(-5.0 * fragmentProgress);
            leftFragment.setTranslateY(-6.0 * fragmentProgress);
            rightFragment.setTranslateX(5.0 * fragmentProgress);
            rightFragment.setTranslateY(-6.0 * fragmentProgress);

            double opacityProgress = clamp((elapsed - 50.0) / 100.0);
            double opacity = 1.0 - opacityProgress;
            leftFragment.setOpacity(opacity);
            rightFragment.setOpacity(opacity);
        }
    }

    private abstract static class FormulaInterpolator extends Interpolator {
        @Override
        protected final double curve(double value) {
            return curveFormula(value);
        }

        protected abstract double curveFormula(double value);
    }
}
