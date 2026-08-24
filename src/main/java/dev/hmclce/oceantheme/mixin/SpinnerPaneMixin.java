package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanSpinnerPaneSkin;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import javafx.scene.control.SkinBase;
import org.jackhuang.hmcl.ui.construct.SpinnerPane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SpinnerPane.class, remap = false)
public abstract class SpinnerPaneMixin {
    @Inject(method = "createDefaultSkin", at = @At("HEAD"), cancellable = true)
    private void oceanTheme$createLoadingSkin(CallbackInfoReturnable<SkinBase<SpinnerPane>> callback) {
        if (OceanThemeInstaller.isOceanMode()) {
            callback.setReturnValue(new OceanSpinnerPaneSkin((SpinnerPane) (Object) this));
        }
    }

    @Inject(method = "updateContent", at = @At("HEAD"), cancellable = true)
    private void oceanTheme$updateLoadingSkin(CallbackInfo callback) {
        SpinnerPane pane = (SpinnerPane) (Object) this;
        if (pane.getSkin() instanceof OceanSpinnerPaneSkin skin) {
            skin.updateContent();
            callback.cancel();
        }
    }
}
