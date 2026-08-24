package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanBrightnessModeTest {
    @TempDir
    Path dataDirectory;

    @BeforeAll
    static void startToolkit() throws Exception {
        FxTestSupport.startToolkit();
    }

    @Test
    void defaultsToDarkAndPersistsAnIndependentOceanBrightnessMode() throws Exception {
        OceanThemeService.initialize(dataDirectory);
        assertTrue(OceanThemeService.isDarkMode(),
                "Ocean should preserve its current dark appearance by default");

        OceanThemeService.setDarkMode(false);
        assertFalse(OceanThemeService.isDarkMode());
        assertEquals("light", savedState().getProperty("brightnessMode"));

        OceanThemeService.initialize(dataDirectory);
        assertFalse(OceanThemeService.isDarkMode(),
                "the light selection should survive a launcher restart");

        OceanThemeService.setDarkMode(true);
        OceanThemeService.initialize(dataDirectory);
        assertTrue(OceanThemeService.isDarkMode());
        assertEquals("dark", savedState().getProperty("brightnessMode"));
    }

    @Test
    void personalizationPageExposesACompactTwoOptionBrightnessSelector() throws Exception {
        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanShellPages.java"));
        int pageStart = source.indexOf("private static Node createPersonalizationPage()");
        int pageEnd = source.indexOf("private static", pageStart + 1);
        String page = source.substring(pageStart, pageEnd);

        assertTrue(page.contains("createBrightnessSelector()"));
        assertTrue(source.contains("new ToggleButton(\"浅色\")"));
        assertTrue(source.contains("new ToggleButton(\"深色\")"));
        assertTrue(source.contains("OceanThemeService.setDarkMode"));
    }

    private Properties savedState() throws Exception {
        Properties properties = new Properties();
        try (var reader = Files.newBufferedReader(dataDirectory.resolve("theme.properties"))) {
            properties.load(reader);
        }
        return properties;
    }
}
