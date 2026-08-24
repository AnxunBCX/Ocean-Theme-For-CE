package dev.hmclce.oceantheme.mixin;

import dev.hmclce.oceantheme.OceanMotion;
import dev.hmclce.oceantheme.OceanShellPage;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import dev.hmclce.oceantheme.animation.OceanNavBarTransition;
import javafx.scene.Node;
import org.jackhuang.hmcl.ui.animation.AnimationUtils;
import org.jackhuang.hmcl.ui.animation.TransitionPane;
import org.jetbrains.annotations.NotNullByDefault;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Swaps in Ocean Theme's title bar transition.
 *
 * <p>{@code DecoratorSkin} chooses its animation inline in a listener registered
 * from its constructor, so there is no method to intercept. The animation does
 * however arrive at {@code TransitionPane.setContent} as an argument, and the
 * title bar's pane carries a stable id, which together give a precise hook that
 * does not depend on synthetic lambda names.
 */
@Mixin(TransitionPane.class)
@NotNullByDefault
public abstract class TransitionPaneMixin {

    /** Id {@code DecoratorSkin} gives the title bar's transition pane. */
    private static final String NAV_BAR_PANE_ID = "decoratorTitleTransitionPane";

    /**
     * HMCL normally follows the operating-system animation preference before it
     * invokes an {@link TransitionPane.AnimationProducer}. Ocean Theme pages own their
     * motion policy, so let them reach the producer on every desktop platform.
     * Native HMCL pages and the plugin's explicit disable property keep the
     * launcher's original result.
     */
    @Redirect(
            method = "setContent(Ljavafx/scene/Node;Lorg/jackhuang/hmcl/ui/animation/TransitionPane$AnimationProducer;Ljavafx/util/Duration;Ljavafx/animation/Interpolator;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/jackhuang/hmcl/ui/animation/AnimationUtils;isAnimationEnabled()Z"),
            remap = false)
    private boolean oceanTheme$keepOceanMotionEnabled() {
        TransitionPane self = (TransitionPane) (Object) this;
        if (OceanThemeInstaller.isOceanMode()
                && OceanMotion.isEnabled()
                && (self.getCurrentNode() instanceof OceanShellPage
                    || NAV_BAR_PANE_ID.equals(self.getId()))) {
            return true;
        }
        return AnimationUtils.isAnimationEnabled();
    }

    @ModifyVariable(
            method = "setContent(Ljavafx/scene/Node;Lorg/jackhuang/hmcl/ui/animation/TransitionPane$AnimationProducer;Ljavafx/util/Duration;Ljavafx/animation/Interpolator;)V",
            at = @At("HEAD"),
            argsOnly = true,
            index = 2,
            remap = false)
    private TransitionPane.AnimationProducer oceanTheme$useOceanNavBarTransition(
            TransitionPane.AnimationProducer original) {
        if (!OceanThemeInstaller.isOceanMode() || !OceanMotion.isEnabled()) {
            return original;
        }
        /*
         * Restricted to the decorator's title bar. Page navigation and the dialog
         * host also call setContent, and those already run Ocean Theme producers of their
         * own; hijacking them here would replace a page transition with a title
         * transition.
         */
        Node self = (Node) (Object) this;
        return NAV_BAR_PANE_ID.equals(self.getId()) ? OceanNavBarTransition.INSTANCE : original;
    }
}
