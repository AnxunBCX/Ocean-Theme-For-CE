package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanMotion;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Parent;
import javafx.util.Duration;
import org.jackhuang.hmcl.Launcher;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.jetbrains.annotations.NotNullByDefault;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces HMCL CE's main-window close transition while Ocean motion is enabled. */
@Mixin(value = Decorator.class, remap = false)
@NotNullByDefault
public abstract class DecoratorCloseMixin {

    // Ocean Theme-style fluent out weak (t^2)
    private static final Interpolator OUT_FLUENT_WEAK = Interpolator.SPLINE(0.1, 0.9, 0.2, 1.0);

    @Inject(method = "closeWindow", at = @At("HEAD"), cancellable = true, remap = false)
    private void oceanTheme$replaceCloseAnimation(CallbackInfo ci) {
        if (!OceanThemeInstaller.isOceanMode() || !OceanMotion.isEnabled()) {
            return;
        }

        Decorator self = (Decorator) (Object) this;
        Parent root = self.getRoot();

        // Ocean Theme-style close: fade opacity + slight scale to 0.88 + translateY +20 + rotate 0.6°
        // No shrink-to-small animation
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.millis(0),
                        new KeyValue(root.opacityProperty(), 1, OUT_FLUENT_WEAK),
                        new KeyValue(root.scaleXProperty(), 1, OUT_FLUENT_WEAK),
                        new KeyValue(root.scaleYProperty(), 1, OUT_FLUENT_WEAK),
                        new KeyValue(root.translateYProperty(), 0, OUT_FLUENT_WEAK),
                        new KeyValue(root.rotateProperty(), 0, OUT_FLUENT_WEAK)
                ),
                new KeyFrame(Duration.millis(140),
                        new KeyValue(root.opacityProperty(), 0, OUT_FLUENT_WEAK)
                ),
                new KeyFrame(Duration.millis(180),
                        new KeyValue(root.scaleXProperty(), 0.88, OUT_FLUENT_WEAK),
                        new KeyValue(root.scaleYProperty(), 0.88, OUT_FLUENT_WEAK),
                        new KeyValue(root.translateYProperty(), 20, OUT_FLUENT_WEAK),
                        new KeyValue(root.rotateProperty(), 0.6, OUT_FLUENT_WEAK)
                )
        );
        timeline.setOnFinished(event -> Launcher.stopApplication());
        timeline.play();

        ci.cancel();
    }
}
