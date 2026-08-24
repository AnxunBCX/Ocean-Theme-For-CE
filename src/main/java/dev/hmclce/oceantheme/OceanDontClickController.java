package dev.hmclce.oceantheme;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.event.EventHandler;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.transform.Rotate;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.Controllers;
import org.jackhuang.hmcl.ui.FXUtils;
import org.jackhuang.hmcl.ui.construct.MessageDialogPane.MessageType;
import org.jackhuang.hmcl.ui.decorator.Decorator;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Runs the recoverable Ocean Theme “千万别点” effects behind explicit confirmation. */
@NotNullByDefault
final class OceanDontClickController {
    static final String SHORT_WARNING = "Ocean Theme 作者不会受理由于点击千万别点造成的任何 Bug。\n这是最后的警告，是否继续操作？";
    static final String FLASH_WARNING = "接下来的效果包含高速闪烁，可能诱发光敏性癫痫或造成不适。\n" + SHORT_WARNING;
    private static final String VIDEO_URL = "https://www.bilibili.com/video/BV1GJ411x7h7";
    private static final Duration COLOR_FRAME_INTERVAL = Duration.millis(100.0);

    private final List<Animation> animations = new ArrayList<>();
    private final ReadOnlyBooleanWrapper running = new ReadOnlyBooleanWrapper();
    private final EventHandler<KeyEvent> escapeHandler = event -> {
        if (event.getCode() == KeyCode.ESCAPE && isRunning()) {
            stop();
            event.consume();
        }
    };
    private @Nullable EffectSession session;
    private @Nullable Timeline colorTimeline;
    private @Nullable Runnable pendingExternalAction;

    void request() {
        EffectPlan plan = EffectPlan.random();
        Controllers.confirm(
                warningFor(plan),
                "警告",
                MessageType.WARNING,
                () -> start(plan),
                null);
    }

    String warningFor(EffectPlan plan) {
        return plan.effects().contains(Effect.FLASH_COLORS)
                ? FLASH_WARNING
                : SHORT_WARNING;
    }

    void start(EffectPlan plan) {
        stop();
        Decorator decorator = Controllers.getDecorator();
        @Nullable Stage stage = decorator.getStage();
        if (stage == null) {
            return;
        }

        @Nullable Scene scene = decorator.getScene();
        Node root = decorator.getRoot();
        session = EffectSession.capture(decorator, stage, root);
        if (scene != null) {
            scene.addEventFilter(KeyEvent.KEY_PRESSED, escapeHandler);
        }
        running.set(true);
        pendingExternalAction = null;

        for (Effect effect : plan.effects()) {
            switch (effect) {
                case WHITEOUT -> applyWhiteout();
                case FLASH_COLORS -> startColorFlashing();
                case MIRROR -> applyMirror(root);
                case ZOOM -> applyZoom(stage, root);
                case SHRINK -> applyShrink(root);
                case ROTATE -> applyRotate(root);
                case FLY_AWAY -> applyFlyAway(stage);
                case VIDEO -> pendingExternalAction = this::confirmExternalVideo;
            }
        }

        Runnable externalAction = pendingExternalAction;
        pendingExternalAction = null;
        if (externalAction != null) {
            externalAction.run();
        }
    }

    boolean isRunning() {
        return running.get();
    }

    ReadOnlyBooleanProperty runningProperty() {
        return running.getReadOnlyProperty();
    }

    void stop() {
        Timeline colors = colorTimeline;
        colorTimeline = null;
        if (colors != null) {
            colors.stop();
        }
        for (Animation animation : List.copyOf(animations)) {
            animation.stop();
        }
        animations.clear();
        pendingExternalAction = null;

        EffectSession active = session;
        session = null;
        running.set(false);
        if (active == null) {
            return;
        }
        @Nullable Scene scene = active.decorator().getScene();
        if (scene != null) {
            scene.removeEventFilter(KeyEvent.KEY_PRESSED, escapeHandler);
        }
        active.restore();
        OceanThemeService.restoreSelectedPalette();
    }

    private void applyWhiteout() {
        OceanThemeService.previewWhiteoutPalette();
    }

    private void startColorFlashing() {
        Timeline timeline = new Timeline(new KeyFrame(COLOR_FRAME_INTERVAL, event -> {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            OceanThemeService.previewTemporaryPalette(
                    random.nextInt(360),
                    random.nextInt(40, 71),
                    random.nextInt(-20, 21),
                    true);
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        colorTimeline = timeline;
        timeline.play();
    }

    private void applyMirror(Node root) {
        root.setScaleX(ThreadLocalRandom.current().nextBoolean() ? -1.0 : 1.0);
        root.setScaleY(ThreadLocalRandom.current().nextBoolean() ? -1.0 : 1.0);
        if (root.getScaleX() == 1.0 && root.getScaleY() == 1.0) {
            root.setScaleX(-1.0);
        }
    }

    private void applyZoom(Stage stage, Node root) {
        root.setScaleX(root.getScaleX() * 2.5);
        root.setScaleY(root.getScaleY() * 2.5);
        Rectangle2D area = Screen.getPrimary().getVisualBounds();
        stage.setMaximized(false);
        stage.setX(area.getMinX() + 100.0);
        stage.setY(area.getMinY() + 100.0);
        stage.setWidth(Math.max(320.0, area.getWidth() - 200.0));
        stage.setHeight(Math.max(240.0, area.getHeight() - 200.0));
    }

    private void applyShrink(Node root) {
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(root.scaleXProperty(), root.getScaleX()),
                        new KeyValue(root.scaleYProperty(), root.getScaleY())),
                new KeyFrame(Duration.seconds(5.0),
                        new KeyValue(root.scaleXProperty(), 0.15, Interpolator.EASE_OUT),
                        new KeyValue(root.scaleYProperty(), 0.15, Interpolator.EASE_OUT)));
        animations.add(timeline);
        timeline.play();
    }

    private void applyRotate(Node root) {
        Rotate rotate = new Rotate(0.0, root.getLayoutBounds().getCenterX(),
                root.getLayoutBounds().getCenterY());
        root.getTransforms().add(rotate);
        double direction = ThreadLocalRandom.current().nextBoolean() ? 1.0 : -1.0;
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(rotate.angleProperty(), 0.0)),
                new KeyFrame(Duration.seconds(10000.0),
                        new KeyValue(rotate.angleProperty(), 1_000_000.0 * direction,
                                Interpolator.LINEAR)));
        animations.add(timeline);
        timeline.play();
    }

    private void applyFlyAway(Stage stage) {
        boolean horizontal = ThreadLocalRandom.current().nextBoolean();
        double direction = ThreadLocalRandom.current().nextBoolean() ? 1.0 : -1.0;
        double step = (horizontal ? 8.0 : 5.0) * direction;
        Timeline timeline = new Timeline(new KeyFrame(
                Duration.millis(10.0), event -> {
                    Rectangle2D bounds = screenBoundsFor(stage);
                    if (horizontal) {
                        double next = stage.getX() + step;
                        if (next > bounds.getMaxX()) {
                            next = bounds.getMinX() - stage.getWidth();
                        } else if (next + stage.getWidth() < bounds.getMinX()) {
                            next = bounds.getMaxX();
                        }
                        stage.setX(next);
                    } else {
                        double next = stage.getY() + step;
                        if (next > bounds.getMaxY()) {
                            next = bounds.getMinY() - stage.getHeight();
                        } else if (next + stage.getHeight() < bounds.getMinY()) {
                            next = bounds.getMaxY();
                        }
                        stage.setY(next);
                    }
                }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        animations.add(timeline);
        timeline.play();
    }

    private Rectangle2D screenBoundsFor(Stage stage) {
        List<Screen> screens = Screen.getScreensForRectangle(
                stage.getX(), stage.getY(),
                Math.max(1.0, stage.getWidth()),
                Math.max(1.0, stage.getHeight()));
        return (screens.isEmpty() ? Screen.getPrimary() : screens.get(0)).getBounds();
    }

    private void confirmExternalVideo() {
        Controllers.confirm(
                "此效果会在默认浏览器中打开外部视频。是否单独允许本次打开？",
                "打开外部视频",
                MessageType.WARNING,
                () -> FXUtils.openLink(VIDEO_URL),
                null);
    }

    enum Effect {
        WHITEOUT,
        FLASH_COLORS,
        MIRROR,
        ZOOM,
        SHRINK,
        ROTATE,
        FLY_AWAY,
        VIDEO
    }

    record EffectPlan(EnumSet<Effect> effects) {
        EffectPlan {
            effects = effects.isEmpty()
                    ? EnumSet.of(Effect.WHITEOUT)
                    : EnumSet.copyOf(effects);
        }

        @Override
        public EnumSet<Effect> effects() {
            return EnumSet.copyOf(effects);
        }

        static EffectPlan of(Effect... effects) {
            EnumSet<Effect> set = EnumSet.noneOf(Effect.class);
            for (Effect effect : effects) {
                set.add(effect);
            }
            return new EffectPlan(set);
        }

        static EffectPlan random() {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            Effect[] all = Effect.values();
            EnumSet<Effect> effects = EnumSet.of(all[random.nextInt(all.length)]);
            while (random.nextBoolean()) {
                effects.add(all[1 + random.nextInt(6)]);
            }
            return new EffectPlan(effects);
        }
    }

    private record EffectSession(Decorator decorator, Stage stage, Node root,
                                 double x, double y, double width, double height,
                                 boolean maximized,
                                 double scaleX, double scaleY, double rotate,
                                 List<javafx.scene.transform.Transform> transforms) {
        static EffectSession capture(Decorator decorator, Stage stage, Node root) {
            return new EffectSession(decorator, stage, root,
                    stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight(),
                    stage.isMaximized(),
                    root.getScaleX(), root.getScaleY(), root.getRotate(),
                    List.copyOf(root.getTransforms()));
        }

        void restore() {
            root.setScaleX(scaleX);
            root.setScaleY(scaleY);
            root.setRotate(rotate);
            root.getTransforms().setAll(transforms);
            stage.setMaximized(false);
            stage.setX(x);
            stage.setY(y);
            stage.setWidth(width);
            stage.setHeight(height);
            stage.setMaximized(maximized);
        }
    }
}
