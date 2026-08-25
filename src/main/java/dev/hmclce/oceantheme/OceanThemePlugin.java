/*
 * Decompiled with CFR 0.152.
 */
package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.OceanThemeInstaller;
import java.util.Objects;
import javafx.application.Platform;
import org.jackhuang.hmcl.plugin.Plugin;
import org.jackhuang.hmcl.plugin.PluginContext;
import org.jackhuang.hmcl.plugin.PluginManifest;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

/// Owns Ocean Theme initialization, activation, and shutdown within the HMCL plugin lifecycle.
@NotNullByDefault
public final class OceanThemePlugin
implements Plugin {
    /// Manifest supplied during load, or `null` outside the loaded lifecycle.
    @Nullable
    private PluginManifest manifest;

    /// Host context supplied during load, or `null` before the first load.
    @Nullable
    private PluginContext context;

    /// Initializes persistent plugin services and registers the Ocean mode control.
    @Override
    public void onLoad(PluginContext context) {
        this.context = context;
        this.manifest = context.getManifest();
        // Load the persisted interface preference before JavaFX constructs the
        // decorator skin.  The Mixins are installed at JVM startup, so this
        // value must be available even when the user selected the native HMCL
        // layout in an earlier run.
        OceanThemeInstaller.initialize(context.getDataDirectory());
        OceanThemeService.initialize(context.getDataDirectory());

        // 初始化Ocean Theme API服务
        OceanThemeServiceImpl.getInstance();
        System.out.println("[Ocean Theme] API 服务已初始化，等待其他插件注册页面");

        /*
         * Ocean Theme shows its launcher icon on its own while the main window is being
         * built, so ask HMCL to do the same.  This has to be a property rather
         * than a call into StartupLogo: onLoad runs during
         * initializeSettingsRuntime(), before Launcher.start() reaches
         * StartupLogo.show(), and a property needs no linkage, so an HMCL build
         * without that class still loads this plugin instead of failing with
         * NoClassDefFoundError.
         *
         * An explicit -Dhmcl.startupLogo on the command line wins.
         */
        if (OceanThemeInstaller.isOceanMode() && System.getProperty("hmcl.startupLogo") == null) {
            System.setProperty("hmcl.startupLogo", "true");
        }
        context.registerSidebarItem("界面模式：切换 Ocean Theme / HMCL CE", OceanThemeInstaller::toggleMode);

        System.out.println("[Ocean Theme] lifecycle loaded; active Mixins=" + System.getProperty("hmcl.plugin.mixins.active", ""));
    }

    /// Activates palette publication before scheduling decorator installation.
    @Override
    public void onEnable() {
        long generation = OceanThemeService.activate();
        if (OceanThemeInstaller.isOceanMode()) {
            Platform.runLater(() -> {
                if (!OceanThemeService.isActiveGeneration(generation)) {
                    return;
                }
                OceanThemeInstaller.installCurrentDecorator();
                if (!OceanThemeService.isActiveGeneration(generation)) {
                    return;
                }
                OceanThemeService.applyCurrent(generation);
            });
        }


        System.out.println("[Ocean Theme] enabled");
    }

    /// Stops all lifecycle-owned effects while retaining persisted and process rainbow state.
    @Override
    public void onDisable() {
        OceanThemePlugin.stopPluginEffects();
        // Don't immediately restore the decorator - wait for restart
        // This prevents visual glitches and ensures clean uninstallation
        System.out.println("[Ocean Theme] disabled; restart HMCL CE to fully remove Ocean Theme effects");
    }

    /// Releases all lifecycle-owned effects and the loaded manifest reference.
    @Override
    public void onUnload() {
        OceanThemePlugin.stopPluginEffects();
        this.manifest = null;
    }

    /// Stops theme publication animations and page-independent toolbox effects.
    private static void stopPluginEffects() {
        OceanThemeService.stopAnimations();
        OceanToolboxEffects.stopAll();
    }

    /// Returns the loaded plugin manifest.
    @Override
    public PluginManifest getManifest() {
        return Objects.requireNonNull(this.manifest, "Ocean Theme has not been loaded yet");
    }

}
