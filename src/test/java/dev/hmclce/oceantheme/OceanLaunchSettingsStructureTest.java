package dev.hmclce.oceantheme;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanLaunchSettingsStructureTest {
    @Test
    void launchOptionsFollowTheReferencePageOrder() {
        assertEquals(List.of(
                "默认实例隔离",
                "游戏窗口标题",
                "自定义信息",
                "启动器可见性",
                "进程优先级",
                "窗口大小",
                "正版验证方式",
                "IP 协议偏好"
        ), OceanShellPages.launchSettingsFieldLabels());
    }

    @Test
    void launchPageUsesThePersonalizationPageCardLanguage() throws IOException {
        Path source = Path.of("src", "main", "java", "dev", "hmclce", "oceantheme", "OceanShellPages.java");
        String contents = Files.readString(source);
        int methodStart = contents.indexOf("private static Node createLaunchSettingsPage()");
        int nextMethod = contents.indexOf("private static ComboBox<String> isolationCombo", methodStart);
        String launchPage = contents.substring(methodStart, nextMethod);

        assertTrue(launchPage.contains("body.getStyleClass().add(\"ocean-shell-scroll-body\")"));
        assertFalse(launchPage.contains("ocean-settings-scroll-body"));
        assertFalse(launchPage.contains("settingsCard("));
        assertFalse(launchPage.contains("ocean-launch-options-form"));
        assertFalse(launchPage.contains("setMinWidth(100.0)"));
    }
}
