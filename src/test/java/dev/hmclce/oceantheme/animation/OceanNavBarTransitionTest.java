package dev.hmclce.oceantheme.animation;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.beans.value.WritableValue;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that the title bar transition really reproduces Ocean Theme's staged hand-off.
 *
 * <p>The interesting property is not that something animates, but that the
 * outgoing title is <em>gone before</em> the incoming one appears.  Ocean Theme holds the
 * new title for 200 ms while the old one fades over 150 ms; a symmetric
 * cross-fade looks noticeably different.  That gap is the thing worth pinning
 * down, because it is also the thing most easily lost to a refactor.
 *
 * <p>Only {@code animate} is exercised.  {@code init} delegates to
 * {@code AnimationProducer}'s default, whose {@code AnimationUtils} initialiser
 * reads launcher settings and therefore cannot run outside a real launcher
 * process; the production path is safe because {@code Launcher} calls
 * {@code AnimationUtils.init()} long before any decorator is built.  The tests
 * instead set the same pre-state that {@code init} establishes.
 */
final class OceanNavBarTransitionTest {

    private static final double EXIT_OFFSET = 12d;
    private static final double ENTER_OFFSET = -18d;
    private static final double TOTAL_MILLIS = 550d;
    private static final double EPSILON = 1e-6;

    @BeforeAll
    static void startToolkit() throws InterruptedException {
        FxTestSupport.startToolkit();
    }

    /** One key frame's end value for a specific property, if it sets that property. */
    private record Sample(double millis, double value) {
    }

    /**
     * Collects every key frame in the produced animation that writes one
     * property, ordered in time.  Reading the timeline structurally keeps the
     * assertions deterministic: the hold is either encoded in the key frames or
     * it is not, with no dependence on frame scheduling.
     */
    private static List<Sample> samplesFor(Animation animation, WritableValue<?> property) {
        List<Sample> samples = new ArrayList<>();
        for (Animation child : ((ParallelTransition) animation).getChildren()) {
            for (KeyFrame frame : ((Timeline) child).getKeyFrames()) {
                for (KeyValue value : frame.getValues()) {
                    if (value.getTarget() == property) {
                        samples.add(new Sample(frame.getTime().toMillis(),
                                ((Number) value.getEndValue()).doubleValue()));
                    }
                }
            }
        }
        samples.sort((a, b) -> Double.compare(a.millis(), b.millis()));
        return samples;
    }

    @Test
    void holdsTheIncomingTitleHiddenUntilTheOutgoingFadeHasFinished() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Pane container = new Pane();
            Pane previous = new Pane();
            Pane next = new Pane();

            Animation animation = OceanNavBarTransition.INSTANCE
                    .animate(container, previous, next, Duration.millis(200), Interpolator.LINEAR);

            List<Sample> nextOpacity = samplesFor(animation, next.opacityProperty());
            List<Sample> previousOpacity = samplesFor(animation, previous.opacityProperty());

            double outgoingGone = previousOpacity.stream()
                    .filter(sample -> sample.value() == 0d)
                    .mapToDouble(Sample::millis)
                    .min()
                    .orElseThrow();

            double incomingStartsAppearing = nextOpacity.stream()
                    .filter(sample -> sample.value() > 0d)
                    .mapToDouble(Sample::millis)
                    .min()
                    .orElseThrow();

            // The gap Ocean Theme deliberately leaves between the two titles.
            assertEquals(150d, outgoingGone, EPSILON, "outgoing title should be gone at 150ms");
            assertTrue(incomingStartsAppearing >= 200d,
                    "incoming title must stay hidden until 200ms but started by " + incomingStartsAppearing);

            // Every key frame at or before the hand-off must still be fully transparent,
            // which is what makes this a hand-off rather than a cross-fade.
            for (Sample sample : nextOpacity) {
                if (sample.millis() <= 200d) {
                    assertEquals(0d, sample.value(), EPSILON,
                            "incoming opacity at " + sample.millis() + "ms");
                }
            }
        });
    }

    @Test
    void runsForOceansOwnDurationRatherThanTheOneTheLauncherPasses() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Animation animation = OceanNavBarTransition.INSTANCE.animate(
                    new Pane(), new Pane(), new Pane(),
                    // The launcher passes Motion.SHORT4 (200ms); Ocean Theme's staged timings
                    // do not fit in that, so the producer supplies its own.
                    Duration.millis(200), Interpolator.LINEAR);

            assertEquals(TOTAL_MILLIS, animation.getTotalDuration().toMillis(), EPSILON);
        });
    }

    @Test
    void movesTheTitlesToOceansOffsets() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Pane previous = new Pane();
            Pane next = new Pane();

            Animation animation = OceanNavBarTransition.INSTANCE
                    .animate(new Pane(), previous, next, Duration.millis(200), Interpolator.LINEAR);

            List<Sample> previousX = samplesFor(animation, previous.translateXProperty());
            List<Sample> nextX = samplesFor(animation, next.translateXProperty());

            assertEquals(EXIT_OFFSET, previousX.get(previousX.size() - 1).value(), EPSILON,
                    "outgoing title should shift to Ocean Theme's exit offset");
            assertEquals(ENTER_OFFSET, nextX.get(0).value(), EPSILON,
                    "incoming title should start at Ocean Theme's enter offset");
            assertEquals(0d, nextX.get(nextX.size() - 1).value(), EPSILON,
                    "incoming title should settle exactly on centre");
        });
    }

    @Test
    void settlesOnExactTargetsAfterPlayingThrough() throws InterruptedException {
        Pane[] nodes = new Pane[2];
        CountDownLatch finished = new CountDownLatch(1);

        FxTestSupport.onFxThread(() -> {
            Pane previous = new Pane();
            Pane next = new Pane();
            nodes[0] = previous;
            nodes[1] = next;

            // The pre-state init() would have established.
            previous.setOpacity(1);
            previous.setTranslateX(0);
            next.setOpacity(0);
            next.setTranslateX(ENTER_OFFSET);

            Animation animation = OceanNavBarTransition.INSTANCE
                    .animate(new Pane(), previous, next, Duration.millis(200), Interpolator.LINEAR);
            animation.setOnFinished(event -> finished.countDown());
            animation.play();
        });

        assertTrue(finished.await(10, TimeUnit.SECONDS), "transition did not finish");

        FxTestSupport.onFxThread(() -> {
            // The back curve overshoots past the target part way through, so the
            // resting value is worth asserting explicitly.
            assertEquals(0d, nodes[1].getTranslateX(), 1e-3, "incoming title should rest at centre");
            assertEquals(1d, nodes[1].getOpacity(), 1e-3, "incoming title should end fully visible");
            assertEquals(0d, nodes[0].getOpacity(), 1e-3, "outgoing title should end fully faded");
        });
    }
}
