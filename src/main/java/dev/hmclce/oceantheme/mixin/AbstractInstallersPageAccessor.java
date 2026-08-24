package dev.hmclce.oceantheme.mixin;

import com.jfoenix.controls.JFXTextField;
import javafx.beans.property.BooleanProperty;
import org.jackhuang.hmcl.ui.InstallerItem;
import org.jackhuang.hmcl.ui.download.AbstractInstallersPage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Narrow bridge used by the Ocean Theme installer skin. The installation page keeps
 * all validation and selection state in HMCL; the theme only rearranges the
 * existing controls.
 */
@Mixin(value = AbstractInstallersPage.class, remap = false)
public interface AbstractInstallersPageAccessor {
    @Accessor("group")
    InstallerItem.InstallerItemGroup oceanTheme$getInstallerGroup();

    @Accessor("txtName")
    JFXTextField oceanTheme$getNameField();

    @Accessor("installable")
    BooleanProperty oceanTheme$getInstallableProperty();

    @Invoker("onInstall")
    void oceanTheme$invokeInstall();
}
