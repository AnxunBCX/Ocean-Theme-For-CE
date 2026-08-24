package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXSnackbarLayout;
import javafx.animation.Animation;
import javafx.animation.ParallelTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WritableValue;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.jackhuang.hmcl.auth.Account;
import org.jackhuang.hmcl.auth.AccountID;
import org.jackhuang.hmcl.auth.AuthInfo;
import org.jackhuang.hmcl.setting.Accounts;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regression coverage for the launch-page profile layouts shown in the UI. */
final class OceanProfileLayoutTest {
    private static final long FX_TIMEOUT_SECONDS = 30L;
    private static final double LEFT_COLUMN_WIDTH = 260.0;

    @BeforeAll
    static void startToolkit() throws Exception {
        System.setProperty(OceanMotion.DISABLE_PROPERTY, "true");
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
    void keepsAccountActionsContentSizedAndUsesTheOuterRowForHover() throws Exception {
        AccountRowSnapshot snapshot = runOnFxThread(() -> {
            Account account = new TestAccount("acx");
            Node row = invokeAccountRow(account);
            StackPane root = themedRoot(row, LEFT_COLUMN_WIDTH, 100.0);
            root.applyCss();
            root.layout();

            Node actionButton = row.lookup(".ocean-profile-more");
            assertNotNull(actionButton, "account row should expose profile actions");
            Parent actions = actionButton.getParent();
            assertNotNull(actions, "profile action buttons should share an action container");

            boolean initiallyVisible = actions.isVisible();
            row.fireEvent(mouseEvent(MouseEvent.MOUSE_ENTERED));
            boolean visibleAfterRowEnter = actions.isVisible();
            Bounds actionBounds = actions.localToParent(actions.getLayoutBounds());
            Bounds rowBounds = row.getLayoutBounds();
            return new AccountRowSnapshot(initiallyVisible, visibleAfterRowEnter,
                    actionBounds, rowBounds);
        });

        assertTrue(!snapshot.initiallyVisible(),
                "hover-reveal actions should start hidden");
        assertTrue(snapshot.visibleAfterRowEnter(),
                "entering the outer row should reveal the action buttons");
        assertTrue(snapshot.actionBounds().getWidth() <= 80.0,
                () -> "action overlay must hug its two buttons, was "
                        + snapshot.actionBounds().getWidth());
        double trailingMargin = snapshot.rowBounds().getMaxX() - snapshot.actionBounds().getMaxX();
        assertTrue(trailingMargin >= 6.0 && trailingMargin <= 10.0,
                () -> "action overlay should keep the existing 8px trailing margin, was "
                        + trailingMargin);
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void keepsOfflineProfileButtonsReadableAndCustomRowWithinTheColumn() throws Exception {
        OfflineFormSnapshot snapshot = runOnFxThread(() -> {
            Node form = invokeOfflineProfileForm();
            StackPane root = themedRoot(form, LEFT_COLUMN_WIDTH, 330.0);
            root.applyCss();
            root.layout();

            JFXButton back = buttonWithText(form, "返回");
            JFXButton create = buttonWithText(form, "创建");
            assertNotNull(back.lookup(".text"), "back button should have a text node");
            assertNotNull(create.lookup(".text"), "create button should have a text node");

            RadioButton custom = radioWithText(form, "自定义");
            custom.fire();
            root.layout();

            Node customRow = form.lookup(".ocean-offline-custom-uuid");
            Node actions = create.getParent();
            assertNotNull(customRow, "custom UUID row should exist");
            assertNotNull(actions, "offline form should have an action row");
            Bounds customBounds = customRow.localToScene(customRow.getLayoutBounds());
            Bounds actionBounds = actions.localToScene(actions.getLayoutBounds());
            return new OfflineFormSnapshot(
                    back.getWidth(), back.getHeight(),
                    create.getWidth(), create.getHeight(),
                    ((Text) back.lookup(".text")).getText(),
                    ((Text) create.lookup(".text")).getText(),
                    customRow.isManaged() && customRow.isVisible(),
                    customBounds, actionBounds);
        });

        assertTrue(snapshot.backWidth() >= 68.0,
                () -> "back button should be at least 68px wide, was " + snapshot.backWidth());
        assertTrue(snapshot.createWidth() >= 68.0,
                () -> "create button should be at least 68px wide, was " + snapshot.createWidth());
        assertTrue(snapshot.backHeight() >= 35.0,
                () -> "back button should be at least 35px high, was " + snapshot.backHeight());
        assertTrue(snapshot.createHeight() >= 35.0,
                () -> "create button should be at least 35px high, was " + snapshot.createHeight());
        assertEquals("返回", snapshot.backText());
        assertEquals("创建", snapshot.createText());
        assertTrue(snapshot.customVisible(), "custom UUID controls should become visible when selected");
        assertTrue(snapshot.actionBounds().getMinY() >= snapshot.customBounds().getMaxY() - 1.0,
                "action buttons must stay below the custom UUID row");
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void refreshesExactlyOnceWhenSelectingOrReopeningAnAccount() throws Exception {
        SelectionSnapshot snapshot = runOnFxThread(() -> {
            Account original = Accounts.getSelectedAccount();
            Account initial = new TestAccount("initial");
            Account target = new TestAccount("target");
            AtomicInteger propertyRefreshes = new AtomicInteger();
            AtomicInteger directRefreshes = new AtomicInteger();
            ChangeListener<Account> listener = (observable, oldValue, newValue) ->
                    propertyRefreshes.incrementAndGet();

            Accounts.setSelectedAccount(initial);
            Accounts.selectedAccountProperty().addListener(listener);
            try {
                Node row = invokeAccountRow(target, directRefreshes::incrementAndGet);
                StackPane root = themedRoot(row, LEFT_COLUMN_WIDTH, 100.0);
                root.applyCss();
                root.layout();
                JFXButton select = (JFXButton) row.lookup(".ocean-account-row");
                assertNotNull(select, "account row should expose its selection button");

                select.fire();
                int firstPropertyRefreshes = propertyRefreshes.get();
                int firstDirectRefreshes = directRefreshes.get();

                propertyRefreshes.set(0);
                directRefreshes.set(0);
                select.fire();
                return new SelectionSnapshot(
                        Accounts.getSelectedAccount() == target,
                        firstPropertyRefreshes, firstDirectRefreshes,
                        propertyRefreshes.get(), directRefreshes.get());
            } finally {
                Accounts.selectedAccountProperty().removeListener(listener);
                Accounts.setSelectedAccount(original);
            }
        });

        assertTrue(snapshot.selected(), "the clicked account should become selected");
        assertEquals(1, snapshot.firstPropertyRefreshes(),
                "a new selection should refresh through the selected-account listener once");
        assertEquals(0, snapshot.firstDirectRefreshes(),
                "a new selection must not also invoke the direct refresh callback");
        assertEquals(0, snapshot.reopenPropertyRefreshes(),
                "reopening the already-selected account should not emit a property change");
        assertEquals(1, snapshot.reopenDirectRefreshes(),
                "reopening the selected account should invoke one direct refresh");
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void hidesProfileDetailActionsUntilTheDetailIsHovered() throws Exception {
        ProfileDetailSnapshot snapshot = runOnFxThread(() -> {
            Account account = new TestAccount("acx");
            Node detail = invokeProfileDetail(account);
            StackPane root = themedRoot(detail, LEFT_COLUMN_WIDTH, 300.0);
            root.applyCss();
            root.layout();

            Node actions = detail.lookup(".ocean-profile-actions");
            assertNotNull(actions, "profile detail should contain its action bar");
            Bounds bounds = actions.localToParent(actions.getLayoutBounds());
            boolean initiallyVisible = actions.isVisible();
            detail.fireEvent(mouseEvent(MouseEvent.MOUSE_ENTERED));
            boolean visibleAfterHover = actions.isVisible();
            return new ProfileDetailSnapshot(detail.isPickOnBounds(), initiallyVisible,
                    visibleAfterHover, bounds,
                    detail.getLayoutBounds());
        });

        assertTrue(snapshot.pickOnBounds(),
                "the whole profile detail area should respond when the pointer approaches");
        assertTrue(!snapshot.initiallyVisible(), "detail actions should start hidden");
        assertTrue(snapshot.visibleAfterHover(), "hovering the detail should reveal its actions");
        assertTrue(snapshot.bounds().getWidth() >= 70.0 && snapshot.bounds().getWidth() <= 90.0,
                () -> "detail action bar should be content-sized, was " + snapshot.bounds().getWidth());
        double centeredX = (snapshot.detailBounds().getWidth() - snapshot.bounds().getWidth()) / 2.0;
        assertTrue(Math.abs(snapshot.bounds().getMinX() - centeredX) <= 2.0,
                "detail action bar should be centered in the profile column");
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void keepsTheCopyToastCompact() throws Exception {
        ToastSnapshot snapshot = runOnFxThread(() -> {
            JFXSnackbarLayout toast = new JFXSnackbarLayout("已复制到剪贴板");
            StackPane content = new StackPane(toast);
            content.getStyleClass().add("jfx-snackbar-content");
            content.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            StackPane root = themedRoot(content, LEFT_COLUMN_WIDTH, 100.0);
            root.applyCss();
            root.layout();
            BorderPane layout = toast;
            Node toastContainer = layout.getLeft();
            Insets padding = toastContainer instanceof StackPane pane ? pane.getPadding() : Insets.EMPTY;
            return new ToastSnapshot(toast.getLayoutBounds().getWidth(),
                    toast.getLayoutBounds().getHeight(), padding);
        });

        assertTrue(snapshot.width() <= 180.0,
                () -> "copy toast should stay compact horizontally, was " + snapshot.width()
                        + "x" + snapshot.height() + " padding=" + snapshot.toastPadding());
        assertTrue(snapshot.height() <= 48.0,
                () -> "copy toast should stay compact vertically, was " + snapshot.height());
        assertTrue(snapshot.toastPadding().getTop() <= 8.0,
                () -> "toast text container should not retain the default 20px inset, was "
                        + snapshot.toastPadding().getTop());
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void centersTheProfileListUntilManyAccountsNeedTheScrollSpace() throws Exception {
        ProfileListSnapshot snapshot = runOnFxThread(() -> {
            return invokeProfileListLayout(1, 444.0);
        });

        assertEquals(javafx.geometry.Pos.CENTER, snapshot.alignment(),
                "a short profile list should be centered in the host");
        double contentCenter = (snapshot.contentTop() + snapshot.contentBottom()) / 2.0;
        assertTrue(Math.abs(contentCenter - snapshot.hostHeight() / 2.0) <= 4.0,
                () -> "a short profile list should be vertically centered: " + snapshot);
        assertTrue(snapshot.contentTop() > 0.0,
                () -> "a short profile list should have free space above it: " + snapshot);
        assertTrue(snapshot.contentBottom() < snapshot.hostHeight(),
                () -> "a short profile list should have free space below it: " + snapshot);

        ProfileListSnapshot crowded = runOnFxThread(() -> {
            return invokeProfileListLayout(8, 444.0);
        });
        assertEquals(javafx.geometry.Pos.TOP_CENTER, crowded.alignment(),
                () -> "only a crowded profile list should switch to top alignment: " + crowded);
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void keepsShortProfileListCenteredAfterReturningToTheLaunchPage() throws Exception {
        runOnFxThread(() -> {
            VBox rows = new VBox(5.0, fixedProfileRow());
            ScrollPane scroll = new ScrollPane(rows);
            scroll.setFitToWidth(true);
            scroll.setMaxHeight(300.0);
            Label hint = new Label("选择一个档案以启动游戏");
            hint.setMinHeight(34.0);
            hint.setPrefHeight(34.0);
            VBox addCard = new VBox(new Region());
            addCard.setMinHeight(42.0);
            addCard.setPrefHeight(42.0);
            VBox list = new VBox(18.0, hint, scroll, addCard);
            list.getStyleClass().add("ocean-profile-list-view");
            list.setFillWidth(true);
            StackPane host = new StackPane(list);
            host.getStyleClass().add("ocean-profile-host");

            StackPane firstRoot = themedRoot(host, LEFT_COLUMN_WIDTH, 444.0);
            firstRoot.applyCss();
            firstRoot.layout();
            invokeProfileListLayoutUpdate(list, scroll, rows, host, true);
            firstRoot.layout();
            assertEquals(javafx.geometry.Pos.CENTER, list.getAlignment(),
                    "the initial launch-page layout should center a short profile list");

            firstRoot.getChildren().clear();
            StackPane returnedRoot = themedRoot(host, LEFT_COLUMN_WIDTH, 444.0);
            returnedRoot.applyCss();
            returnedRoot.layout();

            assertEquals(javafx.geometry.Pos.CENTER, list.getAlignment(),
                    "reattaching the cached launch page must not restore a fixed top alignment");
            return null;
        });
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void keepsTheLaunchSidebarStableWhileShellPagesEnter() throws Exception {
        runOnFxThread(() -> {
            BorderPane left = new BorderPane();
            left.getStyleClass().addAll("ocean-shell-sidebar", "ocean-launch-left");
            left.setCenter(new Region());
            left.setBottom(new Region());
            StackPane canvas = new StackPane();
            OceanShellPage page = new OceanShellPage(OceanSection.LAUNCH, left, canvas, 300.0);
            StackPane root = themedRoot(page, 600.0, 480.0);
            root.applyCss();
            root.layout();

            String previous = System.getProperty(OceanMotion.DISABLE_PROPERTY);
            System.clearProperty(OceanMotion.DISABLE_PROPERTY);
            try {
                OceanAnimations.prepareShell(page);
                assertEquals(1.0, left.getOpacity(), 0.0001,
                        "the launch sidebar must remain visible during shell preparation");
                assertEquals(1.0, left.getScaleX(), 0.0001,
                        "the launch sidebar must not be scaled with the profile view");
                assertEquals(1.0, left.getScaleY(), 0.0001,
                        "the launch sidebar must not be scaled with the profile view");

                Animation entrance = invokeShellEntrance(page);
                assertFalse(animationWrites(entrance, left.opacityProperty()),
                        "entering the launch page must not fade the main controls separately");
                assertFalse(animationWrites(entrance, left.scaleXProperty()),
                        "entering the launch page must not move the main controls by scaling the sidebar");
                assertFalse(animationWrites(entrance, left.scaleYProperty()),
                        "entering the launch page must not move the main controls by scaling the sidebar");

                Animation exit = invokeShellExit(page);
                assertFalse(animationWrites(exit, left.opacityProperty()),
                        "leaving the launch page must not fade the main controls separately");
                assertFalse(animationWrites(exit, left.scaleXProperty()),
                        "leaving the launch page must not move the main controls by scaling the sidebar");
                assertFalse(animationWrites(exit, left.scaleYProperty()),
                        "leaving the launch page must not move the main controls by scaling the sidebar");
            } finally {
                if (previous == null) {
                    System.clearProperty(OceanMotion.DISABLE_PROPERTY);
                } else {
                    System.setProperty(OceanMotion.DISABLE_PROPERTY, previous);
                }
                OceanAnimations.resetTree(page);
            }
            return null;
        });
    }

    @Test
    @Timeout(value = FX_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    void preparesSidebarButtonsForATopToBottomHorizontalJellyCascade() throws Exception {
        runOnFxThread(() -> {
            Label first = new Label("顶部按钮");
            Label second = new Label("底部按钮");
            VBox sidebar = new VBox(8.0, first, second);
            OceanShellPage page = new OceanShellPage(OceanSection.SETTINGS, sidebar, new StackPane(), 148.0);
            StackPane root = themedRoot(page, 600.0, 480.0);
            root.applyCss();
            root.layout();

            String previous = System.getProperty(OceanMotion.DISABLE_PROPERTY);
            System.clearProperty(OceanMotion.DISABLE_PROPERTY);
            try {
                OceanAnimations.prepareShell(page);
                assertTrue(first.getTranslateX() < 0.0 && second.getTranslateX() < 0.0,
                        "sidebar buttons should begin to the left before moving right in sequence");
                assertEquals(0.0, first.getTranslateY(), 0.0001,
                        "the cascade order should be vertical, without moving each button vertically");
                assertTrue(first.getScaleX() < 1.0 && first.getScaleY() > 1.0,
                        "the first button should begin slightly compressed for the jelly settle");
            } finally {
                if (previous == null) {
                    System.clearProperty(OceanMotion.DISABLE_PROPERTY);
                } else {
                    System.setProperty(OceanMotion.DISABLE_PROPERTY, previous);
                }
                OceanAnimations.resetTree(page);
            }
            return null;
        });
    }

    @Test
    void letsHmclChooseTheLinuxFontForPluginControls() {
        String theme = resourceText("ocean-theme.css");
        String taskProgress = resourceText("ocean-task-progress.css");
        assertTrue(!theme.contains("Microsoft YaHei UI"),
                "the theme must inherit HMCL's platform-aware font instead of forcing YaHei");
        assertTrue(!taskProgress.contains("Microsoft YaHei UI"),
                "task progress controls must inherit HMCL's platform-aware font instead of forcing YaHei");
    }

    private static Node invokeAccountRow(Account account) throws Exception {
        return invokeAccountRow(account, () -> { });
    }

    private static Node invokeAccountRow(Account account, Runnable refresh) throws Exception {
        Method method = OceanShellPages.class.getDeclaredMethod("accountRow", Account.class, Runnable.class);
        method.setAccessible(true);
        return (Node) method.invoke(null, account, refresh);
    }

    private static Node invokeOfflineProfileForm() throws Exception {
        Method method = OceanShellPages.class.getDeclaredMethod(
                "createOfflineProfileForm", Runnable.class, java.util.function.Consumer.class);
        method.setAccessible(true);
        return (Node) method.invoke(null, (Runnable) () -> { }, (java.util.function.Consumer<Account>) account -> { });
    }

    private static Node invokeProfileDetail(Account account) throws Exception {
        Method method = OceanShellPages.class.getDeclaredMethod(
                "createProfileDetail", java.util.function.Consumer.class, Runnable.class, Account.class);
        method.setAccessible(true);
        return (Node) method.invoke(null, (java.util.function.Consumer<Account>) selected -> { },
                (Runnable) () -> { }, account);
    }

    private static Animation invokeShellExit(OceanShellPage page) throws Exception {
        Method method = OceanAnimations.class.getDeclaredMethod("shellExit", OceanShellPage.class);
        method.setAccessible(true);
        return (Animation) method.invoke(null, page);
    }

    private static Animation invokeShellEntrance(OceanShellPage page) throws Exception {
        Method method = OceanAnimations.class.getDeclaredMethod("shellEntrance", OceanShellPage.class, int.class);
        method.setAccessible(true);
        return (Animation) method.invoke(null, page, 0);
    }

    private static void invokeProfileListLayoutUpdate(VBox list, ScrollPane scroll,
                                                      VBox rows, StackPane host,
                                                      boolean hasProfiles) throws Exception {
        Method method = OceanShellPages.class.getDeclaredMethod(
                "updateProfileListLayout", VBox.class, ScrollPane.class, VBox.class,
                StackPane.class, boolean.class);
        method.setAccessible(true);
        method.invoke(null, list, scroll, rows, host, hasProfiles);
    }

    private static Region fixedProfileRow() {
        Region row = new Region();
        row.setMinHeight(58.0);
        row.setPrefHeight(58.0);
        row.setMaxHeight(58.0);
        return row;
    }

    private static boolean animationWrites(Animation animation, WritableValue<?> property) {
        if (animation instanceof Timeline timeline) {
            return timeline.getKeyFrames().stream()
                    .flatMap(frame -> frame.getValues().stream())
                    .anyMatch(value -> value.getTarget() == property);
        }
        if (animation instanceof ParallelTransition parallel) {
            return parallel.getChildren().stream()
                    .anyMatch(child -> animationWrites(child, property));
        }
        if (animation instanceof SequentialTransition sequential) {
            return sequential.getChildren().stream()
                    .anyMatch(child -> animationWrites(child, property));
        }
        return false;
    }

    private static ProfileListSnapshot invokeProfileListLayout(int accountCount, double hostHeight)
            throws Exception {
        VBox rows = new VBox(5.0);
        for (int i = 0; i < accountCount; i++) {
            Region row = new Region();
            row.setMinHeight(58.0);
            row.setPrefHeight(58.0);
            row.setMaxHeight(58.0);
            rows.getChildren().add(row);
        }
        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.setMaxHeight(300.0);
        Label hint = new Label("选择一个档案以启动游戏");
        hint.setMinHeight(34.0);
        hint.setPrefHeight(34.0);
        VBox addCard = new VBox(new Region());
        addCard.setMinHeight(42.0);
        addCard.setPrefHeight(42.0);
        VBox list = new VBox(18.0, hint, scroll, addCard);
        list.getStyleClass().add("ocean-profile-list-view");
        list.setFillWidth(true);
        StackPane host = new StackPane(list);
        host.getStyleClass().add("ocean-profile-host");
        StackPane root = themedRoot(host, LEFT_COLUMN_WIDTH, hostHeight);
        root.applyCss();
        root.layout();

        Method method = OceanShellPages.class.getDeclaredMethod(
                "updateProfileListLayout", VBox.class, ScrollPane.class, VBox.class,
                StackPane.class, boolean.class);
        method.setAccessible(true);
        method.invoke(null, list, scroll, rows, host, accountCount > 0);
        root.layout();
        Bounds hintBounds = hint.localToParent(hint.getLayoutBounds());
        Bounds addBounds = addCard.localToParent(addCard.getLayoutBounds());
        return new ProfileListSnapshot(
                StackPane.getAlignment(list),
                hintBounds.getMinY(),
                addBounds.getMaxY(),
                host.getLayoutBounds().getHeight());
    }

    private static JFXButton buttonWithText(Node root, String text) {
        return root.lookupAll(".ocean-outline-button").stream()
                .map(node -> (JFXButton) node)
                .filter(button -> Objects.equals(button.getText(), text))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing button: " + text));
    }

    private static RadioButton radioWithText(Node root, String text) {
        return root.lookupAll(".ocean-offline-radio").stream()
                .map(node -> (RadioButton) node)
                .filter(radio -> Objects.equals(radio.getText(), text))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing radio: " + text));
    }

    private static StackPane themedRoot(Node child, double width, double height) {
        StackPane root = new StackPane(child);
        root.getStyleClass().addAll("ocean-theme-root", "ocean-light", "ocean-palette-active");
        root.setStyle("-ocean-text: #203246; -ocean-card: #f4f8fc; "
                + "-ocean-color-7: #e6f4ff; -fx-accent: #2688e7; "
                + "-ocean-color-6: #dce6f2; -ocean-color-4: #337eb8;");
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(stylesheet());
        return root;
    }

    private static MouseEvent mouseEvent(javafx.event.EventType<MouseEvent> type) {
        return new MouseEvent(type, 8.0, 8.0, 8.0, 8.0, MouseButton.NONE, 0,
                false, false, false, false,
                false, false, false, false, false, false, null);
    }

    private static String stylesheet() {
        return Objects.requireNonNull(
                OceanShellPages.class.getResource("ocean-theme.css"),
                "Missing bundled Ocean Theme stylesheet").toExternalForm();
    }

    private static String resourceText(String name) {
        try (InputStream input = Objects.requireNonNull(
                OceanShellPages.class.getResourceAsStream(name), "Missing resource: " + name)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new AssertionError("Could not read resource: " + name, exception);
        }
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
                "JavaFX action did not complete");
        if (failure.get() instanceof RuntimeException runtime) {
            throw runtime;
        }
        if (failure.get() instanceof Error error) {
            throw error;
        }
        if (failure.get() != null) {
            throw new AssertionError(failure.get());
        }
        return result.get();
    }

    @FunctionalInterface
    private interface FxSupplier<T> {
        T get() throws Exception;
    }

    private record AccountRowSnapshot(boolean initiallyVisible, boolean visibleAfterRowEnter,
                                      Bounds actionBounds, Bounds rowBounds) {
    }

    private record OfflineFormSnapshot(double backWidth, double backHeight,
                                       double createWidth, double createHeight,
                                       String backText, String createText,
                                       boolean customVisible, Bounds customBounds,
                                       Bounds actionBounds) {
    }

    private record ProfileDetailSnapshot(boolean pickOnBounds, boolean initiallyVisible,
                                         boolean visibleAfterHover,
                                         Bounds bounds, Bounds detailBounds) {
    }

    private record ToastSnapshot(double width, double height, Insets toastPadding) {
    }

    private record ProfileListSnapshot(javafx.geometry.Pos alignment, double contentTop,
                                       double contentBottom,
                                       double hostHeight) {
    }

    private record SelectionSnapshot(boolean selected,
                                     int firstPropertyRefreshes, int firstDirectRefreshes,
                                     int reopenPropertyRefreshes, int reopenDirectRefreshes) {
    }

    private static final class TestAccount extends Account {
        private final String name;
        private final UUID profileId = UUID.randomUUID();

        private TestAccount(String name) {
            super(AccountID.generate());
            this.name = name;
        }

        @Override
        public String getProfileName() {
            return name;
        }

        @Override
        public UUID getProfileID() {
            return profileId;
        }

        @Override
        public AuthInfo logIn() {
            return null;
        }

        @Override
        public AuthInfo playOffline() {
            return null;
        }
    }
}
