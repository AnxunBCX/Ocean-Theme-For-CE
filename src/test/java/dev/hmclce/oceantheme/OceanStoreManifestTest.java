package dev.hmclce.oceantheme;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jackhuang.hmcl.plugin.PluginManifest;
import org.jackhuang.hmcl.plugin.store.PluginStoreManifest;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Objects;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
    private static final String VERSION = "1.0.1";

    /// Deterministic package path produced by the release build.
    private static final Path PACKAGE_PATH = Path.of(
            "build", "npl", "dev.hmclce.oceantheme-v" + VERSION + ".npl"
    );

    /// Repository path of the verbatim OpenPCL license copy.
    private static final Path OPENPCL_LICENSE_PATH = Path.of(
            "THIRD-PARTY-LICENSES", "OpenPCL.txt"
    );

    /// Package entry that carries the verbatim OpenPCL license copy.
    private static final String OPENPCL_LICENSE_ENTRY = "THIRD-PARTY-LICENSES/OpenPCL.txt";

    /// SHA-256 of OpenPCL commit 5e947bfa596fb893b0d0765f1f7f40fff938e9ec's LICENCE file.
    private static final String OPENPCL_LICENSE_SHA256 =
            "f0131d82a153c32f7f17e166ae5ec11791ac57551d9fc12240d88deea54d039e";

    /// Verifies that the store manifest describes one installable package contract.
    @Test
    void publishesOneInstallableVersionWithCompatibleMetadata() throws Exception {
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
        assertEquals("2026-08-25", version.getReleaseDate());
        assertEquals(
                REPOSITORY_URL + "/releases/download/v" + VERSION + "/dev.hmclce.oceantheme-v" + VERSION + ".npl",
                version.getPackageUrl()
        );
    }

    /// Verifies that public-facing metadata retains the upstream acknowledgement.
    @Test
    void releaseMetadataDisclosesUpstreamOrigins() throws IOException {
        String readme = Files.readString(Path.of("README.md"));
        String notice = Files.readString(Path.of("NOTICE"));
        JsonObject pluginManifest = JsonParser.parseString(Files.readString(Path.of("plugin.json"))).getAsJsonObject();

        assertFalse(readme.contains("不包含或移植其他启动器的源代码"));
        assertTrue(readme.contains("PCL2-Nex"));
        assertTrue(Files.isRegularFile(Path.of("NOTICE")));
        assertTrue(notice.contains("OpenPCL: https://github.com/CortexaX/OpenPCL"));
        assertTrue(notice.contains("Source commit: 5e947bfa596fb893b0d0765f1f7f40fff938e9ec"));
        assertTrue(notice.contains("Copyright (c) 2026 CortexaX"));
        assertTrue(notice.contains("Plain Craft Launcher 2/Modules/ModSecret.vb"));
        assertTrue(notice.contains("Plain Craft Launcher 2/Modules/Base/ModBase.vb"));
        assertTrue(notice.contains("Plain Craft Launcher 2/Images/Themes"));
        assertTrue(notice.contains("Plain Craft Launcher (PCL): https://github.com/Meloong-Git/PCL"));
        assertTrue(notice.contains("PCL2-Nex: https://github.com/PCL-Nex-Developer/PCL2-Nex"));
        assertTrue(notice.contains("This project is an independent HMCL CE plugin"));
        assertTrue(notice.contains("The MIT license applies only to copyrightable material for which "
                + "the Ocean Theme contributors can grant that license."));
        assertFalse(pluginManifest.getAsJsonPrimitive("description").getAsString().contains("不包含或移植"));
        assertEquals("AnxunBCX", pluginManifest.getAsJsonPrimitive("author").getAsString());
    }

    /// Verifies that MIT licensing and the attribution notice accompany both package layers.
    @Test
    void packagesThirdPartyNoticesWithTheBinary() throws Exception {
        byte @Unmodifiable [] repositoryLicense = Files.readAllBytes(OPENPCL_LICENSE_PATH);
        assertEquals(OPENPCL_LICENSE_SHA256, HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(repositoryLicense)));

        try (ZipFile packageZip = new ZipFile(PACKAGE_PATH.toFile())) {
            assertNotNull(packageZip.getEntry("NOTICE"));
            assertNotNull(packageZip.getEntry("LICENSE"));

            byte @Unmodifiable [] packagedLicense;
            try (InputStream licenseBytes = packageZip.getInputStream(Objects.requireNonNull(
                    packageZip.getEntry(OPENPCL_LICENSE_ENTRY)))) {
                packagedLicense = licenseBytes.readAllBytes();
            }
            assertArrayEquals(repositoryLicense, packagedLicense);

            byte @Unmodifiable [] pluginJar;
            try (InputStream jarBytes = packageZip.getInputStream(Objects.requireNonNull(
                    packageZip.getEntry("libs/ocean-theme-for-ce-" + VERSION + ".jar")))) {
                pluginJar = jarBytes.readAllBytes();
            }

            readRequiredJarEntry(pluginJar, "META-INF/NOTICE");
            readRequiredJarEntry(pluginJar, "META-INF/LICENSE");
            assertArrayEquals(repositoryLicense, readRequiredJarEntry(pluginJar, OPENPCL_LICENSE_ENTRY));
        }
    }

    /// Reads one required entry from an in-memory plugin JAR and fails when it is absent.
    private static byte @Unmodifiable [] readRequiredJarEntry(
            byte @Unmodifiable [] jarBytes, String entryName) throws IOException {
        try (JarInputStream jar = new JarInputStream(new java.io.ByteArrayInputStream(jarBytes))) {
            @Nullable JarEntry entry = jar.getNextJarEntry();
            while (entry != null) {
                if (entryName.equals(entry.getName())) {
                    return jar.readAllBytes();
                }
                entry = jar.getNextJarEntry();
            }
        }
        throw new IOException("Missing plugin JAR entry: " + entryName);
    }

}
