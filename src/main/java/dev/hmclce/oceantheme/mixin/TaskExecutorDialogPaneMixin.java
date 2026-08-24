package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanTaskProgressView;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import javafx.scene.Node;
import org.jackhuang.hmcl.task.TaskExecutor;
import org.jackhuang.hmcl.ui.construct.TaskExecutorDialogPane;
import org.jackhuang.hmcl.util.TaskCancellationAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TaskExecutorDialogPane.class, remap = false)
public abstract class TaskExecutorDialogPaneMixin {
    @Unique
    private Node oceanTheme$originalCenter;
    @Unique
    private Node oceanTheme$originalBottom;
    @Unique
    private double oceanTheme$originalMinWidth;
    @Unique
    private double oceanTheme$originalPrefWidth;
    @Unique
    private double oceanTheme$originalMaxWidth;
    @Unique
    private double oceanTheme$originalMinHeight;
    @Unique
    private double oceanTheme$originalPrefHeight;
    @Unique
    private double oceanTheme$originalMaxHeight;
    @Unique
    private OceanTaskProgressView oceanTheme$progressView;
    @Unique
    private boolean oceanTheme$installed;

    @Inject(
            method = "<init>(Lorg/jackhuang/hmcl/util/TaskCancellationAction;)V",
            at = @At("TAIL")
    )
    private void oceanTheme$rememberNativeLayout(TaskCancellationAction cancel, CallbackInfo callback) {
        TaskExecutorDialogPane pane = (TaskExecutorDialogPane) (Object) this;
        oceanTheme$originalCenter = pane.getCenter();
        oceanTheme$originalBottom = pane.getBottom();
        oceanTheme$originalMinWidth = pane.getMinWidth();
        oceanTheme$originalPrefWidth = pane.getPrefWidth();
        oceanTheme$originalMaxWidth = pane.getMaxWidth();
        oceanTheme$originalMinHeight = pane.getMinHeight();
        oceanTheme$originalPrefHeight = pane.getPrefHeight();
        oceanTheme$originalMaxHeight = pane.getMaxHeight();
        oceanTheme$syncLayoutMode();
    }

    @Inject(
            method = "setExecutor(Lorg/jackhuang/hmcl/task/TaskExecutor;Z)V",
            at = @At("TAIL")
    )
    private void oceanTheme$bindExecutor(TaskExecutor executor, boolean autoClose, CallbackInfo callback) {
        oceanTheme$syncLayoutMode();
        if (oceanTheme$installed && oceanTheme$progressView != null) {
            oceanTheme$progressView.setExecutor(executor);
        }
    }

    @Unique
    private void oceanTheme$syncLayoutMode() {
        TaskExecutorDialogPane pane = (TaskExecutorDialogPane) (Object) this;
        if (OceanThemeInstaller.isOceanMode()) {
            if (oceanTheme$progressView == null) {
                oceanTheme$progressView = new OceanTaskProgressView(pane);
            }
            if (!oceanTheme$installed) {
                pane.setCenter(oceanTheme$progressView);
                pane.setBottom(null);
                pane.setMinWidth(400.0);
                pane.setPrefWidth(650.0);
                pane.setMaxWidth(720.0);
                pane.setMinHeight(280.0);
                pane.setPrefHeight(360.0);
                pane.setMaxHeight(520.0);
                pane.getStyleClass().add("ocean-task-progress-dialog");
                oceanTheme$progressView.installStylesheet(pane);
                oceanTheme$installed = true;
            }
        } else if (oceanTheme$installed) {
            pane.setCenter(oceanTheme$originalCenter);
            pane.setBottom(oceanTheme$originalBottom);
            pane.setMinWidth(oceanTheme$originalMinWidth);
            pane.setPrefWidth(oceanTheme$originalPrefWidth);
            pane.setMaxWidth(oceanTheme$originalMaxWidth);
            pane.setMinHeight(oceanTheme$originalMinHeight);
            pane.setPrefHeight(oceanTheme$originalPrefHeight);
            pane.setMaxHeight(oceanTheme$originalMaxHeight);
            pane.getStyleClass().remove("ocean-task-progress-dialog");
            oceanTheme$installed = false;
        }
    }
}
