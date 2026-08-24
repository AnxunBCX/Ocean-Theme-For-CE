package dev.hmclce.oceantheme;

import org.jackhuang.hmcl.util.i18n.SupportedLocale;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanSettingsLocaleTest {
    @Test
    void exposesEveryLauncherLocaleWithoutSynthesizingPlaceholderOptions() {
        List<SupportedLocale> locales = OceanShellPages.availableLauncherLocales();

        assertFalse(locales.isEmpty());
        assertTrue(locales.contains(SupportedLocale.DEFAULT));
        assertTrue(locales.stream().allMatch(locale -> !locale.getName().isBlank()));
    }
}
