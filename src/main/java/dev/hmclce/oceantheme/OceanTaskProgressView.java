package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXButton;
import dev.hmclce.oceantheme.mixin.TaskExecutorDialogPaneAccessor;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.jackhuang.hmcl.task.FetchTask;
import org.jackhuang.hmcl.task.Task;
import org.jackhuang.hmcl.task.TaskExecutor;
import org.jackhuang.hmcl.task.TaskListener;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.ui.SVGContainer;
import org.jackhuang.hmcl.ui.construct.TaskExecutorDialogPane;

import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/**
 * PCL Nex-style presentation for HMCL's existing task executor dialog.
 *
 * <p>The executor, cancellation action, completion listener and error handling
 * remain owned by HMCL. This view only mirrors their observable state into the
 * compact summary/sidebar and staged task card used by PCL Nex.</p>
 */
public final class OceanTaskProgressView extends BorderPane {
    private static final URL STYLESHEET = Objects.requireNonNull(
            OceanTaskProgressView.class.getResource("ocean-task-progress.css"),
            "Missing bundled Ocean Theme task-progress stylesheet");
    private static final Duration ROW_ENTER_DURATION = Duration.millis(260.0);

    private final TaskExecutorDialogPane dialog;
    private final JFXButton nativeCancelButton;
    private final Label totalProgressValue = new Label("0.00 %");
    private final Label speedValue = new Label("0 B/s");
    private final Label remainingFilesValue = new Label("0");
    private final VBox rows = new VBox();
    private final Label cardTitle = new Label();
    private final StatusRow preparingRow = new StatusRow("正在准备任务");
    private final Map<String, StageState> stageStates = new LinkedHashMap<>();
    private final Map<String, String> stageAliases = new LinkedHashMap<>();
    private final Map<Task<?>, DirectTaskState> directTaskStates = new IdentityHashMap<>();
    private final Set<Task<?>> activeFetchTasks = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Consumer<FetchTask.SpeedEvent> speedEventHandler;
    private final Timeline summaryTimer;

    private TaskExecutor executor;
    private long executorGeneration;
    private double smoothedProgress;

    public OceanTaskProgressView(TaskExecutorDialogPane dialog) {
        this.dialog = dialog;
        this.nativeCancelButton = ((TaskExecutorDialogPaneAccessor) (Object) dialog).oceanTheme$getCancelButton();

        getStyleClass().add("ocean-task-progress-root");
        setMinSize(0.0, 0.0);
        setLeft(createSummaryPane());
        setCenter(createTaskPane());

        preparingRow.setStatus(RowStatus.WAITING, 0.0);
        rows.getChildren().setAll(preparingRow);

        speedEventHandler = FetchTask.SPEED_EVENT.registerWeak(event -> runOnFx(() -> {
            if (executor != null) {
                speedValue.setText(org.jackhuang.hmcl.util.i18n.I18n.formatSpeed(event.getSpeed()));
            }
        }));

        summaryTimer = new Timeline(new javafx.animation.KeyFrame(Duration.millis(300.0), event -> refreshSummary()));
        summaryTimer.setCycleCount(Timeline.INDEFINITE);
    }

    public void installStylesheet(Parent target) {
        String stylesheet = STYLESHEET.toExternalForm();
        if (!target.getStylesheets().contains(stylesheet)) {
            target.getStylesheets().add(stylesheet);
        }
    }

    public void setExecutor(TaskExecutor executor) {
        if (this.executor == executor) {
            return;
        }

        this.executor = executor;
        long generation = ++executorGeneration;
        resetState();
        if (executor == null) {
            return;
        }

        addStageHints(executor.getHints());
        refreshSummary();

        executor.addTaskListener(new TaskListener() {
            @Override
            public void onStart() {
                runIfCurrent(executor, generation, () -> {
                    resetState();
                    addStageHints(executor.getHints());
                    summaryTimer.playFromStart();
                    refreshSummary();
                });
            }

            @Override
            public void onReady(Task<?> task) {
                runIfCurrent(executor, generation, () -> handleReady(task));
            }

            @Override
            public void onRunning(Task<?> task) {
                runIfCurrent(executor, generation, () -> handleRunning(task));
            }

            @Override
            public void onFinished(Task<?> task) {
                runIfCurrent(executor, generation, () -> handleFinished(task, null));
            }

            @Override
            public void onFailed(Task<?> task, Throwable throwable) {
                runIfCurrent(executor, generation, () -> handleFinished(task, throwable));
            }

            @Override
            public void onPropertiesUpdate(Task<?> task) {
                runIfCurrent(executor, generation, () -> handlePropertiesUpdate(task));
            }

            @Override
            public void onStop(boolean success, TaskExecutor stoppedExecutor) {
                runIfCurrent(executor, generation, () -> {
                    if (success) {
                        stageStates.values().forEach(StageState::forceFinished);
                        directTaskStates.values().forEach(DirectTaskState::forceFinished);
                        smoothedProgress = 1.0;
                    }
                    activeFetchTasks.clear();
                    summaryTimer.stop();
                    refreshRows();
                    refreshSummary();
                });
            }
        });

        summaryTimer.playFromStart();
    }

    private Parent createSummaryPane() {
        VBox blocks = new VBox(22.0,
                summaryBlock("总进度", totalProgressValue),
                summaryBlock("下载速度", speedValue),
                summaryBlock("剩余文件", remainingFilesValue));
        blocks.setAlignment(Pos.CENTER);
        blocks.setFillWidth(true);

        StackPane summary = new StackPane(blocks);
        summary.getStyleClass().add("ocean-task-summary");
        summary.setMinWidth(150.0);
        summary.setPrefWidth(180.0);
        summary.setMaxWidth(200.0);
        return summary;
    }

    private VBox summaryBlock(String title, Label value) {
        Label label = new Label(title);
        label.getStyleClass().add("ocean-task-summary-label");
        value.getStyleClass().add("ocean-task-summary-value");

        Region separator = new Region();
        separator.getStyleClass().add("ocean-task-summary-separator");
        separator.setMaxWidth(Double.MAX_VALUE);

        VBox block = new VBox(7.0, label, separator, value);
        block.getStyleClass().add("ocean-task-summary-block");
        block.setAlignment(Pos.CENTER);
        block.setFillWidth(true);
        return block;
    }

    private Parent createTaskPane() {
        cardTitle.textProperty().bind(dialog.titleProperty());
        cardTitle.getStyleClass().add("ocean-task-card-title");
        cardTitle.setMaxWidth(Double.MAX_VALUE);
        cardTitle.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);

        JFXButton cancel = new JFXButton();
        cancel.getStyleClass().add("ocean-task-cancel");
        cancel.setGraphic(createStatusIcon(SVG.CLOSE));
        cancel.setMinSize(25.0, 25.0);
        cancel.setPrefSize(25.0, 25.0);
        cancel.setMaxSize(25.0, 25.0);
        cancel.disableProperty().bind(nativeCancelButton.disableProperty());
        cancel.setOnAction(event -> nativeCancelButton.fire());
        Tooltip.install(cancel, new Tooltip(i18n("button.cancel")));

        BorderPane header = new BorderPane();
        header.getStyleClass().add("ocean-task-card-header");
        header.setCenter(cardTitle);
        header.setRight(cancel);
        BorderPane.setAlignment(cardTitle, Pos.CENTER_LEFT);
        BorderPane.setAlignment(cancel, Pos.CENTER_RIGHT);

        rows.getStyleClass().add("ocean-task-rows");
        rows.setFillWidth(true);

        VBox card = new VBox(header, rows);
        card.getStyleClass().add("ocean-task-card");
        card.setFillWidth(true);
        card.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(rows, Priority.NEVER);

        VBox content = new VBox(card);
        content.getStyleClass().add("ocean-task-card-list");
        content.setFillWidth(true);
        content.setMinWidth(0.0);

        ScrollPane scroll = new ScrollPane(content);
        scroll.getStyleClass().add("ocean-task-scroll");
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setMinWidth(0.0);
        return scroll;
    }

    private void resetState() {
        summaryTimer.stop();
        stageStates.clear();
        stageAliases.clear();
        directTaskStates.clear();
        activeFetchTasks.clear();
        smoothedProgress = 0.0;
        totalProgressValue.setText("0.00 %");
        speedValue.setText("0 B/s");
        remainingFilesValue.setText("0");
        preparingRow.setError(null);
        preparingRow.setStatus(RowStatus.WAITING, 0.0);
        rows.getChildren().setAll(preparingRow);
    }

    private void handleReady(Task<?> task) {
        if (task instanceof Task<?>.StagesHintTask hintTask) {
            addStageHints(hintTask.getHints());
        }
        if (task instanceof FetchTask<?>) {
            activeFetchTasks.add(task);
        }

        String stage = task.getStage();
        if (stage != null) {
            ensureStage(stage).begin(task);
        }
        refreshRows();
        refreshSummary();
    }

    private void handleRunning(Task<?> task) {
        StageState inheritedStage = findStage(task.getInheritedStage());
        if (inheritedStage != null) {
            inheritedStage.track(task);
        } else if (task.getSignificance().shouldShow() && task.getName() != null) {
            DirectTaskState state = directTaskStates.computeIfAbsent(task, ignored -> {
                DirectTaskState created = new DirectTaskState(task);
                addRow(created.row);
                return created;
            });
            state.status = RowStatus.RUNNING;
        }
        refreshRows();
        refreshSummary();
    }

    private void handleFinished(Task<?> task, Throwable throwable) {
        activeFetchTasks.remove(task);

        StageState declaredStage = findStage(task.getStage());
        if (declaredStage != null) {
            declaredStage.finish(task, throwable);
        }
        StageState inheritedStage = findStage(task.getInheritedStage());
        if (inheritedStage != null) {
            inheritedStage.completeTracked(task, throwable);
        }

        DirectTaskState direct = directTaskStates.get(task);
        if (direct != null) {
            direct.status = throwable == null ? RowStatus.FINISHED : RowStatus.FAILED;
            if (throwable != null) {
                direct.row.setError(errorText(throwable));
            }
        }
        refreshRows();
        refreshSummary();
    }

    private void handlePropertiesUpdate(Task<?> task) {
        if (task instanceof Task<?>.CountTask countTask) {
            StageState stage = findStage(countTask.getCountStage());
            if (stage != null) {
                stage.incrementCount();
            }
        } else if (task.getStage() != null) {
            Object value = task.getProperties().get("total");
            if (value instanceof Number number) {
                ensureStage(task.getStage()).addTotal(number.intValue());
            }
        }
        refreshRows();
    }

    private void addStageHints(List<Task.StagesHint> hints) {
        for (Task.StagesHint hint : hints) {
            String canonical = hint.stage();
            stageAliases.put(canonical, canonical);
            for (String alias : hint.aliases()) {
                stageAliases.put(alias, canonical);
            }
            if (!stageStates.containsKey(canonical)) {
                StageState state = new StageState(canonical, localizeStage(canonical));
                stageStates.put(canonical, state);
                addRow(state.row);
            }
        }
    }

    private StageState ensureStage(String stage) {
        String canonical = stageAliases.getOrDefault(stage, stage);
        stageAliases.putIfAbsent(canonical, canonical);
        StageState state = stageStates.get(canonical);
        if (state == null) {
            state = new StageState(canonical, localizeStage(canonical));
            stageStates.put(canonical, state);
            addRow(state.row);
        }
        return state;
    }

    private StageState findStage(String stage) {
        if (stage == null) {
            return null;
        }
        String canonical = stageAliases.getOrDefault(stage, stage);
        StageState state = stageStates.get(canonical);
        if (state == null && (stage.startsWith("hmcl.") || stageAliases.containsKey(stage))) {
            state = ensureStage(stage);
        }
        return state;
    }

    private void addRow(StatusRow row) {
        rows.getChildren().remove(preparingRow);
        rows.getChildren().add(row);
        animateRow(row);
    }

    private void refreshRows() {
        for (StageState state : stageStates.values()) {
            state.refresh();
        }
        for (DirectTaskState state : directTaskStates.values()) {
            state.refresh();
        }
    }

    private void refreshSummary() {
        refreshRows();
        double target = calculateOverallProgress();
        if (target <= 0.0 || target >= 1.0 || smoothedProgress > target) {
            smoothedProgress = target;
        } else {
            smoothedProgress = smoothedProgress * 0.9 + target * 0.1;
        }
        totalProgressValue.setText(formatOverallProgress(smoothedProgress));
        remainingFilesValue.setText(Integer.toString(activeFetchTasks.size()));
    }

    private double calculateOverallProgress() {
        List<Double> values = new ArrayList<>();
        if (!stageStates.isEmpty()) {
            for (StageState state : stageStates.values()) {
                values.add(state.progress());
            }
        } else {
            for (DirectTaskState state : directTaskStates.values()) {
                values.add(state.progress());
            }
        }
        if (values.isEmpty()) {
            return 0.0;
        }
        return clamp(values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
    }

    private static String formatOverallProgress(double progress) {
        if (progress > 0.999999) {
            return "100 %";
        }
        return String.format(Locale.ROOT, "%.2f %%", clamp(progress) * 100.0);
    }

    private static String formatRowProgress(double progress) {
        return String.format(Locale.ROOT, "%.0f%%", clamp(progress) * 100.0);
    }

    private static double clamp(double value) {
        if (!Double.isFinite(value)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static String errorText(Throwable throwable) {
        String message = throwable.getLocalizedMessage();
        return message == null || message.isBlank() ? throwable.toString() : message;
    }

    private static String localizeStage(String stage) {
        int separator = stage.indexOf(':');
        String key = separator >= 0 ? stage.substring(0, separator) : stage;
        String value = separator >= 0 ? stage.substring(separator + 1) : null;
        try {
            return switch (key) {
                case "hmcl.modpack" -> i18n("install.modpack");
                case "hmcl.modpack.download" -> i18n("launch.state.modpack");
                case "hmcl.install.assets" -> i18n("assets.download");
                case "hmcl.install.libraries" -> i18n("libraries.download");
                case "hmcl.install.game" -> i18n("install.installer.install",
                        i18n("install.installer.game") + (value == null ? "" : " " + value));
                case "hmcl.install.forge" -> installerStage("forge", value);
                case "hmcl.install.cleanroom" -> installerStage("cleanroom", value);
                case "hmcl.install.neoforge" -> installerStage("neoforge", value);
                case "hmcl.install.liteloader" -> installerStage("liteloader", value);
                case "hmcl.install.optifine" -> installerStage("optifine", value);
                case "hmcl.install.fabric" -> installerStage("fabric", value);
                case "hmcl.install.fabric-api" -> installerStage("fabric-api", value);
                case "hmcl.install.legacyfabric" -> installerStage("legacyfabric", value);
                case "hmcl.install.legacyfabric-api" -> installerStage("legacyfabric-api", value);
                case "hmcl.install.quilt" -> installerStage("quilt", value);
                case "hmcl.install.quilt-api" -> installerStage("quilt-api", value);
                default -> i18n(key);
            };
        } catch (RuntimeException ignored) {
            return value == null ? stage : key + " " + value;
        }
    }

    private static String installerStage(String installer, String value) {
        String name = i18n("install.installer." + installer);
        if (value != null && !value.isBlank()) {
            name += " " + value;
        }
        return i18n("install.installer.install", name);
    }

    private static SVGContainer createStatusIcon(SVG icon) {
        SVGContainer container = icon.createIcon(16.0);
        container.getStyleClass().add("ocean-task-status-icon");
        return container;
    }

    private static void animateRow(Node row) {
        if (!OceanMotion.isEnabled()) {
            return;
        }
        row.setOpacity(0.0);
        row.setTranslateY(-10.0);
        FadeTransition fade = new FadeTransition(Duration.millis(100.0), row);
        fade.setToValue(1.0);
        TranslateTransition translate = new TranslateTransition(ROW_ENTER_DURATION, row);
        translate.setToY(0.0);
        ParallelTransition transition = new ParallelTransition(fade, translate);
        transition.play();
    }

    private void runIfCurrent(TaskExecutor expected, long generation, Runnable action) {
        runOnFx(() -> {
            if (executor == expected && executorGeneration == generation) {
                action.run();
            }
        });
    }

    private static void runOnFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    private enum RowStatus {
        WAITING,
        RUNNING,
        FINISHED,
        FAILED
    }

    private final class StageState {
        private final String stage;
        private final String baseTitle;
        private final StatusRow row;
        private final Set<Task<?>> runningTasks = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Task<?>> trackedTasks = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<Task<?>> completedTasks = Collections.newSetFromMap(new IdentityHashMap<>());
        private RowStatus status = RowStatus.WAITING;
        private int count;
        private int total;

        private StageState(String stage, String baseTitle) {
            this.stage = stage;
            this.baseTitle = baseTitle;
            this.row = new StatusRow(baseTitle);
        }

        private void begin(Task<?> task) {
            runningTasks.add(task);
            if (status != RowStatus.FAILED) {
                status = RowStatus.RUNNING;
            }
        }

        private void track(Task<?> task) {
            trackedTasks.add(task);
            if (status == RowStatus.WAITING) {
                status = RowStatus.RUNNING;
            }
        }

        private void finish(Task<?> task, Throwable throwable) {
            runningTasks.remove(task);
            if (throwable != null) {
                status = RowStatus.FAILED;
                row.setError(errorText(throwable));
            } else if (runningTasks.isEmpty()) {
                status = RowStatus.FINISHED;
            }
        }

        private void completeTracked(Task<?> task, Throwable throwable) {
            trackedTasks.add(task);
            completedTasks.add(task);
            if (throwable != null) {
                status = RowStatus.FAILED;
                row.setError(errorText(throwable));
            }
        }

        private void incrementCount() {
            count++;
        }

        private void addTotal(int amount) {
            total += Math.max(0, amount);
        }

        private void forceFinished() {
            status = RowStatus.FINISHED;
            completedTasks.addAll(trackedTasks);
            runningTasks.clear();
        }

        private double progress() {
            if (status == RowStatus.FINISHED) {
                return 1.0;
            }
            if (status == RowStatus.WAITING || status == RowStatus.FAILED) {
                return 0.0;
            }
            if (trackedTasks.isEmpty()) {
                return 0.0;
            }
            double sum = 0.0;
            for (Task<?> task : trackedTasks) {
                if (completedTasks.contains(task)) {
                    sum += 1.0;
                } else {
                    sum += clamp(task.progressProperty().get());
                }
            }
            return sum / trackedTasks.size();
        }

        private void refresh() {
            row.setTitle(total > 0 ? baseTitle + " - " + count + "/" + total : baseTitle);
            row.setStatus(status, progress());
        }
    }

    private static final class DirectTaskState {
        private final Task<?> task;
        private final StatusRow row;
        private RowStatus status = RowStatus.RUNNING;

        private DirectTaskState(Task<?> task) {
            this.task = task;
            this.row = new StatusRow(task.getName());
        }

        private void forceFinished() {
            status = RowStatus.FINISHED;
        }

        private double progress() {
            if (status == RowStatus.FINISHED) {
                return 1.0;
            }
            if (status != RowStatus.RUNNING) {
                return 0.0;
            }
            return clamp(task.progressProperty().get());
        }

        private void refresh() {
            row.setTitle(task.getName());
            row.setStatus(status, progress());
        }
    }

    private static final class StatusRow extends BorderPane {
        private final StackPane status = new StackPane();
        private final Label title = new Label();
        private final Label error = new Label();

        private StatusRow(String titleText) {
            getStyleClass().add("ocean-task-row");
            setMinHeight(26.0);
            setPrefHeight(Region.USE_COMPUTED_SIZE);

            status.getStyleClass().add("ocean-task-row-status");
            status.setMinWidth(50.0);
            status.setPrefWidth(50.0);
            status.setMaxWidth(50.0);

            title.getStyleClass().add("ocean-task-row-title");
            title.setText(titleText);
            title.setMaxWidth(Double.MAX_VALUE);
            title.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);

            error.getStyleClass().add("ocean-task-row-error");
            error.setWrapText(true);
            error.setManaged(false);
            error.setVisible(false);
            error.setOnMouseClicked(event -> copyError());
            Tooltip.install(error, new Tooltip("单击复制错误详情"));

            VBox text = new VBox(2.0, title, error);
            text.setFillWidth(true);
            setLeft(status);
            setCenter(text);
            BorderPane.setAlignment(status, Pos.TOP_CENTER);
            BorderPane.setAlignment(text, Pos.TOP_LEFT);
        }

        private void setTitle(String text) {
            title.setText(text == null ? "" : text);
        }

        private void setError(String message) {
            boolean show = message != null && !message.isBlank();
            error.setText(show ? message : "");
            error.setManaged(show);
            error.setVisible(show);
        }

        private void setStatus(RowStatus value, double progress) {
            switch (value) {
                case WAITING -> status.getChildren().setAll(createStatusIcon(SVG.MORE_HORIZ));
                case RUNNING -> {
                    Label percent = new Label(formatRowProgress(progress));
                    percent.getStyleClass().add("ocean-task-row-percent");
                    status.getChildren().setAll(percent);
                }
                case FINISHED -> status.getChildren().setAll(createStatusIcon(SVG.CHECK));
                case FAILED -> status.getChildren().setAll(createStatusIcon(SVG.CLOSE));
            }
        }

        private void copyError() {
            if (error.getText().isBlank()) {
                return;
            }
            ClipboardContent content = new ClipboardContent();
            content.putString(error.getText());
            Clipboard.getSystemClipboard().setContent(content);
        }
    }
}
