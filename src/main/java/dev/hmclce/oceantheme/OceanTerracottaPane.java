package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXProgressBar;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import org.jackhuang.hmcl.ui.construct.SpinnerPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;
import org.jackhuang.hmcl.auth.Account;
import org.jackhuang.hmcl.game.LauncherHelper;
import org.jackhuang.hmcl.setting.Accounts;
import org.jackhuang.hmcl.setting.SettingsManager;
import org.jackhuang.hmcl.task.Schedulers;
import org.jackhuang.hmcl.task.Task;
import org.jackhuang.hmcl.terracotta.TerracottaManager;
import org.jackhuang.hmcl.terracotta.TerracottaMetadata;
import org.jackhuang.hmcl.terracotta.TerracottaState;
import org.jackhuang.hmcl.terracotta.profile.ProfileKind;
import org.jackhuang.hmcl.terracotta.profile.TerracottaProfile;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.ui.construct.MessageDialogPane;
import org.jackhuang.hmcl.ui.construct.PageAware;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/**
 * PCL Nex-style front end for HMCL's Terracotta service.
 *
 * <p>The daemon and every networking operation stay in {@link TerracottaManager}; this class only
 * owns the presentation state. In particular, the optimistic states returned by setWaiting,
 * setScanning and setGuesting are kept locally because the manager intentionally does not publish
 * those fake states through {@code stateProperty()}.</p>
 */
final class OceanTerracottaPane extends StackPane implements PageAware {
    private static final int AGREEMENT_VERSION = 2;
    private static final int AGREEMENT_COUNTDOWN_SECONDS = 5;
    private static final Interpolator FLUENT_OUT = Interpolator.SPLINE(0.15, 0.85, 0.25, 1.0);
    private static final String TEXT_STYLE = "-fx-text-fill: -ocean-text;";
    private static final String MUTED_STYLE = "-fx-text-fill: -ocean-text-transparent-38;";

    private final Runnable onClose;
    private final StackPane contentHost = new StackPane();
    private final ChangeListener<TerracottaState> managerStateListener =
            (observable, oldValue, newValue) -> acceptManagerState(newValue);
    private final ChangeListener<Scene> sceneListener =
            (observable, oldValue, newValue) -> attachScene(newValue);
    private final ChangeListener<Window> windowListener =
            (observable, oldValue, newValue) -> attachWindow(newValue);
    private final ChangeListener<Boolean> focusListener =
            (observable, oldValue, newValue) -> updateDaemonState();

    private TerracottaState managerState;
    private TerracottaState uiState;
    private ScreenKind currentKind;
    private Node currentContent;
    private Animation pageAnimation;
    private Timeline agreementCountdown;
    private Scene observedScene;
    private Window observedWindow;
    private boolean shown;
    private String lastGuestCode = "";

    private LoadingView loadingView;
    private ConnectedView connectedView;

    OceanTerracottaPane(Runnable onClose) {
        this.onClose = Objects.requireNonNull(onClose);
        getStyleClass().add("ocean-terracotta-pane");
        contentHost.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        getChildren().setAll(contentHost);

        FXUtils.applyDragListener(this, this::canAcceptBundle, files -> installBundle(files.get(0)));
    }

    @Override
    public void onPageShown() {
        if (shown) {
            return;
        }

        shown = true;
        TerracottaManager.stateProperty().addListener(managerStateListener);
        sceneProperty().addListener(sceneListener);
        attachScene(getScene());

        managerState = TerracottaManager.stateProperty().get();
        if (needsAgreement()) {
            showAgreement(true);
        } else if (managerState != null) {
            setUiState(managerState, true);
        }
        updateDaemonState();
    }

    @Override
    public void onPageHidden() {
        if (!shown) {
            return;
        }

        shown = false;
        TerracottaManager.stateProperty().removeListener(managerStateListener);
        sceneProperty().removeListener(sceneListener);
        attachScene(null);
        stopAgreementCountdown();
        stopPageAnimation();
        if (loadingView != null) {
            loadingView.dispose();
        }
        lastGuestCode = "";
        TerracottaManager.switchDaemon(false);
    }

    private boolean needsAgreement() {
        return SettingsManager.userState().terracottaAgreementVersionProperty().get() < AGREEMENT_VERSION;
    }

    private void acceptManagerState(TerracottaState state) {
        if (state == null) {
            return;
        }
        managerState = state;
        if (state instanceof TerracottaState.Waiting
                || state instanceof TerracottaState.HostScanning
                || state instanceof TerracottaState.HostStarting
                || state instanceof TerracottaState.HostOK) {
            lastGuestCode = "";
        }
        if (shown && !needsAgreement()) {
            setUiState(state, true);
        }
    }

    private void setUiState(TerracottaState next, boolean fromManager) {
        if (next == null) {
            return;
        }

        TerracottaState previous = uiState;
        uiState = next;

        if (previous != null
                && previous.isUIFakeState()
                && !next.isUIFakeState()
                && previous.getClass() == next.getClass()) {
            updateCurrentView(next);
            return;
        }

        if (previous != null
                && next.isForkOf(previous)
                && currentKind == ScreenKind.CONNECTED
                && connectedView != null) {
            connectedView.update(next);
            return;
        }

        ScreenKind nextKind = screenKind(next);
        if (nextKind == currentKind) {
            if (updateCurrentView(next)) {
                return;
            }
        }

        showScreen(nextKind, createScreen(next), fromManager || previous != null);
    }

    private boolean updateCurrentView(TerracottaState state) {
        if (currentKind == ScreenKind.LOADING && loadingView != null) {
            loadingView.update(state);
            return true;
        }
        if (currentKind == ScreenKind.CONNECTED && connectedView != null) {
            connectedView.update(state);
            return true;
        }
        if (currentKind == ScreenKind.SELECT && state instanceof TerracottaState.Waiting) {
            return true;
        }
        return false;
    }

    private ScreenKind screenKind(TerracottaState state) {
        if (state instanceof TerracottaState.Bootstrap
                || state instanceof TerracottaState.Preparing
                || state instanceof TerracottaState.Launching
                || state instanceof TerracottaState.Unknown
                || state instanceof TerracottaState.HostScanning
                || state instanceof TerracottaState.HostStarting
                || state instanceof TerracottaState.GuestConnecting
                || state instanceof TerracottaState.GuestStarting) {
            return ScreenKind.LOADING;
        }
        if (state instanceof TerracottaState.Uninitialized) {
            return ScreenKind.INSTALL;
        }
        if (state instanceof TerracottaState.Waiting) {
            return ScreenKind.SELECT;
        }
        if (state instanceof TerracottaState.HostOK || state instanceof TerracottaState.GuestOK) {
            return ScreenKind.CONNECTED;
        }
        return ScreenKind.ERROR;
    }

    private Node createScreen(TerracottaState state) {
        return switch (screenKind(state)) {
            case LOADING -> {
                LoadingView view = new LoadingView();
                view.update(state);
                yield view;
            }
            case INSTALL -> createInstallPage((TerracottaState.Uninitialized) state);
            case SELECT -> createSelectionPage();
            case CONNECTED -> {
                yield new ConnectedView(state);
            }
            case ERROR -> createErrorPage(state);
            case AGREEMENT -> throw new AssertionError("Agreement is not a Terracotta state");
        };
    }

    private void showScreen(ScreenKind kind, Node next, boolean animate) {
        stopAgreementCountdown();
        LoadingView previousLoading = loadingView;
        currentKind = kind;
        loadingView = next instanceof LoadingView view ? view : null;
        connectedView = next instanceof ConnectedView view ? view : null;
        if (previousLoading != null && previousLoading != loadingView) {
            previousLoading.dispose();
        }
        swapContent(next, animate);
    }

    private void swapContent(Node next, boolean animate) {
        stopPageAnimation();
        Node previous = currentContent;
        currentContent = next;

        resetVisual(next);
        if (previous == null || previous == next || getScene() == null
                || !animate || !OceanMotion.isEnabled()) {
            contentHost.getChildren().setAll(next);
            return;
        }

        next.setOpacity(0.0);
        next.setTranslateX(10.0);
        next.setTranslateY(-16.0);
        contentHost.getChildren().setAll(previous, next);
        contentHost.setMouseTransparent(true);

        Timeline exit = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(previous.opacityProperty(), previous.getOpacity()),
                        new KeyValue(previous.translateXProperty(), previous.getTranslateX()),
                        new KeyValue(previous.translateYProperty(), previous.getTranslateY())),
                new KeyFrame(Duration.millis(90),
                        new KeyValue(previous.opacityProperty(), 0.0, FLUENT_OUT),
                        new KeyValue(previous.translateXProperty(), 10.0, FLUENT_OUT),
                        new KeyValue(previous.translateYProperty(), -6.0, FLUENT_OUT))
        );
        Timeline entrance = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(next.opacityProperty(), 0.0),
                        new KeyValue(next.translateXProperty(), 10.0),
                        new KeyValue(next.translateYProperty(), -16.0)),
                new KeyFrame(Duration.millis(100),
                        new KeyValue(next.opacityProperty(), 1.0, FLUENT_OUT)),
                new KeyFrame(Duration.millis(250),
                        new KeyValue(next.translateXProperty(), 0.0, FLUENT_OUT),
                        new KeyValue(next.translateYProperty(), -11.0, FLUENT_OUT)),
                new KeyFrame(Duration.millis(350),
                        new KeyValue(next.translateYProperty(), 0.0, FLUENT_OUT))
        );
        PauseTransition handoff = new PauseTransition(Duration.millis(90));
        handoff.setOnFinished(event -> contentHost.getChildren().setAll(next));
        SequentialTransition enterSequence = new SequentialTransition(handoff, entrance);
        pageAnimation = new ParallelTransition(exit, enterSequence);
        pageAnimation.setOnFinished(event -> finishSwap(next));
        pageAnimation.play();
    }

    private void finishSwap(Node next) {
        resetVisual(next);
        contentHost.getChildren().setAll(next);
        contentHost.setMouseTransparent(false);
        pageAnimation = null;
    }

    private void stopPageAnimation() {
        if (pageAnimation != null) {
            pageAnimation.stop();
            pageAnimation = null;
        }
        if (currentContent != null) {
            resetVisual(currentContent);
            contentHost.getChildren().setAll(currentContent);
        }
        contentHost.setMouseTransparent(false);
    }

    private static void resetVisual(Node node) {
        node.setOpacity(1.0);
        node.setTranslateX(0.0);
        node.setTranslateY(0.0);
    }

    private void showAgreement(boolean animate) {
        uiState = null;
        currentKind = ScreenKind.AGREEMENT;
        loadingView = null;
        connectedView = null;

        VBox body = pageBody();
        body.getChildren().add(announcement(
                "首次使用前，请阅读并确认陶瓦联机的说明与使用条款。", false));

        Label intro = wrappedLabel("此处列出了 HMCL CE 陶瓦联机使用的相关服务文档及说明。", TEXT_STYLE);
        JFXButton guide = linkRow(SVG.INFO, "陶瓦联机使用说明", "了解联机方式、连接流程与注意事项",
                "https://docs.hmcl.net/multiplayer/");
        JFXButton project = linkRow(SVG.PUBLIC, "HMCL 项目与隐私说明", "查看 HMCL 项目的公开说明与隐私信息",
                "https://hmcl.huangyuhui.net/");
        Label terms = wrappedLabel(i18n("terracotta.confirm.desc"), TEXT_STYLE);
        terms.setLineSpacing(3.0);

        JFXButton accept = primaryButton("我已阅读并同意");
        accept.setPadding(new Insets(8.0, 13.0, 8.0, 13.0));
        accept.setOnAction(event -> acceptAgreement());
        HBox acceptLine = new HBox(accept);
        acceptLine.setAlignment(Pos.CENTER);
        VBox.setMargin(acceptLine, new Insets(10.0, 0.0, 0.0, 0.0));

        VBox agreementContent = new VBox(10.0, intro, guide, project, terms, acceptLine);
        agreementContent.setPadding(new Insets(7.0, 6.0, 2.0, 6.0));
        VBox agreement = card("HMCL CE 陶瓦联机说明与条款", agreementContent);
        body.getChildren().add(agreement);
        addFooter(body, false);

        swapContent(scrollPage(body), animate);
        startAgreementCountdown(accept);
    }

    private void startAgreementCountdown(JFXButton accept) {
        stopAgreementCountdown();
        final int[] remaining = {AGREEMENT_COUNTDOWN_SECONDS};
        accept.setDisable(true);
        accept.setText("请等待 " + remaining[0] + " 秒");
        agreementCountdown = new Timeline(new KeyFrame(Duration.seconds(1.0), event -> {
            remaining[0]--;
            if (remaining[0] <= 0) {
                accept.setText("我已阅读并同意");
                accept.setDisable(false);
                stopAgreementCountdown();
            } else {
                accept.setText("请等待 " + remaining[0] + " 秒");
            }
        }));
        agreementCountdown.setCycleCount(AGREEMENT_COUNTDOWN_SECONDS);
        agreementCountdown.play();
    }

    private void stopAgreementCountdown() {
        if (agreementCountdown != null) {
            agreementCountdown.stop();
            agreementCountdown = null;
        }
    }

    private void acceptAgreement() {
        SettingsManager.userState().terracottaAgreementVersionProperty().set(AGREEMENT_VERSION);
        stopAgreementCountdown();
        TerracottaState state = managerState != null ? managerState : TerracottaManager.stateProperty().get();
        if (state != null) {
            setUiState(state, true);
        }
    }

    private Node createInstallPage(TerracottaState.Uninitialized state) {
        VBox body = pageBody();
        body.getChildren().add(announcement(
                state.hasLegacy()
                        ? "检测到旧版联机组件，需要更新后才能继续使用。"
                        : "联机组件尚未安装。可以在线下载，也可以把本地安装包拖入此页面。",
                false));

        Label description = wrappedLabel(
                state.hasLegacy()
                        ? "HMCL CE 将下载并替换旧版陶瓦联机组件。更新完成后会自动启动联机服务。"
                        : "陶瓦联机组件由 HMCL 管理。安装完成后，本页面会自动切换到大厅选择界面。",
                TEXT_STYLE);
        Label dragHint = wrappedLabel(
                "本地安装：将 “" + safePackageName() + "” 拖到此页面，或点击“选择本地包”。",
                MUTED_STYLE);

        JFXButton download = primaryButton(state.hasLegacy() ? "更新联机组件" : "下载联机组件");
        download.setGraphic(SVG.DOWNLOAD.createIcon(18.0));
        download.setOnAction(event -> startDownload());
        JFXButton local = outlineButton("选择本地包");
        local.setOnAction(event -> chooseLocalBundle());
        HBox actions = new HBox(12.0, download, local);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox content = new VBox(12.0, description, dragHint, actions);
        content.setPadding(new Insets(8.0, 6.0, 2.0, 6.0));
        body.getChildren().add(card("联机大厅", content));
        addFooter(body, false);
        return scrollPage(body);
    }

    private Node createSelectionPage() {
        VBox body = pageBody();
        body.getChildren().add(announcement(
                "陶瓦联机已就绪。输入大厅编号加入，或在游戏中开放局域网世界后创建大厅。", false));

        StackPane networkChip = chip(SVG.PUBLIC, "点击测试", "查看陶瓦联机的网络检测说明");
        networkChip.setOnMouseClicked(event -> Controllers.dialog(
                "陶瓦会在创建或加入大厅时自动检测可用连接路径，当前接口不提供独立的 NAT 测试结果。",
                "网络检测"));
        StackPane accountChip = chip(SVG.PERSON, selectedPlayerName(), "选择当前用于联机的玩家账户");
        accountChip.setOnMouseClicked(event -> Controllers.navigate(Controllers.getAccountListPage()));
        HBox tools = new HBox(12.0, networkChip, accountChip);
        tools.setAlignment(Pos.CENTER_RIGHT);
        VBox.setMargin(tools, new Insets(4.0, 10.0, 4.0, 10.0));
        body.getChildren().add(tools);

        TextField roomCode = field("编号应该长得像这样：U/NNNN-AAAA-SSSS-EEEE");
        roomCode.setMinWidth(0.0);
        JFXButton clear = compactButton("清除", 50.0);
        clear.setOnAction(event -> roomCode.clear());
        JFXButton paste = compactButton("粘贴", 50.0);
        paste.setOnAction(event -> {
            String text = Clipboard.getSystemClipboard().getString();
            if (text != null) {
                roomCode.setText(text.trim());
            }
        });
        JFXButton join = compactPrimaryButton("加入", 50.0);
        join.setOnAction(event -> joinLobby(roomCode, join));
        roomCode.setOnAction(event -> join.fire());

        HBox joinLine = new HBox(10.0, roomCode, clear, paste, join);
        joinLine.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(roomCode, Priority.ALWAYS);
        Label joinDescription = wrappedLabel(
                "1、在下方输入朋友发送给你的大厅编号，单击【加入】\n"
                        + "2、启动游戏，选择【多人游戏】，在局域网游戏中加入大厅",
                TEXT_STYLE);
        joinDescription.setLineSpacing(4.0);
        VBox joinContent = new VBox(12.0, joinDescription, joinLine);
        joinContent.setPadding(new Insets(8.0, 6.0, 2.0, 6.0));
        body.getChildren().add(card("加入大厅", joinContent));

        ComboBox<String> world = new ComboBox<>();
        world.getItems().add("由陶瓦自动检测已开放到局域网的世界");
        world.getSelectionModel().selectFirst();
        world.getStyleClass().add("ocean-shell-combo");
        world.setMinWidth(0.0);
        world.setMaxWidth(Double.MAX_VALUE);
        world.setDisable(true);
        JFXButton manual = compactButton("手动输入", 80.0);
        JFXButton refresh = compactButton("刷新", 50.0);
        JFXButton create = compactPrimaryButton("创建", 50.0);
        manual.setDisable(true);
        refresh.setDisable(true);
        Tooltip.install(manual, new Tooltip("当前陶瓦接口不支持指定端口，将自动扫描已开放的局域网世界。"));
        Tooltip.install(refresh, new Tooltip("陶瓦会持续自动扫描，无需手动刷新世界列表。"));
        create.setOnAction(event -> startHostScan());
        HBox createLine = new HBox(10.0, world, manual, refresh, create);
        createLine.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(world, Priority.ALWAYS);
        Label createDescription = wrappedLabel(
                "1、进入世界后，在游戏菜单中选择【对局域网开放】\n"
                        + "2、保持游戏运行，单击【创建】，陶瓦会自动扫描已开放的世界\n"
                        + "3、成功创建大厅后，复制大厅编号并发送给你的朋友",
                TEXT_STYLE);
        createDescription.setLineSpacing(4.0);
        VBox createContent = new VBox(12.0, createDescription, createLine);
        createContent.setPadding(new Insets(8.0, 6.0, 2.0, 6.0));
        body.getChildren().add(new CollapsibleCard("创建大厅", createContent));

        addFooter(body, true);
        return scrollPage(body);
    }

    private void joinLobby(TextField field, JFXButton joinButton) {
        String code = field.getText() == null ? "" : field.getText().trim();
        if (code.isEmpty()) {
            Controllers.dialog("请输入大厅编号后再加入。", "大厅编号不正确",
                    MessageDialogPane.MessageType.ERROR);
            return;
        }

        Task<TerracottaState.GuestConnecting> task = TerracottaManager.setGuesting(code);
        if (task == null) {
            Controllers.dialog("联机核心当前无法接受加入请求，请稍后重试。", "无法加入大厅",
                    MessageDialogPane.MessageType.ERROR);
            return;
        }

        lastGuestCode = code;
        joinButton.setDisable(true);
        task.whenComplete(Schedulers.javafx(), (state, exception) -> {
            joinButton.setDisable(false);
            if (exception != null || state == null) {
                Controllers.dialog("大厅编号无效，或暂时无法连接到联机服务。", "无法加入大厅",
                        MessageDialogPane.MessageType.ERROR);
            } else {
                if (shown && !needsAgreement()) {
                    setUiState(state, false);
                } else {
                    uiState = state;
                }
            }
        }).start();
    }

    private void startHostScan() {
        if (LauncherHelper.countMangedProcesses() < 1) {
            Controllers.confirm(
                    "未检测到由 HMCL CE 启动且仍在运行的游戏。请先进入世界并选择“对局域网开放”。\n\n是否仍要继续自动扫描？",
                    "尚未检测到游戏",
                    this::requestHostScan,
                    () -> {
                    });
            return;
        }
        requestHostScan();
    }

    private void requestHostScan() {
        TerracottaState.HostScanning state = TerracottaManager.setScanning();
        if (state == null) {
            Controllers.dialog("联机核心当前无法创建大厅，请稍后重试。", "无法创建大厅",
                    MessageDialogPane.MessageType.ERROR);
        } else {
            setUiState(state, false);
        }
    }

    private Node createErrorPage(TerracottaState state) {
        VBox body = pageBody();
        String title;
        String description;
        boolean recoverable = false;

        if (state instanceof TerracottaState.Exception exception) {
            title = "联机过程中出现问题";
            description = exceptionMessage(exception.getType());
        } else if (state instanceof TerracottaState.Fatal fatal) {
            title = "陶瓦联机无法继续运行";
            description = fatalMessage(fatal.getType());
            recoverable = fatal.isRecoverable();
        } else {
            title = "未知联机状态";
            description = "联机核心返回了无法识别的状态，请返回后重试。";
        }

        body.getChildren().add(announcement(description, true));
        Label detail = wrappedLabel(description + "\n\n如果问题持续出现，可以重试或重新安装本地联机组件。", TEXT_STYLE);
        JFXButton back = outlineButton(state instanceof TerracottaState.Exception ? "返回大厅" : "返回百宝箱");
        back.setGraphic(SVG.ARROW_BACK.createIcon(18.0));
        HBox actions = new HBox(12.0, back);
        if (state instanceof TerracottaState.Exception) {
            back.setOnAction(event -> returnToWaiting());
            JFXButton export = outlineButton("\u5bfc\u51fa\u8054\u673a\u65e5\u5fd7");
            export.setGraphic(SVG.OUTPUT.createIcon(18.0));
            export.setOnAction(event -> exportLogs(export));
            actions.getChildren().add(export);
        } else {
            back.setOnAction(event -> onClose.run());
        }
        if (recoverable) {
            JFXButton retry = primaryButton("重试");
            retry.setGraphic(SVG.RESTORE.createIcon(18.0));
            retry.setOnAction(event -> {
                TerracottaState next = TerracottaManager.recover();
                if (next != null) {
                    setUiState(next, false);
                }
            });
            JFXButton local = outlineButton("选择本地包");
            local.setOnAction(event -> chooseLocalBundle());
            actions.getChildren().addAll(retry, local);
        }
        VBox content = new VBox(12.0, detail, actions);
        content.setPadding(new Insets(8.0, 6.0, 2.0, 6.0));
        body.getChildren().add(card(title, content));
        addFooter(body, false);
        return scrollPage(body);
    }

    private void returnToWaiting() {
        TerracottaState.Waiting waiting = TerracottaManager.setWaiting();
        if (waiting != null) {
            setUiState(waiting, false);
        }
    }

    private void exportLogs(JFXButton button) {
        button.setDisable(true);
        TerracottaManager.exportLogs()
                .thenAcceptAsync(Schedulers.io(), data -> {
                    if (data == null || data.isBlank()) {
                        return;
                    }
                    String timestamp = LocalDateTime.now().format(
                            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss"));
                    Path path = Path.of("terracotta-log-" + timestamp + ".log").toAbsolutePath();
                    Files.writeString(path, data, StandardCharsets.UTF_8);
                    Platform.runLater(() -> FXUtils.showFileInExplorer(path));
                })
                .whenComplete(Schedulers.javafx(), exception -> {
                    button.setDisable(false);
                    if (exception != null) {
                        Controllers.dialog("无法导出陶瓦联机日志：" + exception.getMessage(),
                                "导出日志失败", MessageDialogPane.MessageType.ERROR);
                    }
                })
                .start();
    }

    private static String exceptionMessage(TerracottaState.Exception.Type type) {
        return switch (type) {
            case PING_HOST_FAIL -> "无法连接到大厅创建者，请检查双方网络后重试。";
            case PING_HOST_RST -> "与大厅创建者的连接已中断。";
            case GUEST_ET_CRASH -> "加入端的虚拟网络组件意外退出。";
            case HOST_ET_CRASH -> "创建端的虚拟网络组件意外退出。";
            case PING_SERVER_RST -> "联机服务连接已被重置。";
            case SCAFFOLDING_INVALID_RESPONSE -> "联机服务返回了无效响应。";
        };
    }

    private static String fatalMessage(TerracottaState.Fatal.Type type) {
        return switch (type) {
            case OS -> "当前操作系统或系统版本不支持陶瓦联机组件。";
            case NETWORK -> "下载联机组件失败，请检查网络连接后重试。";
            case INSTALL -> "安装联机组件失败，可以重新下载或拖入正确的本地安装包。";
            case TERRACOTTA -> "联机核心异常退出或无法响应。";
            case UNKNOWN -> "联机组件发生了无法恢复的未知错误。";
        };
    }

    private void startDownload() {
        TerracottaState.Preparing state = TerracottaManager.download();
        if (state != null) {
            setUiState(state, false);
        }
    }

    private void chooseLocalBundle() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("选择陶瓦联机安装包");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("陶瓦安装包 (*.tar.gz)", "*.tar.gz"));
        java.io.File selected = chooser.showOpenDialog(Controllers.getStage());
        if (selected != null) {
            installBundle(selected.toPath());
        }
    }

    private boolean canAcceptBundle(Path path) {
        if (path == null || path.getFileName() == null || needsAgreement()) {
            return false;
        }
        TerracottaState state = uiState != null ? uiState : managerState;
        boolean installable = state instanceof TerracottaState.Uninitialized
                || state instanceof TerracottaState.Preparing preparing && preparing.hasInstallFence()
                || state instanceof TerracottaState.Fatal fatal && fatal.isRecoverable();
        return installable
                && Files.isRegularFile(path)
                && Files.isReadable(path)
                && path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".tar.gz");
    }

    private void installBundle(Path path) {
        if (TerracottaMetadata.PACKAGE_NAME == null || TerracottaManager.isInvalidBundle(path)) {
            Controllers.dialog(
                    "安装包文件名不正确。\n\n需要：" + safePackageName()
                            + "\n实际：" + path.getFileName(),
                    "无法安装联机组件", MessageDialogPane.MessageType.ERROR);
            return;
        }

        TerracottaState.Preparing state = TerracottaManager.install(path);
        if (state == null) {
            Controllers.dialog("当前联机状态不允许安装本地组件。", "无法安装联机组件",
                    MessageDialogPane.MessageType.ERROR);
        } else {
            setUiState(state, false);
        }
    }

    private static String safePackageName() {
        return TerracottaMetadata.PACKAGE_NAME == null ? "terracotta-*-pkg.tar.gz" : TerracottaMetadata.PACKAGE_NAME;
    }

    private void addFooter(VBox body, boolean allowDisable) {
        Region spacer = new Region();
        spacer.setMinHeight(12.0);
        VBox.setVgrow(spacer, Priority.ALWAYS);
        body.getChildren().add(spacer);

        JFXButton report = textButton("问题反馈");
        report.setOnAction(event -> FXUtils.openLink(TerracottaMetadata.FEEDBACK_LINK));
        JFXButton guide = textButton("陶瓦联机使用说明");
        guide.setOnAction(event -> FXUtils.openLink("https://docs.hmcl.net/multiplayer/"));
        JFXButton privacy = textButton("隐私与使用条款");
        privacy.setOnAction(event -> FXUtils.openLink("https://hmcl.huangyuhui.net/"));
        FlowPane links = new FlowPane(Orientation.HORIZONTAL, 5.0, 4.0,
                report, separatorText(), guide, separatorText(), privacy);
        links.setAlignment(Pos.CENTER);
        if (allowDisable) {
            JFXButton disable = textButton("停用联机功能");
            disable.setOnAction(event -> Controllers.confirm(
                    "停用后，下次进入联机页时需要重新阅读并确认使用说明。",
                    "停用联机功能",
                    () -> {
                        SettingsManager.userState().terracottaAgreementVersionProperty().set(0);
                        showAgreement(true);
                    },
                    () -> {
                    }));
            links.getChildren().addAll(separatorText(), disable);
        }

        Label service = new Label("联机服务：HMCL 陶瓦联机");
        service.setStyle(MUTED_STYLE);
        HBox serviceLine = new HBox(service);
        serviceLine.setAlignment(Pos.CENTER);
        VBox footerContent = new VBox(5.0, links, serviceLine);
        footerContent.setAlignment(Pos.CENTER);
        footerContent.setOpacity(0.78);
        VBox footer = new VBox(footerContent);
        footer.getStyleClass().add("ocean-shell-card");
        footer.setPadding(new Insets(7.0, 8.0, 7.0, 8.0));
        VBox.setMargin(footer, new Insets(10.0));
        body.getChildren().add(footer);
    }

    private static Label separatorText() {
        Label label = new Label("|");
        label.setOpacity(0.4);
        return label;
    }

    private static VBox pageBody() {
        VBox body = new VBox();
        body.setPadding(new Insets(10.0));
        body.setFillWidth(true);
        return body;
    }

    private static ScrollPane scrollPage(VBox body) {
        ScrollPane scroll = new ScrollPane(body);
        scroll.getStyleClass().add("ocean-shell-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        body.minHeightProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(0.0, scroll.getViewportBounds().getHeight()),
                scroll.viewportBoundsProperty()));
        return scroll;
    }

    private static VBox card(String title, Node content) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("ocean-shell-card-title");
        VBox card = new VBox(11.0, titleLabel, content);
        card.getStyleClass().add("ocean-shell-card");
        VBox.setMargin(card, new Insets(10.0));
        return card;
    }

    private static StackPane announcement(String text, boolean error) {
        Label label = wrappedLabel(text, TEXT_STYLE);
        StackPane hint = new StackPane(label);
        hint.setAlignment(Pos.CENTER_LEFT);
        hint.setMinHeight(36.0);
        hint.setMaxHeight(64.0);
        hint.setPadding(new Insets(8.0, 13.0, 8.0, 13.0));
        hint.getStyleClass().add(error ? "ocean-ce-announcement-error" : "ocean-ce-announcement");
        VBox.setMargin(hint, new Insets(10.0));
        return hint;
    }

    private static Label wrappedLabel(String text, String style) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle(style);
        return label;
    }

    private static TextField field(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.getStyleClass().add("ocean-shell-field");
        field.setMaxWidth(Double.MAX_VALUE);
        return field;
    }

    private static JFXButton outlineButton(String text) {
        JFXButton button = new JFXButton(text);
        button.getStyleClass().add("ocean-outline-button");
        button.setMinHeight(35.0);
        OceanAnimations.installButtonPress(button);
        return button;
    }

    private static JFXButton primaryButton(String text) {
        JFXButton button = outlineButton(text);
        button.getStyleClass().add("ocean-ce-highlight-button");
        return button;
    }

    private static JFXButton compactButton(String text, double width) {
        JFXButton button = outlineButton(text);
        button.setMinHeight(28.0);
        button.setPrefHeight(28.0);
        button.setMinWidth(width);
        button.setPrefWidth(width);
        button.setPadding(new Insets(0.0, 7.0, 0.0, 7.0));
        return button;
    }

    private static JFXButton compactPrimaryButton(String text, double width) {
        JFXButton button = compactButton(text, width);
        button.getStyleClass().add("ocean-ce-highlight-button");
        return button;
    }

    private static JFXButton textButton(String text) {
        JFXButton button = new JFXButton(text);
        button.getStyleClass().add("ocean-text-button");
        button.setPadding(new Insets(2.0, 4.0, 2.0, 4.0));
        OceanAnimations.installButtonPress(button);
        return button;
    }

    private static JFXButton linkRow(SVG icon, String title, String subtitle, String url) {
        Label titleLabel = new Label(title);
        titleLabel.setStyle(TEXT_STYLE + "-fx-font-weight: bold;");
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setStyle(MUTED_STYLE);
        VBox labels = new VBox(2.0, titleLabel, subtitleLabel);
        HBox graphic = new HBox(12.0, icon.createIcon(23.0), labels);
        graphic.setAlignment(Pos.CENTER_LEFT);
        JFXButton button = new JFXButton();
        button.setGraphic(graphic);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMinHeight(55.0);
        button.getStyleClass().add("ocean-shell-accordion");
        button.setOnAction(event -> FXUtils.openLink(url));
        OceanAnimations.installListItemPress(button);
        return button;
    }

    private static StackPane chip(SVG icon, String text, String tooltip) {
        Label label = new Label(text);
        label.setStyle(TEXT_STYLE);
        HBox row = new HBox(7.0, icon.createIcon(14.0), label);
        row.setAlignment(Pos.CENTER);
        StackPane chip = new StackPane(row);
        chip.setPadding(new Insets(7.0, 12.0, 7.0, 12.0));
        chip.setStyle("-fx-background-color: -ocean-card;"
                + "-fx-background-radius: 5px;"
                + "-fx-border-color: derive(-fx-accent, 65%);"
                + "-fx-border-radius: 5px;"
                + "-fx-cursor: hand;");
        Tooltip.install(chip, new Tooltip(tooltip));
        return chip;
    }

    private static String selectedPlayerName() {
        Account account = Accounts.getSelectedAccount();
        return account == null ? "离线玩家" : account.getProfileName();
    }

    private void attachScene(Scene scene) {
        if (observedScene == scene) {
            updateDaemonState();
            return;
        }
        if (observedScene != null) {
            observedScene.windowProperty().removeListener(windowListener);
        }
        observedScene = scene;
        if (observedScene != null) {
            observedScene.windowProperty().addListener(windowListener);
            attachWindow(observedScene.getWindow());
        } else {
            attachWindow(null);
        }
        updateDaemonState();
    }

    private void attachWindow(Window window) {
        if (observedWindow == window) {
            updateDaemonState();
            return;
        }
        if (observedWindow != null) {
            observedWindow.focusedProperty().removeListener(focusListener);
        }
        observedWindow = window;
        if (observedWindow != null) {
            observedWindow.focusedProperty().addListener(focusListener);
        }
        updateDaemonState();
    }

    private void updateDaemonState() {
        boolean active = shown
                && getScene() != null
                && observedWindow != null
                && observedWindow.isFocused();
        if (Platform.isFxApplicationThread()) {
            TerracottaManager.switchDaemon(active);
        } else {
            Platform.runLater(() -> TerracottaManager.switchDaemon(active));
        }
    }

    private enum ScreenKind {
        AGREEMENT,
        INSTALL,
        LOADING,
        SELECT,
        CONNECTED,
        ERROR
    }

    private final class LoadingView extends StackPane {
        private final SpinnerPane spinnerPane = new SpinnerPane();
        private final Label title = new Label();
        private final Label description = new Label();
        private final JFXButton cancel = new JFXButton();
        private final JFXProgressBar progress = new JFXProgressBar();
        private final VBox contentCard = new VBox();

        private LoadingView() {
            // Setup text labels
            title.setStyle(TEXT_STYLE + "-fx-font-size: 19px;");
            description.setWrapText(true);
            description.setMaxWidth(400.0);
            description.setStyle(MUTED_STYLE + "-fx-font-size: 14px;");
            title.setAlignment(Pos.CENTER);
            description.setAlignment(Pos.CENTER);
            description.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

            // Setup cancel button
            cancel.setGraphic(SVG.CLOSE.createIcon(18.0));
            cancel.setMinSize(28.0, 28.0);
            cancel.setPrefSize(28.0, 28.0);
            cancel.setOpacity(0.58);
            cancel.getStyleClass().add("ocean-text-button");
            cancel.setOnAction(event -> returnToWaiting());
            OceanAnimations.installIconButtonPress(cancel);

            // Create content area with text
            VBox textContent = new VBox(7.0, title, description);
            textContent.setAlignment(Pos.CENTER);

            StackPane centerHost = new StackPane(textContent, cancel);
            centerHost.setPadding(new Insets(15.0, 10.0, 14.0, 10.0));
            StackPane.setAlignment(cancel, Pos.TOP_RIGHT);

            // Setup progress bar
            progress.setMaxWidth(Double.MAX_VALUE);

            // Create card with text and progress bar
            contentCard.getChildren().setAll(centerHost, progress);
            contentCard.getStyleClass().add("ocean-shell-card");
            contentCard.setMaxWidth(560.0);
            contentCard.setPrefWidth(500.0);
            contentCard.setMinWidth(0.0);

            // Use SpinnerPane with our content - when loading, it will show standard Ocean Theme loading animation
            // When not loading, it will show our custom content
            spinnerPane.setContent(contentCard);
            spinnerPane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

            getChildren().setAll(spinnerPane);
            setAlignment(Pos.CENTER);
            setPadding(new Insets(24.0));
        }

        private void update(TerracottaState state) {
            progress.progressProperty().unbind();
            cancel.setVisible(false);
            cancel.setManaged(false);
            progress.setProgress(-1.0);

            // Show the standard Ocean Theme pickaxe only for non-cancellable service phases.
            // Lobby scanning/connection phases keep this card visible so their cancel action remains usable.
            boolean showLoading = state instanceof TerracottaState.Bootstrap
                    || state instanceof TerracottaState.Preparing
                    || state instanceof TerracottaState.Launching
                    || state instanceof TerracottaState.Unknown;

            spinnerPane.setLoading(showLoading);

            if (state instanceof TerracottaState.Bootstrap) {
                title.setText("正在初始化联机功能");
                description.setText("正在检查系统环境与陶瓦联机组件...");
            } else if (state instanceof TerracottaState.Preparing preparing) {
                title.setText("正在准备联机组件");
                description.setText("正在下载或安装陶瓦联机模块。也可以把正确的本地安装包拖入此页面。");
                progress.progressProperty().bind(preparing.progressProperty());
            } else if (state instanceof TerracottaState.Launching) {
                title.setText("正在启动联机组件");
                description.setText("陶瓦联机核心正在启动，请稍候...");
            } else if (state instanceof TerracottaState.Unknown) {
                title.setText("正在连接联机服务");
                description.setText("正在等待陶瓦联机核心返回状态...");
            } else if (state instanceof TerracottaState.HostScanning) {
                title.setText("正在扫描局域网世界");
                description.setText("请保持游戏运行，并确认当前世界已经开放到局域网。单击右上角可取消。");
                showCancel();
            } else if (state instanceof TerracottaState.HostStarting) {
                title.setText("正在创建大厅");
                description.setText("正在建立虚拟局域网并生成大厅编号。单击右上角可取消。");
                showCancel();
            } else if (state instanceof TerracottaState.GuestConnecting) {
                title.setText("正在加入大厅");
                description.setText("正在验证大厅编号并请求连接。单击右上角可取消。");
                showCancel();
            } else if (state instanceof TerracottaState.GuestStarting starting) {
                title.setText("正在建立联机连接");
                description.setText(guestStartingDescription(starting));
                showCancel();
            }
        }

        private void showCancel() {
            cancel.setVisible(true);
            cancel.setManaged(true);
        }

        private void dispose() {
            progress.progressProperty().unbind();
            spinnerPane.setLoading(false);
        }

        private String guestStartingDescription(TerracottaState.GuestStarting state) {
            TerracottaState.GuestStarting.Difficulty difficulty = state.getDifficulty();
            String suffix = switch (difficulty == null ? TerracottaState.GuestStarting.Difficulty.UNKNOWN : difficulty) {
                case UNKNOWN -> "正在测试可用的连接路径...";
                case EASIEST -> "当前网络环境很好，预计很快完成连接。";
                case SIMPLE -> "当前网络环境较好，正在建立连接。";
                case MEDIUM -> "当前网络环境一般，连接可能需要更长时间。";
                case TOUGH -> "当前网络环境较复杂，正在尝试备用连接路径。";
            };
            return suffix + " 单击右上角可取消。";
        }
    }

    private final class ConnectedView extends ScrollPane {
        private final Label quality = valueLabel();
        private final Label ping = valueLabel();
        private final Label lobbyId = valueLabel();
        private final Label connection = valueLabel();
        private final Label userName = valueLabel();
        private final Label userType = valueLabel();
        private final Label playerTitle = new Label();
        private final VBox players = new VBox(6.0);
        private final JFXButton copyIp = actionButton(SVG.CONTENT_COPY, "复制虚拟 IP");
        private final JFXButton copyCode = actionButton(SVG.CONTENT_COPY, "复制大厅编号");
        private final JFXButton exit = actionButton(SVG.CLOSE, "退出大厅");
        private final VBox leftColumn = new VBox();
        private final VBox playerCard;
        private final FlowPane columns = new FlowPane(Orientation.HORIZONTAL);

        private String currentCode = "";
        private String currentUrl = "";

        private ConnectedView(TerracottaState state) {
            getStyleClass().add("ocean-shell-scroll");
            setFitToWidth(true);
            setHbarPolicy(ScrollBarPolicy.NEVER);

            VBox infoRows = new VBox(7.0,
                    infoRow(SVG.INFO, "连接状况", quality),
                    infoRow(SVG.PUBLIC, "连接延迟", ping),
                    infoRow(SVG.INFO, "大厅编号", lobbyId),
                    infoRow(SVG.PUBLIC, "连接方式", connection));
            VBox infoCard = card("大厅信息", infoRows);

            HBox userInfo = new HBox(10.0,
                    infoRow(SVG.PERSON, "用户名", userName),
                    new Separator(Orientation.VERTICAL),
                    infoRow(SVG.INFO, "用户类型", userType));
            userInfo.setAlignment(Pos.CENTER_LEFT);
            VBox userCard = card("玩家信息", userInfo);

            VBox actions = new VBox(4.0, copyIp, copyCode, exit);
            VBox actionCard = card("大厅操作", actions);
            leftColumn.getChildren().setAll(userCard, infoCard, actionCard);
            leftColumn.setPrefWidth(280.0);
            leftColumn.setMinWidth(200.0);

            playerTitle.getStyleClass().add("ocean-shell-card-title");
            playerCard = new VBox(11.0, playerTitle, players);
            playerCard.getStyleClass().add("ocean-shell-card");
            playerCard.setMinWidth(240.0);
            FlowPane.setMargin(playerCard, new Insets(10.0));

            columns.getChildren().setAll(leftColumn, playerCard);
            columns.setAlignment(Pos.TOP_LEFT);
            columns.setPadding(new Insets(10.0));
            columns.setHgap(0.0);
            columns.setVgap(0.0);
            setContent(columns);

            viewportBoundsProperty().addListener((observable, oldValue, bounds) -> updateResponsiveWidths(bounds.getWidth()));
            copyIp.setOnAction(event -> copyValue(currentUrl, "虚拟 IP 已复制"));
            copyCode.setOnAction(event -> copyValue(currentCode, "大厅编号已复制"));
            exit.setOnAction(event -> Controllers.confirm(
                    userType.getText().equals("创建者")
                            ? "你是大厅创建者，关闭后其他玩家会断开连接。"
                            : "确定要退出当前大厅吗？",
                    userType.getText().equals("创建者") ? "关闭大厅" : "退出大厅",
                    OceanTerracottaPane.this::returnToWaiting,
                    () -> {
                    }));
            update(state);
        }

        private void updateResponsiveWidths(double width) {
            double available = Math.max(320.0, width - 20.0);
            columns.setPrefWrapLength(available);
            if (available >= 650.0) {
                leftColumn.setPrefWidth(Math.min(300.0, available * 0.35));
                playerCard.setPrefWidth(Math.max(300.0, available - leftColumn.getPrefWidth() - 20.0));
            } else {
                leftColumn.setPrefWidth(available);
                playerCard.setPrefWidth(available - 20.0);
            }
        }

        private void update(TerracottaState state) {
            boolean host = state instanceof TerracottaState.HostOK;
            List<TerracottaProfile> profiles;
            if (state instanceof TerracottaState.HostOK hostState) {
                currentCode = hostState.getCode();
                currentUrl = "";
                profiles = hostState.getProfiles();
            } else if (state instanceof TerracottaState.GuestOK guestState) {
                currentCode = lastGuestCode;
                currentUrl = guestState.getUrl() == null ? "" : guestState.getUrl();
                profiles = guestState.getProfiles();
            } else {
                return;
            }

            quality.setText("已连接");
            ping.setText(host ? "不适用" : "由联机核心检测");
            lobbyId.setText(currentCode.isBlank() ? "暂不可用" : currentCode);
            connection.setText(host ? "大厅创建端" : "陶瓦虚拟局域网");
            userName.setText(selectedPlayerName());
            userType.setText(host ? "创建者" : "加入者");
            copyIp.setVisible(!host && !currentUrl.isBlank());
            copyIp.setManaged(!host && !currentUrl.isBlank());
            copyCode.setDisable(currentCode.isBlank());
            exit.setText(host ? "关闭大厅" : "退出大厅");
            updateProfiles(profiles);
        }

        private void updateProfiles(List<TerracottaProfile> profiles) {
            players.getChildren().clear();
            for (TerracottaProfile profile : profiles) {
                players.getChildren().add(playerRow(profile));
            }
            if (profiles.isEmpty()) {
                Label empty = wrappedLabel("正在获取大厅成员信息...", MUTED_STYLE);
                empty.setPadding(new Insets(8.0));
                players.getChildren().add(empty);
                playerTitle.setText("大厅成员列表（正在获取信息）");
            } else {
                playerTitle.setText("大厅成员列表（共 " + profiles.size() + " 人）");
            }
        }

        private JFXButton playerRow(TerracottaProfile profile) {
            Label name = new Label(profile.getName());
            name.setStyle(TEXT_STYLE + "-fx-font-weight: bold;");
            Label detail = new Label(profileKind(profile.getType()) + " · " + profile.getVendor());
            detail.setStyle(MUTED_STYLE);
            VBox labels = new VBox(2.0, name, detail);
            HBox row = new HBox(11.0, SVG.PERSON.createIcon(21.0), labels);
            row.setAlignment(Pos.CENTER_LEFT);
            JFXButton button = new JFXButton();
            button.setGraphic(row);
            button.setAlignment(Pos.CENTER_LEFT);
            button.setMaxWidth(Double.MAX_VALUE);
            button.setMinHeight(48.0);
            button.getStyleClass().add("ocean-shell-accordion");
            button.setOnAction(event -> Controllers.dialog(
                    "用户名：" + profile.getName() + "\n"
                            + "联机组件：" + profile.getVendor() + "\n"
                            + "身份：" + profileKind(profile.getType()),
                    "玩家 " + profile.getName()));
            OceanAnimations.installListItemPress(button);
            return button;
        }

        private static String profileKind(ProfileKind kind) {
            if (kind == null) {
                return "成员";
            }
            return switch (kind) {
                case HOST -> "主机";
                case LOCAL -> "本机";
                case GUEST -> "成员";
            };
        }

        private void copyValue(String value, String toast) {
            if (value != null && !value.isBlank()) {
                FXUtils.copyText(value, toast);
            }
        }

        private Label valueLabel() {
            Label label = new Label();
            label.setStyle(TEXT_STYLE);
            return label;
        }

        private HBox infoRow(SVG icon, String tooltip, Label value) {
            HBox row = new HBox(7.0, icon.createIcon(14.0), value);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(5.0));
            Tooltip.install(row, new Tooltip(tooltip));
            return row;
        }

        private JFXButton actionButton(SVG icon, String text) {
            JFXButton button = new JFXButton(text);
            button.setGraphic(icon.createIcon(17.0));
            button.setAlignment(Pos.CENTER_LEFT);
            button.setMaxWidth(Double.MAX_VALUE);
            button.getStyleClass().add("ocean-text-button");
            OceanAnimations.installButtonPress(button);
            return button;
        }
    }

    private static final class CollapsibleCard extends VBox {
        private final Region content;
        private final Node arrow;
        private boolean expanded = true;
        private Animation animation;

        private CollapsibleCard(String title, Region content) {
            this.content = content;
            content.setMinHeight(0.0);
            Label titleLabel = new Label(title);
            titleLabel.getStyleClass().add("ocean-shell-card-title");
            arrow = SVG.KEYBOARD_ARROW_DOWN.createIcon(19.0);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox header = new HBox(8.0, titleLabel, spacer, arrow);
            header.setAlignment(Pos.CENTER_LEFT);
            header.setMinHeight(26.0);
            header.setOnMouseClicked(event -> toggle());
            getChildren().setAll(header, content);
            getStyleClass().add("ocean-shell-card");
            VBox.setMargin(this, new Insets(10.0));
        }

        private void toggle() {
            if (animation != null) {
                animation.stop();
            }
            expanded = !expanded;
            double targetHeight = Math.max(1.0, content.prefHeight(Math.max(1.0, getWidth())));
            if (!content.isManaged() || !content.isVisible()) {
                content.setManaged(true);
                content.setVisible(true);
                content.setMaxHeight(0.0);
                content.setOpacity(0.0);
            }
            double currentHeight = content.getMaxHeight() == Region.USE_COMPUTED_SIZE
                    ? Math.max(0.0, content.getHeight())
                    : Math.max(0.0, content.getMaxHeight());
            double currentOpacity = content.getOpacity();
            double currentRotation = arrow.getRotate();
            Timeline resize = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(content.maxHeightProperty(), currentHeight),
                            new KeyValue(content.opacityProperty(), currentOpacity),
                            new KeyValue(arrow.rotateProperty(), currentRotation)),
                    new KeyFrame(Duration.millis(150.0),
                            new KeyValue(content.maxHeightProperty(), expanded ? targetHeight : 0.0, FLUENT_OUT),
                            new KeyValue(content.opacityProperty(), expanded ? 1.0 : 0.0, FLUENT_OUT)),
                    new KeyFrame(Duration.millis(250.0),
                            new KeyValue(arrow.rotateProperty(), expanded ? 0.0 : -180.0, FLUENT_OUT))
            );
            resize.setOnFinished(event -> {
                if (expanded) {
                    content.setMaxHeight(Region.USE_COMPUTED_SIZE);
                } else {
                    content.setVisible(false);
                    content.setManaged(false);
                }
                animation = null;
            });
            animation = resize;
            resize.play();
        }
    }
}
