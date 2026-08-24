package dev.hmclce.oceantheme.api;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Ocean Theme 插件注册服务
 *
 * Ocean Theme 内部服务。
 *
 * <p>HMCL CE 为每个插件使用隔离类加载器。外部插件注册入口时必须使用
 * {@link org.jackhuang.hmcl.plugin.PluginContext#registerSidebarItem(String, Runnable)}，
 * 而不是直接链接此类型。</p>
 */
public interface OceanThemeService {

    /**
     * 注册Ocean Theme风格的插件页面
     *
     * @param pluginId 插件ID，建议使用反向域名格式（如：com.example.myplugin）
     * @param displayName 显示名称，将出现在侧边栏
     * @param pageSupplier 页面提供器，延迟创建页面实例
     * @return true注册成功，false注册失败（如插件ID已存在）
     */
    default boolean registerPage(@NotNull String pluginId,
                                 @NotNull String displayName,
                                 @NotNull Supplier<OceanPluginPage> pageSupplier) {
        return registerMorePage(pluginId, displayName, pageSupplier);
    }

    /**
     * 注册显示在“更多”页面的插件入口。
     *
     * <p>入口按注册顺序显示在“大厅”之后。页面保持惰性创建，主题只在用户打开
     * 入口时调用提供器。</p>
     *
     * @param pluginId 插件 ID
     * @param displayName 侧栏显示名称
     * @param pageSupplier 页面提供器
     * @return true 注册成功，false 表示插件 ID 已存在
     */
    boolean registerMorePage(@NotNull String pluginId,
                             @NotNull String displayName,
                             @NotNull Supplier<OceanPluginPage> pageSupplier);

    /**
     * 注销插件页面
     *
     * @param pluginId 插件ID
     * @return true注销成功，false注销失败（如插件ID不存在）
     */
    boolean unregisterPage(@NotNull String pluginId);

    /**
     * 获取Ocean Theme组件工厂
     *
     * @return 组件工厂实例，用于创建Ocean Theme风格的UI组件
     */
    @NotNull
    OceanComponentFactory getComponentFactory();

    /**
     * 检查Ocean Theme是否处于激活状态
     *
     * @return true Ocean Theme模式已启用，false使用原生HMCL界面
     */
    boolean isOceanModeActive();

    /**
     * 获取Ocean Theme版本
     *
     * @return 版本字符串（如：1.0.4）
     */
    @NotNull
    String getVersion();

    /**
     * 导航到指定插件的页面
     *
     * @param pluginId 插件ID
     * @return true导航成功，false失败（如页面不存在）
     */
    boolean navigateToPage(@NotNull String pluginId);

    /**
     * 获取全局Ocean Theme服务实例
     *
     * @return Ocean Theme服务实例，如果Ocean Theme未安装则返回null
     */
    @Nullable
    static OceanThemeService getInstance() {
        try {
            Class<?> implClass = Class.forName("dev.hmclce.oceantheme.OceanThemeServiceImpl");
            return (OceanThemeService) implClass.getMethod("getInstance").invoke(null);
        } catch (Exception e) {
            return null;
        }
    }
}
