package dev.hmclce.oceantheme;

import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/** Loads and caches the bundled Ocean Theme echo-cave messages. */
@NotNullByDefault
final class OceanCaveMessages {
    static final OceanCaveMessages DEFAULT = new OceanCaveMessages(
            () -> OceanCaveMessages.class.getResourceAsStream("data/cave-messages.txt"));

    private static final List<String> FALLBACK_MESSAGES = List.of(
            "来硬的！",
            "钻石！",
            "我们需要再深入些！",
            "这是特性！",
            "Minecraft saves the world!",
            "保持你的决心。",
            "反馈 Bug 前，先想一想这是不是特性。",
            "今天也适合开一个新存档。",
            "再次点击这里以查看更多乱七八糟的留言。",
            "邪王真眼是最强的！"
    );

    private final ResourceSource source;
    private @Nullable List<String> cache;

    OceanCaveMessages(ResourceSource source) {
        this.source = source;
    }

    String randomMessage(RandomGenerator random) {
        List<String> messages = messages();
        return messages.get(random.nextInt(messages.size()));
    }

    synchronized List<String> messages() {
        if (cache != null) {
            return cache;
        }

        try (InputStream input = source.open()) {
            if (input != null) {
                List<String> loaded = parse(new InputStreamReader(input, StandardCharsets.UTF_8));
                if (!loaded.isEmpty()) {
                    cache = List.copyOf(loaded);
                    return cache;
                }
            }
        } catch (IOException | RuntimeException exception) {
            System.err.println("[Ocean Theme] Could not load echo-cave messages: " + exception);
        }

        cache = FALLBACK_MESSAGES;
        return cache;
    }

    static List<String> parse(Reader source) throws IOException {
        BufferedReader reader = source instanceof BufferedReader buffered
                ? buffered
                : new BufferedReader(source);
        List<String> messages = new ArrayList<>();
        String line;
        boolean firstLine = true;
        while ((line = reader.readLine()) != null) {
            if (firstLine && line.startsWith("﻿")) {
                line = line.substring(1);
            }
            firstLine = false;
            if (line.isBlank()) {
                continue;
            }
            String decoded = line.replace("\\n", "\n");
            if (!decoded.isBlank()) {
                messages.add(decoded);
            }
        }
        return messages;
    }

    @FunctionalInterface
    interface ResourceSource {
        @Nullable InputStream open();
    }
}
