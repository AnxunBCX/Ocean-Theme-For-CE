package dev.hmclce.oceantheme;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class OceanMemoryOptimizerTest {
    @Test
    void formatsByteCountsWithStableBinaryUnits() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.FRANCE);
            assertEquals("0 B", OceanMemoryOptimizer.formatBytes(-1));
            assertEquals("1023 B", OceanMemoryOptimizer.formatBytes(1023));
            assertEquals("1.00 KiB", OceanMemoryOptimizer.formatBytes(1024));
            assertEquals("1.50 MiB", OceanMemoryOptimizer.formatBytes(1572864));
            assertEquals("2.00 GiB", OceanMemoryOptimizer.formatBytes(2147483648L));
        } finally {
            Locale.setDefault(original);
        }
    }
}
