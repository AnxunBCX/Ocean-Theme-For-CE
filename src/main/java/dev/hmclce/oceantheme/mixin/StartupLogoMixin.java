package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanStartupSequence;
import javafx.util.Duration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;

/** Applies Ocean Theme's longer, non-overlapping startup sequence to HMCL's logo. */
@Mixin(targets = "org.jackhuang.hmcl.ui.StartupLogo", remap = false)
public abstract class StartupLogoMixin {

    @ModifyArg(
            method = "runAfterFirstPaint(Ljava/lang/Runnable;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Ljavafx/animation/PauseTransition;<init>(Ljavafx/util/Duration;)V"),
            index = 0)
    private static Duration oceanTheme$extendLogoOnlyPhase(Duration original) {
        return OceanStartupSequence.firstPaintDelay(original);
    }

    @ModifyArg(
            method = "dismiss()V",
            at = @At(
                    value = "INVOKE",
                    target = "Ljavafx/animation/PauseTransition;<init>(Ljavafx/util/Duration;)V"),
            index = 0)
    private static Duration oceanTheme$extendLogoHold(Duration original) {
        return OceanStartupSequence.displayDuration(original);
    }

    @Inject(method = "close()V", at = @At("TAIL"))
    private static void oceanTheme$revealHomeAfterLogoExit(CallbackInfo callback) {
        OceanStartupSequence.revealPrimaryStage();
    }
}
