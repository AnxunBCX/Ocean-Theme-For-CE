package dev.hmclce.oceantheme;

import org.jetbrains.annotations.NotNullByDefault;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Guards the intended structure and provenance links of the software information page.
@NotNullByDefault
final class OceanAboutPageStructureTest {
    /// Verifies that short navigation rails cover the entire scroll viewport.
    @Test
    void shortSidebarsFillTheScrollViewportInsteadOfRevealingTheShellBackground() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanShellPage.java"));

        assertTrue(source.contains("sidebarScroll.setFitToHeight(true)"),
                "the sidebar surface must extend below its final navigation button");
    }

    /// Verifies the expected sections in the software information page.
    @Test
    void softwareInformationUsesThePclNexAboutPageSections() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanShellPages.java"));
        int methodStart = source.indexOf("private static Node createAboutPage()");
        int nextMethod = source.indexOf("private static Node createFeedbackPage()", methodStart);
        String aboutPage = source.substring(methodStart, nextMethod);

        assertTrue(aboutPage.contains("card(\"关于\""));
        assertTrue(aboutPage.contains("card(\"特别鸣谢\""));
        assertTrue(aboutPage.contains("card(\"贡献者们\""));
        assertTrue(aboutPage.contains("card(\"版权声明与法律信息\""));
        assertTrue(aboutPage.contains("HMCL CE 开发团队"));
        assertTrue(aboutPage.contains("HMCL 上游贡献者"));
        assertFalse(aboutPage.contains("card(\"本地目录\""),
                "local paths do not belong in the PCL-style software information page");
    }

    /// Verifies canonical HMCL CE and upstream provenance links.
    @Test
    void linksToThePublishedCeRepositoryAndCreditsTheAuthorizedPclOrigins() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanShellPages.java"));

        assertTrue(source.contains(
                "private static final String HMCL_CE_REPOSITORY_URL = \"https://github.com/HMCL-Community/HMCL-CE\";"
        ));
        assertTrue(source.contains("PCL / PCL2-Nex"));
        assertTrue(source.contains("https://github.com/PCL-Nex-Developer/PCL2-Nex"));
    }

    /// Verifies that contributor entries use the bundled portrait assets.
    @Test
    void contributorsUseBundledDeveloperAvatarsInsteadOfPlaceholderIcons() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanShellPages.java"));
        int methodStart = source.indexOf("private static Node createAboutPage()");
        int nextMethod = source.indexOf("private static Node createFeedbackPage()", methodStart);
        String aboutPage = source.substring(methodStart, nextMethod);

        assertTrue(aboutPage.contains("contributor(\"AnxunBCX\", \"avatars/anxunbcx.png\""));
        assertTrue(aboutPage.contains("contributor(\"XueL1ng\", \"avatars/xuel1ng.png\""));
        assertTrue(aboutPage.contains("new ImageView"),
                "PCL Nex-style contributor entries must display actual developer portraits");
        assertTrue(aboutPage.contains("new Circle(18.0, 18.0, 18.0)"),
                "developer portraits must use PCL Nex's circular crop");
        assertFalse(aboutPage.contains("new StackPane(SVG.PERSON.createIcon"),
                "generic person glyphs are not developer avatars");

        for (String avatar : List.of("anxunbcx.png", "xuel1ng.png", "huanghongxun.png",
                "glavo.png", "zkitefly.png")) {
            assertTrue(Files.isRegularFile(Path.of("src", "main", "resources", "dev", "hmclce",
                    "oceantheme", "avatars", avatar)), "missing bundled avatar: " + avatar);
        }
    }
}
