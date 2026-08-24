package dev.hmclce.oceantheme;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanThemeServiceImplTest {
    @Test
    void reportsThePackagedPluginVersion() throws Exception {
        String manifest = Files.readString(Path.of("plugin.json"));
        String marker = "\"version\":";
        int valueStart = manifest.indexOf('"', manifest.indexOf(marker) + marker.length()) + 1;
        int valueEnd = manifest.indexOf('"', valueStart);

        assertEquals(manifest.substring(valueStart, valueEnd),
                OceanThemeServiceImpl.getInstance().getVersion());
    }

    @Test
    void keepsMorePageRegistrationsInRegistrationOrder() {
        OceanThemeServiceImpl service = OceanThemeServiceImpl.getInstance();
        String firstId = "test.oceantheme.first";
        String secondId = "test.oceantheme.second";
        service.unregisterPage(firstId);
        service.unregisterPage(secondId);

        try {
            assertTrue(service.registerMorePage(firstId, "First", () -> null));
            assertTrue(service.registerMorePage(secondId, "Second", () -> null));

            List<OceanThemeServiceImpl.PluginPageEntry> pages = service.getRegisteredPages();
            assertEquals(List.of(firstId, secondId), pages.stream().map(entry -> entry.pluginId).toList());
        } finally {
            service.unregisterPage(firstId);
            service.unregisterPage(secondId);
        }
    }
}
