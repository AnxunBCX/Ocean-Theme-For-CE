package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanDialogSupport;
import org.jackhuang.hmcl.ui.construct.MessageDialogPane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MessageDialogPane.class, remap = false)
public abstract class MessageDialogPaneMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void oceanTheme$rememberMessageType(String text, String title,
                                               MessageDialogPane.MessageType type,
                                               CallbackInfo callback) {
        OceanDialogSupport.markMessageType((MessageDialogPane) (Object) this, type);
    }
}
