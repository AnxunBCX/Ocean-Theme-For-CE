package dev.hmclce.oceantheme;

import dev.hmclce.oceantheme.api.OceanComponentFactory;
import dev.hmclce.oceantheme.api.OceanPluginPage;
import dev.hmclce.oceantheme.api.OceanThemeService;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.decorator.DecoratorPage;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Ocean Theme 服务实现
 */
public class OceanThemeServiceImpl implements OceanThemeService {

    private static OceanThemeServiceImpl instance;

    private final Map<String, PluginPageEntry> registeredPages = new LinkedHashMap<>();
    private final List<Consumer<PluginPageEntry>> pageRegistrationListeners = new CopyOnWriteArrayList<>();
    private final OceanComponentFactory componentFactory = new OceanComponentFactoryImpl();

    private OceanThemeServiceImpl() {
        System.out.println("[Ocean Theme Service] 服务已初始化");
    }

    public static synchronized OceanThemeServiceImpl getInstance() {
        if (instance == null) {
            instance = new OceanThemeServiceImpl();
        }
        return instance;
    }

    @Override
    public boolean registerMorePage(@NotNull String pluginId,
                                    @NotNull String displayName,
                                    @NotNull Supplier<OceanPluginPage> pageSupplier) {
        PluginPageEntry entry;
        synchronized (registeredPages) {
            if (registeredPages.containsKey(pluginId)) {
                System.err.println("[Ocean Theme Service] 插件页面已存在: " + pluginId);
                return false;
            }

            entry = new PluginPageEntry(pluginId, displayName, pageSupplier);
            registeredPages.put(pluginId, entry);
        }

        System.out.println("[Ocean Theme Service] 已注册插件页面: " + pluginId + " (" + displayName + ")");
        pageRegistrationListeners.forEach(listener -> listener.accept(entry));
        return true;
    }

    @Override
    public boolean unregisterPage(@NotNull String pluginId) {
        PluginPageEntry removed;
        synchronized (registeredPages) {
            removed = registeredPages.remove(pluginId);
        }
        if (removed != null) {
            System.out.println("[Ocean Theme Service] 已注销插件页面: " + pluginId);
            return true;
        }
        return false;
    }

    @NotNull
    @Override
    public OceanComponentFactory getComponentFactory() {
        return componentFactory;
    }

    @Override
    public boolean isOceanModeActive() {
        return OceanThemeInstaller.isOceanMode();
    }

    @NotNull
    @Override
    public String getVersion() {
        return "1.0.1";
    }

    @Override
    public boolean navigateToPage(@NotNull String pluginId) {
        PluginPageEntry entry = registeredPages.get(pluginId);
        if (entry == null) {
            System.err.println("[Ocean Theme Service] 插件页面不存在: " + pluginId);
            return false;
        }

        try {
            Platform.runLater(() -> {
                OceanPluginPage pluginPage = entry.pageSupplier.get();
                OceanPageWrapper wrapper = new OceanPageWrapper(pluginPage);
                Controllers.navigate(wrapper);
            });
            return true;
        } catch (Exception e) {
            System.err.println("[Ocean Theme Service] 导航到插件页面失败: " + pluginId);
            e.printStackTrace();
            return false;
        }
    }

    /**
     * 获取所有已注册的插件页面
     */
    List<PluginPageEntry> getRegisteredPages() {
        synchronized (registeredPages) {
            return new ArrayList<>(registeredPages.values());
        }
    }

    void addPageRegistrationListener(Consumer<PluginPageEntry> listener) {
        pageRegistrationListeners.add(listener);
    }

    /**
     * 插件页面注册项
     */
    public static class PluginPageEntry {
        public final String pluginId;
        public final String displayName;
        public final Supplier<OceanPluginPage> pageSupplier;

        public PluginPageEntry(String pluginId, String displayName, Supplier<OceanPluginPage> pageSupplier) {
            this.pluginId = pluginId;
            this.displayName = displayName;
            this.pageSupplier = pageSupplier;
        }
    }

    /**
     * Ocean Theme 页面包装器，将 OceanPluginPage 包装成 DecoratorPage
     */
    private static class OceanPageWrapper extends StackPane implements DecoratorPage {
        private final ReadOnlyObjectWrapper<State> state;
        private final OceanPluginPage pluginPage;

        public OceanPageWrapper(OceanPluginPage pluginPage) {
            this.pluginPage = pluginPage;
            this.state = new ReadOnlyObjectWrapper<>(State.fromTitle(pluginPage.getTitle()));

            // 应用Ocean Theme背景
            if (pluginPage.useOceanBackground()) {
                getStyleClass().add("ocean-api-page");
            }

            // 获取页面内容
            Node content = pluginPage.getContent();
            getChildren().add(content);

            // 设置可见性监听
            sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene != null) {
                    pluginPage.onShow();
                } else {
                    pluginPage.onHide();
                }
            });
        }

        @Override
        public ReadOnlyObjectProperty<State> stateProperty() {
            return state.getReadOnlyProperty();
        }

        public void destroy() {
            pluginPage.onDestroy();
        }
    }
}
