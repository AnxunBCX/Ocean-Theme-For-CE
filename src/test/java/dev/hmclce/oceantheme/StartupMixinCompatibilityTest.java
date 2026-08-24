package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.mixin.LauncherStartupMixin;
import dev.hmclce.oceantheme.mixin.StartupLogoMixin;
import org.junit.jupiter.api.Test;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** Guards startup hooks against compiler-generated target names. */
final class StartupMixinCompatibilityTest {

    @Test
    void startupLogoHooksOnlyTargetStableNamedMethods() {
        Arrays.stream(StartupLogoMixin.class.getDeclaredMethods())
                .flatMap(StartupMixinCompatibilityTest::injectionTargets)
                .forEach(target -> assertFalse(target.contains("lambda$"),
                        () -> "StartupLogo hook must not target compiler-generated method " + target));
    }

    @Test
    void launcherShowHookUsesTheFullReleaseOneAndTwoDescriptor() {
        Redirect redirect = Arrays.stream(LauncherStartupMixin.class.getDeclaredMethods())
                .map(method -> method.getAnnotation(Redirect.class))
                .filter(annotation -> annotation != null)
                .findFirst()
                .orElseThrow();

        assertArrayEquals(
                new String[]{"lambda$start$0(Ljavafx/stage/Stage;)V"},
                redirect.method());
    }

    private static Stream<String> injectionTargets(Method method) {
        Stream.Builder<String> targets = Stream.builder();

        ModifyArg modifyArg = method.getAnnotation(ModifyArg.class);
        if (modifyArg != null) {
            Arrays.stream(modifyArg.method()).forEach(targets);
        }

        Inject inject = method.getAnnotation(Inject.class);
        if (inject != null) {
            Arrays.stream(inject.method()).forEach(targets);
        }

        Redirect redirect = method.getAnnotation(Redirect.class);
        if (redirect != null) {
            Arrays.stream(redirect.method()).forEach(targets);
        }

        return targets.build();
    }
}
