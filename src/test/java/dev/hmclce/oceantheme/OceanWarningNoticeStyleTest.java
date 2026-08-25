package dev.hmclce.oceantheme;

import org.jetbrains.annotations.NotNullByDefault;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertTrue;

/// Verifies the public warning notice styling owned by Ocean Theme.
@NotNullByDefault
final class OceanWarningNoticeStyleTest {
    /// Ensures plugin pages can opt into PCL Nex's shared yellow hint frame.
    @Test
    void providesAFramedAmberWarningNotice() throws IOException {
        URL stylesheet = Objects.requireNonNull(
                OceanWarningNoticeStyleTest.class.getResource("ocean-theme.css"),
                "Missing bundled Ocean Theme stylesheet");
        String css;
        try (var stream = stylesheet.openStream()) {
            css = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertTrue(css.contains(".ocean-theme-root .ocean-warning-notice"));
        assertTrue(css.contains("-fx-background-color: #FDF1D8"));
        assertTrue(css.contains("-fx-border-color: transparent transparent transparent #C1840A"));
        assertTrue(css.contains("-fx-border-width: 0 0 0 3px"));
        assertTrue(css.contains("-fx-background-radius: 2px"));
        assertTrue(css.contains("-fx-padding: 9px 12px"));
        assertTrue(css.contains(".ocean-theme-root.ocean-dark .ocean-warning-notice"));
        assertTrue(css.contains("-fx-background-color: #573C05"));
        assertTrue(css.contains("-fx-text-fill: #F6C35D"));
    }
}
