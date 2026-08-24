package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanStartupSequence;
import javafx.stage.Stage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Delays the primary native window until the startup logo has fully closed. */
@Mixin(targets = "org.jackhuang.hmcl.Launcher", remap = false)
public abstract class LauncherStartupMixin {
    @Redirect(
            method = "lambda$start$0(Ljavafx/stage/Stage;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ljavafx/stage/Stage;show()V"))
    private static void oceanTheme$showPrimaryStageAfterLogo(Stage stage) {
        OceanStartupSequence.showPrimaryStage(stage);
    }
}
