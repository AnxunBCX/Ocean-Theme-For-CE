package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.animation.Interpolator;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.animation.ContainerAnimations;
import org.jackhuang.hmcl.ui.animation.TransitionPane;
import org.jackhuang.hmcl.ui.construct.Navigator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the home-shaped navigation button's return path.
 *
 * <p>Two defects are pinned here, both reported from the running launcher.
 * Pressing home on a native page landed on a blank window, and it played two
 * transitions instead of one. Both came from the same repair attempt: clear the
 * navigator, then navigate to the launch page. Clearing pops to HMCL's
 * {@code RootPage}, which Ocean Theme mode only restyles and never fills, and
 * {@code Navigator.close} animates every page it pops, so the follow-up
 * navigation animated again on top of it.
 *
 * <p>{@code setContent} is stubbed rather than exercised. It is the one call that
 * reaches {@code AnimationUtils}, whose static initializer needs HMCL's
 * configuration loaded, so a real {@link Navigator} cannot be built in a unit
 * test at all. Stubbing it also makes the transition count observable, which is
 * what the second defect was actually about — the stack arithmetic and the
 * transition count are this method's whole contract, and both are checked below.
 */
final class OceanShellPagesReturnHomeTest {

    @BeforeAll
    static void startToolkit() throws InterruptedException {
        FxTestSupport.startToolkit();
    }

    /**
     * A {@link Navigator} that records transitions instead of running them.
     *
     * <p>Only the four-argument {@code setContent} needs overriding: the shorter
     * overloads are final on {@link TransitionPane} and delegate to this one.
     */
    private static final class RecordingNavigator extends Navigator {
        private final List<Node> transitions = new ArrayList<>();

        @Override
        public void setContent(Node newView, TransitionPane.AnimationProducer transition,
                               Duration duration, Interpolator interpolator) {
            transitions.add(newView);
        }
    }

    private static RecordingNavigator navigatorWith(Node root, Node... pages) {
        RecordingNavigator navigator = new RecordingNavigator();
        navigator.init(root);
        for (Node page : pages) {
            navigator.navigate(page, ContainerAnimations.NONE, Duration.ZERO, Interpolator.LINEAR);
        }
        navigator.transitions.clear();
        return navigator;
    }

    private static OceanShellPage shellPage() {
        return new OceanShellPage(OceanSection.LAUNCH, new StackPane(), new StackPane(), 280);
    }

    @Test
    void landsOnTheShellPageRatherThanTheRootPage() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            Node root = new StackPane();
            OceanShellPage shell = shellPage();
            Node nativePage = new StackPane();
            RecordingNavigator navigator = navigatorWith(root, shell, nativePage);

            assertTrue(OceanShellPages.returnToShellHome(navigator));

            assertSame(shell, navigator.getCurrentPage(),
                    "home must land on the shell page, not on HMCL's RootPage that Ocean Theme mode never fills");
        });
    }

    @Test
    void playsExactlyOneTransition() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            RecordingNavigator navigator = navigatorWith(new StackPane(), shellPage(), new StackPane());

            OceanShellPages.returnToShellHome(navigator);

            assertEquals(1, navigator.transitions.size(),
                    "clearing and then navigating played two transitions; popping to the shell must play one");
        });
    }

    @Test
    void keepsTheRootPageOnTheStack() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            RecordingNavigator navigator = navigatorWith(new StackPane(), shellPage(), new StackPane());

            OceanShellPages.returnToShellHome(navigator);

            // Navigator requires a root page; popping it would break every later
            // navigation with an empty stack.
            assertEquals(2, navigator.size(), "root page and shell page must both remain");
        });
    }

    @Test
    void popsEveryNativePageWhenSeveralWereStacked() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OceanShellPage shell = shellPage();
            RecordingNavigator navigator = navigatorWith(
                    new StackPane(), shell, new StackPane(), new StackPane(), new StackPane());

            assertTrue(OceanShellPages.returnToShellHome(navigator));

            assertSame(shell, navigator.getCurrentPage());
            assertEquals(2, navigator.size(), "every drill-down page must be popped, and only those");
        });
    }

    @Test
    void staysPutWhenTheShellIsAlreadyVisible() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            OceanShellPage shell = shellPage();
            RecordingNavigator navigator = navigatorWith(new StackPane(), shell);

            assertTrue(OceanShellPages.returnToShellHome(navigator));

            assertSame(shell, navigator.getCurrentPage());
            assertEquals(0, navigator.transitions.size(),
                    "already home; nothing to pop and nothing to animate");
        });
    }

    @Test
    void declinesWhenThereIsNoShellPageToReturnTo() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            // Ocean Theme mode can be switched on while a native page is open, so the
            // stack need not contain a shell page. HMCL's own handler is then the
            // correct behaviour, which the caller only reaches on a false return.
            RecordingNavigator navigator = navigatorWith(new StackPane(), new StackPane());

            assertFalse(OceanShellPages.returnToShellHome(navigator),
                    "with no shell page to reach, the caller must be left to fall through to HMCL");
        });
    }
}
