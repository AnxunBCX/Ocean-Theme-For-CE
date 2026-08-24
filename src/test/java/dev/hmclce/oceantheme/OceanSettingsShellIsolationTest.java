package dev.hmclce.oceantheme;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Settings navigation belongs to the Ocean shell.  A native HMCL center can
 * carry its own sidebar, spacing, and colors, which makes the host look like a
 * mixed-theme page even when the surrounding Ocean shell is still visible.
 */
final class OceanSettingsShellIsolationTest {
    @Test
    void settingsSidebarDoesNotEmbedNativeSettingsOrPluginPages() throws IOException {
        Path source = Path.of("src", "main", "java", "dev", "hmclce", "oceantheme", "OceanShellPages.java");
        String contents = Files.readString(source);
        int methodStart = contents.indexOf("private static OceanShellPage createSettingsPage()");
        int nextMethod = contents.indexOf("private static Node createLaunchSettingsPage()", methodStart);
        String settingsShell = contents.substring(methodStart, nextMethod);

        assertFalse(settingsShell.contains("showNativeSettings("),
                "every Settings sidebar destination must remain inside Ocean's own page shell");
        assertFalse(settingsShell.contains("new PluginManagementPage()"),
                "plugin management must use the Ocean presentation, not HMCL's native page");
        assertFalse(contents.contains("Controllers.getSettingsPage()"),
                "Ocean settings controls must not open a hidden native settings page");
    }

    @Test
    void everyOceanSettingsSubpageUsesThePersonalizationCardLanguage() throws IOException {
        Path source = Path.of("src", "main", "java", "dev", "hmclce", "oceantheme", "OceanShellPages.java");
        String contents = Files.readString(source);

        assertFalse(contents.contains("ocean-settings-scroll-body"));
        assertEquals(0, countOccurrences(contents, "OceanShellPages.settingsCard("));
    }

    @Test
    void selectedSettingsSidebarItemMatchesTheInitialContent() throws IOException {
        Path source = Path.of("src", "main", "java", "dev", "hmclce", "oceantheme", "OceanShellPages.java");
        String contents = Files.readString(source);
        int methodStart = contents.indexOf("private static OceanShellPage createSettingsPage()");
        int nextMethod = contents.indexOf("private static Node createLaunchSettingsPage()", methodStart);
        String settingsShell = contents.substring(methodStart, nextMethod);

        assertTrue(settingsShell.contains("addSidebarItem(left, \"\\u4e2a\\u6027\\u5316\""));
        assertTrue(settingsShell.contains(
                "OceanShellPages.setContent(content, personalizationPage);\n        }\n        return new OceanShellPage"),
                "the initially selected personalization item must render the personalization page");
        assertFalse(settingsShell.contains(
                "OceanShellPages.setContent(content, launchPage);\n        }\n        return new OceanShellPage"),
                "launch settings cannot be rendered under a selected personalization item");
    }

    private static int countOccurrences(String source, String search) {
        int count = 0;
        int fromIndex = 0;
        while ((fromIndex = source.indexOf(search, fromIndex)) >= 0) {
            ++count;
            fromIndex += search.length();
        }
        return count;
    }
}
