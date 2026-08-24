package dev.hmclce.oceantheme;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanPopupThemeTest {
    @Test
    void popupSurfacesConsumeTheActiveOceanPalette() throws Exception {
        String css = Files.readString(Path.of("src", "main", "resources", "dev", "hmclce",
                "oceantheme", "ocean-theme.css"));

        assertTrue(css.contains(".combo-box-popup .list-view"));
        assertTrue(css.contains(".combo-box-popup .list-cell"));
        assertTrue(css.contains(".context-menu"));
        assertTrue(css.contains(".context-menu .menu-item .label"));
        assertTrue(css.contains(".tooltip"));
        assertTrue(css.contains("-fx-background-color: -ocean-card"));
        assertTrue(css.contains("-fx-text-fill: -ocean-text"));
    }
}
