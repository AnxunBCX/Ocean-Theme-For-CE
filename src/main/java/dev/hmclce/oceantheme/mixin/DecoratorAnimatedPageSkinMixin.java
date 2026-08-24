/*
 * Decompiled with CFR 0.152.
 */
package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanThemeInstaller;
import org.jackhuang.hmcl.ui.decorator.DecoratorAnimatedPage;
import org.jetbrains.annotations.NotNullByDefault;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={DecoratorAnimatedPage.DecoratorAnimatedPageSkin.class})
@NotNullByDefault
public abstract class DecoratorAnimatedPageSkinMixin {
    @Inject(method={"<init>"}, at={@At(value="TAIL")})
    private void oceanTheme$installAnimatedPage(DecoratorAnimatedPage control, CallbackInfo callback) {
        OceanThemeInstaller.installAnimatedPage(control);
    }
}
