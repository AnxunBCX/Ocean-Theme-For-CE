/*
 * Decompiled with CFR 0.152.
 */
package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.OceanShellPage;
import java.util.ArrayList;
import java.util.List;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Transition;
import javafx.collections.ObservableList;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.animation.TransitionPane;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

@NotNullByDefault
final class OceanAnimations {
    private static final String SCALE_ANIMATION_KEY = OceanAnimations.class.getName() + ".scale";
    private static final String FADE_ANIMATION_KEY = OceanAnimations.class.getName() + ".fade";
    private static final String SWAP_ANIMATION_KEY = OceanAnimations.class.getName() + ".swap";
    private static final String PROFILE_SWAP_ANIMATION_KEY = OceanAnimations.class.getName() + ".profileSwap";
    private static final String SELECTION_ANIMATION_KEY = OceanAnimations.class.getName() + ".selection";
    private static final String SHELL_ENTRANCE_ANIMATION_KEY = OceanAnimations.class.getName() + ".shellEntrance";
    private static final String SHELL_WATCHDOG_ANIMATION_KEY = OceanAnimations.class.getName() + ".shellWatchdog";
    private static final String STABLE_VISUAL_STATE_KEY = OceanAnimations.class.getName() + ".stableVisualState";
    private static final String CANCELLATION_CLEANUP_SUFFIX = ".cancellationCleanup";
    private static final String DELAY_KEY = OceanAnimations.class.getName() + ".delay";
    /*
     * MyPageRight.TriggerEnterAnimation: each control starts 16 px above its
     * seat at opacity 0, fades in over 100 ms (OutFluent weak), and travels
     * 5 px of the drop over 250 ms (OutFluent) plus 11 px over 350 ms
     * (OutBack), with successive controls delayed by 25 ms. Most of the
     * distance riding the longer sprung part is what makes the drop settle
     * softly instead of landing at speed.
     */
    private static final double CONTENT_ENTER_OFFSET = 16.0;
    private static final int CONTENT_ENTER_STAGGER = 25;
    private static final int CONTENT_ENTER_FADE_MILLIS = 100;
    private static final int CONTENT_ENTER_LEAD_MILLIS = 250;
    private static final int CONTENT_ENTER_SETTLE_MILLIS = 350;
    private static final double CONTENT_ENTER_LEAD_SHARE = 5.0 / 16.0;
    private static final double CONTENT_ENTER_SETTLE_SHARE = 11.0 / 16.0;
    /* The shell sidebar reads from top to bottom. Each item enters from the
     * left, slides past its seat, then springs back from the right for a
     * compact jelly settle without shifting its vertical layout position. */
    private static final double SIDEBAR_ENTER_OFFSET = 28.0;
    private static final double SIDEBAR_ENTER_OVERSHOOT = 1.18;
    private static final int SIDEBAR_ENTER_STAGGER = 32;
    private static final double SIDEBAR_ENTER_SCALE_X = 0.975;
    private static final double SIDEBAR_ENTER_SCALE_Y = 1.025;
    private static final Interpolator IN_FLUENT = OceanAnimations.fluentIn(3.0);
    private static final Interpolator IN_FLUENT_WEAK = OceanAnimations.fluentIn(2.0);
    private static final Interpolator OUT_FLUENT_WEAK = OceanAnimations.fluentOut(2.0);
    private static final Interpolator OUT_FLUENT = OceanAnimations.fluentOut(3.0);
    private static final Interpolator OUT_FLUENT_STRONG = OceanAnimations.fluentOut(4.0);
    private static final Interpolator OUT_FLUENT_EXTRA_STRONG = OceanAnimations.fluentOut(5.0);
    private static final Interpolator OUT_BACK = OceanAnimations.backOut(3.0);
    private static final Interpolator OUT_BACK_WEAK = OceanAnimations.backOut(2.0);
    private static final TransitionPane.AnimationProducer SHELL_NAVIGATION = new TransitionPane.AnimationProducer() {

        @Override
        public void init(TransitionPane container, Node previousNode, Node nextNode) {
            // TransitionPane only calls init when it is actually going to animate.
            // Preparing the page here avoids leaving children transparent when HMCL
            // takes the non-animated (first layout / reduced-motion) path.
            OceanAnimations.prepareNavigation(previousNode, nextNode);
        }

        @Override
        public Animation animate(Pane container, Node previousNode, Node nextNode, Duration duration, Interpolator interpolator) {
            return OceanAnimations.shellNavigation(previousNode, nextNode);
        }
    };

    private OceanAnimations() {
    }

    static TransitionPane.AnimationProducer shellNavigation() {
        return SHELL_NAVIGATION;
    }

    static void prepareShell(OceanShellPage page) {
        Node left = page.getLeft();
        VBox sidebar = OceanAnimations.sidebarContent(left);
        OceanAnimations.resetTree(page);
        if (!OceanMotion.isEnabled()) {
            return;
        }
        if (sidebar != null) {
            int delay = 0;
            for (Node item : OceanAnimations.visibleChildren(sidebar)) {
                VisualState target = OceanAnimations.rememberSidebarTarget(item);
                OceanAnimations.setOpacityIfUnbound(item, 0.0);
                OceanAnimations.setTranslateXIfUnbound(item, target.translateX() - SIDEBAR_ENTER_OFFSET);
                OceanAnimations.setScaleXIfUnbound(item, target.scaleX() * SIDEBAR_ENTER_SCALE_X);
                OceanAnimations.setScaleYIfUnbound(item, target.scaleY() * SIDEBAR_ENTER_SCALE_Y);
                item.getProperties().put(DELAY_KEY, delay);
                delay += SIDEBAR_ENTER_STAGGER;
            }
        } else if (left != null && !OceanAnimations.keepsLeftPaneStable(page)) {
            VisualState target = OceanAnimations.rememberStableState(left);
            OceanAnimations.setOpacityIfUnbound(left, 0.0);
            OceanAnimations.setScaleXIfUnbound(left, target.scaleX() * 0.96);
            OceanAnimations.setScaleYIfUnbound(left, target.scaleY() * 0.96);
        }
        OceanAnimations.prepareContentIn(page.getCenter());
    }

    static void playShell(OceanShellPage page) {
        OceanAnimations.stopStoredAnimation(page, SHELL_ENTRANCE_ANIMATION_KEY);
        if (!OceanMotion.isEnabled()) {
            OceanAnimations.resetTree(page);
            return;
        }
        // The caller normally prepares the page first. Prepare it again after
        // stopping a previous entrance so a rapid repeated tab click cannot
        // leave the new animation starting from the cancelled animation's
        // intermediate values.
        OceanAnimations.prepareShell(page);
        Animation entrance = OceanAnimations.shellEntrance(page, 0);
        OceanAnimations.storeAnimation(page, SHELL_ENTRANCE_ANIMATION_KEY, entrance,
                () -> OceanAnimations.resetTree(page),
                () -> OceanAnimations.resetTree(page));
        entrance.play();
    }

    /**
     * TransitionPane stops the previous animation when navigation is replaced.
     * JavaFX does not fire onFinished for a stopped animation, so a cached page
     * can remain transparent and the navigator can remain mouse-transparent.
     * Keep a short independent watchdog that commits the current page after the
     * normal Ocean Theme transition has had ample time to finish.
     */
    static void ensureShellVisible(OceanShellPage page) {
        OceanAnimations.stopStoredAnimation(page, SHELL_WATCHDOG_ANIMATION_KEY);
        PauseTransition watchdog = new PauseTransition(Duration.millis(2000.0));
        OceanAnimations.storeAnimation(page, SHELL_WATCHDOG_ANIMATION_KEY, watchdog, () -> {
            Parent parent = page.getParent();
            if (parent instanceof TransitionPane pane && pane.getCurrentNode() == page) {
                OceanAnimations.stopStoredAnimation(page, SHELL_ENTRANCE_ANIMATION_KEY);
                OceanAnimations.resetTree(page);
                pane.getChildren().setAll(page);
                pane.setMouseTransparent(false);
            }
        });
        watchdog.play();
    }

    static void swapContent(StackPane host, Node content) {
        Node previous;
        OceanAnimations.stopStoredAnimation(host, SWAP_ANIMATION_KEY);
        // A cancelled transition can leave a page at opacity 0 or leave two
        // nodes in the host. Normalize that state before starting the next
        // transition; otherwise a quick sidebar click can produce a dead page.
        OceanAnimations.stabilizeSwapHost(host);
        if (host.getChildren().size() == 1 && host.getChildren().get(0) == content) {
            OceanAnimations.resetTree(content);
            return;
        }
        OceanAnimations.detach(content, host);
        if (!OceanMotion.isEnabled()) {
            OceanAnimations.resetTree(content);
            host.getChildren().setAll((Node[])new Node[]{content});
            return;
        }
        Node node = previous = host.getChildren().isEmpty() ? null : (Node)host.getChildren().get(host.getChildren().size() - 1);
        if (previous == null || host.getScene() == null) {
            OceanAnimations.resetTree(content);
            host.getChildren().setAll((Node[])new Node[]{content});
            return;
        }
        OceanAnimations.prepareContentIn(content);
        ParallelTransition exit = OceanAnimations.contentExit(previous);
        Animation entrance = OceanAnimations.contentEntrance(content, 0);
        PauseTransition handOff = new PauseTransition(Duration.millis(130.0));
        handOff.setOnFinished(event -> {
            OceanAnimations.resetTree(previous);
            host.getChildren().setAll((Node[])new Node[]{content});
        });
        PauseTransition renderWait = new PauseTransition(Duration.millis(30.0));
        SequentialTransition enterSequence = new SequentialTransition(handOff, renderWait, entrance);
        ParallelTransition transaction = new ParallelTransition(exit, enterSequence);
        host.setMouseTransparent(true);
        OceanAnimations.storeAnimation(host, SWAP_ANIMATION_KEY, transaction, () -> {
            OceanAnimations.resetTree(content);
            host.getChildren().setAll(content);
            host.setMouseTransparent(false);
        }, () -> {
            // The incoming node is detached until hand-off, so resetting only
            // the host would miss it when cancellation happens before then.
            OceanAnimations.resetTree(content);
            host.setMouseTransparent(false);
        });
        transaction.play();
    }

    static void swapProfileContent(StackPane host, Node content) {
        OceanAnimations.stopStoredAnimation(host, PROFILE_SWAP_ANIMATION_KEY);
        OceanAnimations.stabilizeSwapHost(host);
        if (host.getChildren().size() == 1 && host.getChildren().get(0) == content) {
            OceanAnimations.resetTree(content);
            return;
        }
        OceanAnimations.detach(content, host);
        if (!OceanMotion.isEnabled()) {
            OceanAnimations.resetTree(content);
            host.getChildren().setAll((Node[])new Node[]{content});
            return;
        }
        if (host.getChildren().isEmpty() || host.getScene() == null) {
            OceanAnimations.resetTree(content);
            host.getChildren().setAll((Node[])new Node[]{content});
            return;
        }
        VisualState hostTarget = OceanAnimations.rememberStableState(host);
        Animation fadeOut = OceanAnimations.fade(host, 0.0, 100, 0, OUT_FLUENT);
        PauseTransition switchContent = new PauseTransition(Duration.ZERO);
        switchContent.setOnFinished(event -> host.getChildren().setAll((Node[])new Node[]{content}));
        PauseTransition breath = new PauseTransition(Duration.millis(20.0));
        Animation fadeIn = OceanAnimations.fade(host, hostTarget.opacity(), 100, 0, IN_FLUENT);
        SequentialTransition transaction = new SequentialTransition(fadeOut, switchContent, breath, fadeIn);
        host.setMouseTransparent(true);
        OceanAnimations.storeAnimation(host, PROFILE_SWAP_ANIMATION_KEY, transaction, () -> {
            OceanAnimations.resetTree(host);
            host.getChildren().setAll(content);
            host.setMouseTransparent(false);
        }, () -> {
            OceanAnimations.resetTree(host);
            host.setMouseTransparent(false);
        });
        transaction.play();
    }

    static void installButtonPress(Node node) {
        boolean[] pressed = new boolean[]{false};
        node.addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            pressed[0] = true;
            OceanAnimations.animateAdditiveScale(node, new MotionPart(0.955 - node.getScaleX(), 80, OUT_FLUENT_EXTRA_STRONG), new MotionPart(-0.01, 700, OUT_FLUENT));
        });
        node.addEventHandler(MouseEvent.MOUSE_RELEASED, event -> {
            if (!pressed[0]) {
                return;
            }
            pressed[0] = false;
            OceanAnimations.animateScale(node, 1.0, 300, 10, OUT_FLUENT);
        });
        node.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            if (!pressed[0]) {
                return;
            }
            pressed[0] = false;
            OceanAnimations.animateScale(node, 1.0, 800, 0, OUT_FLUENT_STRONG);
        });
    }

    static void installListItemPress(Node node) {
        boolean[] pressed = new boolean[]{false};
        node.addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            if (OceanAnimations.isSelectedListItem(node)) {
                return;
            }
            pressed[0] = true;
            OceanAnimations.animateScale(node, 0.98, 108, 0, OUT_FLUENT);
        });
        node.addEventHandler(MouseEvent.MOUSE_RELEASED, event -> {
            if (!pressed[0]) {
                return;
            }
            pressed[0] = false;
            OceanAnimations.animateScale(node, 1.0, 144, 0, OUT_FLUENT);
        });
        node.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            if (!pressed[0]) {
                return;
            }
            pressed[0] = false;
            OceanAnimations.animateScale(node, 1.0, 540, 0, OUT_FLUENT);
        });
    }

    static void installIconButtonPress(Node node) {
        boolean[] pressed = new boolean[]{false};
        node.addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            pressed[0] = true;
            OceanAnimations.animateScale(node, 0.8, 400, 0, OUT_FLUENT_STRONG);
        });
        node.addEventHandler(MouseEvent.MOUSE_RELEASED, event -> {
            if (!pressed[0]) {
                return;
            }
            pressed[0] = false;
            OceanAnimations.animateAdditiveScale(node, new MotionPart(1.05 - node.getScaleX(), 250, OUT_BACK_WEAK), new MotionPart(-0.05, 250, OUT_FLUENT_STRONG));
        });
        node.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            pressed[0] = false;
            OceanAnimations.animateScale(node, 1.0, 250, 0, OUT_FLUENT);
        });
    }

    static void installSkinPress(Node node) {
        boolean[] pressed = new boolean[]{false};
        node.addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            pressed[0] = true;
            OceanAnimations.animateScale(node, 0.9, 60, 0, OUT_FLUENT);
        });
        node.addEventHandler(MouseEvent.MOUSE_RELEASED, event -> {
            if (!pressed[0]) {
                return;
            }
            pressed[0] = false;
            OceanAnimations.animateScale(node, 1.0, 60, 0, OUT_FLUENT);
        });
        node.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            pressed[0] = false;
            OceanAnimations.animateScale(node, 1.0, 60, 0, OUT_FLUENT);
        });
    }

    static void installTopTabFeedback(Node node) {
        node.addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            if (!node.getStyleClass().contains("ocean-top-tab-active")) {
                OceanAnimations.animateFade(node, 0.82, 60);
            }
        });
        node.addEventHandler(MouseEvent.MOUSE_RELEASED, event -> OceanAnimations.animateFade(node, 1.0, 120));
        node.addEventHandler(MouseEvent.MOUSE_EXITED, event -> OceanAnimations.animateFade(node, 1.0, 150));
    }

    /**
     * CRK changes title tabs with a short color/fade transition and does not
     * bounce the selected pill.  Keep this separate from the more expressive
     * selection motion used by cards, profiles and radio buttons.
     */
    static void playTopTabSelection(Node node) {
        OceanAnimations.stopStoredAnimation(node, SELECTION_ANIMATION_KEY);
        VisualState target = OceanAnimations.rememberStableState(node);
        if (!OceanMotion.isEnabled()) {
            target.apply(node);
            return;
        }
        OceanAnimations.setOpacityIfUnbound(node, Math.min(target.opacity(), 0.68));
        Animation selection = OceanAnimations.fade(node, target.opacity(), 120, 0, Interpolator.LINEAR);
        OceanAnimations.storeAnimation(node, SELECTION_ANIMATION_KEY, selection, () -> target.apply(node));
        selection.play();
    }

    static void installHoverFade(Node hoverHost, Node toolbar) {
        OceanAnimations.setOpacityIfUnbound(toolbar, 0.0);
        toolbar.setVisible(false);
        hoverHost.addEventHandler(MouseEvent.MOUSE_ENTERED, event -> {
            toolbar.setVisible(true);
            OceanAnimations.animateFade(toolbar, 1.0, 120);
        });
        hoverHost.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
            Animation fade = OceanAnimations.animateFade(toolbar, 0.0, 120);
            fade.setOnFinished(done -> {
                if (toolbar.getProperties().get(FADE_ANIMATION_KEY) == fade) {
                    toolbar.setVisible(false);
                }
            });
        });
    }

    static void playSelection(Node node) {
        OceanAnimations.stopStoredAnimation(node, SELECTION_ANIMATION_KEY);
        VisualState target = OceanAnimations.rememberStableState(node);
        if (!OceanMotion.isEnabled()) {
            target.apply(node);
            return;
        }
        OceanAnimations.setOpacityIfUnbound(node, Math.min(target.opacity(), 0.62));
        OceanAnimations.setScaleXIfUnbound(node, target.scaleX() * 0.86);
        OceanAnimations.setScaleYIfUnbound(node, target.scaleY() * 0.86);
        ParallelTransition selection = new ParallelTransition(
                OceanAnimations.fade(node, target.opacity(), 170, 0, OUT_FLUENT_WEAK),
                OceanAnimations.scale(node, target.scaleX(), target.scaleY(), 230, 0, OUT_BACK_WEAK));
        OceanAnimations.storeAnimation(node, SELECTION_ANIMATION_KEY, selection,
                () -> target.apply(node));
        selection.play();
    }

    private static void prepareNavigation(Node previous, Node next) {
        // setContent() invokes init synchronously but constructs the animation
        // on the next FX pulse. A second navigation can therefore keep the old
        // animation alive between those two steps. Re-applying this method from
        // shellNavigation() commits any values written in that window.
        OceanAnimations.resetTree(previous);
        OceanAnimations.resetTree(next);
        if (next instanceof OceanShellPage page) {
            OceanAnimations.prepareShell(page);
        }
        OceanAnimations.rememberStableState(next);
        OceanAnimations.setOpacityIfUnbound(next, 0.0);
    }

    private static Animation shellNavigation(Node previous, Node next) {
        OceanAnimations.prepareNavigation(previous, next);
        OceanAnimations.rememberStableState(previous);
        VisualState nextTarget = OceanAnimations.rememberStableState(next);
        Animation animation;
        ParallelTransition animation2 = new ParallelTransition();
        ObservableList<Animation> observableList = animation2.getChildren();
        if (previous instanceof OceanShellPage) {
            OceanShellPage page = (OceanShellPage)previous;
            animation = OceanAnimations.shellExit(page);
        } else {
            animation = OceanAnimations.fade(previous, 0.0, 100, 0, OUT_FLUENT);
        }
        observableList.add(animation);
        PauseTransition hidePrevious = new PauseTransition(Duration.millis(110.0));
        hidePrevious.setOnFinished(event -> OceanAnimations.setOpacityIfUnbound(previous, 0.0));
        PauseTransition revealNext = new PauseTransition(Duration.millis(140.0));
        revealNext.setOnFinished(event -> OceanAnimations.setOpacityIfUnbound(next, nextTarget.opacity()));
        animation2.getChildren().addAll((Animation[])new Animation[]{hidePrevious, revealNext});
        if (next instanceof OceanShellPage) {
            OceanShellPage page = (OceanShellPage)next;
            animation2.getChildren().add(OceanAnimations.shellEntrance(page, 140));
        } else {
            animation2.getChildren().add(OceanAnimations.fade(next, nextTarget.opacity(), 100, 140, IN_FLUENT));
        }
        PauseTransition commit = new PauseTransition(Duration.ZERO);
        commit.setOnFinished(event -> {
            OceanAnimations.resetTree(previous);
            OceanAnimations.resetTree(next);
        });
        // TransitionPane replaces the returned animation's onFinished handler.
        // Keeping the visual commit as a child makes it run on normal completion
        // without competing with TransitionPane's own child/mouse cleanup.
        return new SequentialTransition(animation2, commit);
    }

    private static Animation shellEntrance(OceanShellPage page, int baseDelay) {
        ParallelTransition entrance = new ParallelTransition();
        Node left = page.getLeft();
        VBox sidebar = OceanAnimations.sidebarContent(left);
        if (sidebar != null) {
            for (Node item : OceanAnimations.visibleChildren(sidebar)) {
                int delay = baseDelay + OceanAnimations.propertyDelay(item);
                VisualState target = OceanAnimations.rememberSidebarTarget(item);
                double distance = target.translateX() - item.getTranslateX();
                entrance.getChildren().addAll((Animation[])new Animation[]{
                        OceanAnimations.fade(item, target.opacity(), 100, delay, OUT_FLUENT_WEAK),
                        OceanAnimations.layeredTranslate(item, Axis.X, delay,
                                new MotionPart(distance * SIDEBAR_ENTER_OVERSHOOT, 210, OUT_FLUENT),
                                new MotionPart(distance * (1.0 - SIDEBAR_ENTER_OVERSHOOT), 360, OUT_BACK_WEAK)),
                        OceanAnimations.scale(item, target.scaleX(), target.scaleY(), 330, delay, OUT_BACK_WEAK)});
            }
        } else if (left != null && !OceanAnimations.keepsLeftPaneStable(page)) {
            VisualState target = OceanAnimations.rememberStableState(left);
            entrance.getChildren().addAll((Animation[])new Animation[]{
                    OceanAnimations.fade(left, target.opacity(), 100, baseDelay, OUT_FLUENT_WEAK),
                    OceanAnimations.scale(left, target.scaleX(), target.scaleY(), 400, baseDelay, OUT_BACK_WEAK)});
        }
        entrance.getChildren().add(OceanAnimations.contentEntrance(page.getCenter(), baseDelay));
        return entrance;
    }

    private static Animation shellExit(OceanShellPage page) {
        ParallelTransition exit = new ParallelTransition();
        Node left = page.getLeft();
        VBox sidebar = OceanAnimations.sidebarContent(left);
        if (sidebar != null) {
            List<Node> items = OceanAnimations.visibleChildren(sidebar);
            for (int index = 0; index < items.size(); ++index) {
                Node item = items.get(index);
                VisualState target = OceanAnimations.rememberSidebarTarget(item);
                int delay = items.isEmpty() ? 0 : (int)Math.round(70.0 / (double)items.size() * (double)index);
                exit.getChildren().addAll((Animation[])new Animation[]{
                        OceanAnimations.fade(item, 0.0, 60, delay, Interpolator.LINEAR),
                        OceanAnimations.translateX(item, target.translateX() - 8.0, 60, delay, IN_FLUENT_WEAK)});
            }
        } else if (left != null && !OceanAnimations.keepsLeftPaneStable(page)) {
            VisualState target = OceanAnimations.rememberStableState(left);
            exit.getChildren().addAll((Animation[])new Animation[]{
                    OceanAnimations.scale(left, target.scaleX() * 0.95, target.scaleY() * 0.95, 110, 0, IN_FLUENT_WEAK),
                    OceanAnimations.fade(left, 0.0, 80, 30, Interpolator.LINEAR)});
        }
        if (page.getCenter() != null) {
            exit.getChildren().add(OceanAnimations.contentExit(page.getCenter()));
        }
        return exit;
    }

    @Nullable
    private static VBox sidebarContent(@Nullable Node left) {
        if (left instanceof VBox sidebar) {
            return sidebar;
        }
        if (left instanceof ScrollPane scroll && scroll.getContent() instanceof VBox sidebar) {
            return sidebar;
        }
        return null;
    }

    private static boolean keepsLeftPaneStable(OceanShellPage page) {
        return page.getSection() == OceanSection.LAUNCH;
    }

    private static void prepareContentIn(@Nullable Node root) {
        if (root == null) {
            return;
        }
        List<Node> targets = OceanAnimations.animationTargets(root);
        int delay = 0;
        for (Node target : targets) {
            VisualState stable = OceanAnimations.rememberStableState(target);
            OceanAnimations.setOpacityIfUnbound(target, 0.0);
            OceanAnimations.setTranslateYIfUnbound(
                    target,
                    stable.translateY() - CONTENT_ENTER_OFFSET);
            target.getProperties().put(DELAY_KEY, delay);
            delay += CONTENT_ENTER_STAGGER;
        }
        if (root instanceof ScrollPane) {
            VisualState stable = OceanAnimations.rememberStableState(root);
            OceanAnimations.setTranslateXIfUnbound(root, stable.translateX() + 10.0);
        }
    }

    private static Animation contentEntrance(@Nullable Node root, int baseDelay) {
        ParallelTransition entrance = new ParallelTransition();
        if (root == null) {
            return entrance;
        }
        for (Node target : OceanAnimations.animationTargets(root)) {
            int delay = baseDelay + OceanAnimations.propertyDelay(target);
            VisualState stable = OceanAnimations.rememberStableState(target);
            double distance = stable.translateY() - target.getTranslateY();
            entrance.getChildren().addAll((Animation[])new Animation[]{
                    OceanAnimations.fade(
                            target,
                            stable.opacity(),
                            CONTENT_ENTER_FADE_MILLIS,
                            delay,
                            OUT_FLUENT_WEAK),
                    OceanAnimations.layeredTranslate(target, Axis.Y, delay,
                            new MotionPart(
                                    distance * CONTENT_ENTER_LEAD_SHARE,
                                    CONTENT_ENTER_LEAD_MILLIS,
                                    OUT_FLUENT),
                            new MotionPart(
                                    distance * CONTENT_ENTER_SETTLE_SHARE,
                                    CONTENT_ENTER_SETTLE_MILLIS,
                                    OUT_BACK))});
        }
        if (root instanceof ScrollPane) {
            VisualState stable = OceanAnimations.rememberStableState(root);
            entrance.getChildren().add(OceanAnimations.translateX(root, stable.translateX(), 350, baseDelay, OUT_FLUENT));
        }
        return entrance;
    }

    private static ParallelTransition contentExit(Node root) {
        ParallelTransition exit = new ParallelTransition();
        int delay = 0;
        for (Node target : OceanAnimations.animationTargets(root)) {
            OceanAnimations.rememberStableState(target);
            exit.getChildren().addAll((Animation[])new Animation[]{OceanAnimations.fade(target, 0.0, 70, delay, Interpolator.LINEAR), OceanAnimations.translateY(target, target.getTranslateY() - 6.0, 70, delay, Interpolator.LINEAR)});
            delay += 15;
        }
        if (root instanceof ScrollPane) {
            VisualState stable = OceanAnimations.rememberStableState(root);
            exit.getChildren().add(OceanAnimations.translateX(root, stable.translateX() + 10.0, 90, 0, IN_FLUENT));
        }
        return exit;
    }

    private static List<Node> animationTargets(Node root) {
        Pane pane;
        List<Node> children;
        ScrollPane scroll;
        Node candidate;
        Node node = candidate = root instanceof ScrollPane && (scroll = (ScrollPane)root).getContent() != null ? scroll.getContent() : root;
        if (candidate instanceof Pane && !(children = OceanAnimations.visibleChildren(pane = (Pane)candidate)).isEmpty()) {
            return children;
        }
        return List.of(candidate);
    }

    private static List<Node> visibleChildren(Parent parent) {
        ArrayList<Node> children = new ArrayList<Node>();
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (!child.isManaged() || !child.isVisible()) continue;
            children.add(child);
        }
        return children;
    }

    private static int propertyDelay(Node node) {
        int n;
        Object delay = node.getProperties().get(DELAY_KEY);
        if (delay instanceof Number) {
            Number number = (Number)delay;
            n = number.intValue();
        } else {
            n = 0;
        }
        return n;
    }

    static void resetTree(Node root) {
        OceanAnimations.resetNodeVisualState(root);
        // Animation preparation only mutates the shell sidebar and the direct
        // targets returned by animationTargets(). Restoring those exact nodes
        // avoids walking large embedded native pages on every navigation.
        if (root instanceof OceanShellPage page) {
            Node left = page.getLeft();
            if (left != null) {
                OceanAnimations.resetNodeVisualState(left);
                VBox sidebar = OceanAnimations.sidebarContent(left);
                if (sidebar != null) {
                    OceanAnimations.resetNodeVisualState(sidebar);
                    for (Node item : OceanAnimations.visibleChildren(sidebar)) {
                        OceanAnimations.resetNodeVisualState(item);
                    }
                }
            }
            OceanAnimations.resetAnimationTargets(page.getCenter());
            return;
        }
        OceanAnimations.resetAnimationTargets(root);
    }

    private static void resetAnimationTargets(@Nullable Node root) {
        if (root == null) {
            return;
        }
        OceanAnimations.resetNodeVisualState(root);
        for (Node target : OceanAnimations.animationTargets(root)) {
            if (target != root) {
                OceanAnimations.resetNodeVisualState(target);
            }
        }
    }

    private static void resetNodeVisualState(Node node) {
        node.getProperties().remove(DELAY_KEY);
        Object stored = node.getProperties().remove(STABLE_VISUAL_STATE_KEY);
        if (stored instanceof VisualState stable) {
            stable.apply(node);
        }
    }

    private static VisualState rememberStableState(Node node) {
        Object stored = node.getProperties().get(STABLE_VISUAL_STATE_KEY);
        if (stored instanceof VisualState stable) {
            return stable;
        }
        VisualState stable = VisualState.capture(node);
        node.getProperties().put(STABLE_VISUAL_STATE_KEY, stable);
        return stable;
    }

    private static VisualState rememberSidebarTarget(Node node) {
        VisualState stable = OceanAnimations.rememberStableState(node);
        if (node.getStyleClass().contains("ocean-shell-sidebar-category") && stable.opacity() != 0.6) {
            stable = stable.withOpacity(0.6);
            node.getProperties().put(STABLE_VISUAL_STATE_KEY, stable);
        }
        return stable;
    }

    private static void detach(Node content, Pane destination) {
        Pane parent;
        Parent parent2 = content.getParent();
        if (parent2 instanceof Pane && (parent = (Pane)parent2) != destination) {
            parent.getChildren().remove(content);
        } else if (content.getParent() == destination) {
            destination.getChildren().remove(content);
        }
    }

    /** Restore a host after an interrupted fade/swap animation. */
    private static void stabilizeSwapHost(StackPane host) {
        host.setMouseTransparent(false);
        boolean hadStableState = host.getProperties().get(STABLE_VISUAL_STATE_KEY) instanceof VisualState;
        OceanAnimations.resetNodeVisualState(host);
        if (!hadStableState && !host.opacityProperty().isBound()) {
            // A host can be encountered before its first profile animation has
            // recorded a state. This fallback is deliberately limited to the
            // host itself; descendants retain their own CSS/control opacity.
            OceanAnimations.setOpacityIfUnbound(host, 1.0);
        }
        if (host.getChildren().isEmpty()) {
            return;
        }
        Node visible = host.getChildren().get(0);
        double opacity = visible.getOpacity();
        for (Node child : host.getChildren()) {
            if (child.getOpacity() >= opacity) {
                visible = child;
                opacity = child.getOpacity();
            }
        }
        host.getChildren().setAll(visible);
        OceanAnimations.resetTree(visible);
    }

    private static boolean isSelectedListItem(Node node) {
        return node.getStyleClass().contains("ocean-shell-sidebar-item-active") || node.getStyleClass().contains("ocean-account-row-selected") || node.getStyleClass().contains("ocean-profile-type-option-selected");
    }

    private static void animateScale(Node node, double value, int millis, int delay, Interpolator interpolator) {
        OceanAnimations.stopStoredAnimation(node, SCALE_ANIMATION_KEY);
        Animation transition = OceanAnimations.scale(node, value, millis, delay, interpolator);
        OceanAnimations.storeAnimation(node, SCALE_ANIMATION_KEY, transition, () -> {});
        transition.play();
    }

    private static void animateAdditiveScale(Node node, MotionPart ... parts) {
        OceanAnimations.stopStoredAnimation(node, SCALE_ANIMATION_KEY);
        Animation transition = OceanAnimations.layeredScale(node, 0, parts);
        OceanAnimations.storeAnimation(node, SCALE_ANIMATION_KEY, transition, () -> {});
        transition.play();
    }

    private static Animation animateFade(Node node, double value, int millis) {
        OceanAnimations.stopStoredAnimation(node, FADE_ANIMATION_KEY);
        Animation transition = OceanAnimations.fade(node, value, millis, 0, Interpolator.LINEAR);
        OceanAnimations.storeAnimation(node, FADE_ANIMATION_KEY, transition, () -> {});
        transition.play();
        return transition;
    }

    private static void storeAnimation(Node node, String key, Animation animation, Runnable cleanup) {
        OceanAnimations.storeAnimation(node, key, animation, cleanup, null);
    }

    private static void storeAnimation(Node node, String key, Animation animation, Runnable cleanup, @Nullable Runnable cancellationCleanup) {
        node.getProperties().put(key, animation);
        if (cancellationCleanup != null) {
            node.getProperties().put(key + CANCELLATION_CLEANUP_SUFFIX, cancellationCleanup);
        } else {
            node.getProperties().remove(key + CANCELLATION_CLEANUP_SUFFIX);
        }
        animation.setOnFinished(event -> {
            if (node.getProperties().get(key) == animation) {
                node.getProperties().remove(key);
                node.getProperties().remove(key + CANCELLATION_CLEANUP_SUFFIX);
                cleanup.run();
            }
        });
    }

    private static void stopStoredAnimation(Node node, String key) {
        Object stored = node.getProperties().remove(key);
        Object cancellationCleanup = node.getProperties().remove(key + CANCELLATION_CLEANUP_SUFFIX);
        if (stored instanceof Animation) {
            Animation animation = (Animation)stored;
            animation.stop();
        }
        if (cancellationCleanup instanceof Runnable cleanup) {
            cleanup.run();
        }
    }

    /**
     * JavaFX throws when a bound property is written through a setter (and the
     * stock *Transition classes do exactly that on every pulse). Keep all
     * writes behind these helpers so CSS/control-owned bindings remain intact.
     */
    private static void setOpacityIfUnbound(Node node, double value) {
        if (!node.opacityProperty().isBound()) {
            node.setOpacity(value);
        }
    }

    private static void setTranslateXIfUnbound(Node node, double value) {
        if (!node.translateXProperty().isBound()) {
            node.setTranslateX(value);
        }
    }

    private static void setTranslateYIfUnbound(Node node, double value) {
        if (!node.translateYProperty().isBound()) {
            node.setTranslateY(value);
        }
    }

    private static void setScaleXIfUnbound(Node node, double value) {
        if (!node.scaleXProperty().isBound()) {
            node.setScaleX(value);
        }
    }

    private static void setScaleYIfUnbound(Node node, double value) {
        if (!node.scaleYProperty().isBound()) {
            node.setScaleY(value);
        }
    }

    private static Animation fade(Node node, double value, int millis, int delay, Interpolator interpolator) {
        if (node.opacityProperty().isBound()) {
            return OceanAnimations.delayOnly(millis, delay);
        }
        return new SafePropertyTransition(node, Property.OPACITY, value, value, millis, delay, interpolator);
    }

    private static Animation translateX(Node node, double value, int millis, int delay, Interpolator interpolator) {
        if (node.translateXProperty().isBound()) {
            return OceanAnimations.delayOnly(millis, delay);
        }
        return new SafePropertyTransition(node, Property.TRANSLATE_X, value, value, millis, delay, interpolator);
    }

    private static Animation translateY(Node node, double value, int millis, int delay, Interpolator interpolator) {
        if (node.translateYProperty().isBound()) {
            return OceanAnimations.delayOnly(millis, delay);
        }
        return new SafePropertyTransition(node, Property.TRANSLATE_Y, value, value, millis, delay, interpolator);
    }

    private static Animation scale(Node node, double value, int millis, int delay, Interpolator interpolator) {
        return OceanAnimations.scale(node, value, value, millis, delay, interpolator);
    }

    private static Animation scale(Node node, double valueX, double valueY, int millis, int delay, Interpolator interpolator) {
        if (node.scaleXProperty().isBound() && node.scaleYProperty().isBound()) {
            return OceanAnimations.delayOnly(millis, delay);
        }
        return new SafePropertyTransition(node, Property.SCALE, valueX, valueY, millis, delay, interpolator);
    }

    private static Animation layeredTranslate(Node node, Axis axis, int delay, MotionPart ... parts) {
        if ((axis == Axis.X && node.translateXProperty().isBound())
                || (axis == Axis.Y && node.translateYProperty().isBound())) {
            return OceanAnimations.delayOnly(OceanAnimations.motionDuration(parts), delay);
        }
        return new LayeredMotionTransition(node, axis, delay, parts);
    }

    private static Animation layeredScale(Node node, int delay, MotionPart ... parts) {
        if (node.scaleXProperty().isBound() && node.scaleYProperty().isBound()) {
            return OceanAnimations.delayOnly(OceanAnimations.motionDuration(parts), delay);
        }
        return new LayeredMotionTransition(node, Axis.SCALE, delay, parts);
    }

    private static Animation delayOnly(int millis, int delay) {
        PauseTransition transition = new PauseTransition(Duration.millis(Math.max(0, millis)));
        transition.setDelay(Duration.millis(Math.max(0, delay)));
        return transition;
    }

    private static int motionDuration(MotionPart ... parts) {
        int longest = 1;
        for (MotionPart part : parts) {
            longest = Math.max(longest, part.millis());
        }
        return longest;
    }

    private static Interpolator fluentIn(final double power) {
        return new Interpolator(){

            @Override
            protected double curve(double value) {
                return Math.pow(OceanAnimations.clamp(value), power);
            }
        };
    }

    private static Interpolator fluentOut(final double power) {
        return new Interpolator(){

            @Override
            protected double curve(double value) {
                return 1.0 - Math.pow(1.0 - OceanAnimations.clamp(value), power);
            }
        };
    }

    private static Interpolator backOut(final double power) {
        return new Interpolator(){

            @Override
            protected double curve(double value) {
                double clamped = OceanAnimations.clamp(value);
                return 1.0 - Math.pow(1.0 - clamped, power) * Math.cos(4.71238898038469 * clamped);
            }
        };
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static enum Axis {
        X,
        Y,
        SCALE;

    }

    private static enum Property {
        OPACITY,
        TRANSLATE_X,
        TRANSLATE_Y,
        SCALE;

    }

    private record MotionPart(double distance, int millis, Interpolator interpolator) {
    }

    /**
     * Stable visual values captured before a page animation mutates a node.
     * Keeping this on the node (rather than assuming opacity 1 / transforms 0)
     * preserves CSS-defined values such as the account icon's 0.72 opacity and
     * the shell category label's intentional 0.6 opacity.
     */
    private record VisualState(double opacity, double translateX, double translateY,
                               double scaleX, double scaleY) {

        private static VisualState capture(Node node) {
            return new VisualState(node.getOpacity(), node.getTranslateX(), node.getTranslateY(), node.getScaleX(), node.getScaleY());
        }

        private VisualState withOpacity(double value) {
            return new VisualState(value, this.translateX, this.translateY, this.scaleX, this.scaleY);
        }

        private void apply(Node node) {
            OceanAnimations.setOpacityIfUnbound(node, this.opacity);
            OceanAnimations.setTranslateXIfUnbound(node, this.translateX);
            OceanAnimations.setTranslateYIfUnbound(node, this.translateY);
            OceanAnimations.setScaleXIfUnbound(node, this.scaleX);
            OceanAnimations.setScaleYIfUnbound(node, this.scaleY);
        }
    }

    /**
     * Property transition equivalent to JavaFX's stock transitions, but with
     * a bound-property check on every pulse. A binding can be installed after
     * an animation is created, so checking only in the factory is not enough.
     */
    private static final class SafePropertyTransition
    extends Transition {
        private final Node node;
        private final Property property;
        private final double targetX;
        private final double targetY;
        private final int duration;
        private double startX;
        private double startY;
        private boolean captured;

        private SafePropertyTransition(Node node, Property property, double targetX,
                                       double targetY, int millis, int delay,
                                       Interpolator interpolator) {
            this.node = node;
            this.property = property;
            this.targetX = targetX;
            this.targetY = targetY;
            this.duration = Math.max(0, millis);
            this.setCycleDuration(Duration.millis(this.duration));
            this.setDelay(Duration.millis(Math.max(0, delay)));
            this.setInterpolator(interpolator);
            this.statusProperty().addListener((observable, oldStatus, newStatus) -> {
                if (newStatus == Animation.Status.RUNNING && oldStatus == Animation.Status.STOPPED) {
                    this.captureStart();
                }
            });
        }

        @Override
        protected void interpolate(double fraction) {
            // The status listener normally captures at play/sync time. Keep a
            // lazy fallback for jumpTo() calls made before the first play.
            if (!this.captured) {
                this.captureStart();
            }
            double valueX = this.startX + (this.targetX - this.startX) * fraction;
            double valueY = this.startY + (this.targetY - this.startY) * fraction;
            switch (this.property) {
                case OPACITY -> OceanAnimations.setOpacityIfUnbound(this.node, OceanAnimations.clamp(valueX));
                case TRANSLATE_X -> OceanAnimations.setTranslateXIfUnbound(this.node, valueX);
                case TRANSLATE_Y -> OceanAnimations.setTranslateYIfUnbound(this.node, valueX);
                case SCALE -> {
                    OceanAnimations.setScaleXIfUnbound(this.node, valueX);
                    OceanAnimations.setScaleYIfUnbound(this.node, valueY);
                }
            }
        }

        private void captureStart() {
            this.startX = switch (this.property) {
                case OPACITY -> this.node.getOpacity();
                case TRANSLATE_X -> this.node.getTranslateX();
                case TRANSLATE_Y -> this.node.getTranslateY();
                case SCALE -> this.node.getScaleX();
            };
            this.startY = this.property == Property.SCALE ? this.node.getScaleY() : this.startX;
            this.captured = true;
        }
    }

    private static final class LayeredMotionTransition
    extends Transition {
        private final Node node;
        private final Axis axis;
        private final MotionPart[] parts;
        private final double startX;
        private final double startY;
        private final int duration;

        private LayeredMotionTransition(Node node, Axis axis, int delay, MotionPart ... parts) {
            this.node = node;
            this.axis = axis;
            this.parts = parts;
            this.startX = switch (axis) {
                case X -> node.getTranslateX();
                case Y -> node.getTranslateY();
                case SCALE -> node.getScaleX();
            };
            this.startY = axis == Axis.SCALE ? node.getScaleY() : this.startX;
            this.duration = OceanAnimations.motionDuration(parts);
            this.setCycleDuration(Duration.millis(this.duration));
            this.setDelay(Duration.millis(Math.max(0, delay)));
        }

        @Override
        protected void interpolate(double fraction) {
            double elapsed = (double)this.duration * fraction;
            double value = this.startX;
            for (MotionPart part : this.parts) {
                double progress = OceanAnimations.clamp(elapsed / (double)part.millis());
                value += part.distance() * (double)part.interpolator().interpolate(0, 1, progress);
            }
            switch (this.axis) {
                case X -> OceanAnimations.setTranslateXIfUnbound(this.node, value);
                case Y -> OceanAnimations.setTranslateYIfUnbound(this.node, value);
                case SCALE -> {
                    double scaleValueY = this.startY;
                    for (MotionPart part : this.parts) {
                        double progress = OceanAnimations.clamp(elapsed / (double)part.millis());
                        scaleValueY += part.distance() * (double)part.interpolator().interpolate(0, 1, progress);
                    }
                    OceanAnimations.setScaleXIfUnbound(this.node, value);
                    OceanAnimations.setScaleYIfUnbound(this.node, scaleValueY);
                }
            }
        }
    }
}
