package dev.hmclce.oceantheme;

import org.jackhuang.hmcl.setting.ProxyType;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanSettingsProxyTest {
    @Test
    void mapsEveryVisibleProxyChoiceToTheLauncherSetting() {
        assertEquals(ProxyType.DIRECT, OceanShellPages.proxyTypeForLabel("不使用代理"));
        assertEquals(ProxyType.SYSTEM, OceanShellPages.proxyTypeForLabel("使用系统代理"));
        assertEquals(ProxyType.HTTP, OceanShellPages.proxyTypeForLabel("HTTP 代理"));
        assertEquals(ProxyType.SOCKS, OceanShellPages.proxyTypeForLabel("SOCKS 代理"));
    }

    @Test
    void showsAddressFieldsOnlyForCustomProxyModes() {
        assertFalse(OceanShellPages.requiresProxyAddress(ProxyType.DIRECT));
        assertFalse(OceanShellPages.requiresProxyAddress(ProxyType.SYSTEM));
        assertTrue(OceanShellPages.requiresProxyAddress(ProxyType.HTTP));
        assertTrue(OceanShellPages.requiresProxyAddress(ProxyType.SOCKS));
    }

    @Test
    void masksTheProxyPasswordInput() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanShellPages.java"));

        assertTrue(source.contains("PasswordField proxyPassword = OceanShellPages.passwordField();"));
        assertFalse(source.contains("TextField proxyPassword = OceanShellPages.field();"));
    }
}
