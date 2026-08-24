package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXComboBox;
import com.jfoenix.controls.JFXTextArea;
import com.jfoenix.controls.JFXTextField;
import dev.hmclce.oceantheme.api.OceanComponentFactory;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import org.jetbrains.annotations.NotNull;

/**
 * Builds controls for plugins using Ocean's inherited palette.
 */
public class OceanComponentFactoryImpl implements OceanComponentFactory {

    @NotNull
    @Override
    public Region createCard(@NotNull String title) {
        VBox card = new VBox(12);
        card.setPadding(new Insets(15, 18, 15, 18));
        card.getStyleClass().add("ocean-api-card");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("ocean-api-card-title");
        card.getChildren().add(titleLabel);
        return card;
    }

    @NotNull
    @Override
    public Region createPrimaryButton(@NotNull String text) {
        JFXButton button = createButton(text);
        button.getStyleClass().add("ocean-api-primary-button");
        return button;
    }

    @NotNull
    @Override
    public Region createSecondaryButton(@NotNull String text) {
        JFXButton button = createButton(text);
        button.getStyleClass().add("ocean-api-secondary-button");
        return button;
    }

    @NotNull
    @Override
    public Region createTextField(@NotNull String promptText) {
        JFXTextField textField = new JFXTextField();
        textField.setPromptText(promptText);
        textField.getStyleClass().add("ocean-api-field");
        return textField;
    }

    @NotNull
    @Override
    public Region createTextArea(@NotNull String promptText) {
        JFXTextArea textArea = new JFXTextArea();
        textArea.setPromptText(promptText);
        textArea.setPrefRowCount(3);
        textArea.setWrapText(true);
        textArea.getStyleClass().add("ocean-api-field");
        return textArea;
    }

    @NotNull
    @Override
    public Region createComboBox(@NotNull String promptText) {
        JFXComboBox<String> comboBox = new JFXComboBox<>();
        comboBox.setPromptText(promptText);
        comboBox.getStyleClass().add("ocean-api-field");
        return comboBox;
    }

    @NotNull
    @Override
    public Region createWarningBox(@NotNull String message) {
        return createMessageBox(message, "ocean-api-warning");
    }

    @NotNull
    @Override
    public Region createInfoBox(@NotNull String message) {
        return createMessageBox(message, "ocean-api-info");
    }

    @NotNull
    @Override
    public Region createSuccessBox(@NotNull String message) {
        return createMessageBox(message, "ocean-api-success");
    }

    /** Creates the shared geometry for command buttons. */
    private static JFXButton createButton(String text) {
        JFXButton button = new JFXButton(text);
        button.setPrefHeight(32);
        button.setMinWidth(65);
        button.getStyleClass().add("ocean-api-button");
        return button;
    }

    /** Creates a semantic message surface whose colors come from CSS. */
    private static Region createMessageBox(String message, String semanticStyleClass) {
        VBox box = new VBox(5);
        box.setPadding(new Insets(12));
        box.getStyleClass().addAll("ocean-api-message", semanticStyleClass);

        Label label = new Label(message);
        label.setWrapText(true);
        label.getStyleClass().add("ocean-api-message-text");
        box.getChildren().add(label);
        return box;
    }
}
