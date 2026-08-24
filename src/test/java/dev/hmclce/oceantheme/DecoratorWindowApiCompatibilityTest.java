package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.mixin.DecoratorCloseMixin;
import dev.hmclce.oceantheme.mixin.DecoratorControllerMixin;
import dev.hmclce.oceantheme.mixin.DecoratorSkinMixin;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.injection.Inject;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guards Ocean Theme's window hooks against the current HMCL CE decorator API. */
final class DecoratorWindowApiCompatibilityTest {
    @Test
    void windowPaneMixinTargetsCurrentPackagePrivateRenderer() throws IOException {
        assertTrue(classFileText(DecoratorSkinMixin.class)
                .contains("org.jackhuang.hmcl.ui.decorator.MainWindowPane"));
        assertEquals("<init>", injectionTarget(DecoratorSkinMixin.class, "oceanTheme$installDecorator"));
        assertEquals("createNavBar", injectionTarget(DecoratorSkinMixin.class, "oceanTheme$decorateNavigationBar"));
    }

    @Test
    void navigationMixinInterceptsDecoratorPageClose() throws NoSuchMethodException {
        Decorator.class.getDeclaredMethod("closeCurrentPage");
        assertEquals("closeCurrentPage", injectionTarget(
                DecoratorControllerMixin.class,
                "oceanTheme$redirectHomeButton"));
    }

    @Test
    void decoratorMixinReappliesOceanAfterTheStageIsAttached() throws NoSuchMethodException {
        Decorator.class.getDeclaredMethod("attachStage", javafx.stage.Stage.class);
        assertEquals("attachStage", injectionTarget(
                DecoratorControllerMixin.class,
                "oceanTheme$startAttachedStageEffects"));
    }

    @Test
    void closeAnimationInterceptsCurrentWindowCloseMethod() throws NoSuchMethodException {
        Decorator.class.getDeclaredMethod("closeWindow");
        assertEquals("closeWindow", injectionTarget(
                DecoratorCloseMixin.class,
                "oceanTheme$replaceCloseAnimation"));
    }

    private static String injectionTarget(Class<?> type, String methodName) {
        Method method = Arrays.stream(type.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName))
                .findFirst()
                .orElseThrow();
        Inject inject = method.getAnnotation(Inject.class);
        return inject.method()[0];
    }

    private static String classFileText(Class<?> type) throws IOException {
        String resourceName = "/" + type.getName().replace('.', '/') + ".class";
        try (InputStream stream = type.getResourceAsStream(resourceName)) {
            return new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }
}
