/*
 * Decompiled with CFR 0.152.
 */
package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanThemeInstaller;
import javafx.scene.Node;
import javafx.scene.Parent;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.jackhuang.hmcl.ui.decorator.DecoratorPage;
import org.jetbrains.annotations.NotNullByDefault;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "org.jackhuang.hmcl.ui.decorator.MainWindowPane", remap = false)
@NotNullByDefault
public abstract class DecoratorSkinMixin {
    @Shadow
    @Final
    private Decorator decorator;

    @Inject(method = "<init>", at = @At("TAIL"), remap = false)
    private void oceanTheme$installDecorator(Decorator owner, CallbackInfo callback) {
        Parent windowPane = (Parent) (Object) this;
        if (!windowPane.getStyleClass().contains("body")) {
            windowPane.getStyleClass().add("body");
        }
        OceanThemeInstaller.installDecorator(owner);
    }

    @Inject(method = "createNavBar", at = @At("RETURN"), remap = false)
    private void oceanTheme$decorateNavigationBar(
            DecoratorPage.State state,
            CallbackInfoReturnable<Node> callback) {
        OceanThemeInstaller.decorateNavigationBar(
                callback.getReturnValue(),
                decorator,
                state.title(),
                state.titleNode());
    }
}
