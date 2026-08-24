package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanDialogSupport;
import javafx.scene.Node;
import org.jackhuang.hmcl.ui.construct.JFXDialogPane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JFXDialogPane.class, remap = false)
public abstract class JFXDialogPaneMixin {
    @Inject(method = "push", at = @At("HEAD"))
    private void oceanTheme$prepareDialogContent(Node node, CallbackInfo callback) {
        OceanDialogSupport.prepareContent(node);
    }

    @Inject(method = "push", at = @At("TAIL"))
    private void oceanTheme$playDialogEntrance(Node node, CallbackInfo callback) {
        OceanDialogSupport.playContentEntrance((JFXDialogPane) (Object) this, node);
    }
}
