package dev.hmclce.oceantheme.animation;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.animation.TransitionPane;

/**
 * Ocean Theme's title bar transition.
 *
 * <p>Ported from PCL2-Nex {@code FormMain.PageChangeReal} / {@code PageChangeExit},
 * which animate the title bar as a hand-off rather than a cross-fade:
 *
 * <ul>
 *   <li>the outgoing title fades out over 150 ms while shifting to x=12</li>
 *   <li>nothing happens for the next 200 ms</li>
 *   <li>the incoming title then fades in over 150 ms and slides from x=-18 to 0
 *       over 350 ms with a spring, finishing at 550 ms</li>
 * </ul>
 *
 * <p>HMCL's own {@code NavBarAnimations} is a symmetric 200 ms cross-fade with a
 * 50 px slide — both titles move at once and the whole thing is over in a fifth
 * of a second. The deliberate gap in the middle of Ocean Theme's version is what makes
 * its title bar read as one title handing over to the next, so it is preserved
 * here rather than being fitted into HMCL's shorter budget.
 */
public final class OceanNavBarTransition implements TransitionPane.AnimationProducer {

    public static final OceanNavBarTransition INSTANCE = new OceanNavBarTransition();

    /** Ocean Theme shifts the outgoing title to x=12 as it leaves. */
    private static final double EXIT_OFFSET = 12d;

    /** Ocean Theme brings the incoming title in from x=-18. */
    private static final double ENTER_OFFSET = -18d;

    private static final Duration EXIT_END = Duration.millis(150);
    private static final Duration ENTER_START = Duration.millis(200);
    private static final Duration ENTER_FADE_END = Duration.millis(350);
    private static final Duration ENTER_SLIDE_END = Duration.millis(550);

    /*
     * OceanAnimations holds equivalent curves, but as private statics, so they
     * cannot be reached across the package boundary. These two mirror its
     * IN_FLUENT_WEAK (t^2) and OUT_BACK (Ocean Theme power Middle -> exponent 1.5).
     */
    private static final Interpolator IN_FLUENT_WEAK = new Interpolator() {
        @Override
        protected double curve(double t) {
            double p = t < 0 ? 0 : t > 1 ? 1 : t;
            return p * p;
        }
    };

    private static final Interpolator OUT_BACK = new Interpolator() {
        @Override
        protected double curve(double t) {
            double p = t < 0 ? 0 : t > 1 ? 1 : t;
            return 1d - Math.pow(1d - p, 1.5d) * Math.cos(1.5d * Math.PI * p);
        }
    };

    private OceanNavBarTransition() {
    }

    @Override
    public void init(TransitionPane container, Node previousNode, Node nextNode) {
        // Let HMCL normalise both nodes first; it clears scale and translateY that
        // an interrupted animation may have left behind.
        TransitionPane.AnimationProducer.super.init(container, previousNode, nextNode);
        previousNode.setOpacity(1);
        previousNode.setTranslateX(0);
        nextNode.setOpacity(0);
        nextNode.setTranslateX(ENTER_OFFSET);
    }

    @Override
    public Animation animate(Pane container, Node previousNode, Node nextNode,
                             Duration duration, Interpolator interpolator) {
        Timeline exit = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(previousNode.opacityProperty(), 1d, IN_FLUENT_WEAK),
                        new KeyValue(previousNode.translateXProperty(), 0d, IN_FLUENT_WEAK)),
                new KeyFrame(EXIT_END,
                        new KeyValue(previousNode.opacityProperty(), 0d, IN_FLUENT_WEAK),
                        new KeyValue(previousNode.translateXProperty(), EXIT_OFFSET, IN_FLUENT_WEAK)));

        /*
         * The 200 ms wait is a held key frame rather than Animation.setDelay.  A
         * child's delay inside a container transition is not honoured when the
         * container is seeked, which would let the new title appear during the
         * outgoing fade; holding the start values makes the gap part of the curve
         * itself and therefore true under both play and seek.
         */
        Timeline enter = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(nextNode.opacityProperty(), 0d),
                        new KeyValue(nextNode.translateXProperty(), ENTER_OFFSET)),
                new KeyFrame(ENTER_START,
                        new KeyValue(nextNode.opacityProperty(), 0d),
                        new KeyValue(nextNode.translateXProperty(), ENTER_OFFSET)),
                new KeyFrame(ENTER_FADE_END,
                        new KeyValue(nextNode.opacityProperty(), 1d, Interpolator.LINEAR)),
                new KeyFrame(ENTER_SLIDE_END,
                        new KeyValue(nextNode.translateXProperty(), 0d, OUT_BACK)));

        // The duration HMCL passes (Motion.SHORT4, 200 ms) is ignored on purpose:
        // Ocean Theme's timings are absolute and interlocking, and rescaling them into
        // 200 ms would remove the hand-off gap above.
        return new ParallelTransition(exit, enter);
    }
}
