package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanInstallersPageSkin;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import javafx.scene.control.Skin;
import org.jackhuang.hmcl.ui.InstallerItem;
import org.jackhuang.hmcl.ui.download.AbstractInstallersPage;
import org.jackhuang.hmcl.ui.download.InstallersPage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Replaces only the visual skin of HMCL's installer-selection page. */
@Mixin(value = AbstractInstallersPage.class, remap = false)
public abstract class AbstractInstallersPageMixin {
    @Inject(method = "getInstallerItemStyle", at = @At("HEAD"), cancellable = true)
    private void oceanTheme$useVerticalInstallerRows(CallbackInfoReturnable<InstallerItem.Style> callback) {
        if (OceanThemeInstaller.isOceanMode() && (Object) this instanceof InstallersPage) {
            callback.setReturnValue(InstallerItem.Style.LIST_ITEM);
        }
    }

    @Inject(method = "createDefaultSkin", at = @At("HEAD"), cancellable = true)
    private void oceanTheme$createInstallerSkin(CallbackInfoReturnable<Skin<?>> callback) {
        if (OceanThemeInstaller.isOceanMode() && (Object) this instanceof InstallersPage) {
            callback.setReturnValue(new OceanInstallersPageSkin((AbstractInstallersPage) (Object) this));
        }
    }
}
