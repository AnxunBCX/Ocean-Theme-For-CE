package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanDialogSupport;
import javafx.scene.Node;
import org.jackhuang.hmcl.ui.DialogUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DialogUtils.class, remap = false)
public abstract class DialogUtilsMixin {
    @Inject(method = "close", at = @At("HEAD"), cancellable = true)
    private static void oceanTheme$playDialogExit(Node content, CallbackInfo callback) {
        if (OceanDialogSupport.interceptClose(content)) {
            callback.cancel();
        }
    }
}
