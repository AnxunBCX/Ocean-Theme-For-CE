package dev.hmclce.oceantheme.mixin;

import com.jfoenix.controls.JFXDialog;
import dev.hmclce.oceantheme.OceanDialogSupport;
import dev.hmclce.oceantheme.OceanMotion;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import javafx.animation.Transition;
import javafx.scene.layout.StackPane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = JFXDialog.class, remap = false)
public abstract class JFXDialogMixin {
    @Shadow
    private StackPane contentHolder;

    @Shadow
    private Transition animation;

    @Shadow
    private void closeDialog() {
        throw new AssertionError();
    }

    @Inject(method = "setDialogContainer", at = @At("TAIL"))
    private void oceanTheme$installDialogAnimation(StackPane container, CallbackInfo callback) {
        JFXDialog dialog = (JFXDialog) (Object) this;
        if (!OceanThemeInstaller.isOceanMode()) {
            OceanDialogSupport.restoreDialog(dialog);
            return;
        }

        if (OceanDialogSupport.isDialogClosing(dialog)) {
            // setDialogContainer just armed a fresh CENTER transition and set
            // the holder's scale to 0.8. Returning with that transition stored
            // would hand close() a scale animation to reverse-play, so disarm
            // it instead of merely skipping the entrance install.
            animation = null;
            contentHolder.setScaleX(1.0);
            contentHolder.setScaleY(1.0);
            contentHolder.setTranslateX(0.0);
            contentHolder.setTranslateY(0.0);
            return;
        }

        if (OceanMotion.isEnabled()) {
            animation = OceanDialogSupport.installDialogAnimation(dialog, contentHolder);
        } else {
            animation = null;
            OceanDialogSupport.installDialogWithoutAnimation(dialog, contentHolder);
        }
    }

    @Inject(method = "close", at = @At("HEAD"), cancellable = true)
    private void oceanTheme$closeWithoutScalePlayback(CallbackInfo callback) {
        JFXDialog dialog = (JFXDialog) (Object) this;
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }

        // The Ocean Theme card fall has already played; only bookkeeping remains.
        if (OceanDialogSupport.consumeImmediateDialogClose(dialog)) {
            oceanTheme$finishCloseInstantly(dialog);
            callback.cancel();
            return;
        }

        // Overlay, Escape, and host code may invoke close directly. Route
        // those calls through the same Ocean Theme card fall as button closes.
        if (OceanDialogSupport.interceptDialogClose(dialog)) {
            callback.cancel();
            return;
        }

        // Nothing left to animate: empty pane, repeated close, or motion off.
        // Vanilla close() would reverse-play the stored show transition here,
        // which for CENTER is the 1.0 -> 0.8 shrink. Finish with no animation
        // in every Ocean Theme-mode path instead.
        oceanTheme$finishCloseInstantly(dialog);
        callback.cancel();
    }

    private void oceanTheme$finishCloseInstantly(JFXDialog dialog) {
        animation = null;
        dialog.setOpacity(0);
        dialog.setVisible(false);
        // closeDialog() fires CLOSED and removes this dialog from its
        // container; skipping it (as firing CLOSED manually would) leaves a
        // stale invisible overlay node behind after every dialog.
        closeDialog();
    }
}
