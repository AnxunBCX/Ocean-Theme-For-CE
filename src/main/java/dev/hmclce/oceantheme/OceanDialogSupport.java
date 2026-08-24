package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXDialog;
import com.jfoenix.controls.JFXDialogLayout;
import com.jfoenix.controls.events.JFXDialogEvent;
import javafx.animation.Animation;
import javafx.animation.Transition;
import javafx.event.Event;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.DialogUtils;
import org.jackhuang.hmcl.ui.construct.JFXDialogPane;
import org.jackhuang.hmcl.ui.construct.MessageDialogPane;
import org.jackhuang.hmcl.ui.construct.TaskExecutorDialogPane;

import java.util.List;

/** Implements PCL Nex MyMsg's exact non-scaling dialog motion. */
public final class OceanDialogSupport {
    private static final String PREFIX = OceanDialogSupport.class.getName() + ".";
    private static final String CONTENT_ANIMATION_KEY = PREFIX + "contentAnimation";
    private static final String OVERLAY_ANIMATION_KEY = PREFIX + "overlayAnimation";
    private static final String MOTION_STATE_KEY = PREFIX + "motionState";
    private static final String CLOSING_KEY = PREFIX + "closing";
    private static final String BYPASS_CLOSE_KEY = PREFIX + "bypassClose";
    private static final String IMMEDIATE_DIALOG_CLOSE_KEY = PREFIX + "immediateDialogClose";
    private static final String DIALOG_CLOSING_KEY = PREFIX + "dialogClosing";
    private static final String MESSAGE_TYPE_KEY = PREFIX + "messageType";
    private static final String ORIGINAL_BACKGROUND_KEY = PREFIX + "originalBackground";
    private static final String ORIGINAL_MESSAGE_SPACING_KEY = PREFIX + "originalMessageSpacing";
    private static final String ORIGINAL_MANAGED_KEY = PREFIX + "originalManaged";
    private static final String ORIGINAL_VISIBLE_KEY = PREFIX + "originalVisible";
    private static final String ORIGINAL_PADDING_KEY = PREFIX + "originalPadding";
    private static final String ORIGINAL_MIN_WIDTH_KEY = PREFIX + "originalMinWidth";

    private static final double NORMAL_OVERLAY_ALPHA = 90.0 / 255.0;
    private static final double WARNING_OVERLAY_ALPHA = 140.0 / 255.0;

    private OceanDialogSupport() {
    }

    public static void markMessageType(Node node, MessageDialogPane.MessageType type) {
        node.getProperties().put(MESSAGE_TYPE_KEY, type);
    }

    /** Called after JFoenix has created its own CENTER animation. */
    public static Transition installDialogAnimation(JFXDialog dialog, StackPane contentHolder) {
        rememberOriginalBackground(dialog);
        addStyleClass(dialog, "ocean-dialog-overlay");

        // CENTER mutates scale to 0.8 before returning. MyMsg never scales.
        contentHolder.setScaleX(1.0);
        contentHolder.setScaleY(1.0);
        contentHolder.setTranslateX(0.0);
        contentHolder.setTranslateY(0.0);
        contentHolder.setOpacity(1.0);
        dialog.setOpacity(1.0);
        setOverlayColor(dialog, Color.TRANSPARENT);

        OverlayEntranceTransition transition = new OverlayEntranceTransition(dialog);
        transition.setOnFinished(event -> {
            setOverlayColor(dialog, desiredOverlayColor(dialog));
            Event.fireEvent(dialog, new JFXDialogEvent(JFXDialogEvent.OPENED));
        });
        return transition;
    }

    public static void installDialogWithoutAnimation(JFXDialog dialog, StackPane contentHolder) {
        rememberOriginalBackground(dialog);
        addStyleClass(dialog, "ocean-dialog-overlay");
        contentHolder.setScaleX(1.0);
        contentHolder.setScaleY(1.0);
        contentHolder.setTranslateX(0.0);
        contentHolder.setTranslateY(0.0);
        contentHolder.setOpacity(1.0);
        setOverlayColor(dialog, desiredOverlayColor(dialog));
    }

    public static void restoreDialog(JFXDialog dialog) {
        stopStoredAnimation(dialog, OVERLAY_ANIMATION_KEY);
        Object original = dialog.getProperties().remove(ORIGINAL_BACKGROUND_KEY);
        if (original instanceof Background background) {
            dialog.setBackground(background);
        }
        dialog.getStyleClass().remove("ocean-dialog-overlay");
    }

    /** Runs before the node is placed on screen, preventing a one-frame flash. */
    public static void prepareContent(Node content) {
        if (!OceanThemeInstaller.isOceanMode()) {
            restoreContent(content);
            return;
        }

        decorateContent(content);
        stopStoredAnimation(content, CONTENT_ANIMATION_KEY);
        cleanupMotion(content);

        if (!OceanMotion.isEnabled() || content.opacityProperty().isBound()) {
            return;
        }

        MotionState state = new MotionState(content, content.getOpacity());
        content.getProperties().put(MOTION_STATE_KEY, state);
        content.setOpacity(0.0);
        state.translate.setY(40.0);
        state.rotate.setAngle(-4.0);
        state.updatePivot();
    }

    /** Runs after JFXDialogPane has pushed the content. */
    public static void playContentEntrance(JFXDialogPane pane, Node content) {
        if (!OceanThemeInstaller.isOceanMode()) {
            restoreContent(content);
            return;
        }

        JFXDialog dialog = parentDialog(content);
        if (!OceanMotion.isEnabled()) {
            cleanupMotion(content);
            if (dialog != null) {
                setOverlayColor(dialog, desiredOverlayColor(dialog));
            }
            return;
        }

        Object value = content.getProperties().get(MOTION_STATE_KEY);
        if (value instanceof MotionState state) {
            DialogEntranceTransition entrance = new DialogEntranceTransition(content, state);
            content.getProperties().put(CONTENT_ANIMATION_KEY, entrance);
            entrance.setOnFinished(event -> {
                if (content.getProperties().get(CONTENT_ANIMATION_KEY) == entrance) {
                    content.getProperties().remove(CONTENT_ANIMATION_KEY);
                    cleanupMotion(content);
                }
            });
            entrance.play();
        }

        // The first push shares the overlay entrance started by JFXDialog.
        if (dialog != null && pane.size() > 1) {
            animateOverlayTo(dialog, desiredOverlayColor(dialog), 200);
        }
    }

    /** Intercepts DialogUtils.close for both stacked and final dialogs. */
    public static boolean interceptClose(Node content) {
        if (!OceanThemeInstaller.isOceanMode() || !OceanMotion.isEnabled()) {
            return false;
        }
        if (Boolean.TRUE.equals(content.getProperties().remove(BYPASS_CLOSE_KEY))) {
            return false;
        }
        if (Boolean.TRUE.equals(content.getProperties().get(CLOSING_KEY))) {
            return true;
        }

        JFXDialogPane pane = parentPane(content);
        JFXDialog dialog = parentDialog(content);
        if (pane == null || dialog == null || pane.peek().orElse(null) != content) {
            return false;
        }

        content.getProperties().put(CLOSING_KEY, Boolean.TRUE);
        dialog.getProperties().put(DIALOG_CLOSING_KEY, Boolean.TRUE);
        stopStoredAnimation(content, CONTENT_ANIMATION_KEY);
        MotionState state = motionState(content);
        boolean finalDialog = pane.size() == 1;

        DialogExitTransition exit = new DialogExitTransition(content, state, dialog, finalDialog);
        content.getProperties().put(CONTENT_ANIMATION_KEY, exit);
        exit.setOnFinished(event -> {
            content.getProperties().remove(CONTENT_ANIMATION_KEY);
            content.getProperties().put(BYPASS_CLOSE_KEY, Boolean.TRUE);
            if (finalDialog) {
                dialog.getProperties().put(IMMEDIATE_DIALOG_CLOSE_KEY, Boolean.TRUE);
            }

            try {
                DialogUtils.close(content);
            } finally {
                content.getProperties().remove(CLOSING_KEY);
                content.getProperties().remove(BYPASS_CLOSE_KEY);
                dialog.getProperties().remove(DIALOG_CLOSING_KEY);
                cleanupMotion(content);
                if (!finalDialog && !pane.isEmpty()) {
                    animateOverlayTo(dialog, desiredOverlayColor(dialog), 200);
                }
            }
        });
        exit.play();
        return true;
    }

    /** Routes direct JFoenix closes through the same Ocean Theme card exit. */
    public static boolean interceptDialogClose(JFXDialog dialog) {
        if (!OceanThemeInstaller.isOceanMode() || !OceanMotion.isEnabled()) {
            return false;
        }
        if (!(dialog.getContent() instanceof JFXDialogPane pane)) {
            return false;
        }

        Node content = pane.peek().orElse(null);
        return content != null && interceptClose(content);
    }

    /** Makes JFXDialog.close do bookkeeping only after our asymmetric exit. */
    public static boolean consumeImmediateDialogClose(JFXDialog dialog) {
        return Boolean.TRUE.equals(dialog.getProperties().remove(IMMEDIATE_DIALOG_CLOSE_KEY));
    }

    /** Checks if a dialog is currently in the closing state. */
    public static boolean isDialogClosing(JFXDialog dialog) {
        return Boolean.TRUE.equals(dialog.getProperties().get(DIALOG_CLOSING_KEY));
    }

    public static void restoreTree(Node node) {
        stopStoredAnimation(node, CONTENT_ANIMATION_KEY);
        stopStoredAnimation(node, OVERLAY_ANIMATION_KEY);
        cleanupMotion(node);
        restoreContent(node);
        if (node instanceof JFXDialog dialog) {
            restoreDialog(dialog);
        }
        if (node instanceof Parent parent) {
            for (Node child : List.copyOf(parent.getChildrenUnmodifiable())) {
                restoreTree(child);
            }
        }
    }

    private static void decorateContent(Node content) {
        addStyleClass(content, "ocean-dialog-card");

        if (content instanceof MessageDialogPane message) {
            addStyleClass(content, "ocean-message-dialog");
            MessageDialogPane.MessageType type = messageType(content);
            if (type == MessageDialogPane.MessageType.WARNING) {
                addStyleClass(content, "ocean-warning-dialog");
            } else if (type == MessageDialogPane.MessageType.ERROR) {
                addStyleClass(content, "ocean-error-dialog");
            }
            if (!message.getChildren().isEmpty()) {
                Node graphic = message.getChildren().get(0);
                graphic.getProperties().putIfAbsent(ORIGINAL_MANAGED_KEY, graphic.isManaged());
                graphic.getProperties().putIfAbsent(ORIGINAL_VISIBLE_KEY, graphic.isVisible());
                graphic.setManaged(false);
                graphic.setVisible(false);
            }
            message.getProperties().putIfAbsent(ORIGINAL_MESSAGE_SPACING_KEY, message.getSpacing());
            message.setSpacing(0.0);
        } else if (content instanceof TaskExecutorDialogPane taskDialog) {
            addStyleClass(content, "ocean-task-dialog");
            decorateTaskDialog(taskDialog);
        } else if (content instanceof JFXDialogLayout) {
            addStyleClass(content, "ocean-layout-dialog");
        }
        decorateDialogActions(content, false);
    }

    private static void decorateDialogActions(Node node, boolean insideActions) {
        boolean actionContainer = insideActions || node.getStyleClass().contains("jfx-layout-actions");
        if (node instanceof FlowPane && node.getStyleClass().contains("jfx-layout-actions")) {
            addStyleClass(node, "ocean-dialog-flow-actions");
        } else if (node instanceof HBox && actionContainer && containsButton(node)) {
            addStyleClass(node, "ocean-dialog-button-row");
        }
        if (node instanceof ButtonBase button && actionContainer && !button.minWidthProperty().isBound()) {
            button.getProperties().putIfAbsent(ORIGINAL_MIN_WIDTH_KEY, button.getMinWidth());
            button.setMinWidth(Region.USE_PREF_SIZE);
            addStyleClass(button, "ocean-dialog-action-button");
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                decorateDialogActions(child, actionContainer);
            }
        }
    }

    private static boolean containsButton(Node node) {
        if (node instanceof ButtonBase) {
            return true;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                if (containsButton(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void decorateTaskDialog(TaskExecutorDialogPane dialog) {
        if (dialog.getCenter() instanceof VBox center) {
            addStyleClass(center, "ocean-task-dialog-center");
            center.getProperties().putIfAbsent(ORIGINAL_PADDING_KEY, center.getPadding());
            if (!center.getChildren().isEmpty() && center.getChildren().get(0) instanceof Label title) {
                addStyleClass(title, "ocean-dialog-title");
                title.setMaxWidth(Double.MAX_VALUE);
            }
        }
        if (dialog.getBottom() instanceof BorderPane bottom) {
            addStyleClass(bottom, "ocean-task-dialog-actions");
            bottom.getProperties().putIfAbsent(ORIGINAL_PADDING_KEY, bottom.getPadding());
        }
    }

    private static void restoreContent(Node content) {
        content.getStyleClass().removeAll(
                "ocean-dialog-card", "ocean-message-dialog", "ocean-warning-dialog", "ocean-error-dialog",
                "ocean-task-dialog", "ocean-layout-dialog", "ocean-dialog-title", "ocean-task-dialog-center",
                "ocean-task-dialog-actions", "ocean-dialog-flow-actions", "ocean-dialog-button-row",
                "ocean-dialog-action-button");
        restoreDialogActions(content);

        if (content instanceof MessageDialogPane message) {
            if (!message.getChildren().isEmpty()) {
                restoreVisibility(message.getChildren().get(0));
            }
            Object spacing = message.getProperties().remove(ORIGINAL_MESSAGE_SPACING_KEY);
            if (spacing instanceof Number number) {
                message.setSpacing(number.doubleValue());
            }
        }
        if (content instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                child.getStyleClass().removeAll(
                        "ocean-dialog-title", "ocean-task-dialog-center", "ocean-task-dialog-actions");
                restoreVisibility(child);
                Object padding = child.getProperties().remove(ORIGINAL_PADDING_KEY);
                if (padding instanceof Insets insets) {
                    if (child instanceof VBox box) {
                        box.setPadding(insets);
                    } else if (child instanceof BorderPane pane) {
                        pane.setPadding(insets);
                    }
                }
            }
        }
    }

    private static void restoreDialogActions(Node node) {
        node.getStyleClass().removeAll(
                "ocean-dialog-flow-actions", "ocean-dialog-button-row", "ocean-dialog-action-button");
        Object minWidth = node.getProperties().remove(ORIGINAL_MIN_WIDTH_KEY);
        if (minWidth instanceof Number number && node instanceof Region region
                && !region.minWidthProperty().isBound()) {
            region.setMinWidth(number.doubleValue());
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                restoreDialogActions(child);
            }
        }
    }

    private static void restoreVisibility(Node node) {
        Object managed = node.getProperties().remove(ORIGINAL_MANAGED_KEY);
        if (managed instanceof Boolean value) {
            node.setManaged(value);
        }
        Object visible = node.getProperties().remove(ORIGINAL_VISIBLE_KEY);
        if (visible instanceof Boolean value) {
            node.setVisible(value);
        }
    }

    private static void rememberOriginalBackground(JFXDialog dialog) {
        dialog.getProperties().putIfAbsent(ORIGINAL_BACKGROUND_KEY, dialog.getBackground());
    }

    private static void animateOverlayTo(JFXDialog dialog, Color target, int millis) {
        stopStoredAnimation(dialog, OVERLAY_ANIMATION_KEY);
        Color start = currentOverlayColor(dialog);
        ColorTransition transition = new ColorTransition(dialog, start, target, millis);
        dialog.getProperties().put(OVERLAY_ANIMATION_KEY, transition);
        transition.setOnFinished(event -> {
            if (dialog.getProperties().get(OVERLAY_ANIMATION_KEY) == transition) {
                dialog.getProperties().remove(OVERLAY_ANIMATION_KEY);
                setOverlayColor(dialog, target);
            }
        });
        transition.play();
    }

    private static MotionState motionState(Node content) {
        Object existing = content.getProperties().get(MOTION_STATE_KEY);
        if (existing instanceof MotionState state) {
            return state;
        }
        MotionState state = new MotionState(content, content.opacityProperty().isBound() ? 1.0 : content.getOpacity());
        content.getProperties().put(MOTION_STATE_KEY, state);
        return state;
    }

    private static void cleanupMotion(Node content) {
        Object value = content.getProperties().remove(MOTION_STATE_KEY);
        if (!(value instanceof MotionState state)) {
            return;
        }
        if (!content.opacityProperty().isBound()) {
            content.setOpacity(state.baseOpacity);
        }
        content.getTransforms().remove(state.translate);
        content.getTransforms().remove(state.rotate);
    }

    private static void stopStoredAnimation(Node node, String key) {
        Object value = node.getProperties().remove(key);
        if (value instanceof Animation animation) {
            animation.stop();
        }
    }

    private static JFXDialogPane parentPane(Node content) {
        Object value = content.getProperties().get(DialogUtils.PROPERTY_PARENT_PANE_REF);
        return value instanceof JFXDialogPane pane ? pane : null;
    }

    private static JFXDialog parentDialog(Node content) {
        Object value = content.getProperties().get(DialogUtils.PROPERTY_PARENT_DIALOG_REF);
        return value instanceof JFXDialog dialog ? dialog : null;
    }

    private static Color desiredOverlayColor(JFXDialog dialog) {
        Node top = null;
        if (dialog.getContent() instanceof JFXDialogPane pane) {
            top = pane.peek().orElse(null);
        }
        return isDangerMessage(top)
                ? Color.rgb(80, 0, 0, WARNING_OVERLAY_ALPHA)
                : Color.rgb(0, 0, 0, NORMAL_OVERLAY_ALPHA);
    }

    private static MessageDialogPane.MessageType messageType(Node node) {
        Object value = node.getProperties().get(MESSAGE_TYPE_KEY);
        return value instanceof MessageDialogPane.MessageType type ? type : null;
    }

    private static boolean isDangerMessage(Node node) {
        MessageDialogPane.MessageType type = node == null ? null : messageType(node);
        return type == MessageDialogPane.MessageType.WARNING
                || type == MessageDialogPane.MessageType.ERROR;
    }

    private static Color currentOverlayColor(JFXDialog dialog) {
        Background background = dialog.getBackground();
        if (background != null && !background.getFills().isEmpty()) {
            Paint fill = background.getFills().get(0).getFill();
            if (fill instanceof Color color) {
                return color;
            }
        }
        return Color.TRANSPARENT;
    }

    private static void setOverlayColor(JFXDialog dialog, Color color) {
        dialog.setBackground(new Background(new BackgroundFill(color, CornerRadii.EMPTY, Insets.EMPTY)));
    }

    private static Color interpolateColor(Color start, Color end, double progress) {
        double p = clamp(progress);
        return new Color(
                start.getRed() + (end.getRed() - start.getRed()) * p,
                start.getGreen() + (end.getGreen() - start.getGreen()) * p,
                start.getBlue() + (end.getBlue() - start.getBlue()) * p,
                start.getOpacity() + (end.getOpacity() - start.getOpacity()) * p);
    }

    private static void addStyleClass(Node node, String styleClass) {
        if (!node.getStyleClass().contains(styleClass)) {
            node.getStyleClass().add(styleClass);
        }
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static double fluentIn(double value, double power) {
        return Math.pow(clamp(value), power);
    }

    private static double fluentOut(double value, double power) {
        return 1.0 - Math.pow(1.0 - clamp(value), power);
    }

    private static double backOut(double value, double power) {
        double t = clamp(value);
        return 1.0 - Math.pow(1.0 - t, power) * Math.cos(1.5 * Math.PI * t);
    }

    private static final class MotionState {
        private final double baseOpacity;
        private final Translate translate = new Translate();
        private final Rotate rotate = new Rotate();
        private final Node node;

        private MotionState(Node node, double baseOpacity) {
            this.node = node;
            this.baseOpacity = baseOpacity;
            node.getTransforms().addAll(translate, rotate);
            updatePivot();
        }

        private void updatePivot() {
            rotate.setPivotX(node.getLayoutBounds().getMinX());
            rotate.setPivotY(node.getLayoutBounds().getMinY() + node.getLayoutBounds().getHeight() * 0.5);
        }
    }

    private static final class OverlayEntranceTransition extends Transition {
        private final JFXDialog dialog;

        private OverlayEntranceTransition(JFXDialog dialog) {
            this.dialog = dialog;
            setCycleDuration(Duration.millis(200.0));
        }

        @Override
        protected void interpolate(double fraction) {
            // JFoenix normally toggles these properties from its own CENTER
            // transition.  We replace that transition entirely, including on
            // systems where HMCL selected NONE because reduced motion is on.
            dialog.setVisible(true);
            dialog.setOpacity(1.0);
            setOverlayColor(dialog, interpolateColor(Color.TRANSPARENT, desiredOverlayColor(dialog), fraction));
        }
    }

    private static final class DialogEntranceTransition extends Transition {
        private final Node content;
        private final MotionState state;

        private DialogEntranceTransition(Node content, MotionState state) {
            this.content = content;
            this.state = state;
            setCycleDuration(Duration.millis(360.0));
        }

        @Override
        protected void interpolate(double fraction) {
            double elapsed = clamp(fraction) * 360.0;
            double opacityProgress = clamp((elapsed - 60.0) / 120.0);
            double motionProgress = clamp((elapsed - 60.0) / 300.0);
            if (!content.opacityProperty().isBound()) {
                content.setOpacity(state.baseOpacity * opacityProgress);
            }
            state.translate.setY(40.0 * (1.0 - backOut(motionProgress, 2.0)));
            state.rotate.setAngle(-4.0 * (1.0 - fluentOut(motionProgress, 2.0)));
            state.updatePivot();
        }
    }

    private static final class DialogExitTransition extends Transition {
        private final Node content;
        private final MotionState state;
        private final JFXDialog dialog;
        private final boolean finalDialog;
        private final double startOpacity;
        private final double startY;
        private final double startAngle;
        private final Color startOverlay;

        private DialogExitTransition(Node content, MotionState state, JFXDialog dialog, boolean finalDialog) {
            this.content = content;
            this.state = state;
            this.dialog = dialog;
            this.finalDialog = finalDialog;
            this.startOpacity = content.opacityProperty().isBound() ? 1.0 : content.getOpacity();
            this.startY = state.translate.getY();
            this.startAngle = state.rotate.getAngle();
            this.startOverlay = currentOverlayColor(dialog);
            setCycleDuration(Duration.millis(finalDialog ? 230.0 : 150.0));
        }

        @Override
        protected void interpolate(double fraction) {
            double duration = finalDialog ? 230.0 : 150.0;
            double elapsed = clamp(fraction) * duration;
            double cardProgress = clamp(elapsed / 150.0);
            double opacityProgress = clamp((elapsed - 20.0) / 80.0);

            if (!content.opacityProperty().isBound()) {
                content.setOpacity(startOpacity * (1.0 - opacityProgress));
            }
            state.translate.setY(startY + (20.0 - startY) * fluentOut(cardProgress, 3.0));
            state.rotate.setAngle(startAngle + (6.0 - startAngle) * fluentIn(cardProgress, 2.0));
            state.updatePivot();

            if (finalDialog) {
                double overlayProgress = fluentOut((elapsed - 30.0) / 200.0, 2.0);
                setOverlayColor(dialog, interpolateColor(startOverlay, Color.TRANSPARENT, overlayProgress));
            }
        }
    }

    private static final class ColorTransition extends Transition {
        private final JFXDialog dialog;
        private final Color start;
        private final Color end;

        private ColorTransition(JFXDialog dialog, Color start, Color end, int millis) {
            this.dialog = dialog;
            this.start = start;
            this.end = end;
            setCycleDuration(Duration.millis(Math.max(1, millis)));
        }

        @Override
        protected void interpolate(double fraction) {
            setOverlayColor(dialog, interpolateColor(start, end, fluentOut(fraction, 2.0)));
        }
    }
}
