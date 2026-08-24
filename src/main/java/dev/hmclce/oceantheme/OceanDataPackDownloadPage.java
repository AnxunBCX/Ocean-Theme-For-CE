package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXDialogLayout;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.jackhuang.hmcl.addon.RemoteAddon;
import org.jackhuang.hmcl.addon.RemoteAddonRepository;
import org.jackhuang.hmcl.addon.repository.ModrinthRemoteAddonRepository;
import org.jackhuang.hmcl.download.DownloadProvider;
import org.jackhuang.hmcl.game.GameInstanceID;
import org.jackhuang.hmcl.game.HMCLGameRepository;
import org.jackhuang.hmcl.setting.DownloadProviders;
import org.jackhuang.hmcl.task.FileDownloadTask;
import org.jackhuang.hmcl.task.Schedulers;
import org.jackhuang.hmcl.task.Task;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.construct.DialogCloseEvent;
import org.jackhuang.hmcl.ui.construct.MessageDialogPane;
import org.jackhuang.hmcl.ui.construct.Validator;
import org.jackhuang.hmcl.ui.instances.DownloadListPage;
import org.jackhuang.hmcl.util.TaskCancellationAction;
import org.jackhuang.hmcl.util.io.FileUtils;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/**
 * Modrinth data-pack browser backed by HMCL's existing addon and download
 * pipeline. HMCL currently models Modrinth data packs as mods, so this page
 * supplies the missing {@code datapack} facet and asks for a target world
 * before starting the normal HMCL download task.
 */
final class OceanDataPackDownloadPage extends DownloadListPage {
    private static final RemoteAddonRepository REPOSITORY = new DataPackRepository();

    OceanDataPackDownloadPage() {
        super(REPOSITORY, OceanDataPackDownloadPage::download, true);
        supportChinese.set(false);
    }

    @Override
    protected String getLocalizedCategory(String category, Object self) {
        return "datapack".equalsIgnoreCase(category) ? "数据包" : category;
    }

    @Override
    protected String getLocalizedOfficialPage() {
        return "Modrinth";
    }

    private static void download(DownloadProvider downloadProvider,
                                 HMCLGameRepository repository,
                                 @Nullable GameInstanceID instanceId,
                                 RemoteAddon addon,
                                 RemoteAddon.Version file) {
        @Nullable GameInstanceID targetInstance = instanceId != null
                ? instanceId
                : repository.getSelectedInstance();
        if (targetInstance == null || !repository.hasInstance(targetInstance)) {
            Controllers.dialog("请先选择一个已安装的游戏实例。", "安装数据包");
            return;
        }

        Path savesDirectory = repository.getRunDirectory(targetInstance).resolve("saves");
        List<Path> worlds;
        try {
            if (!Files.isDirectory(savesDirectory)) {
                worlds = List.of();
            } else {
                try (Stream<Path> stream = Files.list(savesDirectory)) {
                    worlds = stream.filter(Files::isDirectory)
                            .sorted(Comparator.comparing(path -> path.getFileName().toString(),
                                    String.CASE_INSENSITIVE_ORDER))
                            .toList();
                }
            }
        } catch (IOException exception) {
            Controllers.dialog("无法读取世界列表：" + exception.getMessage(), "安装数据包");
            return;
        }

        if (worlds.isEmpty()) {
            Controllers.dialog("这个实例还没有可用的世界。请先创建或导入一个世界，再安装数据包。", "安装数据包");
            return;
        }

        JFXDialogLayout dialog = new JFXDialogLayout();
        dialog.setHeading(new Label("选择数据包安装世界"));

        ComboBox<Path> world = new ComboBox<>(FXCollections.observableArrayList(worlds));
        world.setMaxWidth(Double.MAX_VALUE);
        world.setConverter(new StringConverter<>() {
            @Override
            public String toString(Path value) {
                return value == null ? "" : value.getFileName().toString();
            }

            @Override
            public Path fromString(String value) {
                return null;
            }
        });
        world.getSelectionModel().selectFirst();

        Label hint = new Label("数据包将安装到所选世界的 datapacks 文件夹。不同世界的数据包互不影响。");
        hint.setWrapText(true);
        VBox body = new VBox(10.0, hint, world);
        body.setPadding(new Insets(2.0, 0.0, 2.0, 0.0));
        dialog.setBody(body);

        JFXButton cancel = new JFXButton(i18n("button.cancel"));
        cancel.getStyleClass().add("dialog-cancel");
        cancel.setOnAction(event -> dialog.fireEvent(new DialogCloseEvent()));

        JFXButton install = new JFXButton("安装");
        install.getStyleClass().add("dialog-accept");
        install.disableProperty().bind(world.valueProperty().isNull());
        install.setOnAction(event -> {
            Path selectedWorld = world.getValue();
            if (selectedWorld == null) {
                return;
            }
            dialog.fireEvent(new DialogCloseEvent());
            promptAndDownload(downloadProvider, selectedWorld.resolve("datapacks"), file);
        });
        dialog.setActions(cancel, install);
        Controllers.dialog(dialog);
    }

    private static void promptAndDownload(DownloadProvider downloadProvider,
                                          Path targetDirectory,
                                          RemoteAddon.Version file) {
        Set<String> existingFiles;
        try {
            Files.createDirectories(targetDirectory);
            try (Stream<Path> stream = Files.list(targetDirectory)) {
                existingFiles = stream.map(Path::getFileName)
                        .map(Path::toString)
                        .collect(Collectors.toSet());
            }
        } catch (IOException exception) {
            Controllers.dialog("无法准备数据包目录：" + exception.getMessage(), "安装数据包");
            return;
        }

        Set<String> finalExistingFiles = existingFiles;
        Controllers.prompt(i18n("archive.file.name"), (result, handler) -> {
            Path destination = targetDirectory.resolve(result).normalize();
            if (!destination.startsWith(targetDirectory)) {
                Controllers.dialog("数据包文件名无效。", "安装数据包");
                handler.resolve();
                return;
            }

            Controllers.taskDialog(Task.composeAsync(() -> {
                FileDownloadTask task = new FileDownloadTask(
                        downloadProvider.injectURLWithCandidates(file.file().url()), destination);
                task.setName(file.name());
                return task;
            }).whenComplete(Schedulers.javafx(), exception -> {
                if (exception instanceof CancellationException) {
                    Controllers.showToast(i18n("message.cancelled"));
                } else if (exception != null) {
                    Controllers.dialog(DownloadProviders.localizeErrorMessage(exception),
                            i18n("install.failed.downloading"), MessageDialogPane.MessageType.ERROR);
                } else {
                    Controllers.showToast("数据包已安装到世界 "
                            + targetDirectory.getParent().getFileName());
                }
            }), i18n("message.downloading"), TaskCancellationAction.NORMAL);
            handler.resolve();
        }, file.file().filename(),
                new Validator(i18n("install.new_game.malformed"), FileUtils::isNameValid),
                new Validator(i18n("game_directory.already_exists"),
                        name -> !finalExistingFiles.contains(name)));
    }

    private static final class DataPackRepository implements RemoteAddonRepository {
        private static final Category DATA_PACK = new Category(null, "datapack", List.of());
        private final ModrinthRemoteAddonRepository delegate = ModrinthRemoteAddonRepository.MODS;

        @Override
        public RemoteAddon.Type getType() {
            // Modrinth exposes data packs through project_type=mod. Keeping the
            // type aligned with the delegate lets HMCL reuse its detail page.
            return RemoteAddon.Type.MOD;
        }

        @Override
        public String getApiBaseUrl() {
            return delegate.getApiBaseUrl();
        }

        @Override
        public String getBaseUrl() {
            return delegate.getBaseUrl();
        }

        @Override
        public SearchResult search(DownloadProvider downloadProvider, String gameVersion,
                                   @Nullable Category category, int pageOffset, int pageSize,
                                   String searchFilter, SortType sortType, SortOrder sortOrder)
                throws IOException {
            return delegate.search(downloadProvider, gameVersion,
                    category == null ? DATA_PACK : category,
                    pageOffset, pageSize, searchFilter, sortType, sortOrder);
        }

        @Override
        public Optional<RemoteAddon.Version> getRemoteVersionByLocalFile(Path file) throws IOException {
            return delegate.getRemoteVersionByLocalFile(file);
        }

        @Override
        public RemoteAddon getAddonById(DownloadProvider downloadProvider, String id) throws IOException {
            return delegate.getAddonById(downloadProvider, id);
        }

        @Override
        public RemoteAddon resolveDependency(DownloadProvider downloadProvider, String id) throws IOException {
            return delegate.resolveDependency(downloadProvider, id);
        }

        @Override
        public RemoteAddon.File getAddonFile(String projectId, String fileId) throws IOException {
            return delegate.getAddonFile(projectId, fileId);
        }

        @Override
        public Stream<RemoteAddon.Version> getRemoteVersionsById(DownloadProvider downloadProvider,
                                                                  String id) throws IOException {
            return delegate.getRemoteVersionsById(downloadProvider, id);
        }

        @Override
        public @Nullable String getAddonChangelog(DownloadProvider downloadProvider,
                                                   String addonId,
                                                   String versionId) throws IOException {
            return delegate.getAddonChangelog(downloadProvider, addonId, versionId);
        }

        @Override
        public String getVersionPageUrl(RemoteAddon.Version version) throws IOException {
            return delegate.getVersionPageUrl(version);
        }

        @Override
        public Stream<Category> getCategories() {
            return Stream.of(DATA_PACK);
        }
    }
}
