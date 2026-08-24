/*
 * Decompiled with CFR 0.152.
 */
package dev.hmclce.oceantheme.mixin;

import com.jfoenix.controls.JFXSpinner;
import dev.hmclce.oceantheme.OceanPageSpinner;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import org.jackhuang.hmcl.ui.main.PluginStorePage;
import org.jetbrains.annotations.NotNullByDefault;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value={PluginStorePage.class})
@NotNullByDefault
public abstract class PluginStorePageMixin {
    @Redirect(method={"<init>"}, at=@At(value="NEW", target="com/jfoenix/controls/JFXSpinner"))
    private JFXSpinner oceanTheme$createStoreSpinner() {
        return OceanThemeInstaller.isOceanMode() ? new OceanPageSpinner() : new JFXSpinner();
    }
}
