package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXSpinner;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.SkinBase;
import javafx.scene.layout.StackPane;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.animation.ContainerAnimations;
import org.jackhuang.hmcl.ui.animation.TransitionPane;
import org.jackhuang.hmcl.ui.construct.SpinnerPane;

/** A source-equivalent SpinnerPane skin that swaps only full-page spinners. */
public final class OceanSpinnerPaneSkin extends SkinBase<SpinnerPane> {
    private final TransitionPane root = new TransitionPane();
    private StackPane contentPane;
    private StackPane spinnerPane;
    private StackPane failedPane;
    private Label failedReasonLabel;

    public OceanSpinnerPaneSkin(SpinnerPane control) {
        super(control);
        root.setClip(null);
        updateContent();
        getChildren().setAll(root);
    }

    public void updateContent() {
        SpinnerPane control = getSkinnable();
        Node nextContent;

        if (control.isLoading()) {
            if (spinnerPane == null) {
                // Keep a native spinner as the reversible baseline. The shared
                // Ocean Theme loading card replaces it only for page-sized panes.
                spinnerPane = new StackPane(new JFXSpinner());
                spinnerPane.getStyleClass().add("notice-pane");
            }
            if (!OceanThemeInstaller.isOceanMode() || isCompact(control)) {
                OceanLoadingSupport.restore(spinnerPane);
            } else {
                OceanLoadingSupport.install(spinnerPane);
            }
            nextContent = spinnerPane;

            // Hide other panels to prevent white bar artifacts
            if (failedPane != null) {
                failedPane.setVisible(false);
                failedPane.setManaged(false);
            }
        } else if (control.getFailedReason() != null) {
            if (failedPane == null) {
                failedReasonLabel = new Label();
                failedPane = new StackPane(failedReasonLabel);
                failedPane.getStyleClass().add("notice-pane");
                FXUtils.onClicked(failedPane,
                        () -> control.fireEvent(new Event(SpinnerPane.FAILED_ACTION)));
            }
            failedReasonLabel.setText(control.getFailedReason());
            nextContent = failedPane;

            // Clean up and hide spinner pane
            if (spinnerPane != null) {
                OceanLoadingSupport.restore(spinnerPane);
                spinnerPane.setVisible(false);
                spinnerPane.setManaged(false);
            }
        } else {
            if (contentPane == null) {
                contentPane = new StackPane();
            }
            Node content = control.getContent();
            if (content != null) {
                contentPane.getChildren().setAll(content);
            } else {
                contentPane.getChildren().clear();
            }
            nextContent = contentPane;

            // Clean up and hide loading and failed panels to prevent residual white bars
            if (spinnerPane != null) {
                OceanLoadingSupport.restore(spinnerPane);
                spinnerPane.setVisible(false);
                spinnerPane.setManaged(false);
            }
            if (failedPane != null) {
                failedPane.setVisible(false);
                failedPane.setManaged(false);
            }
        }

        if (nextContent != failedPane && failedReasonLabel != null) {
            failedReasonLabel.setText(null);
        }

        // Ensure the next content is visible
        if (nextContent != null) {
            nextContent.setVisible(true);
            nextContent.setManaged(true);
        }

        if (root.getCurrentNode() != nextContent) {
            root.setContent(nextContent, ContainerAnimations.FADE);
        }
    }

    private static boolean isCompact(SpinnerPane control) {
        return control.getStyleClass().contains("small-spinner-pane")
                || control.getContent() instanceof ButtonBase;
    }
}
