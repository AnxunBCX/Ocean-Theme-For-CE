package dev.hmclce.oceantheme.api;

import javafx.scene.Node;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Ocean Theme 插件页面接口
 *
 * 其他插件可以实现此接口来创建符合Ocean Theme风格的页面
 */
public interface OceanPluginPage {

    /**
     * 获取页面标题
     * @return 页面标题，显示在顶部标题栏
     */
    @NotNull
    String getTitle();

    /**
     * 获取页面图标（可选）
     * @return SVG路径或null使用默认图标
     */
    @Nullable
    default String getIconPath() {
        return null;
    }

    /**
     * 获取页面内容节点
     * @return JavaFX节点，将被放置在Ocean Theme主容器中
     */
    @NotNull
    Node getContent();

    /**
     * 页面显示时调用
     */
    default void onShow() {}

    /**
     * 页面隐藏时调用
     */
    default void onHide() {}

    /**
     * 页面销毁时调用（用于清理资源）
     */
    default void onDestroy() {}

    /**
     * 是否启用Ocean Theme默认背景色
     * @return true使用Ocean Theme米色背景，false使用透明背景
     */
    default boolean useOceanBackground() {
        return true;
    }

}
