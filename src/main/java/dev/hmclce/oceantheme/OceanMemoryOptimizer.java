package dev.hmclce.oceantheme;

import org.jetbrains.annotations.NotNullByDefault;

import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.util.Locale;

/** Safe in-process memory cleanup used by the toolbox action. */
@NotNullByDefault
final class OceanMemoryOptimizer {
    private OceanMemoryOptimizer() {
    }

    static Result optimize() {
        long before = availablePhysicalMemory();
        System.gc();
        System.runFinalization();
        System.gc();
        long after = availablePhysicalMemory();
        long increased = before >= 0 && after >= 0 ? Math.max(0L, after - before) : 0L;
        String message;
        if (after >= 0 && increased > 0) {
            message = "内存优化完成，可用内存增加了 " + formatBytes(increased)
                    + "，目前剩余内存 " + formatBytes(after) + "！";
        } else if (after >= 0) {
            message = "内存优化完成，已经优化到了最佳状态，目前剩余内存 "
                    + formatBytes(after) + "！";
        } else {
            message = "内存优化完成。当前系统不提供可用物理内存统计。";
        }
        return new Result(increased, after, message);
    }

    static String formatBytes(long bytes) {
        String[] units = {"B", "KiB", "MiB", "GiB", "TiB"};
        double value = Math.max(0L, bytes);
        int unit = 0;
        while (value >= 1024.0 && unit < units.length - 1) {
            value /= 1024.0;
            unit++;
        }
        return unit == 0
                ? String.format(Locale.ROOT, "%.0f %s", value, units[unit])
                : String.format(Locale.ROOT, "%.2f %s", value, units[unit]);
    }

    private static long availablePhysicalMemory() {
        Object bean = ManagementFactory.getOperatingSystemMXBean();
        for (String methodName : new String[]{"getFreeMemorySize", "getFreePhysicalMemorySize"}) {
            try {
                Method method = bean.getClass().getMethod(methodName);
                if (!method.trySetAccessible()) {
                    continue;
                }
                Object value = method.invoke(bean);
                if (value instanceof Number number) {
                    return number.longValue();
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Try the next API name; this differs across supported JDKs.
            }
        }
        return -1L;
    }

    record Result(long increasedBytes, long availableBytes, String message) {
    }
}
