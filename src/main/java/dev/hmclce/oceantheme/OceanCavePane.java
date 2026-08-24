package dev.hmclce.oceantheme;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.jackhuang.hmcl.ui.construct.PageAware;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/** PCL Nex-style echo-cave card with one guarded typewriter sequence. */
@NotNullByDefault
final class OceanCavePane extends VBox implements PageAware {
    static final String DEFAULT_TEXT = "反复点击这里可以查看 Ocean Theme 作者与各位沙雕网友乱七八糟的留言！";

    private final Label message;
    private final Supplier<String> messageSupplier;
    private @Nullable Animation activeAnimation;
    private boolean animating;

    OceanCavePane() {
        this(() -> OceanCaveMessages.DEFAULT.randomMessage(ThreadLocalRandom.current()));
    }

    OceanCavePane(Supplier<String> messageSupplier) {
        this.messageSupplier = messageSupplier;

        Label title = new Label("回声洞");
        title.getStyleClass().add("ocean-shell-card-title");
        message = new Label(DEFAULT_TEXT);
        message.setWrapText(true);
        message.setMaxWidth(Double.MAX_VALUE);
        message.setMinHeight(34.0);
        message.getStyleClass().add("ocean-cave-message");

        getStyleClass().addAll("ocean-shell-card", "ocean-cave-card");
        setSpacing(11.0);
        getChildren().addAll(title, message);
        setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                playNextMessage();
            }
        });
    }

    boolean playNextMessage() {
        if (animating) {
            return false;
        }
        animating = true;
        startTypewriter(messageSupplier.get());
        return true;
    }

    private void startTypewriter(String fullText) {
        if (!animating) {
            return;
        }
        if (fullText.isEmpty()) {
            finish(fullText);
            return;
        }

        message.setText("");
        Timeline typewriter = new Timeline();
        for (int index = 1; index <= fullText.length(); index++) {
            int end = index;
            typewriter.getKeyFrames().add(new KeyFrame(
                    Duration.millis(index * 30.0),
                    event -> message.setText(fullText.substring(0, end))));
        }
        activeAnimation = typewriter;
        typewriter.setOnFinished(event -> finish(fullText));
        typewriter.play();
    }

    void stopAndRestore() {
        Animation animation = activeAnimation;
        activeAnimation = null;
        if (animation != null) {
            animation.stop();
        }
        animating = false;
        message.setOpacity(1.0);
        message.setText(DEFAULT_TEXT);
    }

    boolean isAnimating() {
        return animating;
    }

    String displayedText() {
        return message.getText();
    }

    double messageOpacity() {
        return message.getOpacity();
    }

    private void finish(String fullText) {
        activeAnimation = null;
        message.setText(fullText);
        message.setOpacity(1.0);
        animating = false;
    }

    @Override
    public void onPageShown() {
        // The card has no ambient work while idle.
    }

    @Override
    public void onPageHidden() {
        stopAndRestore();
    }
}
