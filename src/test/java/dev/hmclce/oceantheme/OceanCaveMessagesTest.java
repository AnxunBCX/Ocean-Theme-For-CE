package dev.hmclce.oceantheme;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanCaveMessagesTest {
    @Test
    void parsesUtf8BomBlankLinesAndLiteralNewlines() throws Exception {
        String source = "﻿第一条\n\n第二行\\n换行\n  \n邪王真眼是最强的！\n";

        assertEquals(List.of("第一条", "第二行\n换行", "邪王真眼是最强的！"),
                OceanCaveMessages.parse(new StringReader(source)));
    }

    @Test
    void fallsBackWhenResourceIsMissingOrEmpty() {
        OceanCaveMessages missing = new OceanCaveMessages(() -> null);
        OceanCaveMessages empty = new OceanCaveMessages(() ->
                new ByteArrayInputStream("\n  \n".getBytes(StandardCharsets.UTF_8)));

        assertFalse(missing.messages().isEmpty());
        assertFalse(empty.messages().isEmpty());
        assertTrue(missing.messages().contains("邪王真眼是最强的！"));
    }

    @Test
    void cachesTheLoadedMessages() {
        AtomicInteger opens = new AtomicInteger();
        OceanCaveMessages messages = new OceanCaveMessages(() -> {
            opens.incrementAndGet();
            return new ByteArrayInputStream("只读取一次\n".getBytes(StandardCharsets.UTF_8));
        });

        List<String> first = messages.messages();
        List<String> second = messages.messages();

        assertEquals(1, opens.get());
        assertSame(first, second);
        assertEquals(List.of("只读取一次"), first);
    }

    @Test
    void fallsBackAfterReadFailure() {
        OceanCaveMessages messages = new OceanCaveMessages(() -> new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("unavailable");
            }
        });

        assertFalse(messages.messages().isEmpty());
    }

    @Test
    void attributesThePclCaveMessageToPcl() throws IOException {
        try (InputStream resource = OceanCaveMessagesTest.class.getResourceAsStream("data/cave-messages.txt")) {
            assertTrue(resource != null, "Missing bundled cave messages");
            String messages = new String(resource.readAllBytes(), StandardCharsets.UTF_8);

            assertTrue(messages.contains("PCL 的蓝色图标是用硫酸铜染色的！"));
            assertFalse(messages.contains("Ocean Theme 的蓝色图标是用硫酸铜染色的！"));
        }
    }
}
