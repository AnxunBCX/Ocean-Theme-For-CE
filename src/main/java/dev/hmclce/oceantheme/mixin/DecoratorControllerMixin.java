package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanShellPages;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.jetbrains.annotations.NotNullByDefault;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Sends HMCL's home-shaped navigation button back to the Ocean Theme shell.
 *
 * <p>HMCL's own handler clears the navigator to its root {@code RootPage}, which
 * Ocean Theme mode only restyles and never fills, so the window was left blank.
 *
 * <p>All of the work lives in {@link OceanShellPages#returnToShellHome} rather
 * than here. Mixin relocates lambdas and anonymous classes declared in a mixin
 * into the target class, and those relocated classes do not resolve under the
 * launcher's plugin class loader -- that is what once crashed
 * {@code Controllers.initialize} and stranded the startup logo on screen. So
 * this stays a plain call with no lambda, no anonymous class, and no field.
 */
@Mixin(value = Decorator.class, remap = false)
@NotNullByDefault
public abstract class DecoratorControllerMixin {
    @Inject(method = "attachStage", at = @At("RETURN"), remap = false)
    private void oceanTheme$startAttachedStageEffects(
            Stage stage,
            CallbackInfoReturnable<Scene> callback) {
        OceanThemeInstaller.installDecorator((Decorator) (Object) this);
    }

    @Inject(method = "closeCurrentPage", at = @At("HEAD"), cancellable = true, remap = false)
    private void oceanTheme$redirectHomeButton(CallbackInfo callback) {
        Decorator decorator = (Decorator) (Object) this;

        // showCloseAsHome is what turns this button into the house glyph. When it
        // is a close button instead, HMCL's page-closing behaviour is correct.
        if (!OceanThemeInstaller.isOceanMode() || !decorator.showCloseAsHomeProperty().get()) {
            return;
        }

        // Runs now, not through Platform.runLater. Deferring it split the work
        // across two pulses, which is the opposite of what the old comment here
        // claimed and let the cleared root page paint before the shell returned.
        if (OceanShellPages.returnToShellHome(decorator.getNavigator())) {
            callback.cancel();
        }
        // Otherwise this navigator has no shell page to return to -- Ocean Theme mode can
        // be switched on while a native page is open -- and HMCL's own handler is
        // the right thing to let through.
    }
}
