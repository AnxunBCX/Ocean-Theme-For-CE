package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanCavePaneTest {
    @BeforeAll
    static void startToolkit() throws Exception {
        FxTestSupport.startToolkit();
    }

    @Test
    void guardsAnimationReentryAndRestoresOnPageHide() throws Exception {
        FxTestSupport.onFxThread(() -> {
            OceanCavePane cave = new OceanCavePane(() -> "邪王真眼是最强的！");

            assertTrue(cave.playNextMessage());
            assertFalse(cave.playNextMessage());
            assertTrue(cave.isAnimating());

            cave.onPageHidden();

            assertFalse(cave.isAnimating());
            assertEquals(OceanCavePane.DEFAULT_TEXT, cave.displayedText());
            assertEquals(1.0, cave.messageOpacity(), 0.001);
        });
    }

    @Test
    void startsTypewriterImmediatelyWithoutFlashingTheFullMessage() throws Exception {
        FxTestSupport.onFxThread(() -> {
            OceanCavePane cave = new OceanCavePane(() -> "测试消息");

            assertTrue(cave.playNextMessage());

            assertEquals("", cave.displayedText());
            assertEquals(1.0, cave.messageOpacity(), 0.001);
        });
    }

    @Test
    void toolboxLifecycleStopsTheCaveAnimation() throws Exception {
        FxTestSupport.onFxThread(() -> {
            OceanCavePane cave = new OceanCavePane(() -> "测试消息");
            OceanToolboxPage toolbox = new OceanToolboxPage(cave, cave);
            cave.playNextMessage();

            toolbox.onPageHidden();

            assertFalse(cave.isAnimating());
            assertEquals(OceanCavePane.DEFAULT_TEXT, cave.displayedText());
        });
    }
}
