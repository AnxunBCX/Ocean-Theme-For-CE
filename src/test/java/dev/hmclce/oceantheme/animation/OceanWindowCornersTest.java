package dev.hmclce.oceantheme.animation;

import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Checks the corner-radius lookup against the shape of tree it has to survive.
 *
 * <p>Widening the clip is trivial; <em>finding</em> it is the part that can fail
 * silently.  It runs while {@code DecoratorSkin}'s constructor is still on the
 * stack, so no CSS pass has happened and a lookup by selector would return
 * nothing.  These tests rebuild the {@code window > body > clipped} nesting the
 * skin creates, and — more importantly — check that the search stays anchored on
 * the {@code body} class so it cannot wander into page content that has a clip of
 * its own.
 */
final class OceanWindowCornersTest {

    // Derived from the production constants rather than restated. Written out by
    // hand, these fell out of step the moment the radius was retuned, and the
    // failure then pointed at the test instead of at anything real.
    private static final double HMCL_ARC = OceanWindowCorners.HMCL_CORNER_RADIUS * 2;
    private static final double OCEAN_ARC = OceanWindowCorners.OCEAN_CORNER_RADIUS * 2;
    private static final double EPSILON = 1e-6;

    @BeforeAll
    static void startToolkit() throws InterruptedException {
        FxTestSupport.startToolkit();
    }

    /** Rebuilds the nesting DecoratorSkin creates: window > body > clipped body pane. */
    private static StackPane decoratorTree(Rectangle clip) {
        StackPane clipped = new StackPane();
        clip.widthProperty().bind(clipped.widthProperty());
        clip.heightProperty().bind(clipped.heightProperty());
        clipped.setClip(clip);

        StackPane body = new StackPane(clipped);
        body.getStyleClass().add("body");

        StackPane window = new StackPane(body);
        window.getStyleClass().add("window");
        return window;
    }

    private static Rectangle hmclClip() {
        Rectangle clip = new Rectangle();
        clip.setArcWidth(HMCL_ARC);
        clip.setArcHeight(HMCL_ARC);
        return clip;
    }

    @Test
    void usesTheRadiusWindows11ActuallyDraws() {
        // Ocean Theme declares WindowChrome.CornerRadius="12", but its window is
        // AllowsTransparency="False" with a SingleBorderWindow, so Windows 11's
        // DWM rounds it and 8 is what reaches the screen.  HMCL's window is
        // genuinely transparent, so JavaFX paints every pixel and nothing rounds
        // it down for us -- the clip has to carry the visible number, not the
        // declared one.  Matching 12 here looked visibly too round.
        assertEquals(8d, OceanWindowCorners.OCEAN_CORNER_RADIUS, EPSILON);
    }

    @Test
    void widensTheWindowClipToOceansRadius() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Rectangle clip = hmclClip();

            OceanWindowCorners.apply(decoratorTree(clip));

            assertEquals(OCEAN_ARC, clip.getArcWidth(), EPSILON);
            assertEquals(OCEAN_ARC, clip.getArcHeight(), EPSILON);
        });
    }

    @Test
    void putsTheLaunchersOwnRadiusBackOnRestore() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Rectangle clip = hmclClip();
            StackPane window = decoratorTree(clip);

            OceanWindowCorners.apply(window);
            OceanWindowCorners.restore(window);

            assertEquals(HMCL_ARC, clip.getArcWidth(), EPSILON,
                    "switching back to the native interface must restore HMCL's radius");
            assertEquals(HMCL_ARC, clip.getArcHeight(), EPSILON);
        });
    }

    @Test
    void findsTheClipWhenTheBodyItselfCarriesIt() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            // Guards against the skin being refactored so the clip sits on the
            // body node rather than on a child of it.
            Rectangle clip = hmclClip();
            Region body = new StackPane();
            body.getStyleClass().add("body");
            body.setClip(clip);

            OceanWindowCorners.apply(new StackPane(body));

            assertEquals(OCEAN_ARC, clip.getArcWidth(), EPSILON);
        });
    }

    @Test
    void leavesUnrelatedClipsAloneWhenThereIsNoBodyToAnchorOn() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            // A scroll viewport or page content legitimately owns a rounded clip.
            // Without a body anchor the search must find nothing rather than
            // rounding the first clip it happens to reach.
            Rectangle pageClip = hmclClip();
            StackPane pageContent = new StackPane();
            pageContent.setClip(pageClip);

            OceanWindowCorners.apply(new StackPane(new StackPane(pageContent)));

            assertEquals(HMCL_ARC, pageClip.getArcWidth(), EPSILON,
                    "page content's own clip must not be treated as the window clip");
        });
    }
}
