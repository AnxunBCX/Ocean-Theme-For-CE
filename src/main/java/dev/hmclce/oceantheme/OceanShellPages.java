/*
 * Decompiled with CFR 0.152.
 */
package dev.hmclce.oceantheme;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXDialogLayout;
import dev.hmclce.oceantheme.OceanAnimations;
import dev.hmclce.oceantheme.OceanSection;
import dev.hmclce.oceantheme.OceanShellPage;
import dev.hmclce.oceantheme.OceanThemeInstaller;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.InvalidationListener;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.Property;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.MenuItem;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import javax.imageio.ImageIO;
import org.jackhuang.hmcl.Metadata;
import org.jackhuang.hmcl.auth.Account;
import org.jackhuang.hmcl.game.GameInstanceID;
import org.jackhuang.hmcl.game.ProcessPriority;
import org.jackhuang.hmcl.game.TexturesLoader;
import org.jackhuang.hmcl.java.JavaManager;
import org.jackhuang.hmcl.java.JavaRuntime;
import org.jackhuang.hmcl.plugin.PluginContainer;
import org.jackhuang.hmcl.plugin.PluginManager;
import org.jackhuang.hmcl.plugin.PluginManifest;
import org.jackhuang.hmcl.plugin.PluginRuntimeStatus;
import org.jackhuang.hmcl.setting.Accounts;
import org.jackhuang.hmcl.setting.DownloadSource;
import org.jackhuang.hmcl.setting.DefaultIsolationType;
import org.jackhuang.hmcl.setting.GameDirectory;
import org.jackhuang.hmcl.setting.GameDirectoryManager;
import org.jackhuang.hmcl.setting.GameSettings;
import org.jackhuang.hmcl.setting.GameWindowType;
import org.jackhuang.hmcl.setting.JavaVersionType;
import org.jackhuang.hmcl.setting.LauncherVisibility;
import org.jackhuang.hmcl.setting.ProxyType;
import org.jackhuang.hmcl.setting.SettingsManager;
import org.jackhuang.hmcl.task.FileDownloadTask;
import org.jackhuang.hmcl.task.GetTask;
import org.jackhuang.hmcl.task.Schedulers;
import org.jackhuang.hmcl.task.Task;
import org.jackhuang.hmcl.plugin.PluginUIRegistry;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.ui.SVGContainer;
import org.jackhuang.hmcl.ui.account.CreateAccountPane;
import org.jackhuang.hmcl.ui.account.MicrosoftAccountLoginPane;
import org.jackhuang.hmcl.ui.construct.DialogCloseEvent;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.jackhuang.hmcl.ui.download.DownloadPage;
import org.jackhuang.hmcl.ui.instances.DownloadListPage;
import org.jackhuang.hmcl.ui.instances.HMCLLocalizedDownloadListPage;
import org.jackhuang.hmcl.ui.instances.Instances;
import org.jackhuang.hmcl.ui.main.PluginStorePage;
import org.jackhuang.hmcl.terracotta.TerracottaMetadata;
import org.jackhuang.hmcl.util.TaskCancellationAction;
import org.jackhuang.hmcl.util.io.NetworkUtils;
import org.jackhuang.hmcl.util.i18n.SupportedLocale;
import org.jackhuang.hmcl.util.platform.SystemInfo;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

@NotNullByDefault
public final class OceanShellPages {
    /// Canonical source repository for HMCL Community Edition.
    private static final String HMCL_CE_REPOSITORY_URL = "https://github.com/HMCL-Community/HMCL-CE";

    /// Upstream repository containing the authorized PCL2-Nex adaptations.
    private static final String PCL_NEX_REPOSITORY_URL = "https://github.com/PCL-Nex-Developer/PCL2-Nex";

    private static final String HMCL_UPSTREAM_URL = "https://github.com/HMCL-dev/HMCL";
    private static final String INITIAL_PAGE_PENDING_KEY = OceanShellPages.class.getName() + ".initialPagePending";
    private static final String INITIAL_PAGE_SHOWN_KEY = OceanShellPages.class.getName() + ".initialPageShown";
    // PCL Nex reserves a 137 px rail before the settings content starts.
    private static final double STANDARD_SIDEBAR_WIDTH = 137.0;
    private static final double PROFILE_SCROLL_MAX_HEIGHT = 300.0;
    private static final double PROFILE_LIST_CROWDED_TOP_PADDING = 54.0;
    private static final double PROFILE_LIST_BOTTOM_PADDING = 4.0;
    private static final int MAX_PLUGIN_ICON_BYTES = 2 * 1024 * 1024;
    private static final Map<OceanSection, OceanShellPage> PAGES = new EnumMap<OceanSection, OceanShellPage>(OceanSection.class);
    private static int sessionLaunchCount;
    private static double oceanMusicVolume = 0.8;
    private static boolean initialPageRetryScheduled;
    private static int initialPageRetryCount;

    private OceanShellPages() {
    }

    public static void showInitialPage() {
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(OceanShellPages::showInitialPage);
            return;
        }
        @Nullable Decorator decorator = OceanShellPages.currentDecorator();
        if (decorator == null) {
            OceanShellPages.scheduleInitialPageRetry();
            return;
        }
        Node root = decorator.getRoot();
        if (Boolean.TRUE.equals(root.getProperties().get(INITIAL_PAGE_SHOWN_KEY))) {
            return;
        }
        if (decorator.getScene() == null) {
            OceanShellPages.waitForDecoratorScene(decorator);
            return;
        }
        root.getProperties().remove(INITIAL_PAGE_PENDING_KEY);
        try {
            OceanShellPages.showConfiguredInitialPage();
            root.getProperties().put(INITIAL_PAGE_SHOWN_KEY, Boolean.TRUE);
            initialPageRetryCount = 0;
        }
        catch (RuntimeException exception) {
            System.err.println("[Ocean Theme] Could not show the initial page yet: " + String.valueOf(exception));
            OceanShellPages.scheduleInitialPageRetry();
        }
    }

    static void resetInitialPageMarker() {
        @Nullable Decorator decorator = OceanShellPages.currentDecorator();
        if (decorator != null) {
            decorator.getRoot().getProperties().remove(INITIAL_PAGE_SHOWN_KEY);
            decorator.getRoot().getProperties().remove(INITIAL_PAGE_PENDING_KEY);
        }
        initialPageRetryScheduled = false;
        initialPageRetryCount = 0;
    }

    private static void showConfiguredInitialPage() {
        String configuredSection = System.getProperty("ocean.theme.startSection", "").trim();
        if (!configuredSection.isEmpty()) {
            if (configuredSection.equalsIgnoreCase("ACCOUNTS") || configuredSection.equalsIgnoreCase("PROFILE")) {
                OceanShellPages.showAccounts();
                return;
            }
            try {
                OceanShellPages.show(OceanSection.valueOf(configuredSection.toUpperCase()));
                return;
            }
            catch (IllegalArgumentException ignored) {
                System.err.println("[Ocean Theme] Ignoring unknown start section: " + configuredSection);
            }
        }
        OceanShellPages.show(OceanSection.LAUNCH);
        if (Boolean.getBoolean("ocean.theme.openProfileDialog")) {
            Platform.runLater(OceanShellPages::showProfileTypeDialog);
        }
    }

    private static void waitForDecoratorScene(Decorator decorator) {
        Node root = decorator.getRoot();
        if (Boolean.TRUE.equals(root.getProperties().putIfAbsent(INITIAL_PAGE_PENDING_KEY, Boolean.TRUE))) {
            return;
        }
        root.sceneProperty().addListener(new ChangeListener<Scene>() {
            @Override
            public void changed(ObservableValue<? extends Scene> observable, @Nullable Scene oldScene, @Nullable Scene newScene) {
                if (newScene == null) {
                    return;
                }
                root.sceneProperty().removeListener(this);
                root.getProperties().remove(INITIAL_PAGE_PENDING_KEY);
                Platform.runLater(OceanShellPages::showInitialPage);
            }
        });
        if (decorator.getScene() != null) {
            root.getProperties().remove(INITIAL_PAGE_PENDING_KEY);
            Platform.runLater(OceanShellPages::showInitialPage);
        }
    }

    private static void scheduleInitialPageRetry() {
        if (initialPageRetryScheduled || initialPageRetryCount >= 40) {
            return;
        }
        initialPageRetryScheduled = true;
        PauseTransition retry = new PauseTransition(Duration.millis(100.0));
        retry.setOnFinished(event -> {
            initialPageRetryScheduled = false;
            ++initialPageRetryCount;
            OceanShellPages.showInitialPage();
        });
        retry.play();
    }

    /// Returns HMCL CE's current main-window coordinator while tolerating the plugin's earlier startup phase.
    private static @Nullable Decorator currentDecorator() {
        try {
            return Controllers.getDecorator();
        } catch (NullPointerException exception) {
            return null;
        }
    }

    public static void show(OceanSection section) {
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }
        @Nullable Decorator decorator = OceanShellPages.currentDecorator();
        if (decorator != null) {
            decorator.getRoot().getProperties().put("dev.hmclce.oceantheme.section", section);
        }
        OceanShellPage page = OceanShellPages.pageFor(section);
        if (decorator == null) {
            Controllers.navigate(page);
            Platform.runLater(() -> {
                OceanAnimations.prepareShell(page);
                OceanAnimations.playShell(page);
            });
        } else if (OceanThemeInstaller.currentPage(decorator) instanceof OceanShellPage) {
            // Top-level Ocean Theme tabs are peers, not drill-down pages.  Replacing
            // the current shell page keeps Navigator's history bounded and
            // prevents invisible old JavaFX pages/animations from piling up
            // behind the active page after repeated tab switching.
            OceanThemeInstaller.navigateShell(decorator, page);
        } else {
            decorator.navigate(page, OceanAnimations.shellNavigation(), Duration.millis(500.0), Interpolator.LINEAR);
        }
        OceanAnimations.ensureShellVisible(page);
    }

    /**
     * Returns to the Ocean Theme shell from a native drill-down page, for HMCL's
     * home-shaped navigation button.
     *
     * <p>HMCL's own handler clears the navigator back to its root
     * {@code RootPage}, which in Ocean Theme mode is a page the theme only restyles and
     * never fills -- that is what left the window blank.  Popping instead of
     * clearing keeps the existing shell page, which is still fully built and
     * still holds the section the user drilled down from.
     *
     * <p>Popping also produces exactly one transition.  Clearing and then
     * navigating produced two: {@code Navigator.close} animates every page it
     * pops, and the follow-up navigation animated again on top of it.
     *
     * @return whether the shell was restored; {@code false} if this navigator
     *         has no shell page to return to, so the caller should fall back
     */
    public static boolean returnToShellHome(org.jackhuang.hmcl.ui.construct.Navigator navigator) {
        if (!OceanThemeInstaller.isOceanMode()) {
            return false;
        }

        // size() > 1 keeps the root page on the stack; Navigator requires it.
        while (navigator.size() > 1 && !(navigator.getCurrentPage() instanceof OceanShellPage)) {
            navigator.close(navigator.getCurrentPage());
        }

        if (navigator.getCurrentPage() instanceof OceanShellPage page) {
            OceanAnimations.resetTree(page);
            OceanAnimations.ensureShellVisible(page);
            return true;
        }
        return false;
    }

    public static void showAccounts() {
        OceanShellPages.show(OceanSection.LAUNCH);
    }

    private static OceanShellPage pageFor(OceanSection section) {
        return PAGES.computeIfAbsent(section, OceanShellPages::createPage);
    }

    private static OceanShellPage createPage(OceanSection section) {
        return switch (section) {
            default -> throw new IncompatibleClassChangeError();
            case LAUNCH -> OceanShellPages.createLaunchPage();
            case DOWNLOAD -> OceanShellPages.createDownloadPage();
            case SETTINGS -> OceanShellPages.createSettingsPage();
            case TOOLS -> OceanShellPages.createToolsPage();
        };
    }

    private static OceanShellPage createLaunchPage() {
        Runnable[] refreshProfiles = new Runnable[1];
        BorderPane left = new BorderPane();
        left.getStyleClass().addAll((String[])new String[]{"ocean-shell-sidebar", "ocean-launch-left"});
        VBox identity = new VBox(0.0);
        identity.getStyleClass().add("ocean-launch-login");
        identity.setAlignment(Pos.CENTER);
        identity.setPadding(new Insets(0.0, 20.0, 0.0, 20.0));
        Label profileHint = new Label();
        profileHint.setWrapText(true);
        profileHint.setMaxWidth(Double.MAX_VALUE);
        profileHint.getStyleClass().add("ocean-profile-hint");
        JFXButton profileHintClose = new JFXButton();
        profileHintClose.getStyleClass().add("ocean-profile-hint-close");
        profileHintClose.setGraphic(SVG.CLOSE.createIcon(11.0));
        HBox profileHintBanner = new HBox(profileHint, profileHintClose);
        profileHintBanner.getStyleClass().add("ocean-profile-hint-banner");
        profileHintBanner.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(profileHint, Priority.ALWAYS);
        profileHintClose.setOnAction(event -> {
            FadeTransition dispose = new FadeTransition(Duration.millis(200.0), profileHintBanner);
            dispose.setToValue(0.0);
            dispose.setOnFinished(done -> {
                profileHintBanner.setManaged(false);
                profileHintBanner.setVisible(false);
            });
            dispose.play();
        });
        VBox profileRows = new VBox(5.0);
        profileRows.getStyleClass().add("ocean-launch-profile-rows");
        ScrollPane profileScroll = OceanShellPages.scroll(profileRows);
        profileScroll.getStyleClass().add("ocean-launch-profile-scroll");
        profileScroll.setFitToWidth(true);
        profileScroll.setMaxHeight(PROFILE_SCROLL_MAX_HEIGHT);
        JFXButton addProfile = new JFXButton();
        addProfile.getStyleClass().add("ocean-profile-add-button");
        addProfile.setMinWidth(44.0);
        addProfile.setMaxWidth(44.0);
        addProfile.setMinHeight(34.0);
        addProfile.setPrefHeight(34.0);
        addProfile.setMaxHeight(34.0);
        addProfile.setGraphic(OceanShellPages.profileAddIcon());
        OceanAnimations.installIconButtonPress(addProfile);
        FXUtils.installFastTooltip((Node)addProfile, "新建档案");
        addProfile.setOnAction(event -> OceanShellPages.showProfileTypeDialog());
        VBox addProfileCard = new VBox(addProfile);
        addProfileCard.getStyleClass().add("ocean-profile-add-card");
        addProfileCard.setAlignment(Pos.CENTER);
        VBox profileList = new VBox(18.0, profileHintBanner, profileScroll, addProfileCard);
        profileList.getStyleClass().add("ocean-profile-list-view");
        profileList.setFillWidth(true);
        VBox profileDetail = new VBox();
        profileDetail.getStyleClass().add("ocean-profile-detail-view");
        profileDetail.setAlignment(Pos.CENTER);
        StackPane profileHost = new StackPane();
        profileHost.getStyleClass().add("ocean-profile-host");
        profileHost.setMaxWidth(Double.MAX_VALUE);
        profileHost.setMinHeight(0.0);
        StackPane.setAlignment(profileList, Pos.TOP_CENTER);
        StackPane.setAlignment(profileDetail, Pos.CENTER);
        VBox.setVgrow(profileHost, Priority.ALWAYS);
        InvalidationListener profileLayoutListener = observable ->
                OceanShellPages.updateProfileListLayout(profileList, profileScroll, profileRows,
                        profileHost, profileScroll.isManaged());
        profileHost.widthProperty().addListener(profileLayoutListener);
        profileHost.heightProperty().addListener(profileLayoutListener);
        profileRows.heightProperty().addListener(profileLayoutListener);
        profileHintBanner.managedProperty().addListener(profileLayoutListener);
        profileHintBanner.visibleProperty().addListener(profileLayoutListener);
        Runnable[] showProfileList = new Runnable[]{() -> OceanAnimations.swapProfileContent(profileHost, profileList)};
        addProfile.setOnAction(event -> OceanShellPages.showProfileTypeDialog(type -> {
            if (type == ProfileType.OFFLINE) {
                Node offlineForm = OceanShellPages.createOfflineProfileForm(showProfileList[0], account -> {
                    OceanShellPages.addOrSelectAccount(account);
                    refreshProfiles[0].run();
                });
                OceanAnimations.swapProfileContent(profileHost, offlineForm);
            } else {
                OceanShellPages.openProfileType(type);
            }
        }));
        refreshProfiles[0] = () -> {
            profileRows.getChildren().clear();
            boolean hasProfiles = false;
            for (Account account2 : Accounts.getAccounts()) {
                hasProfiles = true;
                profileRows.getChildren().add(OceanShellPages.accountRow(account2, () -> refreshProfiles[0].run()));
            }
            profileHint.setText(hasProfiles ? "\u9009\u62e9\u4e00\u4e2a\u6863\u6848\u4ee5\u542f\u52a8\u6e38\u620f" : "\u65b0\u5efa\u5e76\u9009\u62e9\u4e00\u4e2a\u6863\u6848\u4ee5\u542f\u52a8\u6e38\u620f");
            profileScroll.setManaged(hasProfiles);
            profileScroll.setVisible(hasProfiles);
            OceanShellPages.updateProfileListLayout(profileList, profileScroll, profileRows,
                    profileHost, hasProfiles);
            Platform.runLater(() -> OceanShellPages.updateProfileListLayout(profileList, profileScroll,
                    profileRows, profileHost, profileScroll.isManaged()));
            @Nullable Account selected = Accounts.getSelectedAccount();
            if (selected == null || !Accounts.getAccounts().contains(selected)) {
                showProfileList[0].run();
                return;
            }
            profileDetail.getChildren().setAll((Node[])new Node[]{OceanShellPages.createProfileDetail(account -> {
                Accounts.setSelectedAccount(account);
                refreshProfiles[0].run();
            }, () -> showProfileList[0].run(), selected)});
            OceanAnimations.swapProfileContent(profileHost, profileDetail);
        };
        refreshProfiles[0].run();
        Accounts.getAccounts().addListener((ListChangeListener<Account>)change -> refreshProfiles[0].run());
        Accounts.selectedAccountProperty().addListener((observable, oldValue, newValue) -> refreshProfiles[0].run());
        identity.getChildren().add(profileHost);
        left.setCenter(identity);
        JFXButton launch = new JFXButton();
        launch.getStyleClass().add("ocean-launch-main-button");
        launch.setMaxWidth(Double.MAX_VALUE);
        launch.setMinHeight(54.0);
        OceanAnimations.installButtonPress(launch);
        Label launchSubtitle = new Label();
        launchSubtitle.getStyleClass().add("ocean-launch-button-subtitle");
        VBox launchText = new VBox(1.0, new Label(), launchSubtitle);
        launchText.setAlignment(Pos.CENTER);
        launch.setGraphic(launchText);
        JFXButton selectInstance = new JFXButton("\u5b9e\u4f8b\u9009\u62e9");
        selectInstance.getStyleClass().add("ocean-outline-button");
        selectInstance.setMaxWidth(Double.MAX_VALUE);
        selectInstance.setMinHeight(35.0);
        OceanAnimations.installButtonPress(selectInstance);
        selectInstance.setOnAction(event -> Controllers.navigate(Controllers.getGameListPage()));
        VBox actions = new VBox(10.0, launch, selectInstance);
        actions.setPadding(new Insets(0.0, 20.0, 20.0, 20.0));
        left.setBottom(actions);
        Runnable refresh = () -> {
            @Nullable GameInstanceID instance = GameDirectoryManager.getSelectedRepository().getSelectedInstance();
            boolean missing = instance == null;
            ((Label)launchText.getChildren().get(0)).setText(missing ? "\u4e0b\u8f7d\u6e38\u620f" : "\u5f00\u59cb\u6e38\u620f");
            launchSubtitle.setText(missing ? "\u672a\u627e\u5230\u53ef\u7528\u7684\u6e38\u620f\u5b9e\u4f8b" : instance.toString());
        };
        refresh.run();
        GameDirectoryManager.selectedInstanceProperty().addListener((observable, oldValue, newValue) -> refresh.run());
        launch.setOnAction(event -> {
            @Nullable GameInstanceID instance = GameDirectoryManager.getSelectedRepository().getSelectedInstance();
            if (instance == null) {
                OceanShellPages.show(OceanSection.DOWNLOAD);
            } else {
                ++sessionLaunchCount;
                Instances.launch(GameDirectoryManager.getSelectedRepository(), instance);
            }
        });
        StackPane right = new StackPane();
        right.getStyleClass().addAll((String[])new String[]{"ocean-shell-content", "ocean-launch-canvas"});
        /*
         * Ocean Theme leaves the launch canvas empty when no custom home is configured.
         * The previous implementation injected explanatory/demo cards here,
         * which made an empty launcher look unlike Ocean Theme and also created a second
         * scroll surface that could compete with the profile pane. Keep this
         * surface as a plain, resize-safe background; custom content can still
         * be supplied by the host in a future page implementation.
         */
        return new OceanShellPage(OceanSection.LAUNCH, (Node)left, (Node)right, 300.0);
    }

    private static void updateProfileListLayout(VBox profileList, ScrollPane profileScroll,
                                                VBox profileRows, StackPane profileHost,
                                                boolean hasProfiles) {
        // Keep a short list centered; reserve the original top inset only once
        // the rows and controls no longer fit in the launch column.
        Pos alignment = Pos.CENTER;
        if (hasProfiles) {
            double rowsHeight = profileRows.prefHeight(-1.0);
            if (!Double.isFinite(rowsHeight) || rowsHeight <= 0.0) {
                rowsHeight = profileRows.getChildren().size() * 58.0;
            }
            double viewportHeight = Math.min(PROFILE_SCROLL_MAX_HEIGHT, Math.max(1.0, rowsHeight));
            profileScroll.setPrefViewportHeight(viewportHeight);
            profileScroll.setPrefHeight(viewportHeight);

            double hostHeight = profileHost.getHeight();
            Insets existingInsets = profileList.getInsets();
            double childHeight = profileListContentHeight(profileList, profileScroll, viewportHeight,
                    profileHost.getWidth()) - existingInsets.getTop() - existingInsets.getBottom();
            boolean crowded = hostHeight > 0.0
                    && childHeight + PROFILE_LIST_CROWDED_TOP_PADDING + PROFILE_LIST_BOTTOM_PADDING
                    > hostHeight - 1.0;
            profileList.setPadding(new Insets(crowded ? PROFILE_LIST_CROWDED_TOP_PADDING : 0.0,
                    existingInsets.getRight(), PROFILE_LIST_BOTTOM_PADDING, existingInsets.getLeft()));
            if (crowded) {
                alignment = Pos.TOP_CENTER;
            }
        } else {
            profileScroll.setPrefViewportHeight(0.0);
            profileScroll.setPrefHeight(0.0);
            Insets existingInsets = profileList.getInsets();
            profileList.setPadding(new Insets(0.0, existingInsets.getRight(),
                    PROFILE_LIST_BOTTOM_PADDING, existingInsets.getLeft()));
        }
        profileList.setAlignment(alignment);
        StackPane.setAlignment(profileList, alignment);
    }

    private static double profileListContentHeight(VBox profileList, ScrollPane profileScroll,
                                                    double scrollHeight, double width) {
        Insets insets = profileList.getInsets();
        double height = insets.getTop() + insets.getBottom();
        boolean hasManagedChild = false;
        for (Node child : profileList.getChildren()) {
            if (!child.isManaged() || !child.isVisible()) {
                continue;
            }
            if (hasManagedChild) {
                height += profileList.getSpacing();
            }
            height += child == profileScroll ? scrollHeight : child.prefHeight(width);
            hasManagedChild = true;
        }
        return height;
    }

    private static StackPane profileAddIcon() {
        StackPane icon = new StackPane();
        SVGContainer person = SVG.PERSON.createIcon(22.0);
        SVGContainer plus = SVG.ADD.createIcon(11.0);
        plus.getStyleClass().add("ocean-profile-add-plus");
        StackPane.setAlignment(person, Pos.CENTER);
        StackPane.setAlignment(plus, Pos.BOTTOM_RIGHT);
        icon.getChildren().addAll((Node[])new Node[]{person, plus});
        icon.getStyleClass().add("ocean-profile-add-icon");
        return icon;
    }

    private static VBox createProfileDetail(Consumer<Account> onSelect, Runnable onSwitch, Account account) {
        Canvas avatar = new Canvas(48.0, 48.0);
        avatar.getStyleClass().add("ocean-profile-avatar-large");
        TexturesLoader.bindAvatar(avatar, account);
        OceanAnimations.installSkinPress(avatar);
        Label name = new Label(account.getProfileName());
        name.getStyleClass().add("ocean-profile-detail-name");
        name.setMaxWidth(Double.MAX_VALUE);
        name.setAlignment(Pos.CENTER);
        Label type = new Label(OceanShellPages.profileTypeName(account));
        type.getStyleClass().add("ocean-profile-detail-type");
        type.setMaxWidth(Double.MAX_VALUE);
        type.setAlignment(Pos.CENTER);
        JFXButton edit = OceanShellPages.iconButton(SVG.EDIT, "ocean-profile-action");
        FXUtils.installFastTooltip((Node)edit, "\u7f16\u8f91\u6863\u6848");
        edit.setOnAction(event -> OceanShellPages.openNativeAccounts());
        JFXButton switchProfile = OceanShellPages.iconButton(SVG.OUTPUT, "ocean-profile-action");
        FXUtils.installFastTooltip((Node)switchProfile, "\u5207\u6362\u6863\u6848");
        switchProfile.setOnAction(event -> onSwitch.run());
        HBox actions = new HBox(9.0, edit, switchProfile);
        actions.getStyleClass().add("ocean-profile-actions");
        actions.setAlignment(Pos.CENTER);
        actions.setMaxWidth(Region.USE_PREF_SIZE);
        VBox detail = new VBox(10.0, avatar, name, type, actions);
        detail.getStyleClass().add("ocean-profile-detail");
        detail.setAlignment(Pos.TOP_CENTER);
        detail.setMaxWidth(Double.MAX_VALUE);
        OceanAnimations.installHoverFade(detail, actions);
        return detail;
    }

    private static Node accountRow(Account account, Runnable refresh) {
        JFXButton select = new JFXButton();
        select.getStyleClass().add("ocean-account-row");
        if (Accounts.getSelectedAccount() == account) {
            select.getStyleClass().add("ocean-account-row-selected");
        }
        select.setMaxWidth(Double.MAX_VALUE);
        select.setMinHeight(58.0);
        select.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        OceanAnimations.installListItemPress(select);
        Canvas avatar = new Canvas(34.0, 34.0);
        avatar.getStyleClass().add("ocean-profile-avatar");
        TexturesLoader.bindAvatar(avatar, account);
        Label name = new Label(account.getProfileName());
        name.getStyleClass().add("ocean-account-name");
        name.setMaxWidth(Double.MAX_VALUE);
        Label type = new Label(OceanShellPages.profileTypeName(account));
        type.getStyleClass().add("ocean-account-type");
        VBox text = new VBox(2.0, name, type);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(text, Priority.ALWAYS);
        JFXButton copyUuid = OceanShellPages.iconButton(SVG.CONTENT_COPY, "ocean-profile-more");
        FXUtils.installFastTooltip((Node)copyUuid, "\u590d\u5236 UUID");
        copyUuid.setOnAction(event -> FXUtils.copyText(account.getProfileID().toString()));
        JFXButton deleteProfile = OceanShellPages.iconButton(SVG.DELETE, "ocean-profile-more");
        deleteProfile.getStyleClass().add("ocean-profile-action-danger");
        FXUtils.installFastTooltip((Node)deleteProfile, "\u5220\u9664\u6863\u6848");
        deleteProfile.setOnAction(event -> OceanShellPages.confirmDeleteAccount(account));
        HBox rowActions = new HBox(4.0, copyUuid, deleteProfile);
        rowActions.setAlignment(Pos.CENTER_RIGHT);
        rowActions.setMaxWidth(Region.USE_PREF_SIZE);
        HBox content = new HBox(9.0, avatar, text);
        content.setAlignment(Pos.CENTER_LEFT);
        content.setMaxWidth(Double.MAX_VALUE);
        select.setGraphic(content);
        select.setOnAction(event -> {
            if (Accounts.getSelectedAccount() == account) {
                refresh.run();
            } else {
                Accounts.setSelectedAccount(account);
            }
        });
        StackPane row = new StackPane(select, rowActions);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setMaxWidth(Double.MAX_VALUE);
        StackPane.setAlignment(rowActions, Pos.CENTER_RIGHT);
        StackPane.setMargin(rowActions, new Insets(0, 8, 0, 0));
        OceanAnimations.installHoverFade(row, rowActions);
        return row;
    }

    private static String profileTypeName(Account account) {
        try {
            return Accounts.getLocalizedLoginTypeName(Accounts.getAccountFactory(account));
        }
        catch (RuntimeException ignored) {
            return "\u9a8c\u8bc1\u6863\u6848";
        }
    }

    private static void openNativeAccounts() {
        Controllers.navigate(Controllers.getAccountListPage());
    }

    private static void showAccountMenu(Account account, JFXButton anchor) {
        ContextMenu menu = new ContextMenu();
        MenuItem copy = new MenuItem("\u590d\u5236 UUID");
        copy.setOnAction(event -> FXUtils.copyText(account.getProfileID().toString()));
        MenuItem remove = new MenuItem("\u5220\u9664\u6863\u6848");
        remove.setOnAction(event -> OceanShellPages.confirmDeleteAccount(account));
        menu.getItems().addAll((MenuItem[])new MenuItem[]{copy, remove});
        menu.show(anchor, Side.BOTTOM, 0.0, 0.0);
    }

    private static void confirmDeleteAccount(Account account) {
        Controllers.confirm("\u786e\u5b9a\u8981\u5220\u9664\u6863\u6848\u201c" + account.getProfileName() + "\u201d\u5417\uff1f", "\u5220\u9664\u6863\u6848", () -> {
            if (!Accounts.canRemoveAccount(account)) {
                Controllers.confirmBackupAndOverwrite("\u8d26\u6237\u6587\u4ef6\u4e3a\u53ea\u8bfb\uff0c\u9700\u8981\u5148\u5907\u4efd\u5e76\u8986\u76d6\u540e\u624d\u80fd\u5220\u9664\u3002", () -> {
                    Accounts.forceOverwriteAccountFiles(account);
                    Accounts.getAccounts().remove(account);
                });
            } else {
                Accounts.getAccounts().remove(account);
            }
        }, null);
    }

    private static void showProfileTypeDialog() {
        OceanShellPages.showProfileTypeDialog(OceanShellPages::openProfileType);
    }

    private static void showProfileTypeDialog(Consumer<ProfileType> onSelected) {
        JFXDialogLayout dialog = new JFXDialogLayout();
        dialog.getStyleClass().add("ocean-profile-type-dialog");
        dialog.setMinWidth(400.0);
        dialog.setPrefWidth(400.0);
        dialog.setMaxWidth(400.0);
        Label title = new Label("\u65b0\u5efa\u6863\u6848 - \u9009\u62e9\u9a8c\u8bc1\u7c7b\u578b");
        title.getStyleClass().add("ocean-profile-type-title");
        dialog.setHeading(title);
        ObjectProperty<ProfileType> selected = new SimpleObjectProperty<ProfileType>();
        VBox options = new VBox(0.0);
        options.getStyleClass().add("ocean-profile-type-options");
        options.getChildren().addAll((Node[])new Node[]{OceanShellPages.profileTypeOption(ProfileType.MICROSOFT, SVG.CHECK_CIRCLE, "\u6b63\u7248\u9a8c\u8bc1", selected), OceanShellPages.profileTypeOption(ProfileType.AUTHLIB_INJECTOR, SVG.SCHEMA, "\u7b2c\u4e09\u65b9\u9a8c\u8bc1", selected), OceanShellPages.profileTypeOption(ProfileType.OFFLINE, SVG.VISIBILITY_OFF, "\u79bb\u7ebf\u9a8c\u8bc1", selected)});
        dialog.setBody(options);
        JFXButton continueButton = new JFXButton("\u7ee7\u7eed");
        continueButton.getStyleClass().addAll((String[])new String[]{"ocean-dialog-primary", "dialog-accept"});
        continueButton.disableProperty().bind(selected.isNull());
        continueButton.setOnAction(event -> {
            ProfileType type = (ProfileType)((Object)((Object)selected.get()));
            dialog.fireEvent(new DialogCloseEvent());
            if (type != null) {
                Platform.runLater(() -> onSelected.accept(type));
            }
        });
        JFXButton cancelButton = new JFXButton("\u53d6\u6d88");
        cancelButton.getStyleClass().addAll((String[])new String[]{"ocean-dialog-secondary", "dialog-cancel"});
        cancelButton.setOnAction(event -> dialog.fireEvent(new DialogCloseEvent()));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(12.0, spacer, continueButton, cancelButton);
        actions.setAlignment(Pos.CENTER_RIGHT);
        dialog.setActions(actions);
        Controllers.dialog(dialog);
    }

    /**
     * Builds the compact left-column form used by Ocean Theme for offline profiles.
     * Keeping it inside the launch page (instead of opening HMCL's native
     * account dialog) is important: Ocean Theme treats profile creation as a page
     * transition and leaves the right canvas untouched.
     */
    private static Node createOfflineProfileForm(Runnable onBack, Consumer<Account> onCreated) {
        VBox form = new VBox();
        form.getStyleClass().add("ocean-offline-profile-form");
        form.setAlignment(Pos.TOP_CENTER);
        form.setFillWidth(true);
        form.setMaxWidth(Double.MAX_VALUE);

        Label nameLabel = new Label("\u73a9\u5bb6 ID");
        nameLabel.setAlignment(Pos.CENTER);
        nameLabel.setMinWidth(50.0);
        nameLabel.setPrefWidth(50.0);
        nameLabel.setMaxWidth(50.0);
        TextField nameField = OceanShellPages.field();
        nameField.setPrefHeight(30.0);
        nameField.setPromptText("\u73a9\u5bb6 ID");
        FXUtils.installFastTooltip(nameField, "3 - 16 \u4f4d\uff0c\u53ea\u53ef\u4ee5\u5305\u542b\u82f1\u6587\u5b57\u6bcd\u3001\u6570\u5b57\u4e0e\u4e0b\u5212\u7ebf");
        HBox nameRow = new HBox(10.0, nameLabel, nameField);
        nameRow.setAlignment(Pos.CENTER_LEFT);
        nameRow.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(nameField, Priority.ALWAYS);

        Label uuidTitle = new Label("UUID \u6807\u51c6");
        uuidTitle.getStyleClass().add("ocean-offline-uuid-title");
        uuidTitle.setMaxWidth(Double.MAX_VALUE);
        uuidTitle.setAlignment(Pos.CENTER);
        VBox.setMargin(uuidTitle, new Insets(22.0, 0.0, 0.0, 0.0));

        ToggleGroup uuidGroup = new ToggleGroup();
        RadioButton standard = OceanShellPages.offlineRadio("\u884c\u4e1a\u89c4\u8303", uuidGroup);
        RadioButton legacy = OceanShellPages.offlineRadio("\u65e7\u7248", uuidGroup);
        RadioButton custom = OceanShellPages.offlineRadio("\u81ea\u5b9a\u4e49", uuidGroup);
        standard.setSelected(true);
        FXUtils.installFastTooltip(standard, "[\u63a8\u8350] \u751f\u6210\u7684 UUID \u4e0e HMCL\u3001BakaXL \u548c Bukkit \u7b49\u5176\u4ed6\u8f6f\u4ef6\u4e00\u81f4");
        FXUtils.installFastTooltip(legacy, "\u4f7f\u7528 Ocean Theme \u517c\u5bb9\u7684\u65e7\u7248 UUID \u751f\u6210\u89c4\u5219");
        FXUtils.installFastTooltip(custom, "\u9002\u7528\u4e8e\u9ad8\u7ea7\u7528\u6237\uff0c\u5982\u679c\u4f60\u4e0d\u77e5\u9053\u8fd9\u662f\u4ec0\u4e48\uff0c\u8bf7\u4e0d\u8981\u9009\u62e9\u6b64\u9879");
        HBox radios = new HBox(10.0, standard, legacy, custom);
        radios.getStyleClass().add("ocean-offline-uuid-options");
        radios.setAlignment(Pos.CENTER);
        radios.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(radios, new Insets(13.0, 0.0, 0.0, 0.0));

        Label customLabel = new Label("UUID");
        customLabel.setAlignment(Pos.CENTER);
        // Keep the label from being squeezed to an ellipsis at the minimum
        // Ocean Theme launch-column width.
        customLabel.setMinWidth(40.0);
        customLabel.setPrefWidth(40.0);
        customLabel.setMaxWidth(40.0);
        TextField customField = OceanShellPages.field();
        customField.setPrefHeight(30.0);
        customField.setPromptText("32 \u4f4d 16 \u8fdb\u5236\u5b57\u7b26\u4e32\uff0c\u4e0d\u542b\u8fde\u5b57\u7b26");
        FXUtils.installFastTooltip(customField, "\u5e94\u4e3a 32 \u4f4d 16 \u8fdb\u5236\u5b57\u7b26\u4e32\uff0c\u4e0d\u542b\u8fde\u5b57\u7b26");
        HBox customRow = new HBox(10.0, customLabel, customField);
        customRow.getStyleClass().add("ocean-offline-custom-uuid");
        customRow.setAlignment(Pos.CENTER_LEFT);
        customRow.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(customField, Priority.ALWAYS);
        customRow.setVisible(false);
        customRow.setManaged(false);
        VBox.setMargin(customRow, new Insets(13.0, 0.0, 0.0, 0.0));
        custom.selectedProperty().addListener((observable, oldValue, selected) -> {
            customRow.setVisible(selected);
            customRow.setManaged(selected);
        });

        JFXButton back = new JFXButton("\u8fd4\u56de");
        back.getStyleClass().add("ocean-outline-button");
        back.setMinSize(68.0, 35.0);
        back.setPrefSize(68.0, 35.0);
        back.setMaxSize(68.0, 35.0);
        OceanAnimations.installButtonPress(back);
        back.setOnAction(event -> onBack.run());
        JFXButton create = new JFXButton("\u521b\u5efa");
        create.getStyleClass().addAll((String[])new String[]{"ocean-outline-button", "ocean-offline-create-button"});
        create.setMinSize(68.0, 35.0);
        create.setPrefSize(68.0, 35.0);
        create.setMaxSize(68.0, 35.0);
        OceanAnimations.installButtonPress(create);
        HBox actions = new HBox(12.0, back, create);
        actions.setAlignment(Pos.CENTER);
        actions.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(actions, new Insets(24.0, 0.0, 0.0, 0.0));
        form.getChildren().addAll(nameRow, uuidTitle, radios, customRow, actions);

        Runnable submit = () -> OceanShellPages.submitOfflineProfile(nameField, standard, legacy, custom, customField, onCreated);
        create.setOnAction(event -> submit.run());
        nameField.setOnAction(event -> submit.run());
        customField.setOnAction(event -> submit.run());

        VBox wrapper = new VBox(form);
        wrapper.getStyleClass().add("ocean-offline-profile-wrapper");
        wrapper.setAlignment(Pos.TOP_CENTER);
        wrapper.setFillWidth(true);
        return wrapper;
    }

    private static RadioButton offlineRadio(String text, ToggleGroup group) {
        RadioButton radio = new RadioButton(text);
        radio.setToggleGroup(group);
        radio.getStyleClass().add("ocean-offline-radio");
        radio.setFocusTraversable(false);
        return radio;
    }

    private static RadioButton radio(String text, ToggleGroup group) {
        RadioButton radio = new RadioButton(text);
        radio.setToggleGroup(group);
        radio.getStyleClass().add("ocean-offline-radio");
        radio.setFocusTraversable(false);
        return radio;
    }

    private static void submitOfflineProfile(TextField nameField, RadioButton standard, RadioButton legacy,
                                             RadioButton custom, TextField customField, Consumer<Account> onCreated) {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        Runnable create = () -> {
            UUID uuid;
            if (custom.isSelected()) {
                @Nullable UUID parsed = OceanShellPages.parseCompactUuid(customField.getText());
                if (parsed == null) {
                    Controllers.dialog("UUID \u4e0d\u7b26\u5408\u8981\u6c42\uff1a\u5e94\u4e3a 32 \u4f4d 16 \u8fdb\u5236\u5b57\u7b26\u4e32", "UUID \u9519\u8bef", org.jackhuang.hmcl.ui.construct.MessageDialogPane.MessageType.ERROR);
                    return;
                }
                uuid = parsed;
            } else if (legacy.isSelected()) {
                uuid = OceanShellPages.legacyOfflineUuid(name);
            } else {
                uuid = org.jackhuang.hmcl.auth.offline.OfflineAccountFactory.getUUIDFromUserName(name);
            }
            try {
                onCreated.accept(Accounts.FACTORY_OFFLINE.create(name, uuid));
            }
            catch (RuntimeException exception) {
                Controllers.dialog("\u65e0\u6cd5\u521b\u5efa\u79bb\u7ebf\u6863\u6848\uff1a" + exception.getMessage(), "\u521b\u5efa\u5931\u8d25", org.jackhuang.hmcl.ui.construct.MessageDialogPane.MessageType.ERROR);
            }
        };
        if (!name.matches("[A-Za-z0-9_]{3,16}")) {
            Controllers.confirm("\u4f60\u8f93\u5165\u7684\u73a9\u5bb6 ID \u4e0d\u7b26\u5408\u6807\u51c6\uff08\u0033 - \u0031\u0036 \u4f4d\uff0c\u53ea\u53ef\u4ee5\u5305\u542b\u82f1\u6587\u5b57\u6bcd\u3001\u6570\u5b57\u4e0e\u4e0b\u5212\u7ebf\uff09\u3002\n\u5f3a\u70c8\u5efa\u8bae\u4f7f\u7528\u89c4\u8303\u7684\u73a9\u5bb6 ID\uff0c\u5982\u679c\u4f60\u575a\u6301\u4ecd\u53ef\u521b\u5efa\u3002", "\u73a9\u5bb6 ID \u4e0d\u7b26\u5408\u89c4\u8303", create, null);
        } else {
            create.run();
        }
    }

    @Nullable
    private static UUID parseCompactUuid(@Nullable String value) {
        if (value == null) {
            return null;
        }
        String compact = value.replace("-", "").trim();
        if (!compact.matches("[0-9a-fA-F]{32}")) {
            return null;
        }
        String dashed = compact.substring(0, 8) + "-" + compact.substring(8, 12) + "-"
                + compact.substring(12, 16) + "-" + compact.substring(16, 20) + "-" + compact.substring(20);
        try {
            return UUID.fromString(dashed);
        }
        catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static UUID legacyOfflineUuid(String name) {
        long hash = 5381L;
        for (int index = 0; index < name.length(); ++index) {
            hash = (hash << 5) ^ hash ^ name.charAt(index);
        }
        hash ^= 0xA98F501BC684032FL;
        String lengthHex = String.format(java.util.Locale.ROOT, "%16s", Integer.toHexString(name.length())).replace(' ', '0');
        String hashHex = String.format(java.util.Locale.ROOT, "%16s", Long.toUnsignedString(hash, 16)).replace(' ', '0');
        String full = lengthHex + hashHex;
        String compact = full.substring(0, 12) + "3" + full.substring(13, 16) + "9" + full.substring(17, 32);
        return OceanShellPages.parseCompactUuid(compact);
    }

    private static void addOrSelectAccount(Account account) {
        int oldIndex = Accounts.getAccounts().indexOf(account);
        if (oldIndex < 0) {
            Accounts.getAccounts().add(account);
        } else {
            Accounts.getAccounts().set(oldIndex, account);
        }
        Accounts.setSelectedAccount(account);
    }

    private static JFXButton profileTypeOption(ProfileType type, SVG icon, String text, ObjectProperty<ProfileType> selected) {
        Label optionTitle = new Label(text);
        optionTitle.getStyleClass().add("ocean-profile-type-option-title");
        HBox optionContent = new HBox(12.0, icon.createIcon(22.0), optionTitle);
        optionContent.setAlignment(Pos.CENTER_LEFT);
        JFXButton option = new JFXButton();
        option.getStyleClass().add("ocean-profile-type-option");
        option.setGraphic(optionContent);
        option.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        option.setAlignment(Pos.CENTER_LEFT);
        option.setMaxWidth(Double.MAX_VALUE);
        option.setMinHeight(42.0);
        option.setPrefHeight(42.0);
        option.setOnAction(event -> selected.set(type));
        selected.addListener((observable, oldValue, newValue) -> {
            if (newValue == type) {
                if (!option.getStyleClass().contains("ocean-profile-type-option-selected")) {
                    option.getStyleClass().add("ocean-profile-type-option-selected");
                }
            } else {
                option.getStyleClass().remove("ocean-profile-type-option-selected");
            }
        });
        return option;
    }

    private static void openProfileType(ProfileType type) {
        switch (type.ordinal()) {
            case 0: {
                Controllers.dialog(new MicrosoftAccountLoginPane());
                break;
            }
            case 1: {
                Controllers.dialog(new CreateAccountPane(Accounts.FACTORY_AUTHLIB_INJECTOR));
                break;
            }
            case 2: {
                Controllers.dialog(new CreateAccountPane(Accounts.FACTORY_OFFLINE));
            }
        }
    }

    private static OceanShellPage createDownloadPage() {
        VBox left = OceanShellPages.sidebar();
        StackPane content = OceanShellPages.contentHost();
        DownloadPage nativePage = Controllers.getDownloadPage();
        PluginStorePage[] pluginStorePage = new PluginStorePage[1];
        OceanDataPackDownloadPage dataPackPage = new OceanDataPackDownloadPage();
        DownloadListPage resourcePackPage = HMCLLocalizedDownloadListPage.ofResourcePack(DownloadPage.FOR_RESOURCE_PACK, true);
        DownloadListPage shaderPackPage = HMCLLocalizedDownloadListPage.ofShaderPack(DownloadPage.FOR_SHADER, true);
        OceanShellPages.addSidebarItem(left, "Minecraft", SVG.PACKAGE2, () -> OceanShellPages.showNativeDownload(content, nativePage, NativeDownload.GAME), true);
        OceanShellPages.addCategory(left, "\u793e\u533a\u8d44\u6e90");
        OceanShellPages.addSidebarItem(left, "\u63d2\u4ef6\u5546\u5e97", SVG.EXTENSION, () -> {
            if (pluginStorePage[0] == null) {
                pluginStorePage[0] = new PluginStorePage();
                pluginStorePage[0].refresh();
            }
            OceanShellPages.setContent(content, pluginStorePage[0]);
        }, false);
        OceanShellPages.addSidebarItem(left, "\u6a21\u7ec4", SVG.EXTENSION, () -> OceanShellPages.showNativeDownload(content, nativePage, NativeDownload.MOD), false);
        OceanShellPages.addSidebarItem(left, "\u6574\u5408\u5305", SVG.PACKAGE, () -> OceanShellPages.showNativeDownload(content, nativePage, NativeDownload.MODPACK), false);
        OceanShellPages.addSidebarItem(left, "\u6570\u636e\u5305", SVG.SCRIPT, () -> OceanShellPages.showDownloadList(content, dataPackPage), false);
        OceanShellPages.addSidebarItem(left, "\u8d44\u6e90\u5305", SVG.LISTS, () -> OceanShellPages.showDownloadList(content, resourcePackPage), false);
        OceanShellPages.addSidebarItem(left, "\u5149\u5f71\u5305", SVG.LANDSCAPE, () -> OceanShellPages.showDownloadList(content, shaderPackPage), false);
        OceanShellPages.addSidebarItem(left, "\u4e16\u754c", SVG.PUBLIC, () -> OceanShellPages.showNativeDownload(content, nativePage, NativeDownload.WORLD), false);
        OceanShellPages.addSidebarItem(left, "\u6536\u85cf\u5939", SVG.KEEP, () -> OceanShellPages.setContent(content, OceanShellPages.messageCard("\u6536\u85cf\u5939", "\u8fd9\u91cc\u4f1a\u663e\u793a\u4f60\u5728\u8d44\u6e90\u9875\u9762\u6536\u85cf\u7684\u5185\u5bb9\u3002")), false);
        OceanShellPages.showNativeDownload(content, nativePage, NativeDownload.GAME);
        return new OceanShellPage(OceanSection.DOWNLOAD, (Node)left, (Node)content, STANDARD_SIDEBAR_WIDTH);
    }

    private static OceanShellPage createSettingsPage() {
        VBox left = OceanShellPages.sidebar();
        StackPane content = OceanShellPages.contentHost();
        Node launchPage = OceanShellPages.createLaunchSettingsPage();
        Node javaPage = OceanShellPages.createJavaSettingsPage();
        Node managementPage = OceanShellPages.createManagementPage();
        Node personalizationPage = OceanShellPages.createPersonalizationPage();
        Node languagePage = OceanShellPages.createLanguagePage();
        Node miscPage = OceanShellPages.createMiscPage();
        Node updatePage = OceanShellPages.createUpdatePage();
        Node pluginManagementPage = OceanShellPages.createPluginManagementPage();
        Node aboutPage = OceanShellPages.createAboutPage();
        Node feedbackPage = OceanShellPages.createFeedbackPage();
        OceanShellPages.addCategory(left, "\u6e38\u620f");
        OceanShellPages.addSidebarItem(left, "\u542f\u52a8", SVG.ROCKET_LAUNCH, () -> OceanShellPages.setContent(content, launchPage), false);
        OceanShellPages.addSidebarItem(left, "Java", SVG.LOCAL_CAFE, () -> OceanShellPages.setContent(content, javaPage), false);
        OceanShellPages.addSidebarItem(left, "\u7ba1\u7406", SVG.ARCHIVE, () -> OceanShellPages.setContent(content, managementPage), false);
        OceanShellPages.addCategory(left, "\u542f\u52a8\u5668");
        OceanShellPages.addSidebarItem(left, "\u4e2a\u6027\u5316", SVG.STYLE, () -> OceanShellPages.setContent(content, personalizationPage), true);
        OceanShellPages.addSidebarItem(left, "\u8bed\u8a00", SVG.PUBLIC, () -> OceanShellPages.setContent(content, languagePage), false);
        OceanShellPages.addSidebarItem(left, "\u6742\u9879", SVG.TUNE, () -> OceanShellPages.setContent(content, miscPage), false);
        OceanShellPages.addCategory(left, "\u63d2\u4ef6");
        OceanShellPages.addSidebarItem(left, "\u63d2\u4ef6\u7ba1\u7406", SVG.EXTENSION, () -> OceanShellPages.setContent(content, pluginManagementPage), false);
        OceanShellPages.addCategory(left, "\u5173\u4e8e");
        OceanShellPages.addSidebarItem(left, "\u8f6f\u4ef6\u4fe1\u606f", SVG.INFO, () -> OceanShellPages.setContent(content, aboutPage), false);
        OceanShellPages.addSidebarItem(left, "\u8f6f\u4ef6\u66f4\u65b0", SVG.REFRESH, () -> OceanShellPages.setContent(content, updatePage), false);
        OceanShellPages.addSidebarItem(left, "\u53cd\u9988", SVG.FEEDBACK, () -> OceanShellPages.setContent(content, feedbackPage), false);
        OceanShellPages.addSidebarItem(left, "\u67e5\u770b\u65e5\u5fd7", SVG.SCRIPT, () -> OceanShellPages.setContent(content, OceanShellPages.createLogPage()), false);
        if (Boolean.getBoolean("ocean.theme.openPluginManagement")) {
            OceanShellPages.setContent(content, pluginManagementPage);
        } else {
            // Keep the first visible settings page aligned with the selected
            // sidebar item.  Previously the personalization item was marked
            // active while the launch settings page was rendered underneath.
            OceanShellPages.setContent(content, personalizationPage);
        }
        return new OceanShellPage(OceanSection.SETTINGS, (Node)left, (Node)content, STANDARD_SIDEBAR_WIDTH);
    }

    private static Node createJavaSettingsPage() {
        GameSettings preset = SettingsManager.getDefaultGameSettingsPresetOrCreate();
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");

        ToggleGroup javaMode = new ToggleGroup();
        RadioButton automatic = OceanShellPages.javaModeRadio("自动选择", JavaVersionType.AUTO, javaMode);
        RadioButton version = OceanShellPages.javaModeRadio("指定版本", JavaVersionType.VERSION, javaMode);
        RadioButton detected = OceanShellPages.javaModeRadio("已检测 Java", JavaVersionType.DETECTED, javaMode);
        RadioButton custom = OceanShellPages.javaModeRadio("自定义路径", JavaVersionType.CUSTOM, javaMode);
        OceanShellPages.selectJavaMode(javaMode, preset.javaTypeProperty().getValue());
        javaMode.selectedToggleProperty().addListener((observable, oldValue, selected) -> {
            if (selected != null) {
                preset.javaTypeProperty().setValue((JavaVersionType) selected.getUserData());
            }
        });
        preset.javaTypeProperty().addListener((observable, oldValue, value) ->
                OceanShellPages.selectJavaMode(javaMode, value));

        TextField customPath = OceanShellPages.field();
        customPath.setPromptText("java.exe 的完整路径");
        customPath.textProperty().bindBidirectional(preset.customJavaPathProperty());
        customPath.disableProperty().bind(custom.selectedProperty().not());
        TextField requiredVersion = OceanShellPages.field();
        requiredVersion.setPromptText("例如 17");
        requiredVersion.textProperty().bindBidirectional(preset.customJavaVersionProperty());
        requiredVersion.disableProperty().bind(version.selectedProperty().not());
        ComboBox<JavaRuntime> detectedRuntime = new ComboBox<>();
        detectedRuntime.getStyleClass().add("ocean-shell-combo");
        detectedRuntime.setMaxWidth(Double.MAX_VALUE);
        detectedRuntime.setCellFactory(list -> OceanShellPages.javaRuntimeCell());
        detectedRuntime.setButtonCell(OceanShellPages.javaRuntimeCell());
        detectedRuntime.disableProperty().bind(detected.selectedProperty().not());
        boolean[] synchronizingDetectedRuntime = {false};
        detectedRuntime.valueProperty().addListener((observable, oldValue, value) -> {
            if (value != null && !synchronizingDetectedRuntime[0]) {
                preset.detectedJavaProperty().setValue(GameSettings.DetectedJava.of(value));
                preset.javaTypeProperty().setValue(JavaVersionType.DETECTED);
            }
        });
        preset.detectedJavaProperty().addListener((observable, oldValue, value) ->
                OceanShellPages.selectDetectedJava(detectedRuntime, value, synchronizingDetectedRuntime));
        JFXButton browse = OceanShellPages.outlineButton("选择 Java");
        browse.disableProperty().bind(custom.selectedProperty().not());
        browse.setOnAction(event -> OceanShellPages.chooseCustomJava(preset));
        GridPane customPathForm = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(customPathForm, 0, "目标版本", requiredVersion, null);
        OceanShellPages.addFormRow(customPathForm, 1, "已检测运行时", detectedRuntime, null);
        OceanShellPages.addFormRow(customPathForm, 2, "Java 可执行文件", customPath, browse);
        VBox selection = new VBox(12.0,
                OceanShellPages.twoColumnChecks(automatic, version, detected, custom), customPathForm);
        body.getChildren().add(OceanShellPages.card("Java 选择", selection));

        VBox runtimes = new VBox(8.0);
        Label runtimeHint = new Label();
        runtimeHint.getStyleClass().add("ocean-card-description");
        Runnable refreshRuntimeList = () -> {
            OceanShellPages.renderJavaRuntimes(runtimes, runtimeHint);
            OceanShellPages.populateDetectedJavaChoices(detectedRuntime, preset, synchronizingDetectedRuntime);
        };
        JavaManager.getAllJavaProperty().addListener((observable, oldValue, value) -> refreshRuntimeList.run());
        refreshRuntimeList.run();
        JFXButton scan = OceanShellPages.outlineButton("重新扫描");
        scan.setOnAction(event -> JavaManager.refresh());
        JFXButton openRuntimeFolder = OceanShellPages.outlineButton("打开运行时目录");
        openRuntimeFolder.setOnAction(event -> FXUtils.openFolder(Metadata.HMCL_USER_HOME.resolve("java")));
        HBox runtimeActions = new HBox(12.0, scan, openRuntimeFolder);
        runtimeActions.setAlignment(Pos.CENTER_LEFT);
        body.getChildren().add(OceanShellPages.card("已检测的 Java", new VBox(12.0, runtimeHint, runtimes, runtimeActions)));

        Label scopeHint = new Label("这里修改的是默认游戏预设。单个游戏实例的 Java 设置会在该实例的启动配置中覆盖默认值。");
        scopeHint.setWrapText(true);
        scopeHint.getStyleClass().add("ocean-card-description");
        body.getChildren().add(OceanShellPages.card("说明", scopeHint));
        return OceanShellPages.scroll(body);
    }

    private static ListCell<JavaRuntime> javaRuntimeCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(@Nullable JavaRuntime runtime, boolean empty) {
                super.updateItem(runtime, empty);
                setText(empty || runtime == null ? null : runtime.getVendor() + " " + runtime.getVersion());
            }
        };
    }

    private static void populateDetectedJavaChoices(ComboBox<JavaRuntime> choice, GameSettings preset,
                                                    boolean[] synchronizing) {
        @Nullable Collection<JavaRuntime> detected = JavaManager.getAllJavaProperty().getValue();
        List<JavaRuntime> sorted = detected == null ? List.of() : new ArrayList<>(detected);
        sorted.sort(null);
        synchronizing[0] = true;
        try {
            choice.getItems().setAll(sorted);
            OceanShellPages.selectDetectedJava(choice, preset.detectedJavaProperty().getValue(), synchronizing);
        } finally {
            synchronizing[0] = false;
        }
    }

    private static void selectDetectedJava(ComboBox<JavaRuntime> choice, @Nullable GameSettings.DetectedJava selected,
                                           boolean[] synchronizing) {
        synchronizing[0] = true;
        try {
            JavaRuntime matchingRuntime = null;
            if (selected != null && !selected.isEmpty()) {
                for (JavaRuntime runtime : choice.getItems()) {
                    if (selected.equals(GameSettings.DetectedJava.of(runtime))) {
                        matchingRuntime = runtime;
                        break;
                    }
                }
            }
            choice.getSelectionModel().select(matchingRuntime);
        } finally {
            synchronizing[0] = false;
        }
    }

    private static RadioButton javaModeRadio(String text, JavaVersionType type, ToggleGroup group) {
        RadioButton radio = OceanShellPages.radio(text, group);
        radio.setUserData(type);
        return radio;
    }

    private static void selectJavaMode(ToggleGroup group, @Nullable JavaVersionType type) {
        JavaVersionType selectedType = type == null ? JavaVersionType.AUTO : type;
        for (javafx.scene.control.Toggle toggle : group.getToggles()) {
            if (toggle.getUserData() == selectedType) {
                group.selectToggle(toggle);
                return;
            }
        }
    }

    private static void renderJavaRuntimes(VBox runtimes, Label hint) {
        runtimes.getChildren().clear();
        @Nullable Collection<JavaRuntime> detected = JavaManager.getAllJavaProperty().getValue();
        if (detected == null || detected.isEmpty()) {
            hint.setText("暂未发现可用 Java。可点击“重新扫描”或选择本机的 java.exe。");
            return;
        }
        List<JavaRuntime> sorted = new ArrayList<>(detected);
        sorted.sort(null);
        hint.setText("已发现 " + sorted.size() + " 个可用运行时。");
        for (JavaRuntime runtime : sorted) {
            Label entry = new Label(runtime.getVendor() + " " + runtime.getVersion() + "  |  " + runtime.getBinary());
            entry.setWrapText(true);
            entry.getStyleClass().add("ocean-card-description");
            runtimes.getChildren().add(entry);
        }
    }

    private static void chooseCustomJava(GameSettings preset) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("选择 Java 可执行文件");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Java 可执行文件", "java.exe", "javaw.exe", "*.exe"));
        @Nullable File selected = chooser.showOpenDialog(Controllers.getStage());
        if (selected == null) {
            return;
        }
        Path executable = selected.toPath().toAbsolutePath().normalize();
        Task<Void> task = JavaManager.getAddJavaTask(executable).whenComplete(Schedulers.javafx(), (runtime, exception) -> {
            if (exception == null) {
                preset.customJavaPathProperty().setValue(executable.toString());
                preset.javaTypeProperty().setValue(JavaVersionType.CUSTOM);
            }
        });
        Controllers.taskDialog(task, "正在导入 Java", TaskCancellationAction.NORMAL);
    }

    private static Node createPluginManagementPage() {
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");
        body.getStyleClass().add("ocean-plugin-management-body");

        PluginManager manager = PluginManager.getInstance();
        VBox plugins = new VBox();
        plugins.getStyleClass().add("ocean-plugin-list");
        Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> OceanShellPages.renderPlugins(manager, plugins, refresh[0]);
        manager.getPlugins().addListener((ListChangeListener<PluginContainer>) change -> refresh[0].run());
        refresh[0].run();
        body.getChildren().add(OceanShellPages.card("已安装插件", plugins));

        Label localStatus = new Label("已关闭远程插件仓库。插件仅从本地 .npl 包导入和管理。");
        localStatus.getStyleClass().add("ocean-plugin-section-hint");
        JFXButton reloadPlugins = OceanShellPages.outlineButton("刷新列表");
        reloadPlugins.getStyleClass().add("ocean-plugin-section-button");
        reloadPlugins.setMinWidth(90.0);
        reloadPlugins.setMinHeight(30.0);
        reloadPlugins.setPrefHeight(30.0);
        reloadPlugins.setMaxHeight(30.0);
        reloadPlugins.setOnAction(event -> refresh[0].run());
        GridPane localRow = new GridPane();
        localRow.getStyleClass().add("ocean-plugin-section-row");
        localRow.setPadding(new Insets(0.0, 10.0, 0.0, 10.0));
        ColumnConstraints localGrow = new ColumnConstraints();
        localGrow.setHgrow(Priority.ALWAYS);
        localRow.getColumnConstraints().addAll(localGrow, new ColumnConstraints());
        localRow.add(localStatus, 0, 0);
        localRow.add(reloadPlugins, 1, 0);
        body.getChildren().add(OceanShellPages.card("本地插件", localRow));

        Label installHint = new Label("选择本机上的 .npl 插件包进行导入。");
        installHint.setWrapText(true);
        installHint.getStyleClass().add("ocean-plugin-section-hint");
        JFXButton importPackage = OceanShellPages.outlineButton("导入插件包");
        importPackage.getStyleClass().add("ocean-plugin-section-button");
        importPackage.setMinWidth(90.0);
        importPackage.setMinHeight(30.0);
        importPackage.setPrefHeight(30.0);
        importPackage.setMaxHeight(30.0);
        importPackage.setOnAction(event -> OceanShellPages.choosePluginPackage(manager, refresh[0]));
        GridPane installRow = new GridPane();
        installRow.getStyleClass().add("ocean-plugin-section-row");
        installRow.setPadding(new Insets(0.0, 10.0, 0.0, 10.0));
        ColumnConstraints installGrow = new ColumnConstraints();
        installGrow.setHgrow(Priority.ALWAYS);
        installRow.getColumnConstraints().addAll(installGrow, new ColumnConstraints());
        installRow.setHgap(8.0);
        installRow.add(installHint, 0, 0);
        installRow.add(importPackage, 1, 0);
        body.getChildren().add(OceanShellPages.card("安装插件", installRow));
        return OceanShellPages.scroll(body);
    }

    private static void renderPlugins(PluginManager manager, VBox target, @Nullable Runnable refresh) {
        target.getChildren().clear();
        List<PluginManifest> plugins;
        try {
            plugins = new ArrayList<>(manager.getPublishedPluginManifests().values());
        } catch (IOException exception) {
            Label failure = new Label("无法读取已安装插件：" + exception.getMessage());
            failure.getStyleClass().add("ocean-plugin-section-hint");
            target.getChildren().add(failure);
            return;
        }
        plugins.sort((left, right) -> left.getName().compareToIgnoreCase(right.getName()));
        if (plugins.isEmpty()) {
            Label empty = new Label("暂无已安装插件。可从商店安装，或通过下方远程安装。");
            empty.getStyleClass().add("ocean-plugin-section-hint");
            target.getChildren().add(empty);
            return;
        }
        for (int index = 0; index < plugins.size(); ++index) {
            target.getChildren().add(OceanShellPages.pluginRow(manager, plugins.get(index), index + 1, refresh));
        }
    }

    private static Node pluginRow(PluginManager manager, PluginManifest plugin, int displayOrder, @Nullable Runnable refresh) {
        String pluginId = plugin.getId();
        String name = Objects.requireNonNullElse(plugin.getName(), pluginId);
        String description = Objects.requireNonNullElse(plugin.getDescription(), "无说明");
        PluginRuntimeStatus runtimeStatus = manager.getPluginRuntimeStatus(pluginId);
        boolean enabled = manager.isPluginEnabled(pluginId);
        boolean pendingUninstall = manager.isMarkedForUninstall(pluginId);

        Label title = new Label(name + "  v" + plugin.getVersion());
        title.getStyleClass().add("ocean-plugin-row-title");
        String source = Files.exists(manager.getPluginsDirectory().resolve(pluginId + ".npl"))
                ? manager.getPluginsDirectory().resolve(pluginId + ".npl").toString()
                : "本地插件目录";
        Label metadata = new Label("来源: " + source + "  |  状态: "
                + OceanShellPages.pluginRuntimeStatusText(runtimeStatus) + "  |  加载顺序: " + displayOrder);
        metadata.getStyleClass().add("ocean-plugin-row-meta");
        VBox information = new VBox(2.0, title, metadata);
        information.setMinWidth(0.0);
        StackPane icon = new StackPane();
        icon.getStyleClass().add("ocean-plugin-row-icon");
        icon.setMinSize(42.0, 42.0);
        icon.setPrefSize(42.0, 42.0);
        icon.setMaxSize(42.0, 42.0);
        @Nullable Image pluginIcon = OceanShellPages.loadPluginIcon(manager, plugin);
        if (pluginIcon == null) {
            icon.getChildren().add(SVG.EXTENSION.createIcon(20.0));
        } else {
            ImageView iconView = new ImageView(pluginIcon);
            iconView.setFitWidth(42.0);
            iconView.setFitHeight(42.0);
            iconView.setPreserveRatio(true);
            iconView.setSmooth(true);
            iconView.setMouseTransparent(true);
            icon.getStyleClass().add("ocean-plugin-row-image");
            icon.getChildren().add(iconView);
        }
        HBox details = new HBox(8.0, icon, information);
        details.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(information, Priority.ALWAYS);
        Tooltip.install(details, new Tooltip(description));

        JFXButton moveUp = OceanShellPages.pluginActionButton("上移");
        JFXButton moveDown = OceanShellPages.pluginActionButton("下移");
        moveUp.setDisable(true);
        moveDown.setDisable(true);
        Tooltip orderTooltip = new Tooltip("HMCL CE 会根据插件依赖关系自动安排加载顺序。");
        Tooltip.install(moveUp, orderTooltip);
        Tooltip.install(moveDown, new Tooltip("HMCL CE 会根据插件依赖关系自动安排加载顺序。"));

        JFXButton toggle = OceanShellPages.pluginActionButton(enabled ? "禁用" : "启用");
        toggle.setDisable(pendingUninstall);
        toggle.setOnAction(event -> {
            if (enabled) {
                manager.disablePlugin(pluginId);
            } else {
                manager.enablePlugin(pluginId);
            }
            if (refresh != null) {
                refresh.run();
            }
        });

        JFXButton uninstall = OceanShellPages.pluginActionButton("卸载");
        uninstall.getStyleClass().add("ocean-plugin-remove-button");
        uninstall.setDisable(pendingUninstall);
        uninstall.setOnAction(event -> OceanShellPages.confirmPluginUninstall(manager, plugin, refresh));
        HBox actions = new HBox(4.0, moveUp, moveDown, toggle, uninstall);
        actions.getStyleClass().add("ocean-plugin-row-actions");
        actions.setAlignment(Pos.CENTER_RIGHT);

        GridPane row = new GridPane();
        row.getStyleClass().add("ocean-plugin-row");
        ColumnConstraints informationColumn = new ColumnConstraints();
        informationColumn.setHgrow(Priority.ALWAYS);
        ColumnConstraints actionsColumn = new ColumnConstraints();
        row.getColumnConstraints().addAll(informationColumn, actionsColumn);
        GridPane.setHgrow(details, Priority.ALWAYS);
        row.add(details, 0, 0);
        row.add(actions, 1, 0);
        return row;
    }

    /// Reads an optional icon from the exact installed local package without relying on a plugin store.
    ///
    /// This compatibility reader keeps the Ocean plugin page useful with current release builds while the native
    /// plugin-management page gains the same manifest field in the next core build.
    private static @Nullable Image loadPluginIcon(PluginManager manager, PluginManifest plugin) {
        Path packageFile = manager.getPluginsDirectory().resolve(plugin.getId() + ".npl");
        if (!Files.isRegularFile(packageFile) || !Files.isReadable(packageFile)) {
            return null;
        }
        try (ZipFile archive = new ZipFile(packageFile.toFile())) {
            @Nullable ZipEntry manifestEntry = archive.getEntry("plugin.json");
            if (manifestEntry == null || manifestEntry.isDirectory()) {
                return null;
            }
            String iconPath;
            try (InputStream stream = archive.getInputStream(manifestEntry);
                 InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonElement root = JsonParser.parseReader(reader);
                if (!root.isJsonObject()) {
                    return null;
                }
                JsonObject manifest = root.getAsJsonObject();
                JsonElement packageId = manifest.get("id");
                JsonElement icon = manifest.get("icon");
                if (packageId == null
                        || !packageId.isJsonPrimitive()
                        || !plugin.getId().equals(packageId.getAsString())
                        || icon == null
                        || !icon.isJsonPrimitive()
                        || !icon.getAsJsonPrimitive().isString()) {
                    return null;
                }
                iconPath = icon.getAsString();
            }
            if (!OceanShellPages.isSafePluginIconPath(iconPath)) {
                return null;
            }
            @Nullable ZipEntry iconEntry = archive.getEntry(iconPath);
            if (iconEntry == null || iconEntry.isDirectory() || iconEntry.getSize() > MAX_PLUGIN_ICON_BYTES) {
                return null;
            }
            byte[] iconBytes;
            try (InputStream stream = archive.getInputStream(iconEntry)) {
                iconBytes = stream.readNBytes(MAX_PLUGIN_ICON_BYTES + 1);
            }
            if (iconBytes.length > MAX_PLUGIN_ICON_BYTES) {
                return null;
            }
            return FXUtils.loadImage(new ByteArrayInputStream(iconBytes), iconPath, 42, 42, true, true);
        } catch (Exception ignored) {
            return null;
        }
    }

    /// Accepts exactly one non-empty relative archive entry path for a plugin icon.
    private static boolean isSafePluginIconPath(String path) {
        if (path.isBlank() || path.startsWith("/") || path.contains("\\") || path.contains(":")) {
            return false;
        }
        for (String part : path.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) {
                return false;
            }
        }
        return true;
    }

    private static String pluginRuntimeStatusText(PluginRuntimeStatus status) {
        return switch (status) {
            case INSTALLED_DISABLED -> "已禁用";
            case BLOCKED_LEGACY -> "旧版插件";
            case BLOCKED_REVOKED -> "官方认证已吊销";
            case BLOCKED_PERMISSION -> "需要授权";
            case WAITING_FOR_RESTART -> "等待重启";
            case BLOCKED_AGENT -> "加载受阻";
            case ENABLED -> "已启用";
            case LOAD_FAILED -> "加载失败";
            case PENDING_UNINSTALL -> "等待卸载";
        };
    }

    private static void choosePluginPackage(PluginManager manager, Runnable refresh) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("导入插件包");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("HMCL CE 插件包", "*.npl"));
        File selected = chooser.showOpenDialog(Controllers.getStage());
        if (selected == null) {
            return;
        }
        Task.supplyAsync(() -> {
            try {
                return manager.inspectLocalPluginPackage(selected.toPath());
            } catch (IOException exception) {
                throw new RuntimeException(exception);
            }
        }).whenComplete(Schedulers.javafx(), (inspection, exception) -> {
            if (exception != null || inspection == null) {
                Controllers.dialog("无法读取插件包：" + OceanShellPages.failureMessage(exception), "导入插件包");
                return;
            }
            OceanShellPages.confirmPluginImport(manager, inspection, refresh);
        }).start();
    }

    private static void confirmPluginImport(PluginManager manager, org.jackhuang.hmcl.plugin.LocalPluginInspection inspection,
                                            Runnable refresh) {
        PluginManifest manifest = inspection.getManifest();
        String permissionText = manifest.getPermissions().isEmpty()
                ? "未请求额外权限"
                : "请求权限：" + manifest.getPermissions();
        String replacement = inspection.getOldManifest() == null ? "" : "\n\n这会替换已安装的同名插件。";
        Controllers.confirm("名称: " + manifest.getName() + "\n版本: v" + manifest.getVersion()
                        + "\n" + permissionText + replacement,
                "确认导入插件", () -> OceanShellPages.importPluginPackage(manager, inspection, refresh), null);
    }

    private static void importPluginPackage(PluginManager manager, org.jackhuang.hmcl.plugin.LocalPluginInspection inspection,
                                            Runnable refresh) {
        Set<org.jackhuang.hmcl.plugin.PluginPermission> grantedPermissions = Set.copyOf(inspection.getManifest().getPermissions());
        Task.runAsync(() -> {
            try {
                manager.prepareLocalPluginInstallation(inspection, grantedPermissions);
            } catch (IOException exception) {
                throw new RuntimeException(exception);
            }
        }).whenComplete(Schedulers.javafx(), (result, exception) -> {
            if (exception != null) {
                Controllers.dialog("导入失败：" + OceanShellPages.failureMessage(exception), "导入插件包");
                return;
            }
            refresh.run();
            Controllers.dialog("插件已导入，将在下次启动时加载。", "导入插件包");
        }).start();
    }

    private static void confirmPluginUninstall(PluginManager manager, PluginManifest plugin, @Nullable Runnable refresh) {
        String pluginId = plugin.getId();
        boolean requiresRestart = manager.requiresRestartForUninstall(pluginId);
        String message = requiresRestart
                ? "插件“" + plugin.getName() + "”会在下次启动前移除。"
                : "确定要卸载插件“" + plugin.getName() + "”吗？";
        Controllers.confirm(message, "卸载插件", () -> OceanShellPages.uninstallPlugin(manager, pluginId, requiresRestart, refresh), null);
    }

    private static void uninstallPlugin(PluginManager manager, String pluginId, boolean requiresRestart,
                                        @Nullable Runnable refresh) {
        if (requiresRestart) {
            manager.markForUninstall(pluginId);
            if (refresh != null) {
                refresh.run();
            }
            return;
        }
        Task.runAsync(() -> {
            try {
                manager.uninstallPlugin(pluginId);
            } catch (IOException exception) {
                throw new RuntimeException(exception);
            }
        }).whenComplete(Schedulers.javafx(), (result, exception) -> {
            if (exception != null) {
                Controllers.dialog("卸载失败：" + OceanShellPages.failureMessage(exception), "卸载插件");
                return;
            }
            if (refresh != null) {
                refresh.run();
            }
        }).start();
    }

    /// Creates the software information page and its project attribution sections.
    private static Node createAboutPage() {
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");

        VBox about = new VBox();
        about.getStyleClass().add("ocean-about-list");
        about.getChildren().addAll(
                OceanShellPages.aboutRow(SVG.PERSON, "HMCL CE 开发团队",
                        "维护 HMCL CE 的独立发布、插件系统与社区功能。",
                        "项目主页", HMCL_CE_REPOSITORY_URL),
                OceanShellPages.aboutRow(SVG.PUBLIC, "HMCL 上游贡献者",
                        "自 2015 年以来为 HMCL 提供基础代码、设计与长期维护。",
                        "上游项目", HMCL_UPSTREAM_URL),
                OceanShellPages.aboutRow(SVG.STYLE, "Ocean Theme",
                        "当前版本 " + OceanThemeServiceImpl.getInstance().getVersion()
                                + " · 为 HMCL CE 实现 Ocean 视觉与交互。",
                        "查看文档", Metadata.DOCS_URL),
                OceanShellPages.aboutRow(SVG.ROCKET_LAUNCH, Metadata.FULL_NAME,
                        "当前版本 " + Metadata.VERSION + " · " + Metadata.BUILD_CHANNEL,
                        "查看源代码", HMCL_CE_REPOSITORY_URL));
        body.getChildren().add(OceanShellPages.card("关于", about));

        VBox thanks = new VBox();
        thanks.getStyleClass().add("ocean-about-list");
        thanks.getChildren().addAll(
                OceanShellPages.aboutRow(SVG.PUBLIC, "HMCL 社区",
                        "感谢所有长期参与代码、翻译、测试与问题反馈的贡献者。", null, null),
                OceanShellPages.aboutRow(SVG.EXTENSION, "HMCL CE 插件开发者",
                        "感谢围绕 CE 插件 SDK、插件商店和 Companion 生态持续扩展功能的开发者。", null, null),
                OceanShellPages.aboutRow(SVG.STYLE, "PCL / PCL2-Nex",
                        "Ocean Theme 的部分交互、视觉与资源基于 PCL 与 PCL2-Nex 改编，并经授权用于本项目。",
                        "查看上游", PCL_NEX_REPOSITORY_URL),
                OceanShellPages.aboutRow(SVG.FEEDBACK, "Ocean Theme 测试者",
                        "感谢每一位帮助检查主题配色、页面布局与交互细节的测试者。", null, null));
        body.getChildren().add(OceanShellPages.card("特别鸣谢", thanks));

        Label contributorIntro = new Label("HMCL CE 保留 HMCL 上游的贡献历史，并记录 CE 独立开发者的后续工作。");
        contributorIntro.setWrapText(true);
        contributorIntro.getStyleClass().add("ocean-card-description");
        FlowPane contributors = new FlowPane(8.0, 8.0);
        contributors.getStyleClass().add("ocean-contributor-list");
        contributors.getChildren().addAll(
                OceanShellPages.contributor("AnxunBCX", "avatars/anxunbcx.png", "https://github.com/AnxunBCX"),
                OceanShellPages.contributor("XueL1ng", "avatars/xuel1ng.png", "https://github.com/XueL1ng"),
                OceanShellPages.contributor("huanghongxun", "avatars/huanghongxun.png",
                        "https://space.bilibili.com/1445341"),
                OceanShellPages.contributor("Glavo", "avatars/glavo.png", "https://github.com/Glavo"),
                OceanShellPages.contributor("Zkitefly", "avatars/zkitefly.png", "https://github.com/zkitefly"));
        JFXButton moreContributors = OceanShellPages.outlineButton("查看更多");
        moreContributors.setGraphic(SVG.OPEN_IN_NEW.createIcon(16.0));
        moreContributors.setOnAction(event -> FXUtils.openLink(HMCL_CE_REPOSITORY_URL + "/graphs/contributors"));
        VBox contributorBody = new VBox(12.0, contributorIntro, contributors, moreContributors);
        contributorBody.getStyleClass().add("ocean-contributor-body");
        body.getChildren().add(OceanShellPages.card("贡献者们", contributorBody));

        Label privacy = new Label("隐私说明");
        privacy.getStyleClass().add("ocean-about-legal-heading");
        Label privacyText = new Label("Ocean Theme 仅在本地调整 HMCL CE 的界面与交互，不会额外上传个人信息。");
        privacyText.setWrapText(true);
        privacyText.getStyleClass().add("ocean-card-description");
        Label copyright = new Label("其他信息");
        copyright.getStyleClass().add("ocean-about-legal-heading");
        Label copyrightText = new Label("Copyright © 2026 Ocean Theme contributors.\n"
                + "部分代码与资源包含经授权的 PCL / PCL2-Nex 改编内容，相关权利归各自权利人所有；"
                + "详见项目 NOTICE。\n"
                + "非 MINECRAFT 官方产品。未经 MOJANG 或 MICROSOFT 批准，也不与其关联。");
        copyrightText.setWrapText(true);
        copyrightText.getStyleClass().add("ocean-card-description");
        body.getChildren().add(OceanShellPages.card("版权声明与法律信息",
                new VBox(7.0, privacy, privacyText, copyright, copyrightText)));
        return OceanShellPages.scroll(body);
    }

    private static HBox aboutRow(SVG icon, String title, String description,
                                 @Nullable String actionText, @Nullable String actionUrl) {
        StackPane iconHolder = new StackPane(icon.createIcon(20.0));
        iconHolder.getStyleClass().add("ocean-about-icon");
        iconHolder.setMinSize(34.0, 34.0);
        iconHolder.setPrefSize(34.0, 34.0);
        iconHolder.setMaxSize(34.0, 34.0);

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("ocean-about-row-title");
        Label descriptionLabel = new Label(description);
        descriptionLabel.setWrapText(true);
        descriptionLabel.getStyleClass().add("ocean-about-row-description");
        VBox text = new VBox(2.0, titleLabel, descriptionLabel);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox row = new HBox(10.0, iconHolder, text);
        row.getStyleClass().add("ocean-about-row");
        row.setAlignment(Pos.CENTER_LEFT);
        if (actionText != null && actionUrl != null) {
            JFXButton action = OceanShellPages.outlineButton(actionText);
            action.getStyleClass().add("ocean-about-row-action");
            action.setOnAction(event -> FXUtils.openLink(actionUrl));
            row.getChildren().add(action);
        }
        return row;
    }

    private static VBox contributor(String name, String avatarResource, String profileUrl) {
        Image image = new Image(Objects.requireNonNull(
                OceanShellPages.class.getResource(avatarResource), "Missing bundled contributor avatar: " + avatarResource)
                .toExternalForm(), 36.0, 36.0, true, true);
        ImageView avatar = new ImageView(image);
        avatar.setFitWidth(36.0);
        avatar.setFitHeight(36.0);
        avatar.setPreserveRatio(true);
        avatar.setSmooth(true);
        avatar.setClip(new Circle(18.0, 18.0, 18.0));
        avatar.getStyleClass().add("ocean-contributor-avatar");

        Label label = new Label(name);
        label.setMaxWidth(86.0);
        label.getStyleClass().add("ocean-contributor-name");
        Tooltip.install(label, new Tooltip(name));

        VBox contributor = new VBox(7.0, avatar, label);
        contributor.getStyleClass().add("ocean-contributor");
        contributor.setAlignment(Pos.TOP_CENTER);
        contributor.setMinWidth(82.0);
        contributor.setPrefWidth(82.0);
        contributor.setMaxWidth(82.0);
        contributor.setOnMouseClicked(event -> FXUtils.openLink(profileUrl));
        contributor.setCursor(javafx.scene.Cursor.HAND);
        return contributor;
    }

    private static Node createFeedbackPage() {
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");

        TextField title = OceanShellPages.field();
        title.setPromptText("反馈主题");
        TextField detail = OceanShellPages.field();
        detail.setPromptText("问题描述、复现步骤或建议");
        JFXButton createIssue = OceanShellPages.outlineButton("复制反馈内容");
        createIssue.disableProperty().bind(Bindings.isEmpty(title.textProperty()));
        createIssue.setOnAction(event -> OceanShellPages.openFeedbackIssue(title.getText(), detail.getText()));
        GridPane form = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(form, 0, "主题", title, null);
        OceanShellPages.addFormRow(form, 1, "内容", detail, null);
        body.getChildren().add(OceanShellPages.card("提交反馈", new VBox(12.0, form, createIssue)));

        JFXButton copyEnvironment = OceanShellPages.outlineButton("复制运行环境");
        copyEnvironment.setOnAction(event -> FXUtils.copyText(OceanShellPages.feedbackEnvironment()));
        JFXButton openLogs = OceanShellPages.outlineButton("打开日志文件夹");
        openLogs.setOnAction(event -> FXUtils.openFolder(Metadata.HMCL_USER_HOME.resolve("logs")));
        HBox actions = new HBox(12.0, copyEnvironment, openLogs);
        actions.setAlignment(Pos.CENTER_LEFT);
        Label diagnostics = new Label("提交启动、下载或插件问题时，可附上运行环境和最新日志，方便定位。 ");
        diagnostics.setWrapText(true);
        diagnostics.getStyleClass().add("ocean-card-description");
        body.getChildren().add(OceanShellPages.card("诊断信息", new VBox(12.0, diagnostics, actions)));
        return OceanShellPages.scroll(body);
    }

    private static void openFeedbackIssue(String title, String detail) {
        String body = (detail == null ? "" : detail.trim()) + "\n\n---\n" + OceanShellPages.feedbackEnvironment();
        FXUtils.copyText("主题：" + (title == null ? "" : title.trim()) + "\n\n" + body);
    }

    private static String feedbackEnvironment() {
        return "Launcher: " + Metadata.FULL_NAME + " " + Metadata.VERSION
                + "\nChannel: " + Metadata.BUILD_CHANNEL
                + "\nOcean Theme: " + OceanThemeServiceImpl.getInstance().getVersion()
                + "\nJava: " + System.getProperty("java.version")
                + "\nOS: " + System.getProperty("os.name") + " " + System.getProperty("os.version");
    }

    static List<String> launchSettingsFieldLabels() {
        return List.of("默认实例隔离", "游戏窗口标题", "自定义信息", "启动器可见性",
                "进程优先级", "窗口大小", "正版验证方式", "IP 协议偏好");
    }

    static String defaultMicrosoftAuthenticationMethod() {
        return "浏览器授权登录";
    }

    private static Node createLaunchSettingsPage() {
        GameSettings.Preset preset = SettingsManager.getDefaultGameSettingsPresetOrCreate();
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");
        List<String> labels = OceanShellPages.launchSettingsFieldLabels();

        ComboBox<String> isolation = OceanShellPages.isolationCombo(preset);
        ComboBox<String> gameTitle = OceanShellPages.combo("");
        gameTitle.setEditable(true);
        gameTitle.getItems().setAll("{name} | 玩家：{user} | 使用 {login} 登录");
        gameTitle.getEditor().setPromptText("默认");
        gameTitle.getEditor().setText(System.getProperty("ocean.theme.gameWindowTitle", ""));
        gameTitle.getEditor().textProperty().addListener((observable, oldValue, value) ->
                System.setProperty("ocean.theme.gameWindowTitle", Objects.requireNonNullElse(value, "")));

        TextField customInfo = OceanShellPages.field();
        customInfo.setText(System.getProperty("ocean.theme.launchInfo", "Ocean Theme"));
        customInfo.textProperty().addListener((observable, oldValue, value) ->
                System.setProperty("ocean.theme.launchInfo", Objects.requireNonNullElse(value, "")));

        ComboBox<String> visibility = OceanShellPages.launcherVisibilityCombo(preset);
        ComboBox<String> priority = OceanShellPages.processPriorityCombo(preset);
        Node windowSize = OceanShellPages.launchWindowSizeControl(preset);
        ComboBox<String> authentication = OceanShellPages.combo(OceanShellPages.defaultMicrosoftAuthenticationMethod());
        authentication.getItems().setAll(OceanShellPages.defaultMicrosoftAuthenticationMethod());
        authentication.setDisable(true);
        ComboBox<String> ipPreference = OceanShellPages.ipPreferenceCombo(preset);

        GridPane launch = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(launch, 0, labels.get(0), isolation, null);
        OceanShellPages.addFormRow(launch, 1, labels.get(1), gameTitle, null);
        OceanShellPages.addFormRow(launch, 2, labels.get(2), customInfo, null);
        OceanShellPages.addFormRow(launch, 3, labels.get(3), visibility, null);
        OceanShellPages.addFormRow(launch, 4, labels.get(4), priority, null);
        OceanShellPages.addFormRow(launch, 5, labels.get(5), windowSize, null);
        OceanShellPages.addFormRow(launch, 6, labels.get(6), authentication, null);
        OceanShellPages.addFormRow(launch, 7, labels.get(7), ipPreference, null);
        body.getChildren().add(OceanShellPages.card("启动选项", launch));

        long totalBytes = Math.max(SystemInfo.getTotalMemorySize(), 2L * 1024 * 1024 * 1024);
        long usedBytes = Math.max(0L, Math.min(SystemInfo.getUsedMemorySize(), totalBytes));
        int totalMiB = (int) Math.min(Integer.MAX_VALUE, totalBytes / 1024 / 1024);
        int initialMemory = OceanShellPages.memoryValue(preset.maxMemoryProperty().getValue());
        int sliderMaximum = Math.max(initialMemory, Math.min(32768, Math.max(2048, totalMiB)));
        Slider memory = new Slider(512.0, sliderMaximum, initialMemory);
        memory.getStyleClass().add("ocean-launch-memory-slider");
        memory.setMaxWidth(Double.MAX_VALUE);
        memory.setBlockIncrement(256.0);
        memory.setMajorTickUnit(2048.0);
        memory.setMinorTickCount(3);
        memory.setSnapToTicks(true);

        ToggleGroup memoryMode = new ToggleGroup();
        RadioButton automaticMemory = OceanShellPages.radio("自动配置", memoryMode);
        RadioButton customMemory = OceanShellPages.radio("自定义", memoryMode);
        automaticMemory.setSelected(Boolean.TRUE.equals(preset.autoMemoryProperty().getValue()));
        customMemory.setSelected(!automaticMemory.isSelected());
        memory.disableProperty().bind(automaticMemory.selectedProperty());
        memoryMode.selectedToggleProperty().addListener((observable, oldValue, selected) ->
                preset.autoMemoryProperty().setValue(selected == automaticMemory));
        preset.autoMemoryProperty().addListener((observable, oldValue, value) -> {
            if (Boolean.TRUE.equals(value)) {
                memoryMode.selectToggle(automaticMemory);
            } else {
                memoryMode.selectToggle(customMemory);
            }
        });

        GridPane memoryChoices = new GridPane();
        memoryChoices.getStyleClass().add("ocean-memory-choice-grid");
        memoryChoices.setHgap(18.0);
        memoryChoices.setVgap(9.0);
        ColumnConstraints memoryLabels = new ColumnConstraints(112.0);
        ColumnConstraints memorySlider = new ColumnConstraints();
        memorySlider.setHgrow(Priority.ALWAYS);
        memoryChoices.getColumnConstraints().addAll(memoryLabels, memorySlider);
        memoryChoices.add(automaticMemory, 0, 0);
        memoryChoices.add(customMemory, 0, 1);
        memoryChoices.add(memory, 1, 1);

        Label usedCaption = new Label("已使用内存 / 已安装内存");
        Label gameCaption = new Label("游戏分配");
        usedCaption.getStyleClass().add("ocean-memory-caption");
        gameCaption.getStyleClass().add("ocean-memory-caption");
        Region captionSpacer = new Region();
        HBox.setHgrow(captionSpacer, Priority.ALWAYS);
        HBox memoryCaptions = new HBox(usedCaption, captionSpacer, gameCaption);

        GridPane memoryBar = new GridPane();
        memoryBar.getStyleClass().add("ocean-memory-bar");
        ColumnConstraints usedColumn = new ColumnConstraints();
        ColumnConstraints gameColumn = new ColumnConstraints();
        ColumnConstraints freeColumn = new ColumnConstraints();
        memoryBar.getColumnConstraints().addAll(usedColumn, gameColumn, freeColumn);
        Region usedSegment = new Region();
        usedSegment.getStyleClass().add("ocean-memory-used");
        Region gameSegment = new Region();
        gameSegment.getStyleClass().add("ocean-memory-game");
        Region freeSegment = new Region();
        freeSegment.getStyleClass().add("ocean-memory-free");
        memoryBar.add(usedSegment, 0, 0);
        memoryBar.add(gameSegment, 1, 0);
        memoryBar.add(freeSegment, 2, 0);

        Label physicalMemory = new Label(OceanShellPages.formatGiB(usedBytes) + " / " + OceanShellPages.formatGiB(totalBytes));
        physicalMemory.getStyleClass().add("ocean-memory-value");
        Label allocatedMemory = new Label();
        allocatedMemory.getStyleClass().add("ocean-memory-value");
        Region valueSpacer = new Region();
        HBox.setHgrow(valueSpacer, Priority.ALWAYS);
        HBox memoryValues = new HBox(physicalMemory, valueSpacer, allocatedMemory);

        boolean[] syncingMemory = {false};
        Runnable updateMemoryDisplay = () -> {
            int selected = (int) Math.round(memory.getValue() / 256.0) * 256;
            double usedPercent = Math.min(100.0, usedBytes * 100.0 / totalBytes);
            double gamePercent = Math.min(100.0 - usedPercent,
                    selected * 1024.0 * 1024.0 * 100.0 / totalBytes);
            usedColumn.setPercentWidth(usedPercent);
            gameColumn.setPercentWidth(gamePercent);
            freeColumn.setPercentWidth(Math.max(0.0, 100.0 - usedPercent - gamePercent));
            allocatedMemory.setText(OceanShellPages.formatGiB(selected * 1024L * 1024L));
        };
        memory.valueProperty().addListener((observable, oldValue, value) -> {
            int selected = (int) Math.round(value.doubleValue() / 256.0) * 256;
            if (!syncingMemory[0]) {
                preset.maxMemoryProperty().setValue(selected);
            }
            updateMemoryDisplay.run();
        });
        preset.maxMemoryProperty().addListener((observable, oldValue, value) -> {
            syncingMemory[0] = true;
            try {
                memory.setValue(OceanShellPages.memoryValue(value));
            } finally {
                syncingMemory[0] = false;
            }
            updateMemoryDisplay.run();
        });
        updateMemoryDisplay.run();
        VBox memoryDisplay = new VBox(4.0, memoryCaptions, memoryBar, memoryValues);
        memoryDisplay.getStyleClass().add("ocean-memory-display");
        body.getChildren().add(OceanShellPages.card("游戏内存",
                new VBox(12.0, memoryChoices, memoryDisplay)));

        TextField jvmOptions = OceanShellPages.field();
        jvmOptions.setPromptText("JVM 参数");
        jvmOptions.textProperty().bindBidirectional(preset.jvmOptionsProperty());
        TextField gameArguments = OceanShellPages.field();
        gameArguments.setPromptText("游戏参数");
        gameArguments.textProperty().bindBidirectional(preset.gameArgumentsProperty());
        TextField preLaunch = OceanShellPages.field();
        preLaunch.setPromptText("启动前命令");
        preLaunch.textProperty().bindBidirectional(preset.preLaunchCommandProperty());
        GridPane advanced = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(advanced, 0, "JVM 参数", jvmOptions, null);
        OceanShellPages.addFormRow(advanced, 1, "游戏参数", gameArguments, null);
        OceanShellPages.addFormRow(advanced, 2, "启动前命令", preLaunch, null);
        CheckBox showLogs = OceanShellPages.check("启动游戏时显示日志", preset.showLogsProperty().getValue());
        showLogs.selectedProperty().bindBidirectional(preset.showLogsProperty());
        CheckBox skipJvmCheck = OceanShellPages.check("跳过 JVM 可用性检查", preset.notCheckJVMProperty().getValue());
        skipJvmCheck.selectedProperty().bindBidirectional(preset.notCheckJVMProperty());
        CheckBox skipGameCheck = OceanShellPages.check("跳过游戏完整性检查", preset.notCheckGameProperty().getValue());
        skipGameCheck.selectedProperty().bindBidirectional(preset.notCheckGameProperty());
        body.getChildren().add(OceanShellPages.card("高级启动选项", new VBox(12.0, advanced,
                OceanShellPages.twoColumnChecks(showLogs, skipJvmCheck, skipGameCheck))));
        return OceanShellPages.scroll(body);
    }

    private static ComboBox<String> isolationCombo(GameSettings.Preset preset) {
        ComboBox<String> combo = OceanShellPages.combo(OceanShellPages.isolationLabel(preset.defaultIsolationTypeProperty().getValue()));
        combo.getItems().setAll("关闭实例隔离", "仅隔离装有模组的实例", "隔离所有实例");
        combo.setOnAction(event -> preset.defaultIsolationTypeProperty().setValue(OceanShellPages.isolationValue(combo.getValue())));
        preset.defaultIsolationTypeProperty().addListener((observable, oldValue, value) ->
                combo.getSelectionModel().select(OceanShellPages.isolationLabel(value)));
        return combo;
    }

    private static String isolationLabel(@Nullable DefaultIsolationType type) {
        return switch (type == null ? DefaultIsolationType.MODDED : type) {
            case NEVER -> "关闭实例隔离";
            case MODDED -> "仅隔离装有模组的实例";
            case ALWAYS -> "隔离所有实例";
        };
    }

    private static DefaultIsolationType isolationValue(@Nullable String label) {
        if ("关闭实例隔离".equals(label)) {
            return DefaultIsolationType.NEVER;
        }
        if ("隔离所有实例".equals(label)) {
            return DefaultIsolationType.ALWAYS;
        }
        return DefaultIsolationType.MODDED;
    }

    private static ComboBox<String> processPriorityCombo(GameSettings settings) {
        ComboBox<String> combo = OceanShellPages.combo(OceanShellPages.processPriorityLabel(settings.processPriorityProperty().getValue()));
        combo.getItems().setAll("极高", "高", "中（平衡）", "低", "最低");
        combo.setOnAction(event -> settings.processPriorityProperty().setValue(OceanShellPages.processPriorityValue(combo.getValue())));
        settings.processPriorityProperty().addListener((observable, oldValue, value) ->
                combo.getSelectionModel().select(OceanShellPages.processPriorityLabel(value)));
        return combo;
    }

    private static String processPriorityLabel(@Nullable ProcessPriority priority) {
        return switch (priority == null ? ProcessPriority.NORMAL : priority) {
            case HIGH -> "极高";
            case ABOVE_NORMAL -> "高";
            case NORMAL -> "中（平衡）";
            case BELOW_NORMAL -> "低";
            case LOW -> "最低";
        };
    }

    private static ProcessPriority processPriorityValue(@Nullable String label) {
        return switch (Objects.requireNonNullElse(label, "中（平衡）")) {
            case "极高" -> ProcessPriority.HIGH;
            case "高" -> ProcessPriority.ABOVE_NORMAL;
            case "低" -> ProcessPriority.BELOW_NORMAL;
            case "最低" -> ProcessPriority.LOW;
            default -> ProcessPriority.NORMAL;
        };
    }

    private static Node launchWindowSizeControl(GameSettings settings) {
        ComboBox<String> mode = OceanShellPages.combo(OceanShellPages.launchWindowSizeLabel(settings));
        mode.getItems().setAll("默认", "全屏", "与启动器尺寸一致", "自定义尺寸", "最大化");
        TextField width = OceanShellPages.numberField(settings.widthProperty(), 320, 7680);
        TextField height = OceanShellPages.numberField(settings.heightProperty(), 240, 4320);
        Label separator = new Label("×");
        HBox size = new HBox(8.0, mode, width, separator, height);
        size.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(mode, Priority.ALWAYS);
        Runnable updateDimensions = () -> {
            boolean custom = "自定义尺寸".equals(mode.getValue());
            width.setVisible(custom);
            width.setManaged(custom);
            separator.setVisible(custom);
            separator.setManaged(custom);
            height.setVisible(custom);
            height.setManaged(custom);
        };
        mode.setOnAction(event -> {
            switch (Objects.requireNonNullElse(mode.getValue(), "默认")) {
                case "全屏" -> settings.windowTypeProperty().setValue(GameWindowType.FULLSCREEN);
                case "最大化" -> settings.windowTypeProperty().setValue(GameWindowType.MAXIMIZED);
                case "与启动器尺寸一致" -> {
                    settings.windowTypeProperty().setValue(GameWindowType.WINDOWED);
                    settings.widthProperty().setValue(Controllers.getStage().getWidth());
                    settings.heightProperty().setValue(Controllers.getStage().getHeight());
                }
                case "自定义尺寸" -> settings.windowTypeProperty().setValue(GameWindowType.WINDOWED);
                default -> {
                    settings.windowTypeProperty().setValue(GameWindowType.WINDOWED);
                    settings.widthProperty().setValue(854.0);
                    settings.heightProperty().setValue(480.0);
                }
            }
            updateDimensions.run();
        });
        updateDimensions.run();
        return size;
    }

    private static String launchWindowSizeLabel(GameSettings settings) {
        GameWindowType type = settings.windowTypeProperty().getValue();
        if (type == GameWindowType.FULLSCREEN) {
            return "全屏";
        }
        if (type == GameWindowType.MAXIMIZED) {
            return "最大化";
        }
        double width = Objects.requireNonNullElse(settings.widthProperty().getValue(), 854.0);
        double height = Objects.requireNonNullElse(settings.heightProperty().getValue(), 480.0);
        return Math.round(width) == 854 && Math.round(height) == 480 ? "默认" : "自定义尺寸";
    }

    private static ComboBox<String> ipPreferenceCombo(GameSettings settings) {
        ComboBox<String> combo = OceanShellPages.combo(OceanShellPages.ipPreferenceLabel(settings.jvmOptionsProperty().getValue()));
        combo.getItems().setAll("IPv4 优先", "Java 默认", "IPv6 优先");
        combo.setOnAction(event -> settings.jvmOptionsProperty().setValue(
                OceanShellPages.applyIpPreference(settings.jvmOptionsProperty().getValue(), combo.getValue())));
        return combo;
    }

    private static String ipPreferenceLabel(@Nullable String options) {
        String value = Objects.requireNonNullElse(options, "");
        if (value.contains("-Djava.net.preferIPv4Stack=true")) {
            return "IPv4 优先";
        }
        if (value.contains("-Djava.net.preferIPv6Addresses=true")) {
            return "IPv6 优先";
        }
        return "Java 默认";
    }

    private static String applyIpPreference(@Nullable String options, @Nullable String preference) {
        String cleaned = Objects.requireNonNullElse(options, "")
                .replace("-Djava.net.preferIPv4Stack=true", "")
                .replace("-Djava.net.preferIPv6Addresses=true", "")
                .replaceAll("\\s+", " ")
                .trim();
        String argument = switch (Objects.requireNonNullElse(preference, "Java 默认")) {
            case "IPv4 优先" -> "-Djava.net.preferIPv4Stack=true";
            case "IPv6 优先" -> "-Djava.net.preferIPv6Addresses=true";
            default -> "";
        };
        return (cleaned + " " + argument).trim();
    }

    private static String formatGiB(long bytes) {
        return String.format(Locale.ROOT, "%.1f GiB", bytes / 1073741824.0);
    }

    private static Node createMiscPage() {
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");

        CheckBox disableAnimations = OceanShellPages.check("\u5173\u95ed\u52a8\u753b\u6548\u679c", Boolean.TRUE.equals(SettingsManager.settings().animationDisabledProperty().get()));
        disableAnimations.selectedProperty().bindBidirectional(SettingsManager.settings().animationDisabledProperty());
        CheckBox disableAprilFools = OceanShellPages.check("\u7981\u7528\u610f\u5916\u5f69\u86cb", SettingsManager.settings().disableAprilFoolsProperty().get());
        disableAprilFools.selectedProperty().bindBidirectional(SettingsManager.settings().disableAprilFoolsProperty());
        ComboBox<Integer> logLines = new ComboBox<>();
        logLines.getItems().setAll(500, 2000, 5000, 10000);
        logLines.getStyleClass().add("ocean-shell-combo");
        logLines.setMaxWidth(Double.MAX_VALUE);
        Integer configuredLines = SettingsManager.settings().logLinesProperty().get();
        logLines.getSelectionModel().select(configuredLines == null ? 2000 : configuredLines);
        logLines.setOnAction(event -> SettingsManager.settings().logLinesProperty().set(logLines.getValue()));
        SettingsManager.settings().logLinesProperty().addListener((observable, oldValue, value) -> {
            int selected = value == null ? 2000 : value;
            if (!Objects.equals(logLines.getValue(), selected)) {
                logLines.getSelectionModel().select(selected);
            }
        });
        GridPane system = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(system, 0, "\u5b9e\u65f6\u65e5\u5fd7\u884c\u6570", logLines, null);
        JFXButton save = OceanShellPages.outlineButton("\u4fdd\u5b58\u5f53\u524d\u8bbe\u7f6e");
        save.setOnAction(event -> SettingsManager.savePendingChanges());
        body.getChildren().add(OceanShellPages.card("\u7cfb\u7edf", new VBox(12.0, system,
                OceanShellPages.twoColumnChecks(disableAnimations, disableAprilFools), save)));

        ToggleGroup proxyGroup = new ToggleGroup();
        RadioButton direct = OceanShellPages.proxyRadio("\u4e0d\u4f7f\u7528\u4ee3\u7406", ProxyType.DIRECT, proxyGroup);
        RadioButton systemProxy = OceanShellPages.proxyRadio("\u4f7f\u7528\u7cfb\u7edf\u4ee3\u7406", ProxyType.SYSTEM, proxyGroup);
        RadioButton http = OceanShellPages.proxyRadio("HTTP \u4ee3\u7406", ProxyType.HTTP, proxyGroup);
        RadioButton socks = OceanShellPages.proxyRadio("SOCKS \u4ee3\u7406", ProxyType.SOCKS, proxyGroup);
        OceanShellPages.selectProxyRadio(proxyGroup, SettingsManager.settings().proxyTypeProperty().get());
        proxyGroup.selectedToggleProperty().addListener((observable, oldValue, selected) -> {
            if (selected != null) {
                SettingsManager.settings().proxyTypeProperty().set((ProxyType) selected.getUserData());
            }
        });
        SettingsManager.settings().proxyTypeProperty().addListener((observable, oldValue, value) ->
                OceanShellPages.selectProxyRadio(proxyGroup, value));
        GridPane proxyOptions = OceanShellPages.twoColumnChecks(direct, systemProxy, http, socks);
        TextField proxyHost = OceanShellPages.field();
        proxyHost.setPromptText("127.0.0.1");
        proxyHost.textProperty().bindBidirectional(SettingsManager.settings().proxyHostProperty());
        TextField proxyPort = OceanShellPages.portField();
        CheckBox proxyAuth = OceanShellPages.check("\u4ee3\u7406\u9700\u8981\u8ba4\u8bc1", SettingsManager.settings().hasProxyAuthProperty().get());
        proxyAuth.selectedProperty().bindBidirectional(SettingsManager.settings().hasProxyAuthProperty());
        TextField proxyUser = OceanShellPages.field();
        proxyUser.setPromptText("用户名（可选）");
        proxyUser.textProperty().bindBidirectional(SettingsManager.settings().proxyUserProperty());
        PasswordField proxyPassword = OceanShellPages.passwordField();
        proxyPassword.setPromptText("密码（可选）");
        proxyPassword.textProperty().bindBidirectional(SettingsManager.settings().proxyPasswordProperty());
        VBox proxyDetails = new VBox(10.0);
        GridPane proxyForm = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(proxyForm, 0, "\u4e3b\u673a", proxyHost, null);
        OceanShellPages.addFormRow(proxyForm, 1, "\u7aef\u53e3", proxyPort, null);
        OceanShellPages.addFormRow(proxyForm, 2, "\u8ba4\u8bc1\u7528\u6237", proxyUser, null);
        OceanShellPages.addFormRow(proxyForm, 3, "\u8ba4\u8bc1\u5bc6\u7801", proxyPassword, null);
        proxyUser.disableProperty().bind(proxyAuth.selectedProperty().not());
        proxyPassword.disableProperty().bind(proxyAuth.selectedProperty().not());
        proxyDetails.getChildren().addAll(proxyForm, proxyAuth);
        proxyDetails.visibleProperty().bind(Bindings.createBooleanBinding(() ->
                        OceanShellPages.requiresProxyAddress(SettingsManager.settings().proxyTypeProperty().get()),
                SettingsManager.settings().proxyTypeProperty()));
        proxyDetails.managedProperty().bind(proxyDetails.visibleProperty());
        body.getChildren().add(OceanShellPages.card("\u7f51\u7edc", new VBox(12.0, proxyOptions, proxyDetails)));

        Label plugins = new Label("插件会从启动器的本地插件目录加载，可在“插件管理”页面中直接查看状态和启停。");
        plugins.setWrapText(true);
        plugins.getStyleClass().add("ocean-card-description");
        JFXButton openPluginFolder = OceanShellPages.outlineButton("打开插件目录");
        openPluginFolder.setOnAction(event -> FXUtils.openFolder(PluginManager.getInstance().getPluginsDirectory()));
        body.getChildren().add(OceanShellPages.card("\u63d2\u4ef6\u7ba1\u7406", new VBox(12.0, plugins, openPluginFolder)));
        JFXButton openLogs = OceanShellPages.outlineButton("\u6253\u5f00\u65e5\u5fd7\u6587\u4ef6\u5939");
        openLogs.setOnAction(event -> FXUtils.openFolder(Metadata.HMCL_USER_HOME.resolve("logs")));
        JFXButton copyHome = OceanShellPages.outlineButton("\u590d\u5236\u542f\u52a8\u5668\u76ee\u5f55");
        copyHome.setOnAction(event -> FXUtils.copyText(Metadata.HMCL_USER_HOME.toString()));
        Label debugHint = new Label("日志与本地目录用于排查启动、下载和插件加载问题。");
        debugHint.getStyleClass().add("ocean-card-description");
        body.getChildren().add(OceanShellPages.card("\u8c03\u8bd5\u9009\u9879",
                new VBox(12.0, debugHint, new HBox(12.0, openLogs, copyHome))));
        return OceanShellPages.scroll(body);
    }

    private static Node createManagementPage() {
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");

        ComboBox<String> fileSource = OceanShellPages.downloadSourceCombo(SettingsManager.settings().fileDownloadSourceProperty());
        ComboBox<String> versionSource = OceanShellPages.downloadSourceCombo(SettingsManager.settings().versionListSourceProperty());

        CheckBox autoThreads = OceanShellPages.check("\u81ea\u52a8\u8bbe\u7f6e\u4e0b\u8f7d\u7ebf\u7a0b\u6570",
                SettingsManager.settings().autoDownloadThreadsProperty().get());
        autoThreads.selectedProperty().bindBidirectional(SettingsManager.settings().autoDownloadThreadsProperty());

        Slider threadSlider = new Slider(1.0, 256.0, SettingsManager.settings().downloadThreadsProperty().get());
        threadSlider.setMaxWidth(Double.MAX_VALUE);
        threadSlider.setBlockIncrement(1.0);
        threadSlider.disableProperty().bind(SettingsManager.settings().autoDownloadThreadsProperty());
        Label threadValue = new Label(Integer.toString(SettingsManager.settings().downloadThreadsProperty().get()));
        threadValue.setMinWidth(34.0);
        threadValue.disableProperty().bind(SettingsManager.settings().autoDownloadThreadsProperty());
        boolean[] syncingThreads = {false};
        threadSlider.valueProperty().addListener((observable, oldValue, value) -> {
            if (syncingThreads[0]) {
                return;
            }
            int threads = Math.max(1, Math.min(256, value.intValue()));
            SettingsManager.settings().downloadThreadsProperty().set(threads);
            threadValue.setText(Integer.toString(threads));
        });
        SettingsManager.settings().downloadThreadsProperty().addListener((observable, oldValue, value) -> {
            int threads = Math.max(1, Math.min(256, value.intValue()));
            if (Math.abs(threadSlider.getValue() - threads) > 0.5) {
                syncingThreads[0] = true;
                try {
                    threadSlider.setValue(threads);
                } finally {
                    syncingThreads[0] = false;
                }
            }
            threadValue.setText(Integer.toString(threads));
        });
        HBox threadControl = new HBox(10.0, threadSlider, threadValue);
        threadControl.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(threadSlider, Priority.ALWAYS);
        VBox downloadThreadControl = new VBox(7.0, autoThreads, threadControl);

        ComboBox<GameDirectory> targetDirectory = OceanShellPages.gameDirectoryCombo();

        GridPane gameForm = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(gameForm, 0, "\u6587\u4ef6\u4e0b\u8f7d\u6e90", fileSource, null);
        OceanShellPages.addFormRow(gameForm, 1, "\u7248\u672c\u5217\u8868\u6e90", versionSource, null);
        OceanShellPages.addFormRow(gameForm, 2, "\u6700\u5927\u7ebf\u7a0b\u6570", downloadThreadControl, null);
        OceanShellPages.addFormRow(gameForm, 3, "\u9ed8\u8ba4\u6e38\u620f\u6587\u4ef6\u5939", targetDirectory, null);

        body.getChildren().add(OceanShellPages.card("\u6e38\u620f\u4e0b\u8f7d\u4e0e\u7ba1\u7406", new VBox(12.0, gameForm)));

        ComboBox<String> addonSource = OceanShellPages.combo(SettingsManager.settings().defaultAddonSourceProperty().get());
        addonSource.getItems().setAll("Modrinth", "CurseForge");
        addonSource.getSelectionModel().select("curseforge".equalsIgnoreCase(SettingsManager.settings().defaultAddonSourceProperty().get())
                ? "CurseForge" : "Modrinth");
        addonSource.setOnAction(event -> SettingsManager.settings().defaultAddonSourceProperty().set(
                "CurseForge".equals(addonSource.getValue()) ? "curseforge" : "modrinth"));

        GridPane communityForm = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(communityForm, 0, "\u9ed8\u8ba4\u793e\u533a\u8d44\u6e90\u6e90", addonSource, null);
        body.getChildren().add(OceanShellPages.card("\u793e\u533a\u8d44\u6e90", new VBox(12.0, communityForm)));

        CheckBox stableUpdates = OceanShellPages.check("\u6b63\u5f0f\u7248\u66f4\u65b0\u63d0\u793a", false);
        OceanShellPages.bindInverse(stableUpdates, SettingsManager.settings().disableAutoShowUpdateDialogProperty());
        CheckBox previewUpdates = OceanShellPages.check("\u6d4b\u8bd5\u7248\u66f4\u65b0\u63d0\u793a",
                SettingsManager.settings().acceptPreviewUpdateProperty().get());
        previewUpdates.selectedProperty().bindBidirectional(SettingsManager.settings().acceptPreviewUpdateProperty());
        CheckBox automaticLanguage = OceanShellPages.check("\u81ea\u52a8\u8bbe\u7f6e\u4e3a\u542f\u52a8\u5668\u8bed\u8a00", false);
        OceanShellPages.bindInverse(automaticLanguage,
                SettingsManager.getDefaultGameSettingsPresetOrCreate().disableAutoGameOptionsProperty());
        GridPane auxiliary = OceanShellPages.twoColumnChecks(stableUpdates, previewUpdates, automaticLanguage);
        body.getChildren().add(OceanShellPages.card("\u8f85\u52a9\u529f\u80fd", auxiliary));

        return OceanShellPages.scroll(body);
    }

    private static ComboBox<String> launcherVisibilityCombo(GameSettings settings) {
        ComboBox<String> combo = OceanShellPages.combo(OceanShellPages.launcherVisibilityLabel(settings.launcherVisibilityProperty().getValue()));
        combo.getItems().setAll("关闭启动器", "隐藏启动器", "保持启动器显示", "游戏结束后重新显示");
        combo.setOnAction(event -> settings.launcherVisibilityProperty().setValue(
                OceanShellPages.launcherVisibilityValue(combo.getValue())));
        settings.launcherVisibilityProperty().addListener((observable, oldValue, value) -> {
            String label = OceanShellPages.launcherVisibilityLabel(value);
            if (!Objects.equals(combo.getValue(), label)) {
                combo.getSelectionModel().select(label);
            }
        });
        return combo;
    }

    private static String launcherVisibilityLabel(@Nullable LauncherVisibility visibility) {
        return switch (visibility == null ? LauncherVisibility.HIDE : visibility) {
            case CLOSE -> "关闭启动器";
            case HIDE -> "隐藏启动器";
            case KEEP -> "保持启动器显示";
            case HIDE_AND_REOPEN -> "游戏结束后重新显示";
        };
    }

    private static LauncherVisibility launcherVisibilityValue(@Nullable String label) {
        if ("关闭启动器".equals(label)) {
            return LauncherVisibility.CLOSE;
        }
        if ("保持启动器显示".equals(label)) {
            return LauncherVisibility.KEEP;
        }
        if ("游戏结束后重新显示".equals(label)) {
            return LauncherVisibility.HIDE_AND_REOPEN;
        }
        return LauncherVisibility.HIDE;
    }

    private static ComboBox<String> windowModeCombo(GameSettings settings) {
        ComboBox<String> combo = OceanShellPages.combo(OceanShellPages.windowModeLabel(settings.windowTypeProperty().getValue()));
        combo.getItems().setAll("窗口化", "全屏", "最大化");
        combo.setOnAction(event -> settings.windowTypeProperty().setValue(OceanShellPages.windowModeValue(combo.getValue())));
        settings.windowTypeProperty().addListener((observable, oldValue, value) -> {
            String label = OceanShellPages.windowModeLabel(value);
            if (!Objects.equals(combo.getValue(), label)) {
                combo.getSelectionModel().select(label);
            }
        });
        return combo;
    }

    private static String windowModeLabel(@Nullable GameWindowType type) {
        return switch (type == null ? GameWindowType.WINDOWED : type) {
            case WINDOWED -> "窗口化";
            case FULLSCREEN -> "全屏";
            case MAXIMIZED -> "最大化";
        };
    }

    private static GameWindowType windowModeValue(@Nullable String label) {
        if ("全屏".equals(label)) {
            return GameWindowType.FULLSCREEN;
        }
        if ("最大化".equals(label)) {
            return GameWindowType.MAXIMIZED;
        }
        return GameWindowType.WINDOWED;
    }

    private static TextField numberField(Property<Double> property, int min, int max) {
        TextField field = OceanShellPages.field();
        field.setPrefColumnCount(5);
        boolean[] syncing = {false};
        field.setText(Integer.toString((int) Math.round(property.getValue())));
        field.textProperty().addListener((observable, oldValue, value) -> {
            if (syncing[0]) {
                return;
            }
            try {
                int parsed = Integer.parseInt(value.trim());
                if (parsed >= min && parsed <= max) {
                    property.setValue((double) parsed);
                }
            } catch (NumberFormatException ignored) {
                // Preserve an in-progress edit until it becomes a valid dimension.
            }
        });
        property.addListener((observable, oldValue, value) -> {
            String formatted = Integer.toString((int) Math.round(value));
            if (!Objects.equals(field.getText(), formatted)) {
                syncing[0] = true;
                try {
                    field.setText(formatted);
                } finally {
                    syncing[0] = false;
                }
            }
        });
        return field;
    }

    private static int memoryValue(@Nullable Integer value) {
        int requested = value == null ? GameSettings.SUGGESTED_MEMORY : value;
        return Math.max(512, Math.min(16384, requested));
    }

    private static RadioButton proxyRadio(String label, ProxyType type, ToggleGroup group) {
        RadioButton radio = new RadioButton(label);
        radio.getStyleClass().add("ocean-shell-check");
        radio.setUserData(type);
        radio.setToggleGroup(group);
        return radio;
    }

    static ProxyType proxyTypeForLabel(String label) {
        return switch (label) {
            case "不使用代理" -> ProxyType.DIRECT;
            case "HTTP 代理" -> ProxyType.HTTP;
            case "SOCKS 代理" -> ProxyType.SOCKS;
            default -> ProxyType.SYSTEM;
        };
    }

    static boolean requiresProxyAddress(@Nullable ProxyType proxyType) {
        return proxyType != null && proxyType.usesCustomAddress();
    }

    private static void selectProxyRadio(ToggleGroup group, @Nullable ProxyType type) {
        ProxyType requested = type == null ? ProxyType.SYSTEM : type;
        for (javafx.scene.control.Toggle toggle : group.getToggles()) {
            if (toggle.getUserData() == requested) {
                group.selectToggle(toggle);
                return;
            }
        }
    }

    private static TextField portField() {
        TextField field = OceanShellPages.field();
        field.setPromptText("1 - 65535");
        field.setText(Integer.toString(SettingsManager.settings().proxyPortProperty().get()));
        boolean[] syncing = {false};
        field.textProperty().addListener((observable, oldValue, value) -> {
            if (syncing[0]) {
                return;
            }
            try {
                int port = Integer.parseInt(value.trim());
                if (port >= 1 && port <= 65535) {
                    SettingsManager.settings().proxyPortProperty().set(port);
                }
            } catch (NumberFormatException ignored) {
                // Preserve an incomplete edit until it becomes a valid port.
            }
        });
        SettingsManager.settings().proxyPortProperty().addListener((observable, oldValue, value) -> {
            String formatted = Integer.toString(value.intValue());
            if (!Objects.equals(field.getText(), formatted)) {
                syncing[0] = true;
                try {
                    field.setText(formatted);
                } finally {
                    syncing[0] = false;
                }
            }
        });
        return field;
    }

    private static ComboBox<GameDirectory> gameDirectoryCombo() {
        ComboBox<GameDirectory> combo = new ComboBox<>(GameDirectoryManager.getGameDirectories());
        combo.getStyleClass().add("ocean-shell-combo");
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setCellFactory(list -> OceanShellPages.gameDirectoryCell());
        combo.setButtonCell(OceanShellPages.gameDirectoryCell());
        combo.valueProperty().bindBidirectional(GameDirectoryManager.selectedGameDirectoryProperty());
        return combo;
    }

    private static ListCell<GameDirectory> gameDirectoryCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(@Nullable GameDirectory directory, boolean empty) {
                super.updateItem(directory, empty);
                setText(empty || directory == null ? null : OceanShellPages.gameDirectoryLabel(directory));
            }
        };
    }

    private static String gameDirectoryLabel(GameDirectory directory) {
        Path path = directory.getPath().toPath();
        Path resolved = path.isAbsolute() ? path.normalize() : Metadata.CURRENT_DIRECTORY.resolve(path).normalize();
        return GameDirectoryManager.getGameDirectoryDisplayName(directory) + "  \u2014  " + resolved;
    }

    private static void bindInverse(CheckBox checkBox, Property<Boolean> property) {
        boolean[] syncing = {false};
        checkBox.setSelected(!Boolean.TRUE.equals(property.getValue()));
        checkBox.selectedProperty().addListener((observable, oldValue, selected) -> {
            if (syncing[0]) {
                return;
            }
            syncing[0] = true;
            try {
                property.setValue(!selected);
            } finally {
                syncing[0] = false;
            }
        });
        property.addListener((observable, oldValue, disabled) -> {
            boolean selected = !Boolean.TRUE.equals(disabled);
            if (checkBox.isSelected() == selected) {
                return;
            }
            syncing[0] = true;
            try {
                checkBox.setSelected(selected);
            } finally {
                syncing[0] = false;
            }
        });
    }

    private static ComboBox<String> downloadSourceCombo(ObjectProperty<DownloadSource> property) {
        ComboBox<String> combo = OceanShellPages.combo(OceanShellPages.downloadSourceLabel(property.get()));
        combo.getItems().setAll(
                "\u4f18\u5148\u4f7f\u7528\u5b98\u65b9\u6e90\uff0c\u5728\u52a0\u8f7d\u7f13\u6162\u65f6\u6362\u7528\u955c\u50cf\u6e90",
                "\u4ec5\u4f7f\u7528\u5b98\u65b9\u6e90",
                "\u4f18\u5148\u4f7f\u7528\u955c\u50cf\u6e90");
        combo.getSelectionModel().select(OceanShellPages.downloadSourceLabel(property.get()));
        combo.setOnAction(event -> property.set(OceanShellPages.downloadSourceValue(combo.getValue())));
        property.addListener((observable, oldValue, value) -> {
            String label = OceanShellPages.downloadSourceLabel(value);
            if (!Objects.equals(combo.getValue(), label)) {
                combo.getSelectionModel().select(label);
            }
        });
        return combo;
    }

    private static String downloadSourceLabel(@Nullable DownloadSource source) {
        return switch (source == null ? DownloadSource.DEFAULT : source) {
            case DEFAULT -> "\u4f18\u5148\u4f7f\u7528\u5b98\u65b9\u6e90\uff0c\u5728\u52a0\u8f7d\u7f13\u6162\u65f6\u6362\u7528\u955c\u50cf\u6e90";
            case OFFICIAL -> "\u4ec5\u4f7f\u7528\u5b98\u65b9\u6e90";
            case MIRROR -> "\u4f18\u5148\u4f7f\u7528\u955c\u50cf\u6e90";
        };
    }

    private static DownloadSource downloadSourceValue(@Nullable String label) {
        if ("\u4ec5\u4f7f\u7528\u5b98\u65b9\u6e90".equals(label)) {
            return DownloadSource.OFFICIAL;
        }
        if ("\u4f18\u5148\u4f7f\u7528\u955c\u50cf\u6e90".equals(label)) {
            return DownloadSource.MIRROR;
        }
        return DownloadSource.DEFAULT;
    }

    private static GridPane twoColumnChecks(Node... boxes) {
        GridPane grid = new GridPane();
        grid.setHgap(28.0);
        grid.setVgap(9.0);
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(50.0);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(50.0);
        grid.getColumnConstraints().setAll(left, right);
        for (int index = 0; index < boxes.length; ++index) {
            grid.add(boxes[index], index % 2, index / 2);
        }
        return grid;
    }

    private static OceanShellPage createToolsPage() {
        VBox left = OceanShellPages.sidebar();
        StackPane content = OceanShellPages.contentHost();
        Node toolbox = OceanShellPages.createToolboxPage();
        Runnable[] showToolbox = new Runnable[1];
        Node terracotta = TerracottaMetadata.PROVIDER == null
                ? OceanShellPages.messageCard("陶瓦联机", "当前操作系统或架构没有可用的陶瓦联机组件。")
                : new OceanTerracottaPane(() -> {
                    if (showToolbox[0] != null) {
                        showToolbox[0].run();
                    }
                });
        OceanShellPages.addCategory(left, "\u8054\u673a");
        OceanShellPages.addSidebarItem(left, "\u5927\u5385", OceanShellPages.lobbyIcon(),
                () -> OceanShellPages.setContent(content, terracotta), false);
        Label toolsCategory = OceanShellPages.addCategory(left, "\u5947\u5999\u5c0f\u5de5\u5177");
        Map<PluginUIRegistry.SidebarItem, JFXButton> pluginPageItems = new java.util.HashMap<>();
        Runnable syncPluginPageItems = () -> {
            List<PluginUIRegistry.SidebarItem> items = new ArrayList<>(PluginUIRegistry.getSidebarItems());
            List<PluginUIRegistry.SidebarItem> staleItems = pluginPageItems.keySet().stream()
                    .filter(item -> !items.contains(item))
                    .toList();
            staleItems.forEach(item -> {
                JFXButton button = pluginPageItems.remove(item);
                left.getChildren().remove(button);
            });
            for (PluginUIRegistry.SidebarItem item : items) {
                if (item.getPluginId().equals("dev.hmclce.oceantheme") || pluginPageItems.containsKey(item)) {
                    continue;
                }
                JFXButton button = OceanShellPages.addSidebarItem(left, item.getTitle(), SVG.EXTENSION,
                        () -> {
                            java.util.function.Supplier<Node> pageSupplier = item.getPageSupplier();
                            if (pageSupplier == null) {
                                item.getOnAction().run();
                            } else {
                                OceanShellPages.setContent(content, pageSupplier.get());
                            }
                        }, false);
                left.getChildren().remove(button);
                int categoryIndex = left.getChildren().indexOf(toolsCategory);
                left.getChildren().add(categoryIndex, button);
                pluginPageItems.put(item, button);
            }
        };
        syncPluginPageItems.run();
        PluginUIRegistry.getSidebarItems().addListener((InvalidationListener) observable -> {
            if (Platform.isFxApplicationThread()) {
                syncPluginPageItems.run();
            } else {
                Platform.runLater(syncPluginPageItems);
            }
        });
        JFXButton toolboxItem = OceanShellPages.addSidebarItem(left, "\u767e\u5b9d\u7bb1", SVG.EXTENSION,
                () -> OceanShellPages.setContent(content, toolbox), true);
        showToolbox[0] = () -> {
            OceanShellPages.selectSidebarItem(left, toolboxItem);
            OceanShellPages.setContent(content, toolbox);
        };
        OceanShellPages.setContent(content, toolbox);
        return new OceanShellPage(OceanSection.TOOLS, (Node)left, (Node)content, STANDARD_SIDEBAR_WIDTH);
    }

    private static Node createToolboxPage() {
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");
        GridPane utilities = new GridPane();
        utilities.setHgap(15.0);
        utilities.setVgap(12.0);
        for (int column = 0; column < 4; ++column) {
            ColumnConstraints utilityColumn = new ColumnConstraints();
            utilityColumn.setPercentWidth(25.0);
            utilityColumn.setFillWidth(true);
            utilities.getColumnConstraints().add(utilityColumn);
        }
        JFXButton clean = OceanShellPages.outlineButton("\u6e05\u7406\u6e38\u620f\u5783\u573e");
        clean.setOnAction(event -> OceanShellPages.scanGameJunk());
        JFXButton luck = OceanShellPages.outlineButton("\u4eca\u65e5\u4eba\u54c1");
        luck.setOnAction(event -> {
            int score = Math.floorMod(Objects.hash(LocalDate.now(), System.getProperty("user.name")), 101);
            Controllers.dialog("\u4eca\u65e5\u4eba\u54c1\uff1a" + score + " / 100", "\u4eca\u65e5\u4eba\u54c1");
        });
        JFXButton shortcut = OceanShellPages.outlineButton("\u521b\u5efa\u5feb\u6377\u65b9\u5f0f");
        shortcut.setOnAction(event -> OceanShellPages.generateLaunchScript());
        JFXButton count = OceanShellPages.outlineButton("\u67e5\u770b\u542f\u52a8\u8ba1\u6570");
        count.setOnAction(event -> Controllers.dialog("\u672c\u6b21 HMCL CE \u4f1a\u8bdd\u5df2\u4ece Ocean Theme \u542f\u52a8\u9875\u542f\u52a8 " + sessionLaunchCount + " \u6b21\u6e38\u620f\u3002", "\u542f\u52a8\u8ba1\u6570"));
        JFXButton dontClick = OceanShellPages.outlineButton("\u5343\u4e07\u522b\u70b9");
        dontClick.getStyleClass().add("ocean-danger-button");
        dontClick.setOnAction(event -> OceanToolboxEffects.dontClick().request());
        for (JFXButton utility : List.of(clean, luck, shortcut, count, dontClick)) {
            utility.setMaxWidth(Double.MAX_VALUE);
        }
        utilities.add(clean, 0, 0);
        utilities.add(luck, 1, 0);
        utilities.add(shortcut, 2, 0);
        utilities.add(count, 3, 0);
        utilities.add(dontClick, 0, 1);
        body.getChildren().add(OceanShellPages.card("\u767e\u5b9d\u7bb1", utilities));
        OceanCavePane cavePane = new OceanCavePane();
        body.getChildren().add(cavePane);
        TextField url = OceanShellPages.field();
        TextField userAgent = OceanShellPages.field();
        TextField folder = OceanShellPages.field();
        folder.setText(Path.of(System.getProperty("user.home"), "Downloads", "Ocean Theme", "MyDownload").toString() + "\\");
        TextField fileName = OceanShellPages.field();
        GridPane form = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(form, 0, "\u4e0b\u8f7d\u5730\u5740", url, null);
        OceanShellPages.addFormRow(form, 1, "User-Agent", userAgent, null);
        JFXButton choose = OceanShellPages.textButton("\u9009\u62e9");
        choose.setOnAction(event -> {
            DirectoryChooser chooserDialog = new DirectoryChooser();
            chooserDialog.setTitle("\u9009\u62e9\u4e0b\u8f7d\u76ee\u5f55");
            File selected = chooserDialog.showDialog(Controllers.getStage());
            if (selected != null) {
                folder.setText(selected.toPath().toString());
            }
        });
        OceanShellPages.addFormRow(form, 2, "\u4fdd\u5b58\u5230", folder, choose);
        OceanShellPages.addFormRow(form, 3, "\u6587\u4ef6\u540d", fileName, null);
        Label description = new Label("\u4f7f\u7528 HMCL CE \u7684\u5f02\u6b65\u4e0b\u8f7d\u4efb\u52a1\u4e0b\u8f7d\u4efb\u610f\u6587\u4ef6\u3002\u8bf7\u6ce8\u610f\uff0c\u90e8\u5206\u7f51\u7ad9\uff08\u4f8b\u5982\u767e\u5ea6\u7f51\u76d8\uff09\u53ef\u80fd\u62d2\u7edd\u76f4\u63a5\u4e0b\u8f7d\uff08\u4f8b\u5982 403\uff09\u3002");
        description.setWrapText(true);
        description.getStyleClass().add("ocean-card-description");
        JFXButton start = OceanShellPages.outlineButton("\u5f00\u59cb\u4e0b\u8f7d");
        start.disableProperty().bind(Bindings.isEmpty(url.textProperty()));
        start.setOnAction(event -> OceanShellPages.startCustomDownload(url, folder, fileName));
        JFXButton open = OceanShellPages.outlineButton("\u6253\u5f00\u6587\u4ef6\u5939");
        open.setOnAction(event -> OceanShellPages.openFolder(folder.getText()));
        HBox downloadActions = new HBox(15.0, start, open);
        downloadActions.setAlignment(Pos.CENTER);
        VBox downloadBody = new VBox(10.0, description, form, downloadActions);
        body.getChildren().add(OceanShellPages.card("\u4e0b\u8f7d\u81ea\u5b9a\u4e49\u6587\u4ef6", downloadBody));
        TextField player = OceanShellPages.field();
        player.setPromptText("Minecraft \u73a9\u5bb6\u540d");
        JFXButton saveSkin = OceanShellPages.outlineButton("\u4fdd\u5b58\u76ae\u80a4");
        saveSkin.disableProperty().bind(Bindings.isEmpty(player.textProperty()));
        saveSkin.setOnAction(event -> OceanShellPages.downloadPlayerSkin(player.getText()));
        HBox skinRow = new HBox(15.0, new Label("\u6b63\u7248\u73a9\u5bb6\u540d"), player, saveSkin);
        skinRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(player, Priority.ALWAYS);
        body.getChildren().add(OceanShellPages.card("\u4e0b\u8f7d\u6b63\u7248\u73a9\u5bb6\u7684\u76ae\u80a4", skinRow));
        TextField server = OceanShellPages.field();
        JFXButton query = OceanShellPages.outlineButton("\u67e5\u8be2");
        HBox serverRow = new HBox(15.0, server, query);
        HBox.setHgrow(server, Priority.ALWAYS);
        server.setPromptText("\u670d\u52a1\u5668\u5730\u5740\uff0c\u4f8b\u5982 mc.example.com");
        query.disableProperty().bind(Bindings.isEmpty(server.textProperty()));
        query.setOnAction(event -> OceanShellPages.queryServer(server.getText()));
        body.getChildren().add(OceanShellPages.card("\u7785\u773c\u670d\u52a1\u5668", serverRow));
        body.getChildren().add(OceanShellPages.createAchievementCard());
        body.getChildren().add(OceanShellPages.createAvatarCard());
        return new OceanToolboxPage(body, cavePane);
    }

    private static void scanGameJunk() {
        Path root = GameDirectoryManager.getSelectedRepository().getBaseDirectory().toAbsolutePath().normalize();
        List<Path> junk = new ArrayList<>();
        for (String directory : List.of("logs", "crash-reports")) {
            Path candidate = root.resolve(directory);
            if (!Files.isDirectory(candidate, new LinkOption[0])) continue;
            try {
                Stream<Path> files = Files.walk(candidate, new FileVisitOption[0]);
                try {
                    files.filter(x$0 -> Files.isRegularFile(x$0, new LinkOption[0])).forEach(junk::add);
                }
                finally {
                    if (files == null) continue;
                    files.close();
                }
            }
            catch (IOException exception) {
                Controllers.dialog("\u65e0\u6cd5\u626b\u63cf " + String.valueOf(candidate) + "\uff1a" + exception.getMessage(), "\u6e05\u7406\u6e38\u620f\u5783\u573e");
                return;
            }
        }
        if (junk.isEmpty()) {
            Controllers.dialog("\u6ca1\u6709\u5728\u5f53\u524d\u6e38\u620f\u76ee\u5f55\u4e2d\u53d1\u73b0\u65e5\u5fd7\u6216\u5d29\u6e83\u62a5\u544a\u3002", "\u6e05\u7406\u6e38\u620f\u5783\u573e");
            return;
        }
        long bytes = junk.stream().mapToLong(file -> {
            try {
                return Files.size(file);
            }
            catch (IOException ignored) {
                return 0L;
            }
        }).sum();
        String size = String.format("%.1f MiB", (double)bytes / 1024.0 / 1024.0);
        Controllers.confirm("\u5c06\u5220\u9664\u5f53\u524d\u6e38\u620f\u76ee\u5f55\u4e2d\u7684 " + junk.size() + " \u4e2a\u65e5\u5fd7\u4e0e\u5d29\u6e83\u62a5\u544a\uff0c\u5171 " + size + "\u3002", "\u6e05\u7406\u6e38\u620f\u5783\u573e", () -> OceanShellPages.deleteJunkFiles(junk), null);
    }

    private static void deleteJunkFiles(List<Path> files) {
        Task<Integer> task = Task.supplyAsync(Schedulers.io(), () -> {
            int deleted = 0;
            for (Path file : files) {
                if (!Files.deleteIfExists(file)) continue;
                ++deleted;
            }
            return deleted;
        });
        Task<Void> report = task.whenComplete(Schedulers.javafx(), (deleted, exception) -> {
            if (exception != null) {
                Controllers.dialog("\u6e05\u7406\u5931\u8d25\uff1a" + exception.getMessage(), "\u6e05\u7406\u6e38\u620f\u5783\u573e");
            } else {
                Controllers.dialog("\u5df2\u6e05\u7406 " + deleted + " \u4e2a\u6587\u4ef6\u3002", "\u6e05\u7406\u6e38\u620f\u5783\u573e");
            }
        });
        Controllers.taskDialog(report, "\u6b63\u5728\u6e05\u7406\u6e38\u620f\u5783\u573e", TaskCancellationAction.NO_CANCEL);
    }

    private static void generateLaunchScript() {
        @Nullable GameInstanceID instance = GameDirectoryManager.getSelectedRepository().getSelectedInstance();
        if (instance == null) {
            Controllers.dialog("\u8bf7\u5148\u5728\u542f\u52a8\u9875\u9009\u62e9\u4e00\u4e2a\u6e38\u620f\u5b9e\u4f8b\u3002", "\u521b\u5efa\u5feb\u6377\u65b9\u5f0f");
            return;
        }
        Instances.generateLaunchScript(GameDirectoryManager.getSelectedRepository(), instance);
    }

    private static void startCustomDownload(TextField url, TextField folder, TextField fileName) {
        try {
            URI uri = NetworkUtils.toURI(url.getText().trim());
            if (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme())) {
                throw new IllegalArgumentException("\u4ec5\u652f\u6301 HTTP \u6216 HTTPS \u5730\u5740");
            }
            Path directory = Path.of(folder.getText().trim(), new String[0]).toAbsolutePath().normalize();
            String requestedName = fileName.getText().trim();
            if (requestedName.isEmpty()) {
                @Nullable String path = uri.getPath();
                int slash = path == null ? -1 : path.lastIndexOf(47);
                String string = requestedName = path == null || slash == path.length() - 1 ? "download.bin" : path.substring(slash + 1);
            }
            if (requestedName.contains("/") || requestedName.contains("\\") || requestedName.equals(".") || requestedName.equals("..")) {
                throw new IllegalArgumentException("\u6587\u4ef6\u540d\u65e0\u6548");
            }
            Path target = directory.resolve(requestedName).normalize();
            if (!target.startsWith(directory)) {
                throw new IllegalArgumentException("\u4fdd\u5b58\u8def\u5f84\u65e0\u6548");
            }
            OceanShellPages.startFileDownload(uri.toString(), target, "\u4e0b\u8f7d\u81ea\u5b9a\u4e49\u6587\u4ef6");
        }
        catch (IllegalArgumentException exception) {
            Controllers.dialog("\u65e0\u6cd5\u5f00\u59cb\u4e0b\u8f7d\uff1a" + exception.getMessage(), "\u4e0b\u8f7d\u81ea\u5b9a\u4e49\u6587\u4ef6");
        }
    }

    private static void startFileDownload(String url, Path target, String title) {
        FileDownloadTask download = new FileDownloadTask(url, target);
        Task<Void> task = download.whenComplete(Schedulers.javafx(), exception -> {
            if (exception != null) {
                Controllers.dialog("\u4e0b\u8f7d\u5931\u8d25\uff1a" + exception.getMessage(), title);
            } else {
                Controllers.dialog("\u6587\u4ef6\u5df2\u4fdd\u5b58\u5230\uff1a\n" + String.valueOf(target), title);
            }
        });
        Controllers.taskDialog(task, title, TaskCancellationAction.NORMAL);
    }

    private static void openFolder(String path) {
        try {
            FXUtils.openFolder(Path.of(path.trim(), new String[0]).toAbsolutePath().normalize());
        }
        catch (IllegalArgumentException exception) {
            Controllers.dialog("\u6587\u4ef6\u5939\u8def\u5f84\u65e0\u6548\u3002", "\u6253\u5f00\u6587\u4ef6\u5939");
        }
    }

    private static Path themeFolder(String name) {
        return Metadata.HMCL_USER_HOME.resolve("ocean-theme").resolve(name).toAbsolutePath().normalize();
    }

    private static void openThemeFolder(String name) {
        try {
            Path folder = OceanShellPages.themeFolder(name);
            Files.createDirectories(folder);
            FXUtils.openFolder(folder);
        }
        catch (IOException | RuntimeException exception) {
            Controllers.dialog("\u65e0\u6cd5\u6253\u5f00\u6587\u4ef6\u5939\uff1a" + exception.getMessage(), "Ocean Theme \u4e2a\u6027\u5316");
        }
    }

    private static void refreshThemeFolder(String name) {
        try {
            Files.createDirectories(OceanShellPages.themeFolder(name));
        }
        catch (IOException ignored) {
            // Refresh is deliberately best-effort; an unavailable optional
            // media folder must not interrupt navigation or animation.
        }
    }

    private static void chooseTitleBarImage() {
        Path titleBarFolder = OceanShellPages.themeFolder("titlebar");
        FileChooser chooser = new FileChooser();
        chooser.setTitle("\u9009\u62e9\u6807\u9898\u680f\u56fe\u7247");
        Path picturesFolder = Path.of(System.getProperty("user.home"), "Pictures");
        if (Files.isDirectory(titleBarFolder)) {
            chooser.setInitialDirectory(titleBarFolder.toFile());
        } else if (Files.isDirectory(picturesFolder)) {
            chooser.setInitialDirectory(picturesFolder.toFile());
        }
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("\u6240\u6709\u652f\u6301\u7684\u56fe\u7247", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.bmp", "*.gif"),
                new FileChooser.ExtensionFilter("PNG \u56fe\u7247", "*.png"),
                new FileChooser.ExtensionFilter("JPEG \u56fe\u7247", "*.jpg", "*.jpeg"),
                new FileChooser.ExtensionFilter("WebP \u56fe\u7247", "*.webp"),
                new FileChooser.ExtensionFilter("BMP \u56fe\u7247", "*.bmp"),
                new FileChooser.ExtensionFilter("GIF \u56fe\u7247", "*.gif"));
        File selected = chooser.showOpenDialog(Controllers.getStage());
        if (selected == null) {
            return;
        }
        try {
            Files.createDirectories(titleBarFolder);
            Path source = selected.toPath().toAbsolutePath().normalize();
            Path target = titleBarFolder.resolve(selected.getName()).normalize();
            if (!target.startsWith(titleBarFolder)) {
                throw new IOException("\u56fe\u7247\u6587\u4ef6\u540d\u65e0\u6548");
            }
            if (!Files.exists(target) || !Files.isSameFile(source, target)) {
                Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            }
            OceanShellPages.refreshThemeFolder("titlebar");
            Controllers.showToast("\u5df2\u9009\u62e9\u6807\u9898\u680f\u56fe\u7247\uff1a" + selected.getName());
        }
        catch (IOException | RuntimeException exception) {
            Controllers.dialog("\u65e0\u6cd5\u4fdd\u5b58\u6807\u9898\u680f\u56fe\u7247\uff1a" + exception.getMessage(), "Ocean Theme \u4e2a\u6027\u5316");
        }
    }

    private static void downloadPlayerSkin(String playerName) {
        String normalized = playerName.trim();
        if (!normalized.matches("[A-Za-z0-9_]{3,16}")) {
            Controllers.dialog("\u73a9\u5bb6\u540d\u5e94\u4e3a 3 \u5230 16 \u4f4d\u5b57\u6bcd\u3001\u6570\u5b57\u6216\u4e0b\u5212\u7ebf\u3002", "\u4e0b\u8f7d\u6b63\u7248\u73a9\u5bb6\u76ae\u80a4");
            return;
        }
        Path target = Path.of(System.getProperty("user.home"), "Downloads", "Ocean Theme", "Skins", normalized + ".png");
        OceanShellPages.startFileDownload("https://minotar.net/skin/" + normalized, target, "\u4e0b\u8f7d\u6b63\u7248\u73a9\u5bb6\u76ae\u80a4");
    }

    private static void queryServer(String address) {
        String normalized = address.trim();
        if (normalized.isEmpty() || normalized.length() > 255 || normalized.chars().anyMatch(Character::isWhitespace)) {
            Controllers.dialog("\u8bf7\u8f93\u5165\u6709\u6548\u7684\u670d\u52a1\u5668\u5730\u5740\u3002", "\u7785\u773c\u670d\u52a1\u5668");
            return;
        }
        String encoded = URLEncoder.encode(normalized, StandardCharsets.UTF_8).replace("+", "%20");
        Task<ServerStatusResponse> request = new GetTask("https://api.mcsrvstat.us/3/" + encoded).thenGetJsonAsync(ServerStatusResponse.class);
        Task<Void> task = request.whenComplete(Schedulers.javafx(), (result, exception) -> {
            if (exception != null) {
                Controllers.dialog("\u67e5\u8be2\u5931\u8d25\uff1a" + exception.getMessage(), "\u7785\u773c\u670d\u52a1\u5668");
            } else if (result == null || !result.online()) {
                Controllers.dialog("\u670d\u52a1\u5668\u5f53\u524d\u79bb\u7ebf\u6216\u5730\u5740\u65e0\u6cd5\u89e3\u6790\u3002", "\u7785\u773c\u670d\u52a1\u5668");
            } else {
                String version = result.version() == null ? "\u672a\u77e5" : Objects.requireNonNullElse(result.version().name(), "\u672a\u77e5");
                String players = result.players() == null ? "\u672a\u77e5" : result.players().online() + " / " + result.players().max();
                String motd = result.motd() == null || result.motd().clean() == null ? "" : String.join((CharSequence)"\n", result.motd().clean());
                Controllers.dialog("\u72b6\u6001\uff1a\u5728\u7ebf\n\u7248\u672c\uff1a" + version + "\n\u73a9\u5bb6\uff1a" + players + (String)(motd.isBlank() ? "" : "\nMOTD\uff1a" + motd), normalized);
            }
        });
        Controllers.taskDialog(task, "\u6b63\u5728\u67e5\u8be2\u670d\u52a1\u5668", TaskCancellationAction.NORMAL);
    }

    private static Node createAchievementCard() {
        TextField block = OceanShellPages.field();
        block.setText("grass_block");
        TextField title = OceanShellPages.field();
        title.setText("Achievement Get!");
        TextField line1 = OceanShellPages.field();
        line1.setText("HMCL CE");
        TextField line2 = OceanShellPages.field();
        GridPane form = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(form, 0, "\u7269\u54c1 ID", block, null);
        OceanShellPages.addFormRow(form, 1, "\u6807\u9898", title, null);
        OceanShellPages.addFormRow(form, 2, "\u7b2c\u4e00\u884c", line1, null);
        OceanShellPages.addFormRow(form, 3, "\u7b2c\u4e8c\u884c", line2, null);
        ImageView preview = new ImageView();
        preview.setFitWidth(320.0);
        preview.setFitHeight(64.0);
        preview.setPreserveRatio(true);
        JFXButton previewButton = OceanShellPages.outlineButton("\u9884\u89c8");
        JFXButton save = OceanShellPages.outlineButton("\u4fdd\u5b58\u56fe\u7247");
        previewButton.setOnAction(event -> preview.setImage(new Image(OceanShellPages.achievementUrl(block.getText(), title.getText(), line1.getText(), line2.getText()), true)));
        save.setOnAction(event -> {
            Path target = Path.of(System.getProperty("user.home"), "Downloads", "Ocean Theme", "Achievements", "achievement.png");
            OceanShellPages.startFileDownload(OceanShellPages.achievementUrl(block.getText(), title.getText(), line1.getText(), line2.getText()), target, "\u4fdd\u5b58\u6210\u5c31\u56fe\u7247");
        });
        HBox actions = new HBox(12.0, previewButton, save);
        actions.setAlignment(Pos.CENTER);
        return OceanShellPages.card("\u81ea\u5b9a\u4e49\u6210\u5c31\u56fe\u7247\u751f\u6210\u5668\uff08\u4ec5\u652f\u6301\u82f1\u6587\uff09", form, actions, preview);
    }

    private static Node createAvatarCard() {
        TextField source = OceanShellPages.field();
        source.setEditable(false);
        source.setPromptText("\u9009\u62e9 64\u00d764 \u6216 64\u00d732 PNG \u76ae\u80a4");
        ComboBox<String> size = OceanShellPages.combo("64\u00d764");
        size.getItems().addAll((String[])new String[]{"96\u00d796", "128\u00d7128"});
        ImageView preview = new ImageView();
        preview.setFitWidth(80.0);
        preview.setFitHeight(80.0);
        preview.setPreserveRatio(true);
        JFXButton choose = OceanShellPages.outlineButton("\u9009\u62e9\u76ae\u80a4");
        choose.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("\u9009\u62e9 Minecraft \u76ae\u80a4");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG \u56fe\u7247", "*.png"));
            File selected = chooser.showOpenDialog(Controllers.getStage());
            if (selected != null) {
                source.setText(selected.toPath().toString());
                preview.setImage(new Image(selected.toURI().toString(), true));
            }
        });
        JFXButton generate = OceanShellPages.outlineButton("\u751f\u6210\u5934\u50cf");
        generate.disableProperty().bind(Bindings.isEmpty(source.textProperty()));
        generate.setOnAction(event -> OceanShellPages.generateAvatar(Path.of(source.getText(), new String[0]), (String)size.getValue()));
        HBox actions = new HBox(12.0, choose, generate);
        actions.setAlignment(Pos.CENTER_LEFT);
        return OceanShellPages.card("\u76ae\u80a4\u5934\u50cf\u751f\u6210\u5668", source, size, actions, preview);
    }

    private static void generateAvatar(Path source, String sizeValue) {
        try {
            BufferedImage skin = ImageIO.read(source.toFile());
            if (skin == null || skin.getWidth() < 48 || skin.getHeight() < 16) {
                throw new IOException("\u4e0d\u662f\u6709\u6548\u7684 Minecraft \u76ae\u80a4\u56fe\u7247");
            }
            int size = Integer.parseInt(sizeValue.substring(0, sizeValue.indexOf(215)));
            BufferedImage output = new BufferedImage(size, size, 2);
            Graphics2D graphics = output.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            int scale = skin.getWidth() / 64;
            graphics.drawImage(skin, 0, 0, size, size, 8 * scale, 8 * scale, 16 * scale, 16 * scale, null);
            graphics.drawImage(skin, 0, 0, size, size, 40 * scale, 8 * scale, 48 * scale, 16 * scale, null);
            graphics.dispose();
            FileChooser chooser = new FileChooser();
            chooser.setTitle("\u4fdd\u5b58\u76ae\u80a4\u5934\u50cf");
            chooser.setInitialFileName("avatar-" + size + ".png");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG \u56fe\u7247", "*.png"));
            File target = chooser.showSaveDialog(Controllers.getStage());
            if (target != null) {
                ImageIO.write((RenderedImage)output, "png", target);
                Controllers.dialog("\u5934\u50cf\u5df2\u4fdd\u5b58\u5230\uff1a\n" + String.valueOf(target.toPath()), "\u76ae\u80a4\u5934\u50cf\u751f\u6210\u5668");
            }
        }
        catch (IOException | IllegalArgumentException exception) {
            Controllers.dialog("\u751f\u6210\u5931\u8d25\uff1a" + exception.getMessage(), "\u76ae\u80a4\u5934\u50cf\u751f\u6210\u5668");
        }
    }

    private static String achievementUrl(String block, String title, String line1, String line2) {
        StringBuilder url = new StringBuilder("https://minecraft-api.com/api/achivements/").append(OceanShellPages.achievementSegment(block)).append('/').append(OceanShellPages.achievementSegment(title)).append('/').append(OceanShellPages.achievementSegment(line1));
        if (!line2.isBlank()) {
            url.append('/').append(OceanShellPages.achievementSegment(line2));
        }
        return url.toString();
    }

    private static String achievementSegment(String value) {
        return URLEncoder.encode(value.trim().replace(" ", ".."), StandardCharsets.UTF_8).replace("+", "%20");
    }

    /**
     * Builds the CRK theme selector while delegating all palette calculation to
     * {@link OceanThemeService}.  The order and row labels intentionally match
     * the Ocean Theme CRK personalization page rather than the PayCat implementation's
     * internal data order.
     */
    private static Node createCrkThemeSelector() {
        List<OceanThemeService.Theme> themes = OceanThemeService.themes();
        ToggleGroup group = new ToggleGroup();
        GridPane grid = new GridPane();
        grid.getStyleClass().add("ocean-crk-theme-grid");
        grid.setHgap(2.0);
        grid.setVgap(0.0);
        grid.setMaxWidth(Double.MAX_VALUE);

        ColumnConstraints labelColumn = new ColumnConstraints();
        grid.getColumnConstraints().add(labelColumn);
        for (int column = 0; column < 5; column++) {
            ColumnConstraints choiceColumn = new ColumnConstraints();
            choiceColumn.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(choiceColumn);
        }
        for (int row = 0; row < 3; row++) {
            RowConstraints constraints = new RowConstraints(30.0, 30.0, 30.0);
            grid.getRowConstraints().add(constraints);
        }

        Label normalLabel = new Label("主题");
        normalLabel.getStyleClass().add("ocean-crk-theme-label");
        GridPane.setMargin(normalLabel, new Insets(0.0, 20.0, 0.0, 0.0));
        grid.add(normalLabel, 0, 0);

        int[][] ids = {
                {0, 1, 2, 3, 4},
                {5, 12, 6, 7, 13},
                {8, 9, 10, 11, 14}
        };
        List<RadioButton> buttons = new ArrayList<>();
        for (int row = 0; row < ids.length; row++) {
            for (int column = 0; column < ids[row].length; column++) {
                int id = ids[row][column];
                OceanThemeService.Theme theme = themes.stream()
                        .filter(candidate -> candidate.id() == id)
                        .findFirst()
                        .orElse(null);
                if (theme == null) {
                    continue;
                }
                RadioButton choice = new RadioButton(theme.name());
                choice.setToggleGroup(group);
                choice.setUserData(id);
                choice.setFocusTraversable(false);
                choice.getStyleClass().add("ocean-crk-theme-radio");
                choice.setMaxWidth(Double.MAX_VALUE);
                String tooltip = OceanShellPages.themeTooltip(id);
                if (!tooltip.isBlank()) {
                    choice.setTooltip(new Tooltip(tooltip));
                }
                choice.setOnAction(event -> {
                    OceanThemeService.applyTheme(id);
                    OceanAnimations.playSelection(choice);
                    // The custom panel is controlled by the selected toggle,
                    // so no page/node reconstruction is needed here.
                });
                buttons.add(choice);
                grid.add(choice, column + 1, row);
            }
        }

        int selectedId = Math.max(0, Math.min(OceanThemeService.currentThemeId(), 14));
        for (RadioButton button : buttons) {
            if (Integer.valueOf(selectedId).equals(button.getUserData())) {
                button.setSelected(true);
                break;
            }
        }

        GridPane custom = OceanShellPages.createCrkCustomThemePanel(group);
        VBox content = new VBox(9.0, grid, custom);
        content.getStyleClass().add("ocean-crk-theme-selector");
        return content;
    }

    private static GridPane createCrkCustomThemePanel(ToggleGroup group) {
        GridPane panel = new GridPane();
        panel.getStyleClass().add("ocean-crk-custom-panel");
        panel.setHgap(10.0);
        panel.setVgap(4.0);
        panel.setMaxWidth(Double.MAX_VALUE);
        for (int column = 0; column < 6; column++) {
            ColumnConstraints constraints = new ColumnConstraints();
            if (column == 0 || column == 3) {
                constraints.setMinWidth(48.0);
            } else if (column == 1 || column == 4) {
                constraints.setHgrow(Priority.ALWAYS);
            } else {
                constraints.setMinWidth(42.0);
            }
            panel.getColumnConstraints().add(constraints);
        }

        Slider hue = OceanShellPages.crkSlider(0.0, 360.0, OceanThemeService.customHue());
        Slider saturation = OceanShellPages.crkSlider(0.0, 100.0, OceanThemeService.customSaturation());
        Slider delta = OceanShellPages.crkSlider(0.0, 180.0, OceanThemeService.customDelta());
        Slider light = OceanShellPages.crkSlider(0.0, 40.0, OceanThemeService.customLight());
        Label hueValue = new Label();
        Label saturationValue = new Label();
        Label deltaValue = new Label();
        Label lightValue = new Label();
        hueValue.getStyleClass().add("ocean-crk-slider-value");
        saturationValue.getStyleClass().add("ocean-crk-slider-value");
        deltaValue.getStyleClass().add("ocean-crk-slider-value");
        lightValue.getStyleClass().add("ocean-crk-slider-value");

        OceanShellPages.addCrkSlider(panel, 0, 0, "色调", hue, hueValue, "°");
        OceanShellPages.addCrkSlider(panel, 3, 0, "饱和度", saturation, saturationValue, "%");
        OceanShellPages.addCrkSlider(panel, 0, 1, "色调渐变", delta, deltaValue, "");
        OceanShellPages.addCrkSlider(panel, 3, 1, "亮度", light, lightValue, "");

        Runnable refresh = () -> {
            hueValue.setText(Integer.toString((int) hue.getValue()) + "°");
            saturationValue.setText(Integer.toString((int) saturation.getValue()) + "%");
            int deltaValueInt = (int) delta.getValue() - 90;
            deltaValue.setText(deltaValueInt == 0 ? "0" : (deltaValueInt > 0 ? "+" : "") + deltaValueInt);
            int lightValueInt = (int) light.getValue() - 20;
            lightValue.setText(lightValueInt == 0 ? "0" : (lightValueInt > 0 ? "+" : "") + lightValueInt);
            boolean visible = group.getSelectedToggle() != null
                    && Integer.valueOf(14).equals(group.getSelectedToggle().getUserData());
            panel.setVisible(visible);
            panel.setManaged(visible);
        };

        group.selectedToggleProperty().addListener((observable, oldToggle, newToggle) -> refresh.run());
        OceanShellPages.installCustomThemeSlider(hue, "hue", group, refresh);
        OceanShellPages.installCustomThemeSlider(saturation, "saturation", group, refresh);
        OceanShellPages.installCustomThemeSlider(delta, "delta", group, refresh);
        OceanShellPages.installCustomThemeSlider(light, "light", group, refresh);
        refresh.run();
        return panel;
    }

    private static void installCustomThemeSlider(Slider slider, String key,
                                                  ToggleGroup group, Runnable refresh) {
        boolean[] previewPending = {false};
        slider.valueProperty().addListener((observable, oldValue, value) -> {
            if (!OceanShellPages.isCustomTheme(group)) {
                return;
            }
            if (slider.isValueChanging()) {
                previewPending[0] = true;
                OceanThemeService.previewCustomValue(key, value.intValue());
            } else {
                previewPending[0] = false;
                OceanThemeService.setCustomValue(key, value.intValue());
            }
            refresh.run();
        });
        slider.valueChangingProperty().addListener((observable, oldValue, changing) -> {
            if (!changing && previewPending[0] && OceanShellPages.isCustomTheme(group)) {
                previewPending[0] = false;
                OceanThemeService.setCustomValue(key, (int) slider.getValue());
                refresh.run();
            }
        });
    }

    private static Slider crkSlider(double min, double max, double value) {
        Slider slider = new Slider(min, max, value);
        slider.setMaxWidth(Double.MAX_VALUE);
        slider.setBlockIncrement(1.0);
        slider.setMajorTickUnit((max - min) / 4.0);
        slider.setMinorTickCount(3);
        slider.getStyleClass().add("ocean-crk-custom-slider");
        return slider;
    }

    private static void addCrkSlider(GridPane panel, int column, int row, String labelText,
                                     Slider slider, Label value, String suffix) {
        Label label = new Label(labelText);
        label.getStyleClass().add("ocean-crk-custom-label");
        panel.add(label, column, row);
        panel.add(slider, column + 1, row);
        panel.add(value, column + 2, row);
        value.setText(suffix);
    }

    private static boolean isCustomTheme(ToggleGroup group) {
        return group.getSelectedToggle() != null
                && Integer.valueOf(14).equals(group.getSelectedToggle().getUserData());
    }

    private static String themeTooltip(int id) {
        return switch (id) {
            case 5 -> "灰色是个谎言";
            case 12 -> "滑稽树上滑稽果，滑稽树下你和我";
            case 6 -> "99 次重逢的喜悦";
            case 7 -> "072 101 108 112 032 068 101 118";
            case 13 -> "这就是传说中的欧皇了吧";
            case 10 -> "进行一次正版登录，支持正版游戏！";
            case 11 -> "右键打开解密游戏入口";
            default -> "";
        };
    }

    private static Node createPersonalizationPage() {
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");
        Slider opacity = new Slider(40.0, 100.0, 100.0);
        opacity.setMaxWidth(Double.MAX_VALUE);
        opacity.valueProperty().addListener((observable, oldValue, newValue) -> Controllers.getStage().setOpacity(newValue.doubleValue() / 100.0));
        GridPane basics = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(basics, 0, "\u4e0d\u900f\u660e\u5ea6", opacity, null);
        CheckBox showOceanIcon = OceanShellPages.check("\u6253\u5f00\u542f\u52a8\u5668\u65f6\u663e\u793a Ocean Theme \u56fe\u6807", true);
        VBox basicBody = new VBox(12.0, basics, OceanShellPages.createBrightnessSelector(),
                OceanShellPages.createCrkThemeSelector(), showOceanIcon);
        basicBody.getStyleClass().add("ocean-crk-basic-body");
        body.getChildren().add(OceanShellPages.card("\u57fa\u7840", basicBody));
        GridPane fonts = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(fonts, 0, "\u5168\u5c40", OceanShellPages.combo("\u9ed8\u8ba4"), null);
        OceanShellPages.addFormRow(fonts, 1, "MOTD", OceanShellPages.combo("\u9ed8\u8ba4"), null);
        body.getChildren().add(OceanShellPages.card("\u5b57\u4f53", fonts));
        VBox hmclExtras = new VBox(8.0,
                OceanShellPages.check("\u9501\u5b9a\u542f\u52a8\u5668\u5927\u5c0f", false),
                OceanShellPages.check("\u5728\u542f\u52a8\u6e38\u620f\u65f6\u663e\u793a\u201c\u4f60\u77e5\u9053\u5417\u201d", true),
                OceanShellPages.check("\u9ad8\u7ea7\u6750\u8d28", false));
        body.getChildren().add(OceanShellPages.card("HMCL CE \u6269\u5c55", hmclExtras));
        CheckBox colorfulBackground = OceanShellPages.check("\u53e0\u52a0\u5f69\u8272\u80cc\u666f", true);
        colorfulBackground.selectedProperty().addListener((observable, oldValue, selected) ->
                SettingsManager.settings().backgroundOpacityProperty().set(selected ? 1.0 : 0.82));
        JFXButton openBackground = OceanShellPages.outlineButton("\u6253\u5f00\u6587\u4ef6\u5939");
        openBackground.setOnAction(event -> OceanShellPages.openThemeFolder("backgrounds"));
        JFXButton refreshBackground = OceanShellPages.outlineButton("\u5237\u65b0\u80cc\u666f\u5185\u5bb9");
        refreshBackground.setOnAction(event -> OceanShellPages.refreshThemeFolder("backgrounds"));
        VBox background = new VBox(10.0, colorfulBackground, new HBox(15.0, openBackground, refreshBackground));
        body.getChildren().add(OceanShellPages.card("\u80cc\u666f\u56fe\u7247/\u89c6\u9891", background));

        // Ocean Theme keeps music, title-bar, homepage and feature-hiding controls in
        // the same long personalization page.  These controls intentionally
        // use HMCL's own settings where an equivalent exists, while keeping
        // the Ocean Theme layout and interaction vocabulary for the remaining
        // launcher-shell options.
        Slider musicVolume = new Slider(0.0, 100.0, 80.0);
        musicVolume.setMaxWidth(Double.MAX_VALUE);
        musicVolume.valueProperty().addListener((observable, oldValue, value) ->
                oceanMusicVolume = value.doubleValue() / 100.0);
        GridPane musicControls = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(musicControls, 0, "\u97f3\u91cf", musicVolume, null);
        VBox musicToggles = new VBox(7.0,
                OceanShellPages.check("\u968f\u673a\u64ad\u653e", false),
                OceanShellPages.check("\u542f\u52a8\u5668\u542f\u52a8\u65f6\u81ea\u52a8\u64ad\u653e", false),
                OceanShellPages.check("\u8fdb\u5165\u6e38\u620f\u65f6\u7ee7\u7eed\u64ad\u653e", false),
                OceanShellPages.check("\u8fdb\u5165\u6e38\u620f\u65f6\u6682\u505c\u64ad\u653e", true));
        JFXButton openMusic = OceanShellPages.outlineButton("\u6253\u5f00\u6587\u4ef6\u5939");
        openMusic.setOnAction(event -> OceanShellPages.openThemeFolder("music"));
        JFXButton refreshMusic = OceanShellPages.outlineButton("\u5237\u65b0\u80cc\u666f\u97f3\u4e50");
        refreshMusic.setOnAction(event -> OceanShellPages.refreshThemeFolder("music"));
        VBox musicBody = new VBox(12.0, musicControls, musicToggles, new HBox(15.0, openMusic, refreshMusic));
        body.getChildren().add(OceanShellPages.card("\u80cc\u666f\u97f3\u4e50", musicBody));

        ToggleGroup titleMode = new ToggleGroup();
        RadioButton titleNone = OceanShellPages.radio("\u65e0", titleMode);
        RadioButton titleDefault = OceanShellPages.radio("\u9ed8\u8ba4", titleMode);
        RadioButton titleTextMode = OceanShellPages.radio("\u6587\u672c", titleMode);
        RadioButton titleImageMode = OceanShellPages.radio("\u56fe\u7247", titleMode);
        titleDefault.setSelected(true);
        HBox titleModes = new HBox(18.0, titleNone, titleDefault, titleTextMode, titleImageMode);
        TextField titleText = OceanShellPages.field();
        titleText.setPromptText("\u6807\u9898\u6807\u8bed");
        titleText.setVisible(false);
        titleText.setManaged(false);
        JFXButton titleImage = OceanShellPages.outlineButton("\u9009\u62e9\u56fe\u7247");
        titleImage.setVisible(false);
        titleImage.setManaged(false);
        titleImage.setOnAction(event -> OceanShellPages.chooseTitleBarImage());
        titleMode.selectedToggleProperty().addListener((observable, oldValue, selected) -> {
            boolean textMode = selected == titleTextMode;
            boolean imageMode = selected == titleImageMode;
            titleText.setVisible(textMode);
            titleText.setManaged(textMode);
            titleImage.setVisible(imageMode);
            titleImage.setManaged(imageMode);
            SettingsManager.settings().titleBarTransparentProperty().set(selected == titleNone);
        });
        VBox titleBody = new VBox(11.0, titleModes, titleText, titleImage);
        body.getChildren().add(OceanShellPages.card("\u6807\u9898\u680f", titleBody));

        ComboBox<String> homepageMode = OceanShellPages.combo("\u7a7a\u767d");
        homepageMode.getItems().setAll((String[])new String[]{"\u7a7a\u767d", "\u9884\u8bbe", "\u8bfb\u53d6\u672c\u5730\u6587\u4ef6", "\u8054\u7f51\u66f4\u65b0"});
        TextField homepageUrl = OceanShellPages.field();
        homepageUrl.setPromptText("https://...");
        homepageUrl.setVisible(false);
        homepageUrl.setManaged(false);
        JFXButton homepageFile = OceanShellPages.outlineButton("\u9009\u62e9\u6587\u4ef6");
        homepageFile.setVisible(false);
        homepageFile.setManaged(false);
        homepageFile.setOnAction(event -> OceanShellPages.openThemeFolder("homepage"));
        homepageMode.setOnAction(event -> {
            String value = homepageMode.getValue();
            boolean network = "\u8054\u7f51\u66f4\u65b0".equals(value);
            boolean local = "\u8bfb\u53d6\u672c\u5730\u6587\u4ef6".equals(value);
            homepageUrl.setVisible(network);
            homepageUrl.setManaged(network);
            homepageFile.setVisible(local);
            homepageFile.setManaged(local);
        });
        GridPane homepage = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(homepage, 0, "\u6a21\u5f0f", homepageMode, null);
        homepage.add(homepageUrl, 1, 1);
        homepage.add(homepageFile, 1, 2);
        body.getChildren().add(OceanShellPages.card("\u4e3b\u9875", homepage));

        Label hideDescription = new Label("\u4f60\u53ef\u4ee5\u9690\u85cf\u4e0d\u9700\u8981\u7684\u9875\u9762\u6216\u5173\u95ed\u7279\u5b9a\u529f\u80fd\u3002\u5728\u4efb\u610f\u754c\u9762\u6309 F12 \u53ef\u4ee5\u6682\u65f6\u663e\u793a\u88ab\u9690\u85cf\u7684\u529f\u80fd\u3002");
        hideDescription.setWrapText(true);
        GridPane hideGrid = new GridPane();
        hideGrid.setHgap(15.0);
        hideGrid.setVgap(7.0);
        String[] hideNames = {"\u4e0b\u8f7d", "\u8bbe\u7f6e", "\u66f4\u591a", "\u542f\u52a8", "Java", "\u7ba1\u7406", "\u8bed\u8a00", "\u6742\u9879", "\u66f4\u65b0", "\u5173\u4e8e", "\u53cd\u9988", "\u65e5\u5fd7", "\u767e\u5b9d\u7bb1"};
        for (int index = 0; index < hideNames.length; ++index) {
            CheckBox hidden = OceanShellPages.check(hideNames[index], false);
            hideGrid.add(hidden, index % 4, index / 4);
        }
        VBox hiddenBody = new VBox(12.0, hideDescription, hideGrid);
        body.getChildren().add(OceanShellPages.card("\u529f\u80fd\u9690\u85cf", hiddenBody));
        return OceanShellPages.scroll(body);
    }

    static List<SupportedLocale> availableLauncherLocales() {
        return List.copyOf(SupportedLocale.getSupportedLocales());
    }

    private static Node createLanguagePage() {
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");

        ComboBox<SupportedLocale> launcherLanguage = new ComboBox<>();
        launcherLanguage.getItems().setAll(OceanShellPages.availableLauncherLocales());
        launcherLanguage.getStyleClass().addAll("ocean-shell-combo", "ocean-language-selector");
        launcherLanguage.setMaxWidth(Double.MAX_VALUE);
        launcherLanguage.setCellFactory(list -> OceanShellPages.localeCell());
        launcherLanguage.setButtonCell(OceanShellPages.localeCell());
        launcherLanguage.valueProperty().bindBidirectional(SettingsManager.settings().languageProperty());

        GridPane language = OceanShellPages.formGrid();
        OceanShellPages.addFormRow(language, 0, "\u542f\u52a8\u5668\u8bed\u8a00", launcherLanguage, null);
        body.getChildren().add(OceanShellPages.card("\u8bed\u8a00", language));
        Label restartHint = new Label("\u8bed\u8a00\u66f4\u6539\u5c06\u5728\u91cd\u65b0\u542f\u52a8\u540e\u5b8c\u6574\u751f\u6548\u3002\u6e38\u620f\u8bed\u8a00\u4ecd\u7531\u6bcf\u4e2a\u5b9e\u4f8b\u7684\u542f\u52a8\u914d\u7f6e\u7ba1\u7406\u3002");
        restartHint.setWrapText(true);
        body.getChildren().add(OceanShellPages.card("\u8bf4\u660e", restartHint));
        return OceanShellPages.scroll(body);
    }

    private static Node createBrightnessSelector() {
        Label label = new Label("外观");
        label.getStyleClass().add("ocean-brightness-label");

        ToggleGroup group = new ToggleGroup();
        ToggleButton light = new ToggleButton("浅色");
        ToggleButton dark = new ToggleButton("深色");
        light.setToggleGroup(group);
        dark.setToggleGroup(group);
        light.getStyleClass().add("ocean-brightness-option");
        dark.getStyleClass().add("ocean-brightness-option");
        group.selectToggle(OceanThemeService.isDarkMode() ? dark : light);

        light.setOnAction(event -> {
            group.selectToggle(light);
            OceanThemeService.setDarkMode(false);
        });
        dark.setOnAction(event -> {
            group.selectToggle(dark);
            OceanThemeService.setDarkMode(true);
        });

        HBox choices = new HBox(light, dark);
        choices.getStyleClass().add("ocean-brightness-selector");
        HBox row = new HBox(14.0, label, choices);
        row.getStyleClass().add("ocean-brightness-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static ListCell<SupportedLocale> localeCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(@Nullable SupportedLocale locale, boolean empty) {
                super.updateItem(locale, empty);
                setText(empty || locale == null ? null : locale.getDisplayName(SupportedLocale.DEFAULT));
            }
        };
    }

    private static Node createUpdatePage() {
        VBox body = new VBox(15.0);
        body.getStyleClass().add("ocean-shell-scroll-body");

        CheckBox stableUpdates = OceanShellPages.check("\u63d0\u793a\u6b63\u5f0f\u7248\u66f4\u65b0", false);
        OceanShellPages.bindInverse(stableUpdates, SettingsManager.settings().disableAutoShowUpdateDialogProperty());
        CheckBox previewUpdates = OceanShellPages.check("\u63d0\u793a\u6d4b\u8bd5\u7248\u66f4\u65b0",
                SettingsManager.settings().acceptPreviewUpdateProperty().get());
        previewUpdates.selectedProperty().bindBidirectional(SettingsManager.settings().acceptPreviewUpdateProperty());
        body.getChildren().add(OceanShellPages.card("\u66f4\u65b0\u9009\u9879", new VBox(8.0, stableUpdates, previewUpdates)));

        Label status = new Label("HMCL CE \u5f53\u524d\u672a\u914d\u7f6e\u7ebf\u4e0a\u53d1\u5e03\u6e90\uff0c\u56e0\u6b64\u81ea\u52a8\u66f4\u65b0\u5df2\u5173\u95ed\u3002\u53ef\u4ee5\u4fdd\u7559\u8fd9\u4e9b\u9009\u9879\uff0c\u5f85\u53d1\u5e03\u6e90\u914d\u7f6e\u540e\u7ee7\u7eed\u4f7f\u7528\u3002");
        status.setWrapText(true);
        body.getChildren().add(OceanShellPages.card("\u5f53\u524d\u7248\u672c", new VBox(11.0, status)));
        return OceanShellPages.scroll(body);
    }

    private static Node createLogPage() {
        JFXButton open = OceanShellPages.outlineButton("\u6253\u5f00\u65e5\u5fd7\u6587\u4ef6\u5939");
        open.setOnAction(event -> FXUtils.openFolder(Metadata.HMCL_USER_HOME.resolve("logs")));
        JFXButton export = OceanShellPages.outlineButton("\u5b9a\u4f4d\u6700\u65b0\u65e5\u5fd7");
        export.setOnAction(event -> OceanShellPages.locateLatestLog());
        JFXButton copyDirectory = OceanShellPages.outlineButton("\u590d\u5236\u65e5\u5fd7\u8def\u5f84");
        copyDirectory.setOnAction(event -> FXUtils.copyText(Metadata.HMCL_USER_HOME.resolve("logs").toString()));
        HBox buttons = new HBox(15.0, open, export, copyDirectory);
        buttons.setAlignment(Pos.CENTER_LEFT);
        Label description = new Label("\u4f7f\u7528\u542f\u52a8\u5668\u7684\u6700\u65b0\u65e5\u5fd7\u590d\u73b0\u95ee\u9898\uff0c\u6216\u76f4\u63a5\u5728\u6b64\u5904\u6253\u5f00\u65e5\u5fd7\u76ee\u5f55\u3002");
        description.setWrapText(true);
        return OceanShellPages.messageCard("\u65e5\u5fd7\u64cd\u4f5c", new VBox(11.0, description, buttons));
    }

    private static void locateLatestLog() {
        Path logs = Metadata.HMCL_USER_HOME.resolve("logs");
        try (Stream<Path> files = Files.list(logs);){
            @Nullable Path latest = files.filter(x$0 -> Files.isRegularFile(x$0, new LinkOption[0])).max((left, right) -> {
                try {
                    return Files.getLastModifiedTime(left, new LinkOption[0]).compareTo(Files.getLastModifiedTime(right, new LinkOption[0]));
                }
                catch (IOException ignored) {
                    return 0;
                }
            }).orElse(null);
            if (latest == null) {
                Controllers.dialog("\u5f53\u524d\u6ca1\u6709\u53ef\u7528\u7684\u542f\u52a8\u5668\u65e5\u5fd7\u3002", "\u67e5\u770b\u65e5\u5fd7");
            } else {
                FXUtils.openFolder(latest.getParent());
                Controllers.dialog("\u6700\u65b0\u65e5\u5fd7\uff1a" + String.valueOf(latest.getFileName()), "\u67e5\u770b\u65e5\u5fd7");
            }
        }
        catch (IOException exception) {
            Controllers.dialog("\u65e0\u6cd5\u8bfb\u53d6\u65e5\u5fd7\u76ee\u5f55\uff1a" + exception.getMessage(), "\u67e5\u770b\u65e5\u5fd7");
        }
    }

    private static void showNativeDownload(StackPane host, DownloadPage page, NativeDownload destination) {
        switch (destination.ordinal()) {
            case 0: {
                page.showGameDownloads();
                break;
            }
            case 1: {
                page.showModpackDownloads();
                break;
            }
            case 2: {
                page.showModDownloads();
                break;
            }
            case 3: {
                page.showResourcePackDownloads();
                break;
            }
            case 4: {
                page.showWorldDownloads();
            }
        }
        page.getCenter().getStyleClass().add("ocean-embedded-native");
        OceanShellPages.setContent(host, page.getCenter());
    }

    private static void showDownloadList(StackPane host, DownloadListPage page) {
        page.loadInstance(GameDirectoryManager.getSelectedRepository(), null);
        page.getStyleClass().add("ocean-embedded-native");
        OceanShellPages.setContent(host, page);
    }

    private static VBox sidebar() {
        VBox sidebar = new VBox(2.0);
        sidebar.getStyleClass().add("ocean-shell-sidebar");
        sidebar.setPadding(new Insets(14.0, 7.0, 12.0, 7.0));
        return sidebar;
    }

    private static Label addCategory(VBox sidebar, String title) {
        Label label = new Label(title);
        label.getStyleClass().add("ocean-shell-sidebar-category");
        sidebar.getChildren().add(label);
        return label;
    }

    private static JFXButton addSidebarItem(VBox sidebar, String text, SVG icon, Runnable action, boolean selected) {
        return OceanShellPages.addSidebarItem(sidebar, text, icon.createIcon(19.0), action, selected);
    }

    private static JFXButton addSidebarItem(VBox sidebar, String text, Node graphic, Runnable action, boolean selected) {
        JFXButton button = new JFXButton(text);
        button.getStyleClass().add("ocean-shell-sidebar-item");
        if (selected) {
            button.getStyleClass().add("ocean-shell-sidebar-item-active");
        }
        button.setGraphic(graphic);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> {
            OceanShellPages.selectSidebarItem(sidebar, button);
            action.run();
        });
        sidebar.getChildren().add(button);
        return button;
    }

    private static Node lobbyIcon() {
        SVGPath path = new SVGPath();
        path.setContent("M3.9 12c0-2.3 1.9-4.1 4.1-4.1h4v2H8c-1.1 0-2 .9-2 2.1s.9 2.1 2 2.1h4v2H8c-2.2 0-4.1-1.8-4.1-4.1zm4.1 1h8v-2H8v2zm8-5.1h-4v2h4c1.1 0 2 .9 2 2.1s-.9 2.1-2 2.1h-4v2h4c2.2 0 4.1-1.8 4.1-4.1S18.2 7.9 16 7.9z");
        path.getStyleClass().add("svg");
        double scale = 19.0 / Math.max(path.getLayoutBounds().getWidth(), path.getLayoutBounds().getHeight());
        path.setScaleX(scale);
        path.setScaleY(scale);
        StackPane holder = new StackPane(path);
        holder.setMinSize(19.0, 19.0);
        holder.setPrefSize(19.0, 19.0);
        holder.setMaxSize(19.0, 19.0);
        return holder;
    }

    private static void selectSidebarItem(VBox sidebar, JFXButton selected) {
        for (Node child : sidebar.getChildren()) {
            child.getStyleClass().remove("ocean-shell-sidebar-item-active");
        }
        selected.getStyleClass().add("ocean-shell-sidebar-item-active");
    }

    private static StackPane contentHost() {
        StackPane host = new OceanContentHost();
        host.getStyleClass().add("ocean-shell-content");
        return host;
    }

    private static void setContent(StackPane host, Node content) {
        if (host instanceof OceanContentHost contentHost) {
            contentHost.setContent(content);
        } else {
            OceanAnimations.swapContent(host, content);
        }
    }

    private static ScrollPane scroll(Node content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.getStyleClass().add("ocean-shell-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return scroll;
    }

    private static VBox card(String title, Node ... body) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("ocean-shell-card-title");
        VBox card = new VBox(11.0);
        card.getStyleClass().add("ocean-shell-card");
        card.getChildren().add(titleLabel);
        card.getChildren().addAll((Node[])body);
        return card;
    }

    /** Dedicated dense layout for launcher configuration pages. */
    private static VBox settingsCard(String title, Node ... body) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("ocean-settings-card-title");
        VBox content = new VBox();
        content.getStyleClass().add("ocean-settings-card-content");
        content.getChildren().addAll(body);
        VBox card = new VBox(titleLabel, content);
        card.getStyleClass().add("ocean-settings-card");
        return card;
    }

    private static Node messageCard(String title, String message) {
        Label label = new Label(message);
        label.setWrapText(true);
        VBox body = new VBox(OceanShellPages.card(title, label));
        body.getStyleClass().add("ocean-shell-scroll-body");
        return OceanShellPages.scroll(body);
    }

    private static Node messageCard(String title, Node body) {
        VBox container = new VBox(OceanShellPages.card(title, body));
        container.getStyleClass().add("ocean-shell-scroll-body");
        return OceanShellPages.scroll(container);
    }

    private static TextField field() {
        TextField field = new TextField();
        field.getStyleClass().add("ocean-shell-field");
        field.setMaxWidth(Double.MAX_VALUE);
        return field;
    }

    private static PasswordField passwordField() {
        PasswordField field = new PasswordField();
        field.getStyleClass().add("ocean-shell-field");
        field.setMaxWidth(Double.MAX_VALUE);
        return field;
    }

    private static ComboBox<String> combo(String value) {
        ComboBox<String> combo = new ComboBox<String>();
        combo.getItems().add(value);
        combo.getSelectionModel().select(value);
        combo.getStyleClass().add("ocean-shell-combo");
        combo.setMaxWidth(Double.MAX_VALUE);
        return combo;
    }

    private static GridPane themeSelectors(ComboBox<String> brightness, ComboBox<String> light, ComboBox<String> dark) {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("ocean-theme-selectors");
        grid.setHgap(12.0);
        grid.setAlignment(Pos.CENTER_LEFT);
        for (int column = 0; column < 6; ++column) {
            ColumnConstraints constraints = new ColumnConstraints();
            if (column % 2 == 1) {
                constraints.setHgrow(Priority.ALWAYS);
            }
            grid.getColumnConstraints().add(constraints);
        }
        grid.add(new Label("\u4e3b\u9898"), 0, 0);
        grid.add(brightness, 1, 0);
        grid.add(new Label("\u6d45\u8272\u914d\u8272"), 2, 0);
        grid.add(light, 3, 0);
        grid.add(new Label("\u6df1\u8272\u914d\u8272"), 4, 0);
        grid.add(dark, 5, 0);
        return grid;
    }

    private static GridPane formGrid() {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("ocean-shell-form");
        grid.setHgap(14.0);
        grid.setVgap(10.0);
        ColumnConstraints labels = new ColumnConstraints();
        labels.setMinWidth(80.0);
        ColumnConstraints controls = new ColumnConstraints();
        controls.setHgrow(Priority.ALWAYS);
        ColumnConstraints actions = new ColumnConstraints();
        grid.getColumnConstraints().addAll((ColumnConstraints[])new ColumnConstraints[]{labels, controls, actions});
        return grid;
    }

    private static void addFormRow(GridPane grid, int row, String label, Node control, @Nullable Node action) {
        Label text = new Label(label);
        text.setAlignment(Pos.CENTER_LEFT);
        GridPane.setHgrow(control, Priority.ALWAYS);
        grid.add(text, 0, row);
        grid.add(control, 1, row);
        if (action != null) {
            grid.add(action, 2, row);
        }
    }

    private static JFXButton outlineButton(String text) {
        JFXButton button = new JFXButton(text);
        button.getStyleClass().add("ocean-outline-button");
        button.setMinHeight(35.0);
        OceanAnimations.installButtonPress(button);
        return button;
    }

    private static JFXButton pluginActionButton(String text) {
        JFXButton button = OceanShellPages.outlineButton(text);
        button.getStyleClass().add("ocean-plugin-action-button");
        button.setPadding(Insets.EMPTY);
        button.setStyle("-fx-padding: 0;");
        button.setMinHeight(30.0);
        button.setPrefHeight(30.0);
        button.setMaxHeight(30.0);
        button.setMinWidth(48.0);
        button.setPrefWidth(48.0);
        return button;
    }

    private static String failureMessage(@Nullable Throwable exception) {
        if (exception == null) {
            return "未知错误";
        }
        Throwable cause = exception;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        String message = cause.getMessage();
        return message == null || message.isBlank() ? cause.getClass().getSimpleName() : message;
    }

    private static JFXButton textButton(String text) {
        JFXButton button = new JFXButton(text);
        button.getStyleClass().add("ocean-text-button");
        OceanAnimations.installButtonPress(button);
        return button;
    }

    private static JFXButton iconButton(SVG icon, String styleClass) {
        JFXButton button = new JFXButton();
        button.getStyleClass().add(styleClass);
        button.setGraphic(icon.createIcon(20.0));
        OceanAnimations.installIconButtonPress(button);
        return button;
    }

    private static CheckBox check(String text, boolean selected) {
        CheckBox box = new CheckBox(text);
        box.setSelected(selected);
        box.getStyleClass().add("ocean-shell-check");
        return box;
    }

    private static enum ProfileType {
        MICROSOFT,
        AUTHLIB_INJECTOR,
        OFFLINE;

    }

    @NotNullByDefault
    private static enum NativeDownload {
        GAME,
        MODPACK,
        MOD,
        RESOURCE_PACK,
        WORLD;

    }

    private record ServerStatusResponse(boolean online, @Nullable Players players, @Nullable VersionInfo version, @Nullable Motd motd) {

        private record Players(int online, int max) {
        }

        private record VersionInfo(@Nullable String name) {
        }

        private record Motd(@Nullable List<String> clean) {
        }
    }
}
