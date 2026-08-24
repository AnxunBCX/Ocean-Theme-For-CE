package dev.hmclce.oceantheme.mixin;

import com.jfoenix.controls.JFXSpinner;
import dev.hmclce.oceantheme.OceanPageSpinner;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "org.jackhuang.hmcl.ui.download.VersionsPage$VersionsPageSkin", remap = false)
public abstract class VersionsPageSkinMixin {
    @Redirect(
            method = "<init>(Lorg/jackhuang/hmcl/ui/download/VersionsPage;)V",
            at = @At(value = "NEW", target = "com/jfoenix/controls/JFXSpinner"))
    private JFXSpinner oceanTheme$createPageSpinner() {
        return OceanThemeInstaller.isOceanMode() ? new OceanPageSpinner() : new JFXSpinner();
    }
}
