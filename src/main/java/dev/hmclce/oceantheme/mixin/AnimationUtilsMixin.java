package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanMotion;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "org.jackhuang.hmcl.ui.animation.AnimationUtils", remap = false)
public class AnimationUtilsMixin {

    @Inject(method = "isAnimationEnabled", at = @At("HEAD"), cancellable = true, remap = false)
    private static void oceanTheme$overrideAnimationEnabled(CallbackInfoReturnable<Boolean> cir) {
        if (OceanThemeInstaller.isOceanMode() && OceanMotion.isEnabled()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "playWindowAnimation", at = @At("HEAD"), cancellable = true, remap = false)
    private static void oceanTheme$overrideWindowAnimation(CallbackInfoReturnable<Boolean> cir) {
        if (OceanThemeInstaller.isOceanMode() && OceanMotion.isEnabled()) {
            cir.setReturnValue(true);
        }
    }
}
