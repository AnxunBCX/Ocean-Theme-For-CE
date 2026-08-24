package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXDialogLayout;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.jackhuang.hmcl.ui.construct.MessageDialogPane;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanButtonThemeColorTest {
    private static final PseudoClass HOVER = PseudoClass.getPseudoClass("hover");
    private static final Color TEXT_ONE = Color.web("#234567");
    private static final Color ACCENT_ONE = Color.web("#287fc1");
    private static final Color TEXT_TWO = Color.web("#e7c4a2");
    private static final Color ACCENT_TWO = Color.web("#d75988");
    private static final Color DISABLED_ONE = Color.web("#23456761");
    private static final Color DISABLED_TWO = Color.web("#e7c4a261");
    private static final Color DANGER_DARK = Color.web("#ce2111");
    private static final Color DANGER_LIGHT = Color.web("#ff4c4c");
    private static final long FX_TIMEOUT_SECONDS = 30L;

    @BeforeAll
    static void startToolkit() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyRunning) {
            started.countDown();
        }
        assertTrue(started.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS),
                "JavaFX toolkit did not start");
        Platform.setImplicitExit(false);
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void keepsBorderTextAndIconOnTheSameDynamicThemeColor() throws Exception {
        Colors colors = runOnFxThread(() -> {
            JFXButton button = new JFXButton("动态按钮");
            SVGPath icon = new SVGPath();
            icon.setContent("M0 0 L8 0 L8 8 L0 8 Z");
            icon.getStyleClass().add("svg");
            button.setGraphic(icon);
            button.getStyleClass().add("ocean-outline-button");

            StackPane root = new StackPane(button);
            root.getStyleClass().add("ocean-theme-root");
            root.setStyle(palette(TEXT_ONE, ACCENT_ONE));
            Scene scene = new Scene(root, 320.0, 160.0);
            scene.getStylesheets().add(stylesheet());
            root.applyCss();
            root.layout();

            Text text = (Text) button.lookup(".text");
            assertNotNull(text, "JFXButton text node should be created by CSS");
            Snapshot normal = snapshot(button, text, icon);

            button.pseudoClassStateChanged(HOVER, true);
            root.applyCss();
            Snapshot hover = snapshot(button, text, icon);

            button.pseudoClassStateChanged(HOVER, false);
            root.setStyle(palette(TEXT_TWO, ACCENT_TWO));
            root.applyCss();
            Snapshot switched = snapshot(button, text, icon);

            button.setDisable(true);
            root.applyCss();
            Snapshot disabled = snapshot(button, text, icon);
            return new Colors(normal, hover, switched, disabled);
        });

        assertSnapshot(TEXT_ONE, colors.normal());
        assertSnapshot(ACCENT_ONE, colors.hover());
        assertSnapshot(TEXT_TWO, colors.switched());
        assertSnapshot(DISABLED_TWO, colors.disabled());
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void keepsDangerButtonOnOceanRedAcrossThemeChanges() throws Exception {
        Colors colors = runOnFxThread(() -> {
            JFXButton button = new JFXButton("千万别点");
            SVGPath icon = new SVGPath();
            icon.setContent("M0 0 L8 0 L8 8 L0 8 Z");
            icon.getStyleClass().add("svg");
            button.setGraphic(icon);
            button.getStyleClass().addAll("ocean-outline-button", "ocean-danger-button");

            StackPane root = new StackPane(button);
            root.getStyleClass().addAll("ocean-theme-root", "ocean-light", "ocean-palette-active");
            root.setStyle(palette(TEXT_ONE, ACCENT_ONE));
            Scene scene = new Scene(root, 320.0, 160.0);
            scene.getStylesheets().add(stylesheet());
            root.applyCss();
            root.layout();

            Text text = (Text) button.lookup(".text");
            assertNotNull(text);
            Snapshot normal = snapshot(button, text, icon);

            button.pseudoClassStateChanged(HOVER, true);
            root.applyCss();
            Snapshot hover = snapshot(button, text, icon);

            button.pseudoClassStateChanged(HOVER, false);
            root.setStyle(palette(TEXT_TWO, ACCENT_TWO));
            root.applyCss();
            Snapshot switched = snapshot(button, text, icon);
            return new Colors(normal, hover, switched, switched);
        });

        assertSnapshot(DANGER_DARK, colors.normal());
        assertSnapshot(DANGER_LIGHT, colors.hover());
        assertSnapshot(DANGER_DARK, colors.switched());
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void stylesOnlyDangerMessageSemanticsWithFixedOceanRed() throws Exception {
        WarningDialogColors colors = runOnFxThread(() -> {
            MessageDialogPane warning = new MessageDialogPane.Builder(
                    "这是最后的警告，是否继续操作？", "警告",
                    MessageDialogPane.MessageType.WARNING)
                    .yesOrNo(null, null)
                    .build();
            OceanDialogSupport.markMessageType(warning, MessageDialogPane.MessageType.WARNING);
            OceanDialogSupport.prepareContent(warning);

            MessageDialogPane info = new MessageDialogPane.Builder(
                    "普通消息", "提示", MessageDialogPane.MessageType.INFO)
                    .ok(null)
                    .build();
            OceanDialogSupport.markMessageType(info, MessageDialogPane.MessageType.INFO);
            OceanDialogSupport.prepareContent(info);

            HBox dialogs = new HBox(24.0, warning, info);
            StackPane root = new StackPane(dialogs);
            root.getStyleClass().addAll("ocean-theme-root", "ocean-light", "ocean-palette-active");
            root.setStyle(palette(TEXT_ONE, ACCENT_ONE));
            Scene scene = new Scene(root, 1040.0, 420.0);
            scene.getStylesheets().add(stylesheet());
            root.applyCss();
            root.layout();

            assertTrue(warning.getStyleClass().contains("ocean-warning-dialog"));
            assertFalse(warning.getStyleClass().contains("ocean-error-dialog"));
            assertFalse(info.getStyleClass().contains("ocean-warning-dialog"));
            assertFalse(info.getStyleClass().contains("ocean-error-dialog"));

            WarningDialogSnapshot initial = warningDialogSnapshot(warning);
            Color initialInfoTitle = dialogTitleColor(info);

            root.setStyle(palette(TEXT_TWO, ACCENT_TWO));
            root.applyCss();
            root.layout();
            WarningDialogSnapshot switched = warningDialogSnapshot(warning);
            Color switchedInfoTitle = dialogTitleColor(info);

            OceanDialogSupport.restoreTree(warning);
            assertFalse(warning.getStyleClass().contains("ocean-warning-dialog"));
            return new WarningDialogColors(initial, switched,
                    initialInfoTitle, switchedInfoTitle);
        });

        assertWarningDialogSnapshot(TEXT_ONE, colors.initial());
        assertWarningDialogSnapshot(TEXT_TWO, colors.switched());
        assertColor(ACCENT_ONE, colors.initialInfoTitle());
        assertColor(ACCENT_TWO, colors.switchedInfoTitle());
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void keepsProfileDialogActionsReadableAndThemeAware() throws Exception {
        DialogColors colors = runOnFxThread(() -> {
            JFXButton primary = new JFXButton("继续");
            primary.getStyleClass().addAll("ocean-dialog-primary", "dialog-accept");
            primary.setDisable(true);
            JFXButton secondary = new JFXButton("取消");
            secondary.getStyleClass().addAll("ocean-dialog-secondary", "dialog-cancel");

            JFXDialogLayout dialog = new JFXDialogLayout();
            dialog.getStyleClass().addAll("ocean-dialog-card", "ocean-profile-type-dialog");
            Label title = new Label("新建档案 - 选择验证类型");
            title.getStyleClass().add("ocean-profile-type-title");
            dialog.setHeading(title);
            dialog.setBody(new VBox(new Label("正版验证"), new Label("第三方验证"),
                    new Label("离线验证")));
            dialog.setActions(new HBox(primary, secondary));

            StackPane root = new StackPane(dialog);
            root.getStyleClass().addAll("ocean-theme-root", "ocean-light", "ocean-palette-active");
            root.setStyle(palette(TEXT_ONE, ACCENT_ONE));
            Scene scene = new Scene(root, 560.0, 380.0);
            scene.getStylesheets().add(stylesheet());
            root.applyCss();
            root.layout();

            Text primaryText = (Text) primary.lookup(".text");
            Text secondaryText = (Text) secondary.lookup(".text");
            assertNotNull(primaryText);
            assertNotNull(secondaryText);
            DialogSnapshot initial = dialogSnapshot(dialog, primary, primaryText,
                    secondary, secondaryText);

            root.setStyle(palette(TEXT_TWO, ACCENT_TWO));
            root.applyCss();
            root.layout();
            return new DialogColors(initial, dialogSnapshot(dialog, primary, primaryText,
                    secondary, secondaryText));
        });

        assertDialogSnapshot(DISABLED_ONE, TEXT_ONE, colors.initial());
        assertDialogSnapshot(DISABLED_TWO, TEXT_TWO, colors.switched());
    }

    private static Snapshot snapshot(JFXButton button, Text text, SVGPath icon) {
        Color border = (Color) button.getBorder().getStrokes().get(0).getTopStroke();
        return new Snapshot(border, (Color) text.getFill(), (Color) icon.getFill());
    }

    private static WarningDialogSnapshot warningDialogSnapshot(MessageDialogPane dialog) {
        StackPane heading = (StackPane) dialog.lookup(".jfx-layout-heading");
        JFXButton accept = (JFXButton) dialog.lookup(".dialog-accept");
        JFXButton cancel = (JFXButton) dialog.lookup(".dialog-cancel");
        assertNotNull(heading);
        assertNotNull(accept);
        assertNotNull(cancel);
        Text acceptText = (Text) accept.lookup(".text");
        Text cancelText = (Text) cancel.lookup(".text");
        assertNotNull(acceptText);
        assertNotNull(cancelText);
        return new WarningDialogSnapshot(
                dialogTitleColor(dialog),
                (Color) heading.getBorder().getStrokes().get(0).getBottomStroke(),
                (Color) acceptText.getFill(), borderColor(accept),
                (Color) cancelText.getFill(), borderColor(cancel));
    }

    private static Color dialogTitleColor(MessageDialogPane dialog) {
        Node heading = dialog.lookup(".jfx-layout-heading");
        assertNotNull(heading);
        Label title = (Label) heading.lookup(".label");
        assertNotNull(title);
        return (Color) title.getTextFill();
    }

    private static void assertWarningDialogSnapshot(Color neutral,
                                                    WarningDialogSnapshot actual) {
        assertColor(DANGER_LIGHT, actual.title());
        assertColor(DANGER_LIGHT, actual.divider());
        assertColor(DANGER_DARK, actual.acceptText());
        assertColor(DANGER_DARK, actual.acceptBorder());
        assertColor(neutral, actual.cancelText());
        assertColor(neutral, actual.cancelBorder());
    }

    private static void assertSnapshot(Color expected, Snapshot actual) {
        assertColor(expected, actual.border());
        assertColor(expected, actual.text());
        assertColor(expected, actual.icon());
    }

    private static DialogSnapshot dialogSnapshot(JFXDialogLayout dialog,
                                                  JFXButton primary, Text primaryText,
                                                  JFXButton secondary, Text secondaryText) {
        Paint background = dialog.getBackground().getFills().get(0).getFill();
        return new DialogSnapshot(
                (Color) primaryText.getFill(), borderColor(primary),
                (Color) secondaryText.getFill(), borderColor(secondary),
                (Color) background);
    }

    private static Color borderColor(JFXButton button) {
        return (Color) button.getBorder().getStrokes().get(0).getTopStroke();
    }

    private static void assertDialogSnapshot(Color disabled, Color enabled,
                                             DialogSnapshot actual) {
        assertColor(disabled, actual.primaryText());
        assertColor(disabled, actual.primaryBorder());
        assertColor(enabled, actual.secondaryText());
        assertColor(enabled, actual.secondaryBorder());
        assertColor(Color.WHITE, actual.background());
    }

    private static void assertColor(Color expected, Color actual) {
        assertEquals(expected.getRed(), actual.getRed(), 0.002);
        assertEquals(expected.getGreen(), actual.getGreen(), 0.002);
        assertEquals(expected.getBlue(), actual.getBlue(), 0.002);
        assertEquals(expected.getOpacity(), actual.getOpacity(), 0.002);
    }

    private static String palette(Color text, Color accent) {
        return "-ocean-text: " + hex(text) + ";"
                + "-ocean-text-transparent-38: " + hexWithAlpha(text, 0.38) + ";"
                + "-fx-accent: " + hex(accent) + ";"
                + "-ocean-color-2: " + hex(accent) + ";"
                + "-ocean-card: #ffffff;"
                + "-ocean-card-transparent-50: rgba(255,255,255,0.5);"
                + "-ocean-color-7: #edf6fc;"
                + "-ocean-accent-transparent-10: rgba(40,127,193,0.1);";
    }

    private static String hex(Color color) {
        return String.format("#%02x%02x%02x",
                Math.round(color.getRed() * 255.0),
                Math.round(color.getGreen() * 255.0),
                Math.round(color.getBlue() * 255.0));
    }

    private static String hexWithAlpha(Color color, double opacity) {
        return String.format("rgba(%d,%d,%d,%.2f)",
                Math.round(color.getRed() * 255.0),
                Math.round(color.getGreen() * 255.0),
                Math.round(color.getBlue() * 255.0), opacity);
    }

    private static String stylesheet() {
        return java.util.Objects.requireNonNull(
                        OceanButtonThemeColorTest.class.getResource("ocean-theme.css"),
                        "Missing bundled Ocean Theme stylesheet")
                .toExternalForm();
    }

    private static <T> T runOnFxThread(FxSupplier<T> supplier) throws Exception {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(supplier.get());
            } catch (Throwable throwable) {
                failure.set(throwable);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(FX_TIMEOUT_SECONDS, TimeUnit.SECONDS),
                "JavaFX action did not complete within " + FX_TIMEOUT_SECONDS + "s");
        Throwable throwable = failure.get();
        if (throwable instanceof Exception exception) {
            throw exception;
        }
        if (throwable != null) {
            throw new AssertionError(throwable);
        }
        return result.get();
    }

    @FunctionalInterface
    private interface FxSupplier<T> {
        T get() throws Exception;
    }

    private record Snapshot(Color border, Color text, Color icon) {
    }

    private record Colors(Snapshot normal, Snapshot hover, Snapshot switched,
                          Snapshot disabled) {
    }

    private record DialogSnapshot(Color primaryText, Color primaryBorder,
                                  Color secondaryText, Color secondaryBorder,
                                  Color background) {
    }

    private record WarningDialogSnapshot(Color title, Color divider,
                                         Color acceptText, Color acceptBorder,
                                         Color cancelText, Color cancelBorder) {
    }

    private record WarningDialogColors(WarningDialogSnapshot initial,
                                       WarningDialogSnapshot switched,
                                       Color initialInfoTitle,
                                       Color switchedInfoTitle) {
    }

    private record DialogColors(DialogSnapshot initial, DialogSnapshot switched) {
    }
}
