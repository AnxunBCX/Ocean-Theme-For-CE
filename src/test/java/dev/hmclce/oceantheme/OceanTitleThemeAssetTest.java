package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.animation.FxTestSupport;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Unmodifiable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Verifies packaged OpenPCL title assets and the JavaFX image rendering contract.
@NotNullByDefault
final class OceanTitleThemeAssetTest {
    /// Exact SHA-256 digests of the pinned OpenPCL title-theme assets.
    private static final @Unmodifiable Map<Integer, String> EXPECTED_SHA256 = Map.ofEntries(
            Map.entry(5, "9D03BF2261B2EF332618163F439528742AE6286FACA092931E7102D8E997EF41"),
            Map.entry(6, "1F9CE6E2CD4219AA957F4E47FA60B101AA040E54208A440887CAA2DA5D0E1AD1"),
            Map.entry(7, "75295EACF099A648E7E3855129648A3DE30E2A01A7E6664E08F0CA33A8ED1E27"),
            Map.entry(8, "FD49BCD281A63D1676E50EA93210B9CDE133718F075BD1E8B94AABFC96CC42FD"),
            Map.entry(9, "E8E6A4593E1211B8AB0E7662BC3DA89A3772D8C516AF93DC3F2BB22C0552C924"),
            Map.entry(10, "106218FA89AB5DE00AB4F2F6253655B32AE43DED501FADBEBFFE33520BFB8AA3"),
            Map.entry(11, "607AAADA4B6596714400BE1367DEA5E2046E0038ADD29B3E9563F15AD2195FF7"),
            Map.entry(12, "DDC5B83EC1B3C44FB74C956D61EEA2354119AB800AEB222A2EEC0118A9AE507D"),
            Map.entry(13, "1D97D73B20BB903196A7C2C64C78328EEA03D132B9ADF749D74C41B61AC5E682"),
            Map.entry(42, "53F7058E10C46D019387ECF557F9C0B088E767033CA7B312D50FFC4FC9BB947C"));

    /// Starts JavaFX before exercising real image views and decoded classpath resources.
    @BeforeAll
    static void startToolkit() throws InterruptedException {
        FxTestSupport.startToolkit();
    }

    /// Verifies every packaged asset is byte-identical to the pinned source and is a 1200x80 PNG.
    @Test
    void packagesPinnedOpenPclTitleAssetsByteForByte() throws IOException, NoSuchAlgorithmException {
        for (Map.Entry<Integer, String> expected : EXPECTED_SHA256.entrySet()) {
            byte[] bytes = resourceBytes(expected.getKey());

            assertEquals(expected.getValue(), sha256(bytes), "theme " + expected.getKey());
            assertTrue(bytes.length >= 24, "truncated PNG for theme " + expected.getKey());
            assertEquals(0x89, Byte.toUnsignedInt(bytes[0]));
            assertEquals('P', Byte.toUnsignedInt(bytes[1]));
            assertEquals('N', Byte.toUnsignedInt(bytes[2]));
            assertEquals('G', Byte.toUnsignedInt(bytes[3]));
            assertEquals(0x0D, Byte.toUnsignedInt(bytes[4]));
            assertEquals(0x0A, Byte.toUnsignedInt(bytes[5]));
            assertEquals(0x1A, Byte.toUnsignedInt(bytes[6]));
            assertEquals(0x0A, Byte.toUnsignedInt(bytes[7]));

            ByteBuffer dimensions = ByteBuffer.wrap(bytes, 16, 8).order(ByteOrder.BIG_ENDIAN);
            assertEquals(1200, dimensions.getInt(), "width for theme " + expected.getKey());
            assertEquals(80, dimensions.getInt(), "height for theme " + expected.getKey());
        }
    }

    /// Verifies theme 13 consumes caller-provided image opacity instead of deriving it from its ID.
    @Test
    void appliesCallerOpacityToThemeThirteen() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            ImageView imageView = new ImageView();

            OceanThemeInstaller.updateTitleThemeImage(imageView, 13, 0.37);

            assertNotNull(imageView.getImage());
            assertTrue(imageView.isVisible());
            assertEquals(0.37, imageView.getOpacity());
        });
    }

    /// Verifies OpenPCL theme 42 resolves its packaged image and caller-provided opacity.
    @Test
    void rendersThemeFortyTwoWithCallerOpacity() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            ImageView imageView = new ImageView();

            OceanThemeInstaller.updateTitleThemeImage(imageView, 42, 0.61);

            assertNotNull(imageView.getImage());
            assertTrue(imageView.getImage().getUrl().endsWith("/themes/42.png"));
            assertTrue(imageView.isVisible());
            assertEquals(0.61, imageView.getOpacity());
        });
    }

    /// Verifies an opacity-only refresh preserves the already decoded title image instance.
    @Test
    void reusesTitleImageWhenOnlyOpacityChanges() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            ImageView imageView = new ImageView();
            OceanThemeInstaller.updateTitleThemeImage(imageView, 42, 0.37);
            Image original = Objects.requireNonNull(imageView.getImage());

            OceanThemeInstaller.updateTitleThemeImage(imageView, 42, 0.61);

            assertSame(original, imageView.getImage());
            assertEquals(0.61, imageView.getOpacity());
            assertTrue(imageView.isVisible());
        });
    }

    /// Verifies a theme without title artwork clears stale image state and hides the view.
    @Test
    void clearsTitleArtworkForThemeFour() throws InterruptedException {
        FxTestSupport.onFxThread(() -> {
            ImageView imageView = new ImageView(new WritableImage(1, 1));
            imageView.setVisible(true);

            OceanThemeInstaller.updateTitleThemeImage(imageView, 4, 0.87);

            assertNull(imageView.getImage());
            assertFalse(imageView.isVisible());
        });
    }

    /// Verifies palette image opacity flows from the service into the installer refresh API.
    @Test
    void servicePassesCalculatedOpacityToTheInstaller() throws IOException {
        String source = Files.readString(Path.of("src", "main", "java", "dev", "hmclce",
                "oceantheme", "OceanThemeService.java"));

        assertTrue(source.contains("OceanThemeInstaller.refreshTitleThemeImages(\n"
                + "                    decorator, palette.titleImageId(), palette.titleImageOpacity());"));
    }

    /// Reads one required title-theme resource from the test runtime classpath.
    private static byte[] resourceBytes(int themeId) throws IOException {
        String path = "dev/hmclce/oceantheme/themes/" + themeId + ".png";
        try (InputStream resource = Objects.requireNonNull(
                OceanTitleThemeAssetTest.class.getClassLoader().getResourceAsStream(path),
                "missing classpath resource " + path)) {
            return resource.readAllBytes();
        }
    }

    /// Calculates the uppercase SHA-256 representation used by the pinned digest table.
    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().withUpperCase().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
