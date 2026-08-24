package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanStartupSequence;
import org.jackhuang.hmcl.ui.Controllers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Gives the Ocean Theme logo sequence ownership of the first window reveal. */
@Mixin(value = Controllers.class, remap = false)
public abstract class StartupWindowAnimationMixin {
    @Redirect(
            method = "initialize",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/jackhuang/hmcl/ui/animation/AnimationUtils;"
                            + "playWindowAnimation()Z"))
    private static boolean oceanTheme$useOceanStartupReveal() {
        return OceanStartupSequence.playHostWindowAnimation();
    }
}
