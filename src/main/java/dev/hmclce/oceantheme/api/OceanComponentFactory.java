package dev.hmclce.oceantheme.api;

import javafx.scene.layout.Region;
import org.jetbrains.annotations.NotNull;

/**
 * Ocean Theme 风格组件工厂
 *
 * 提供创建符合Ocean Theme设计规范的UI组件的便捷方法
 */
public interface OceanComponentFactory {

    /**
     * 创建Ocean Theme风格的卡片容器
     * @param title 卡片标题
     * @return 卡片容器节点
     */
    @NotNull
    Region createCard(@NotNull String title);

    /**
     * 创建Ocean Theme风格的主操作按钮（红色）
     * @param text 按钮文字
     * @return 按钮节点
     */
    @NotNull
    Region createPrimaryButton(@NotNull String text);

    /**
     * 创建Ocean Theme风格的次要按钮（灰色）
     * @param text 按钮文字
     * @return 按钮节点
     */
    @NotNull
    Region createSecondaryButton(@NotNull String text);

    /**
     * 创建Ocean Theme风格的文本输入框
     * @param promptText 提示文字
     * @return 输入框节点
     */
    @NotNull
    Region createTextField(@NotNull String promptText);

    /**
     * 创建Ocean Theme风格的多行文本框
     * @param promptText 提示文字
     * @return 文本框节点
     */
    @NotNull
    Region createTextArea(@NotNull String promptText);

    /**
     * 创建Ocean Theme风格的下拉选择框
     * @param promptText 提示文字
     * @return 下拉框节点
     */
    @NotNull
    Region createComboBox(@NotNull String promptText);

    /**
     * 创建Ocean Theme风格的警告提示框
     * @param message 警告消息
     * @return 警告框节点
     */
    @NotNull
    Region createWarningBox(@NotNull String message);

    /**
     * 创建Ocean Theme风格的信息提示框
     * @param message 信息消息
     * @return 信息框节点
     */
    @NotNull
    Region createInfoBox(@NotNull String message);

    /**
     * 创建Ocean Theme风格的成功提示框
     * @param message 成功消息
     * @return 成功框节点
     */
    @NotNull
    Region createSuccessBox(@NotNull String message);
}
