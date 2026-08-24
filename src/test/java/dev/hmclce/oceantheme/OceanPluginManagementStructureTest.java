package dev.hmclce.oceantheme;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanPluginManagementStructureTest {
    @Test
    void launchOptionsNameHmcLsDefaultMicrosoftFlowCorrectly() {
        assertEquals("浏览器授权登录", OceanShellPages.defaultMicrosoftAuthenticationMethod());
    }

    @Test
    void pluginManagementUsesPclNexsCompactLocalOnlyThreeSectionStructure() throws IOException {
        Path source = Path.of("src", "main", "java", "dev", "hmclce", "oceantheme", "OceanShellPages.java");
        String contents = Files.readString(source);
        int methodStart = contents.indexOf("private static Node createPluginManagementPage()");
        int nextMethod = contents.indexOf("private static void renderPlugins", methodStart);
        String page = contents.substring(methodStart, nextMethod);

        assertTrue(page.contains("OceanShellPages.card(\"已安装插件\""));
        assertTrue(page.contains("OceanShellPages.card(\"本地插件\""));
        assertTrue(page.contains("OceanShellPages.card(\"安装插件\""));
        assertTrue(page.contains("刷新列表"));
        assertTrue(page.contains("导入插件包"));
        assertTrue(page.contains("已关闭远程插件仓库"));
        assertFalse(page.contains("远程安装"));
        assertFalse(page.contains("OceanShellPages.card(\"插件状态\""));
        assertFalse(page.contains("重新扫描插件"));
        assertFalse(page.contains("打开插件目录"));
    }

    @Test
    void installedPluginRowsUsePclsIconAndTwoLineMetadataLayout() throws IOException {
        Path source = Path.of("src", "main", "java", "dev", "hmclce", "oceantheme", "OceanShellPages.java");
        String contents = Files.readString(source);
        int methodStart = contents.indexOf("private static Node pluginRow");
        int nextMethod = contents.indexOf("private static String pluginRuntimeStatusText", methodStart);
        String row = contents.substring(methodStart, nextMethod);

        assertTrue(row.contains("OceanShellPages.loadPluginIcon(manager, plugin)"));
        assertTrue(row.contains("new ImageView(pluginIcon)"));
        assertTrue(row.contains("SVG.EXTENSION.createIcon(20.0)"));
        assertTrue(row.contains("来源: "));
        assertTrue(row.contains("加载顺序: "));
        assertTrue(row.contains("Tooltip.install(details, new Tooltip(description))"));
        assertFalse(row.contains("descriptionLabel"));
    }

    @Test
    void pluginManagementKeepsPclNexsCompactRailAndOutlinedCommands() throws IOException {
        Path shellPages = Path.of("src", "main", "java", "dev", "hmclce", "oceantheme", "OceanShellPages.java");
        Path stylesheet = Path.of("src", "main", "resources", "dev", "hmclce", "oceantheme", "ocean-theme.css");
        String pages = Files.readString(shellPages);
        String css = Files.readString(stylesheet);

        assertTrue(pages.contains("STANDARD_SIDEBAR_WIDTH = 137.0"));
        assertTrue(pages.contains("ocean-plugin-management-body"));
        assertTrue(pages.contains("ocean-plugin-section-row"));
        assertTrue(pages.contains("ocean-plugin-section-button"));
        assertTrue(pages.contains("setPrefHeight(30.0)"));
        assertTrue(pages.contains("setMaxHeight(30.0)"));
        assertTrue(pages.contains("OceanShellPages.outlineButton(text)"));
        assertTrue(pages.contains("button.setPadding(Insets.EMPTY)"));
        assertTrue(pages.contains("button.setStyle(\"-fx-padding: 0;\")"));
        assertTrue(css.contains("-fx-graphic-text-gap: 10px"));
        assertTrue(css.contains("-fx-border-color: #617181"));
        assertTrue(css.contains("-ocean-plugin-action-color"));
        assertTrue(css.contains(".ocean-plugin-management-body"));
        assertFalse(css.contains(".ocean-plugin-row {\n    -fx-padding: 0 0 8px 0;\n    -fx-hgap: 12px;\n    -fx-border"));
        assertTrue(css.contains(".ocean-plugin-section-row"));
        assertTrue(css.contains(".ocean-plugin-section-button"));
    }

    @Test
    void pluginRowsUseSelectorsSupportedByJavaFxCss() throws IOException {
        Path stylesheet = Path.of("src", "main", "resources", "dev", "hmclce", "oceantheme", "ocean-theme.css");
        String css = Files.readString(stylesheet);

        assertFalse(css.contains(".ocean-plugin-row + .ocean-plugin-row"));
    }
}
