/*
 * Decompiled with CFR 0.152.
 */
package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXButton;
import dev.hmclce.oceantheme.OceanAnimations;
import dev.hmclce.oceantheme.animation.OceanWindowCorners;
import dev.hmclce.oceantheme.OceanSection;
import dev.hmclce.oceantheme.OceanShellPage;
import dev.hmclce.oceantheme.OceanShellPages;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.IOException;
import java.lang.reflect.Field;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import javafx.util.Duration;
import javax.imageio.ImageIO;
import org.jackhuang.hmcl.theme.Themes;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.animation.TransitionPane;
import org.jackhuang.hmcl.ui.construct.TabControl;
import org.jackhuang.hmcl.ui.construct.TabHeader;
import org.jackhuang.hmcl.ui.construct.Navigator;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.jackhuang.hmcl.ui.decorator.DecoratorAnimatedPage;
import org.jackhuang.hmcl.ui.main.LauncherSettingsPage;
import org.jackhuang.hmcl.ui.main.PluginManagementPage;
import org.jackhuang.hmcl.ui.main.RootPage;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

@NotNullByDefault
public final class OceanThemeInstaller {
    private static final String THEME_ROOT_CLASS = "ocean-theme-root";
    private static final String PAGE_CLASS = "ocean-page";
    private static final String DARK_CLASS = "ocean-dark";
    private static final String LIGHT_CLASS = "ocean-light";
    static final String SECTION_KEY = "dev.hmclce.oceantheme.section";
    private static final String TITLE_THEME_IMAGE_ID = "ocean-title-theme-image";
    private static final String INSTALL_MARKER_KEY = OceanThemeInstaller.class.getName() + ".installed";
    private static final String INSTALL_TASK_MARKER_KEY = OceanThemeInstaller.class.getName() + ".installTaskScheduled";
    private static final String ORIGINAL_TITLE_KEY = OceanThemeInstaller.class.getName() + ".originalTitle";
    private static final String MODE_CONTROL_KEY = OceanThemeInstaller.class.getName() + ".modeControl";
    private static final String WINDOW_BUTTON_STATE_KEY = OceanThemeInstaller.class.getName() + ".windowButtonState";
    private static final String ORIGINAL_TITLE_ICON_STYLE_KEY = OceanThemeInstaller.class.getName() + ".originalTitleIconStyle";
    private static final String ORIGINAL_TITLE_LABEL_STYLE_KEY = OceanThemeInstaller.class.getName() + ".originalTitleLabelStyle";
    private static final String FORCED_TITLE_ICON_STYLE = "ocean-forced-title-icon";
    private static final String FORCED_TITLE_LABEL_STYLE = "ocean-forced-title-label";
    private static final String WINDOW_BUTTON_STYLE = "ocean-window-button";
    private static final String STYLESHEET = OceanThemeInstaller.stylesheetUrl();
    private static final String MODE_FILE = "interface-mode.txt";
    private static final String MODE_CONTROL_STYLE = "ocean-interface-mode-control";
    private static final String MODE_BUTTON_STYLE = "ocean-interface-mode-button";
    private static final String PLUGIN_ID = "dev.hmclce.oceantheme";
    private static final List<HBox> MODE_CONTROLS = new ArrayList<>();
    private static Path modeFile;
    private static Mode mode = Mode.OCEAN;

    private enum Mode {
        OCEAN,
        NATIVE
    }

    private record WindowButtonState(
            HBox group,
            Node helpButton,
            Pos alignment,
            Insets padding,
            double spacing,
            double minHeight,
            double prefHeight,
            double maxHeight) {
    }

    private OceanThemeInstaller() {
    }

    /**
     * Initializes the persistent interface preference before the decorator
     * skin is constructed.  The plugin SDK gives each plugin a private data
     * directory, so this setting follows the launcher instance in both
     * portable and installed deployments.
     */
    public static void initialize(Path dataDirectory) {
        modeFile = dataDirectory.resolve(MODE_FILE);
        try {
            Files.createDirectories(dataDirectory);
            if (Files.isRegularFile(modeFile)) {
                String value = Files.readString(modeFile, StandardCharsets.UTF_8).trim();
                mode = "native".equalsIgnoreCase(value) ? Mode.NATIVE : Mode.OCEAN;
            }
        } catch (IOException | RuntimeException exception) {
            System.err.println("[Ocean Theme] Could not read interface mode: " + exception);
            mode = Mode.OCEAN;
        }
    }

    public static boolean isOceanMode() {
        return mode == Mode.OCEAN;
    }

    public static void toggleMode() {
        OceanThemeInstaller.setMode(OceanThemeInstaller.isOceanMode() ? Mode.NATIVE : Mode.OCEAN);
    }

    private static void setMode(Mode target) {
        mode = target;
        if (modeFile != null) {
            try {
                Files.createDirectories(modeFile.getParent());
                Files.writeString(modeFile, target == Mode.OCEAN ? "ocean\n" : "native\n", StandardCharsets.UTF_8);
            } catch (IOException | RuntimeException exception) {
                System.err.println("[Ocean Theme] Could not save interface mode: " + exception);
            }
        }
        Runnable apply = () -> {
            if (target == Mode.OCEAN) {
                OceanThemeInstaller.installCurrentDecorator();
                OceanShellPages.resetInitialPageMarker();
                OceanShellPages.showInitialPage();
            } else {
                OceanToolboxEffects.stopAll();
                OceanThemeInstaller.restoreCurrentDecorator();
            }
            OceanThemeInstaller.refreshModeControls();
        };
        if (Platform.isFxApplicationThread()) {
            apply.run();
        } else {
            Platform.runLater(apply);
        }
    }

    /** Returns the initialized launcher decorator, or {@code null} during startup and shutdown. */
    @Nullable
    private static Decorator currentDecorator() {
        try {
            return Controllers.getDecorator();
        } catch (NullPointerException ignored) {
            return null;
        }
    }

    /** Preserves the attached stage title once and applies the Ocean product title. */
    private static void rememberAndApplyStageTitle(Decorator decorator) {
        @Nullable Stage stage = decorator.getStage();
        if (stage == null) {
            return;
        }
        decorator.getRoot().getProperties().putIfAbsent(ORIGINAL_TITLE_KEY, stage.getTitle());
        stage.setTitle("HMCL CE");
    }

    public static void installCurrentDecorator() {
        @Nullable Decorator decorator = OceanThemeInstaller.currentDecorator();
        if (decorator != null) {
            OceanThemeInstaller.installDecorator(decorator);
        }
    }

    /** Restores the host's native HMCL presentation after switching modes. */
    public static void restoreCurrentDecorator() {
        @Nullable Decorator decorator = OceanThemeInstaller.currentDecorator();
        if (decorator != null) {
            OceanThemeInstaller.restoreDecorator(decorator);
        }
    }

    public static void installDecorator(Decorator decorator) {
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }
        Parent root = decorator.getRoot();
        OceanThemeInstaller.rememberAndApplyStageTitle(decorator);
        OceanThemeInstaller.addStyleClass(root, THEME_ROOT_CLASS);
        OceanThemeInstaller.updateBrightnessClass(decorator, OceanThemeService.isDarkMode());
        /*
         * MainWindowPane is mixed into its constructor, while the plugin
         * lifecycle also installs the current decorator.  Both paths can run
         * for the same window, so keep the listener and deferred setup on the
         * stable root. Apart from avoiding duplicate callbacks this
         * also prevents two initial-page navigations from racing each other.
         */
        root.getProperties().putIfAbsent(INSTALL_MARKER_KEY, Boolean.TRUE);
        if (!root.getStylesheets().contains(STYLESHEET)) {
            root.getStylesheets().add(STYLESHEET);
        }
        OceanThemeService.applyToDecorator(decorator);
        if (root.getProperties().putIfAbsent(INSTALL_TASK_MARKER_KEY, Boolean.TRUE) == null) {
            Platform.runLater(() -> {
                OceanThemeInstaller.rememberAndApplyStageTitle(decorator);
                OceanThemeInstaller.removeHelpButton(decorator);
                OceanShellPages.showInitialPage();
                OceanThemeInstaller.refreshBrightnessAfterThemeLoad(decorator, 180.0);
                OceanThemeInstaller.refreshBrightnessAfterThemeLoad(decorator, 700.0);
                OceanThemeInstaller.scheduleTestSnapshot(decorator);
                OceanWindowCorners.apply(decorator.getRoot());
            });
        }
    }

    private static void restoreDecorator(Decorator decorator) {
        Parent root = decorator.getRoot();
        OceanDialogSupport.restoreTree(root);
        OceanLoadingSupport.restoreTree(root);
        Navigator navigator = OceanThemeInstaller.findNavigator(decorator);
        if (navigator.getCurrentPage() instanceof OceanShellPage) {
            navigator.clear();
        }

        root.getProperties().remove(INSTALL_MARKER_KEY);
        root.getProperties().remove(INSTALL_TASK_MARKER_KEY);
        OceanShellPages.resetInitialPageMarker();
        OceanThemeInstaller.restoreTitleBarColors(decorator);
        OceanThemeInstaller.restoreWindowButtons(decorator);
        OceanThemeInstaller.stripOceanClasses(root);
        OceanThemeService.clearDecorator(decorator);
        OceanWindowCorners.restore(root);
        root.getStylesheets().remove(STYLESHEET);
        Object originalTitle = root.getProperties().get(ORIGINAL_TITLE_KEY);
        @Nullable Stage stage = decorator.getStage();
        if (stage != null && originalTitle instanceof String title && !title.isBlank()) {
            stage.setTitle(title);
        }
    }

    private static void stripOceanClasses(Node node) {
        node.getStyleClass().removeIf(style -> style.startsWith("ocean-"));
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                OceanThemeInstaller.stripOceanClasses(child);
            }
        }
    }

    /** Returns the navigation stack owned by the current HMCL CE decorator. */
    static Navigator findNavigator(Decorator decorator) {
        return decorator.getNavigator();
    }

    @Nullable
    static Node currentPage(Decorator decorator) {
        Navigator navigator = OceanThemeInstaller.findNavigator(decorator);
        try {
            return navigator.getCurrentPage();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    /** Replaces the current Ocean shell without growing the navigator history. */
    static void navigateShell(Decorator decorator, OceanShellPage page) {
        TransitionPane.AnimationProducer animation = OceanAnimations.shellNavigation();
        decorator.getNavigator().replace(
                page,
                animation,
                Duration.millis(500.0),
                javafx.animation.Interpolator.LINEAR);
    }

    private static void installModeControl(PluginManagementPage page) {
        Object existing = page.getProperties().get(MODE_CONTROL_KEY);
        if (existing instanceof HBox box) {
            OceanThemeInstaller.updateModeControl(box);
            return;
        }

        Label label = new Label();
        JFXButton button = new JFXButton();
        button.getStyleClass().add(MODE_BUTTON_STYLE);
        button.setOnAction(event -> OceanThemeInstaller.toggleMode());
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        HBox box = new HBox(10.0, label, spacer, button);
        box.getStyleClass().add(MODE_CONTROL_STYLE);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(8.0, 10.0, 8.0, 10.0));
        page.getProperties().put(MODE_CONTROL_KEY, box);
        MODE_CONTROLS.add(box);
        int insertionIndex = Math.min(1, page.getChildren().size());
        page.getChildren().add(insertionIndex, box);
        OceanThemeInstaller.updateModeControl(box);
    }

    private static void updateModeControl(HBox box) {
        if (box.getChildren().size() < 3) {
            return;
        }
        Node labelNode = box.getChildren().get(0);
        Node buttonNode = box.getChildren().get(2);
        if (labelNode instanceof Label label) {
            label.setText(OceanThemeInstaller.isOceanMode() ? "界面模式：Ocean Theme" : "界面模式：原生 HMCL CE");
            label.setStyle(OceanThemeInstaller.isOceanMode() ? "" : "-fx-font-weight: bold; -fx-text-fill: #244b6b;");
        }
        if (buttonNode instanceof JFXButton button) {
            button.setText(OceanThemeInstaller.isOceanMode() ? "切换到原生 HMCL CE" : "切换到 Ocean Theme");
            button.setStyle(OceanThemeInstaller.isOceanMode()
                    ? ""
                    : "-fx-background-color: #2f86df; -fx-background-radius: 4; -fx-text-fill: white;");
        }
        box.setStyle(OceanThemeInstaller.isOceanMode() ? "" : "-fx-background-color: #eef6fc; -fx-border-color: #9bc4e3; -fx-border-radius: 5; -fx-background-radius: 5;");
    }

    private static void refreshModeControls() {
        MODE_CONTROLS.removeIf(box -> box.getScene() == null && !box.isManaged());
        for (HBox box : List.copyOf(MODE_CONTROLS)) {
            OceanThemeInstaller.updateModeControl(box);
        }
    }

    public static void installAnimatedPage(DecoratorAnimatedPage page) {
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }
        OceanThemeInstaller.addStyleClass(page, PAGE_CLASS);
        OceanThemeInstaller.addStyleClass(page.getLeft(), "ocean-sidebar");
        OceanThemeInstaller.addStyleClass(page.getCenter(), "ocean-content");
        if (page instanceof RootPage) {
            OceanThemeInstaller.addStyleClass(page, "ocean-root-page");
            OceanThemeInstaller.setPreferredWidth(page.getLeft(), 280.0);
        } else if (page instanceof LauncherSettingsPage) {
            OceanThemeInstaller.addStyleClass(page, "ocean-settings-page");
        }
    }

    public static void decorateNavigationBar(Node navigationNode, Decorator decorator, @Nullable String title, @Nullable Node titleNode) {
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }
        if (!(navigationNode instanceof BorderPane) && !(navigationNode instanceof HBox)) {
            return;
        }
        OceanThemeInstaller.addStyleClass(navigationNode, "ocean-navigation-bar");
        OceanThemeInstaller.forceNavigationBarColors(navigationNode);

        @Nullable OceanSection activeSection = OceanThemeInstaller.findSection(decorator, title, titleNode);
        /*
         * Native pages (game list, settings sub-pages, wizards, etc.) have a
         * real back/title/refresh row created by MainWindowPane. Keep that row
         * intact.  Only the Ocean Theme shell pages get the tabbed header; this avoids
         * replacing the native controls with a header that has no way back.
         */
        if (activeSection == null || !OceanThemeInstaller.isCurrentShellPage(decorator)) {
            return;
        }

        /* CRK uses a 1* / Auto / 1* title grid, so the tab strip is centred
         * against the whole window instead of the space remaining after the
         * launcher brand. MainWindowPane reserves the 72px window-button area
         * outside this navigation node; offset by half of it to recover the
         * same whole-window centre. */
        ImageView titleThemeImage = OceanThemeInstaller.createTitleThemeImage(decorator);
        HBox brand = OceanThemeInstaller.createBrand();
        HBox tabs = OceanThemeInstaller.createTabs(decorator, activeSection);
        tabs.setTranslateX(36.0);
        StackPane titleLayout = new StackPane(titleThemeImage, brand, tabs);
        titleLayout.getStyleClass().add("ocean-title-layout");
        titleThemeImage.fitWidthProperty().bind(titleLayout.widthProperty());
        StackPane.setAlignment(titleThemeImage, Pos.CENTER);
        StackPane.setAlignment(brand, Pos.CENTER_LEFT);
        StackPane.setAlignment(tabs, Pos.CENTER);

        if (navigationNode instanceof BorderPane navigationBar) {
            navigationBar.setLeft(null);
            navigationBar.setRight(null);
            navigationBar.setCenter(titleLayout);
        } else if (navigationNode instanceof HBox navigationBar) {
            titleLayout.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(titleLayout, javafx.scene.layout.Priority.ALWAYS);
            navigationBar.getChildren().setAll(titleLayout);
        }
    }

    /// Creates title artwork from decorator-published metadata or the persistent selection before publication.
    private static ImageView createTitleThemeImage(Decorator decorator) {
        ImageView imageView = new ImageView();
        imageView.setId(TITLE_THEME_IMAGE_ID);
        imageView.getStyleClass().add("ocean-title-theme-image");
        imageView.setMouseTransparent(true);
        imageView.setManaged(false);
        imageView.setPreserveRatio(false);
        imageView.setSmooth(true);
        imageView.setFitHeight(48.0);
        @Nullable OceanThemeService.TitleImageState publishedState =
                OceanThemeService.publishedTitleImageState(decorator.getRoot());
        if (publishedState == null) {
            OceanThemeInstaller.updateTitleThemeImage(
                    imageView, OceanThemeService.currentThemeId(), OceanThemeService.currentTitleImageOpacity());
        } else {
            OceanThemeInstaller.updateTitleThemeImage(
                    imageView, publishedState.imageId(), publishedState.opacity());
        }
        return imageView;
    }

    /// Refreshes every installed title artwork view with resolved palette image metadata.
    static void refreshTitleThemeImages(Decorator decorator, int themeId, double opacity) {
        for (Node node : decorator.getRoot().lookupAll("#" + TITLE_THEME_IMAGE_ID)) {
            if (node instanceof ImageView imageView) {
                OceanThemeInstaller.updateTitleThemeImage(imageView, themeId, opacity);
            }
        }
    }

    /// Resolves supported OpenPCL title artwork, reuses matching decoded images, and applies palette opacity.
    static void updateTitleThemeImage(ImageView imageView, int themeId, double opacity) {
        @Nullable URL resource = (themeId >= 5 && themeId <= 13) || themeId == 42
                ? OceanThemeInstaller.class.getResource("themes/" + themeId + ".png")
                : null;
        if (resource == null) {
            imageView.setImage(null);
            imageView.setVisible(false);
            return;
        }
        String resourceUrl = resource.toExternalForm();
        @Nullable Image currentImage = imageView.getImage();
        @Nullable String currentImageUrl = currentImage == null ? null : currentImage.getUrl();
        if (!resourceUrl.equals(currentImageUrl)) {
            imageView.setImage(new Image(resourceUrl, false));
        }
        imageView.setOpacity(opacity);
        imageView.setVisible(true);
    }

    private static HBox createBrand() {
        Label brand = new Label("HMCL CE");
        brand.getStyleClass().add("ocean-brand-label");
        brand.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        HBox container = new HBox(brand);
        container.getStyleClass().add("ocean-brand");
        container.setAlignment(Pos.CENTER_LEFT);
        container.setPadding(new Insets(0.0, 0.0, 0.0, 19.0));
        OceanThemeInstaller.setPreferredWidth(container, 210.0);
        return container;
    }

    private static HBox createTabs(Decorator decorator, OceanSection activeSection) {
        HBox tabs = new HBox(10.0);
        tabs.getStyleClass().add("ocean-top-tabs");
        tabs.setAlignment(Pos.CENTER);
        for (OceanSection section : OceanSection.values()) {
            tabs.getChildren().add(OceanThemeInstaller.createTab(decorator, section, section == activeSection));
        }
        return tabs;
    }

    private static JFXButton createTab(Decorator decorator, OceanSection section, boolean active) {
        JFXButton button = new JFXButton(section.displayName());
        button.getProperties().put(SECTION_KEY, (Object)section);
        button.getStyleClass().add("ocean-top-tab");
        if (active) {
            button.getStyleClass().add("ocean-top-tab-active");
            Platform.runLater(() -> {
                if (button.getScene() != null && button.getStyleClass().contains("ocean-top-tab-active")) {
                    OceanAnimations.playTopTabSelection(button);
                }
            });
        }
        button.setGraphic(section.createTopIcon(16.0));
        button.setFocusTraversable(false);
        decorator.forbidDraggingWindow(button);
        button.setOnAction(event -> OceanThemeInstaller.navigate(section));
        return button;
    }

    private static void navigate(OceanSection section) {
        @Nullable Decorator decorator = OceanThemeInstaller.currentDecorator();
        if (decorator != null) {
            if (OceanThemeInstaller.isCurrentShellSection(decorator, section)) {
                return;
            }
            decorator.getRoot().getProperties().put(SECTION_KEY, section);
            OceanThemeInstaller.updateTopTabs(decorator, section);
        }
        OceanShellPages.show(section);
    }

    private static void updateTopTabs(Decorator decorator, OceanSection activeSection) {
        for (Node node : decorator.getRoot().lookupAll(".ocean-top-tab")) {
            Object mappedSection = node.getProperties().get(SECTION_KEY);
            if (mappedSection == activeSection) {
                OceanThemeInstaller.addStyleClass(node, "ocean-top-tab-active");
                OceanAnimations.playTopTabSelection(node);
                continue;
            }
            node.getStyleClass().remove("ocean-top-tab-active");
        }
    }

    public static void decoratePluginManagementPage(PluginManagementPage page) {
        OceanThemeInstaller.installModeControl(page);
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }
        for (Node child : page.getChildren()) {
            if (!(child instanceof Label)) continue;
            Label status = (Label)child;
            OceanThemeInstaller.addStyleClass(status, "ocean-plugin-runtime-status");
            status.setStyle("");
            OceanThemeInstaller.restyleInlineText(status);
        }
    }

    public static void decoratePluginCard(VBox card) {
        if (!OceanThemeInstaller.isOceanMode()) {
            return;
        }
        OceanThemeInstaller.addStyleClass(card, "ocean-plugin-card");
        card.setStyle("");
        OceanThemeInstaller.restyleInlineText(card);
    }

    private static void restyleInlineText(Node node) {
        String style = node.getStyle();
        if (!style.isEmpty()) {
            if (style.matches("(?is).*#2196f3.*")) {
                OceanThemeInstaller.addStyleClass(node, "ocean-plugin-type");
            }
            node.setStyle(style
                    .replaceAll("(?i)-fx-text-fill\\s*:\\s*#2196f3\\s*;?", "")
                    .replaceAll("(?i)-fx-text-fill\\s*:\\s*(?:#(?:000|333|666|999|000000|333333|666666|999999|eeeeee|f0f0f0|dce7f3|b5c0cc|8f9baa)|black|white|gray)\\s*;?", "")
                    .replaceAll("(?i)-fx-fill\\s*:\\s*(?:#(?:000|333|666|999|000000|333333|666666|999999|eeeeee|f0f0f0|dce7f3|b5c0cc|8f9baa)|black|white|gray)\\s*;?", ""));
        }
        if (node instanceof Parent) {
            Parent parent = (Parent)node;
            for (Node child : parent.getChildrenUnmodifiable()) {
                OceanThemeInstaller.restyleInlineText(child);
            }
        }
    }

    public static void selectSettingsTab(LauncherSettingsPage page, String tabFieldName) {
        try {
            Field headerField = LauncherSettingsPage.class.getDeclaredField("tab");
            Field targetField = LauncherSettingsPage.class.getDeclaredField(tabFieldName);
            headerField.setAccessible(true);
            targetField.setAccessible(true);
            TabHeader header = (TabHeader)headerField.get(page);
            TabControl.Tab target = (TabControl.Tab)targetField.get(page);
            header.select(target, false);
        }
        catch (ReflectiveOperationException exception) {
            System.err.println("[Ocean Theme] Could not select " + tabFieldName + ": " + String.valueOf(exception));
        }
    }

    @Nullable
    private static OceanSection findSection(Decorator decorator, @Nullable String title, @Nullable Node titleNode) {
        @Nullable Node currentPage = OceanThemeInstaller.currentPage(decorator.getNavigator());
        if (currentPage != null) {
            // The navigator is authoritative once initialized; a stale root
            // marker must never turn a native page into an Ocean shell page.
            return OceanThemeInstaller.sectionForPage(currentPage);
        }

        Object requestedSection = decorator.getRoot().getProperties().get(SECTION_KEY);
        if (requestedSection instanceof OceanSection section) {
            return section;
        }

        // This only runs during the short interval before Navigator.init().
        for (OceanSection section : OceanSection.values()) {
            if (!Objects.equals(title, section.displayName())) continue;
            return section;
        }
        return title == null && titleNode != null ? OceanSection.LAUNCH : null;
    }

    @Nullable
    private static Node currentPage(Navigator navigator) {
        try {
            return navigator.getCurrentPage();
        }
        catch (RuntimeException ignored) {
            // Navigator can be exposed before init() during skin creation.
            return null;
        }
    }

    @Nullable
    private static OceanSection sectionForPage(Node page) {
        if (page instanceof OceanShellPage) {
            return ((OceanShellPage)page).getSection();
        }
        Object explicitSection = page.getProperties().get(SECTION_KEY);
        return explicitSection instanceof OceanSection ? (OceanSection)explicitSection : null;
    }

    private static boolean isCurrentShellPage(Decorator decorator) {
        return OceanThemeInstaller.currentPage(decorator) instanceof OceanShellPage;
    }

    private static boolean isCurrentShellSection(Decorator decorator, OceanSection section) {
        @Nullable Node currentPage = OceanThemeInstaller.currentPage(decorator);
        return currentPage instanceof OceanShellPage page && page.getSection() == section;
    }

    private static void removeHelpButton(Decorator decorator) {
        Parent root = decorator.getRoot();
        WindowButtonState state = null;
        Object existing = root.getProperties().get(WINDOW_BUTTON_STATE_KEY);
        if (existing instanceof WindowButtonState saved) {
            state = saved;
        } else {
            for (Node candidate : root.lookupAll(".jfx-decorator-button")) {
                Parent parent = candidate.getParent();
                if (!(parent instanceof HBox group)
                        || group.getChildren().size() != 3
                        || !group.getChildren().stream().allMatch(node -> node.getStyleClass().contains("jfx-decorator-button"))) {
                    continue;
                }
                state = new WindowButtonState(
                        group,
                        group.getChildren().get(0),
                        Objects.requireNonNullElse(group.getAlignment(), Pos.TOP_LEFT),
                        group.getPadding(),
                        group.getSpacing(),
                        group.getMinHeight(),
                        group.getPrefHeight(),
                        group.getMaxHeight());
                root.getProperties().put(WINDOW_BUTTON_STATE_KEY, state);
                break;
            }
        }
        if (state == null) {
            return;
        }

        HBox group = state.group();
        group.getChildren().remove(state.helpButton());
        group.setAlignment(Pos.CENTER_RIGHT);
        group.setSpacing(4.0);
        group.setPadding(new Insets(0.0, 12.0, 0.0, 0.0));
        group.setMinHeight(48.0);
        group.setPrefHeight(48.0);
        group.setMaxHeight(48.0);
        for (Node button : group.getChildren()) {
            OceanThemeInstaller.addStyleClass(button, WINDOW_BUTTON_STYLE);
            OceanThemeInstaller.forceDecoratorButtonGraphic(button);
        }
    }

    private static void restoreWindowButtons(Decorator decorator) {
        Object existing = decorator.getRoot().getProperties().remove(WINDOW_BUTTON_STATE_KEY);
        if (!(existing instanceof WindowButtonState state)) {
            return;
        }
        HBox group = state.group();
        if (!group.getChildren().contains(state.helpButton())) {
            group.getChildren().add(0, state.helpButton());
        }
        group.setAlignment(state.alignment());
        group.setPadding(state.padding());
        group.setSpacing(state.spacing());
        group.setMinHeight(state.minHeight());
        group.setPrefHeight(state.prefHeight());
        group.setMaxHeight(state.maxHeight());
        for (Node button : group.getChildren()) {
            button.getStyleClass().remove(WINDOW_BUTTON_STYLE);
        }
    }

    private static void forceNavigationBarColors(Node node) {
        if (node instanceof Label label && label.getStyleClass().contains("jfx-decorator-title")) {
            OceanThemeInstaller.addStyleClass(label, FORCED_TITLE_LABEL_STYLE);
            label.getProperties().putIfAbsent(ORIGINAL_TITLE_LABEL_STYLE_KEY, label.getStyle());
            if (label.textFillProperty().isBound()) {
                label.textFillProperty().unbind();
            }
            label.setTextFill(Color.WHITE);
            label.setStyle(OceanThemeInstaller.appendInlineStyle(label.getStyle(), "-fx-text-fill: white;"));
        }
        if (node instanceof JFXButton button && button.getStyleClass().contains("jfx-decorator-button")) {
            OceanThemeInstaller.forceDecoratorButtonGraphic(button);
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                OceanThemeInstaller.forceNavigationBarColors(child);
            }
        }
    }

    private static void forceDecoratorButtonGraphic(Node node) {
        if (!(node instanceof JFXButton button) || button.getGraphic() == null) {
            return;
        }
        OceanThemeInstaller.forceSvgTree(button.getGraphic());
    }

    private static void forceSvgTree(Node node) {
        if (node instanceof SVGPath path) {
            OceanThemeInstaller.addStyleClass(path, FORCED_TITLE_ICON_STYLE);
            path.getProperties().putIfAbsent(ORIGINAL_TITLE_ICON_STYLE_KEY, path.getStyle());
            if (path.fillProperty().isBound()) {
                path.fillProperty().unbind();
            }
            path.setFill(Color.WHITE);
            path.setStyle(OceanThemeInstaller.appendInlineStyle(path.getStyle(), "-fx-fill: white;"));
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                OceanThemeInstaller.forceSvgTree(child);
            }
        }
    }

    private static void restoreTitleBarColors(Decorator decorator) {
        Parent root = decorator.getRoot();
        for (Node node : root.lookupAll("." + FORCED_TITLE_ICON_STYLE)) {
            if (!(node instanceof SVGPath path)) {
                continue;
            }
            if (path.fillProperty().isBound()) {
                path.fillProperty().unbind();
            }
            Object originalStyle = path.getProperties().remove(ORIGINAL_TITLE_ICON_STYLE_KEY);
            path.setStyle(originalStyle instanceof String style ? style : "");
            path.fillProperty().bind(Themes.titleFillProperty());
            path.getStyleClass().remove(FORCED_TITLE_ICON_STYLE);
        }
        for (Node node : root.lookupAll("." + FORCED_TITLE_LABEL_STYLE)) {
            if (!(node instanceof Label label)) {
                continue;
            }
            if (label.textFillProperty().isBound()) {
                label.textFillProperty().unbind();
            }
            Object originalStyle = label.getProperties().remove(ORIGINAL_TITLE_LABEL_STYLE_KEY);
            label.setStyle(originalStyle instanceof String style ? style : "");
            label.textFillProperty().bind(Themes.titleFillProperty());
            label.getStyleClass().remove(FORCED_TITLE_LABEL_STYLE);
        }
    }

    private static String appendInlineStyle(String original, String rule) {
        if (original == null || original.isBlank()) {
            return rule;
        }
        return original.endsWith(";") ? original + rule : original + ";" + rule;
    }


    private static void scheduleTestSnapshot(Decorator decorator) {
        String target = System.getProperty("ocean.theme.snapshot", "").trim();
        if (target.isEmpty()) {
            return;
        }
        long delayMillis = Long.getLong("ocean.theme.snapshotDelay", 1200L);
        PauseTransition delay = new PauseTransition(Duration.millis(Math.max(0L, delayMillis)));
        delay.setOnFinished(event -> {
            try {
                Path output = Path.of(target, new String[0]).toAbsolutePath().normalize();
                @Nullable Path parent = output.getParent();
                if (parent != null) {
                    Files.createDirectories(parent, new FileAttribute[0]);
                }
                @Nullable javafx.scene.Scene scene = decorator.getScene();
                if (scene == null) {
                    throw new IllegalStateException("Decorator scene is not attached");
                }
                WritableImage snapshot = scene.snapshot(null);
                PixelReader reader = Objects.requireNonNull(snapshot.getPixelReader());
                int width = (int)snapshot.getWidth();
                int height = (int)snapshot.getHeight();
                int[] pixels = new int[width * height];
                reader.getPixels(0, 0, width, height, PixelFormat.getIntArgbPreInstance(), pixels, 0, width);
                BufferedImage image = new BufferedImage(width, height, 2);
                image.setRGB(0, 0, width, height, pixels, 0, width);
                ImageIO.write((RenderedImage)image, "png", output.toFile());
                System.out.println("[Ocean Theme] Wrote test snapshot: " + String.valueOf(output));
            }
            catch (IOException | RuntimeException exception) {
                System.err.println("[Ocean Theme] Could not write test snapshot: " + String.valueOf(exception));
            }
            finally {
                if (Boolean.getBoolean("ocean.theme.closeAfterSnapshot")) {
                    @Nullable Stage stage = decorator.getStage();
                    if (stage != null) {
                        stage.close();
                    }
                }
            }
        });
        delay.play();
    }

    static void addStyleClass(Node node, String styleClass) {
        if (!node.getStyleClass().contains(styleClass)) {
            node.getStyleClass().add(styleClass);
        }
    }

    static void updateBrightnessClass(Decorator decorator, boolean dark) {
        Parent root = decorator.getRoot();
        root.getStyleClass().remove(DARK_CLASS);
        root.getStyleClass().remove(LIGHT_CLASS);
        OceanThemeInstaller.addStyleClass(root, dark ? DARK_CLASS : LIGHT_CLASS);
    }

    private static void refreshBrightnessAfterThemeLoad(Decorator decorator, double delayMillis) {
        PauseTransition refresh = new PauseTransition(Duration.millis(delayMillis));
        refresh.setOnFinished(event -> OceanThemeInstaller.updateBrightnessClass(decorator, OceanThemeService.isDarkMode()));
        refresh.play();
    }

    private static void setPreferredWidth(Region region, double width) {
        region.setMinWidth(0.0);
        region.setPrefWidth(width);
        region.setMaxWidth(Double.MAX_VALUE);
    }

    private static String stylesheetUrl() {
        URL resource = Objects.requireNonNull(OceanThemeInstaller.class.getResource("ocean-theme.css"), "Missing bundled Ocean Theme stylesheet");
        return resource.toExternalForm();
    }
}
