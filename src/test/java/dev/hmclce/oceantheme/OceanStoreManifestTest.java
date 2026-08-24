package dev.hmclce.oceantheme;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jackhuang.hmcl.plugin.PluginManifest;
import org.jackhuang.hmcl.plugin.store.PluginStoreManifest;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Validates repository metadata and the distributable Ocean Theme package.
@NotNullByDefault
final class OceanStoreManifestTest {
    /// Canonical source repository URL used in release metadata.
    private static final String REPOSITORY_URL = "https://github.com/AnxunBCX/Ocean-Theme-For-CE";

    /// Release version represented by the package and the store manifest.
    private static final String VERSION = "1.0.0";

    /// Deterministic package path produced by the release build.
    private static final Path PACKAGE_PATH = Path.of(
            "build", "npl", "dev.hmclce.oceantheme-v" + VERSION + ".npl"
    );

    /// Verifies that the store manifest describes the exact package built from `plugin.json`.
    @Test
    void publishesOneInstallableVersionMatchingTheBuiltPackage() throws Exception {
        PluginManifest packageManifest;
        try (Reader reader = Files.newBufferedReader(Path.of("plugin.json"))) {
            packageManifest = PluginManifest.fromJson(reader);
        }
        PluginStoreManifest storeManifest = new Gson().fromJson(
                Files.readString(Path.of("manifest.json")),
                PluginStoreManifest.class
        );

        assertNotNull(storeManifest);
        storeManifest.validate(packageManifest.getId());
        assertEquals(2, storeManifest.getSchemaVersion());
        assertEquals("github.com/AnxunBCX/Ocean-Theme-For-CE", storeManifest.getRepository());
        assertEquals("MIT", storeManifest.getLicense());
        assertEquals(REPOSITORY_URL, storeManifest.getWebsite());
        assertEquals(REPOSITORY_URL, storeManifest.getSource());
        assertEquals(
                "https://raw.githubusercontent.com/AnxunBCX/Ocean-Theme-For-CE/main/README.md",
                storeManifest.getReadmeUrl()
        );
        assertEquals(1, storeManifest.getVersions().size());

        PluginStoreManifest.PluginVersionEntry version = storeManifest.getVersions().get(0);
        assertEquals(packageManifest.getVersion(), version.getVersion());
        assertEquals(packageManifest.getSchemaVersion(), version.getPluginApiVersion());
        assertEquals(packageManifest.getPermissions(), version.getPermissions());
        assertEquals(packageManifest.getRequiredPermissions(), version.getRequiredPermissions());
        assertEquals(packageManifest.getPluginDependencies(), version.getDependencies());
        assertEquals(packageManifest.getLauncherVersion(), version.getLauncherVersion());
        assertEquals("17", version.getRequiredJavaVersion());
        assertEquals("stable", version.getChannel());
        assertTrue(version.isRequiresRestart());
        assertEquals("2026-08-24", version.getReleaseDate());
        assertEquals(
                REPOSITORY_URL + "/releases/download/v" + VERSION + "/dev.hmclce.oceantheme-v" + VERSION + ".npl",
                version.getPackageUrl()
        );
        assertEquals(Long.valueOf(Files.size(PACKAGE_PATH)), version.getSize());
        assertEquals(sha256(PACKAGE_PATH), version.getSha256().toLowerCase(java.util.Locale.ROOT));
    }

    /// Verifies that public-facing metadata retains the upstream acknowledgement.
    @Test
    void releaseMetadataDisclosesUpstreamOrigins() throws IOException {
        String readme = Files.readString(Path.of("README.md"));
        JsonObject pluginManifest = JsonParser.parseString(Files.readString(Path.of("plugin.json"))).getAsJsonObject();

        assertFalse(readme.contains("不包含或移植其他启动器的源代码"));
        assertTrue(readme.contains("PCL2-Nex"));
        assertTrue(Files.isRegularFile(Path.of("NOTICE")));
        assertFalse(pluginManifest.getAsJsonPrimitive("description").getAsString().contains("不包含或移植"));
        assertEquals("AnxunBCX", pluginManifest.getAsJsonPrimitive("author").getAsString());
    }

    /// Verifies that MIT licensing and the attribution notice accompany both package layers.
    @Test
    void packagesThirdPartyNoticesWithTheBinary() throws IOException {
        try (ZipFile packageZip = new ZipFile(PACKAGE_PATH.toFile())) {
            assertNotNull(packageZip.getEntry("NOTICE"));
            assertNotNull(packageZip.getEntry("LICENSE"));

            try (InputStream jarBytes = packageZip.getInputStream(Objects.requireNonNull(
                    packageZip.getEntry("libs/ocean-theme-for-ce-" + VERSION + ".jar")
            )); JarInputStream jar = new JarInputStream(jarBytes)) {
                boolean hasNotice = false;
                boolean hasLicense = false;
                @Nullable JarEntry entry = jar.getNextJarEntry();
                while (entry != null) {
                    hasNotice |= entry.getName().equals("META-INF/NOTICE");
                    hasLicense |= entry.getName().equals("META-INF/LICENSE");
                    entry = jar.getNextJarEntry();
                }
                assertTrue(hasNotice, "the plugin JAR must contain META-INF/NOTICE");
                assertTrue(hasLicense, "the plugin JAR must contain META-INF/LICENSE");
            }
        }
    }

    /// Calculates the lowercase SHA-256 digest of one file.
    private static String sha256(Path file) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
        } catch (NoSuchAlgorithmException exception) {
            throw new AssertionError("SHA-256 is unavailable", exception);
        }
    }
}
