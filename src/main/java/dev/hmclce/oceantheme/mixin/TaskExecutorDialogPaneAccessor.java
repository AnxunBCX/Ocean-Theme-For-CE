package dev.hmclce.oceantheme.mixin;

import com.jfoenix.controls.JFXButton;
import org.jackhuang.hmcl.ui.construct.TaskExecutorDialogPane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = TaskExecutorDialogPane.class, remap = false)
public interface TaskExecutorDialogPaneAccessor {
    @Accessor("btnCancel")
    JFXButton oceanTheme$getCancelButton();
}
