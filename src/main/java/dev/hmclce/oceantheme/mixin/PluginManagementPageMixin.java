/*
 * Decompiled with CFR 0.152.
 */
package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanThemeInstaller;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.plugin.PluginContainer;
import org.jackhuang.hmcl.ui.main.PluginManagementPage;
import org.jetbrains.annotations.NotNullByDefault;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={PluginManagementPage.class})
@NotNullByDefault
public abstract class PluginManagementPageMixin {
    @Inject(method={"<init>"}, at={@At(value="TAIL")})
    private void oceanTheme$decoratePage(CallbackInfo callback) {
        OceanThemeInstaller.decoratePluginManagementPage((PluginManagementPage)((Object)this));
    }

    @Inject(method={"updateJsEngineStatus"}, at={@At(value="TAIL")})
    private void oceanTheme$decorateRuntimeStatus(CallbackInfo callback) {
        OceanThemeInstaller.decoratePluginManagementPage((PluginManagementPage)((Object)this));
    }

    @Inject(method={"createPluginItem"}, at={@At(value="RETURN")})
    private void oceanTheme$decoratePluginItem(PluginContainer container, CallbackInfoReturnable<VBox> callback) {
        OceanThemeInstaller.decoratePluginCard(callback.getReturnValue());
    }
}
