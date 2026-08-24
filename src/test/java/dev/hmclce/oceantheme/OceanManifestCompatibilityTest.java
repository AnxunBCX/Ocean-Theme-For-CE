package dev.hmclce.oceantheme;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jackhuang.hmcl.plugin.PluginVersionConstraint;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanManifestCompatibilityTest {
    @Test
    void launcherConstraintAcceptsTheBundledCeBetaAndReleaseBuilds() throws IOException {
        JsonObject manifest = JsonParser.parseString(Files.readString(Path.of("plugin.json"))).getAsJsonObject();
        PluginVersionConstraint constraint = PluginVersionConstraint.parse(
                manifest.getAsJsonPrimitive("launcherVersion").getAsString()
        );

        assertTrue(constraint.matches("26.8-beta"));
        assertTrue(constraint.matches("26.8-beta.1"));
        assertTrue(constraint.matches("26.8-beta.SNAPSHOT"));
        assertTrue(constraint.matches("26.8-release.3"));
    }

    @Test
    void declaresEverySensitiveLauncherCapabilityUsedByThePlugin() throws IOException {
        JsonObject manifest = JsonParser.parseString(Files.readString(Path.of("plugin.json"))).getAsJsonObject();
        Set<String> permissions = new HashSet<>();
        manifest.getAsJsonArray("permissions").forEach(element -> permissions.add(element.getAsString()));
        Set<String> requiredPermissions = new HashSet<>();
        manifest.getAsJsonArray("requiredPermissions")
                .forEach(element -> requiredPermissions.add(element.getAsString()));

        Set<String> expectedPermissions = Set.of(
                "filesystem",
                "network",
                "process",
                "account",
                "game-launch",
                "launcher-ui",
                "clipboard",
                "mixin"
        );
        assertEquals(expectedPermissions, permissions);
        assertEquals(expectedPermissions, requiredPermissions);
    }
}
