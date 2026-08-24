package dev.hmclce.oceantheme;

import com.jfoenix.controls.JFXButton;
import com.jfoenix.controls.JFXTextField;
import dev.hmclce.oceantheme.mixin.AbstractInstallersPageAccessor;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SkinBase;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.jackhuang.hmcl.ui.InstallerItem;
import org.jackhuang.hmcl.ui.SVG;
import org.jackhuang.hmcl.ui.download.AbstractInstallersPage;

import java.net.URL;
import java.util.Objects;

import static org.jackhuang.hmcl.util.i18n.I18n.i18n;

/**
 * PCL Nex-style vertical installer selector backed by HMCL's original
 * InstallerItem controls, validators and callbacks.
 */
public final class OceanInstallersPageSkin extends SkinBase<AbstractInstallersPage> {
    private static final String GAME_LIBRARY_ID = "game";
    private static final String STYLESHEET = stylesheetUrl();

    public OceanInstallersPageSkin(AbstractInstallersPage control) {
        super(control);

        AbstractInstallersPageAccessor access = (AbstractInstallersPageAccessor) control;
        BorderPane root = new BorderPane();
        root.getStyleClass().add("ocean-installers-page");
        root.getStylesheets().add(STYLESHEET);

        VBox content = new VBox(12.0);
        content.getStyleClass().add("ocean-installers-content");
        content.setFillWidth(true);
        content.getChildren().add(createNameCard(control, access.oceanTheme$getNameField()));

        for (InstallerItem library : access.oceanTheme$getInstallerGroup().getLibraries()) {
            // Ocean Theme represents the selected Minecraft version in the name card;
            // the remaining rows are optional loaders and APIs.
            if (GAME_LIBRARY_ID.equals(library.getLibraryId())) {
                continue;
            }

            library.getStyleClass().add("ocean-installer-component");
            library.setMinWidth(0.0);
            library.setMaxWidth(Double.MAX_VALUE);
            VBox.setVgrow(library, Priority.NEVER);
            content.getChildren().add(library);
        }

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.getStyleClass().add("ocean-installers-scroll");
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        root.setCenter(scrollPane);

        JFXButton installButton = new JFXButton(i18n("button.install"));
        installButton.getStyleClass().add("ocean-installers-start");
        installButton.setGraphic(SVG.DOWNLOAD.createIcon(17.0));
        installButton.disableProperty().bind(access.oceanTheme$getInstallableProperty().not());
        installButton.setOnAction(event -> access.oceanTheme$invokeInstall());
        OceanAnimations.installButtonPress(installButton);

        HBox actions = new HBox(installButton);
        actions.getStyleClass().add("ocean-installers-actions");
        actions.setAlignment(Pos.CENTER);
        root.setBottom(actions);

        getChildren().setAll(root);
    }

    private static HBox createNameCard(AbstractInstallersPage control, JFXTextField nameField) {
        HBox card = new HBox(12.0);
        card.getStyleClass().add("ocean-installers-name-card");
        card.setAlignment(Pos.CENTER_LEFT);

        Node icon = SVG.PACKAGE2.createIcon(25.0);
        icon.getStyleClass().add("ocean-installers-game-icon");

        VBox description = new VBox(1.0);
        description.getStyleClass().add("ocean-installers-game-description");
        Label product = new Label("Minecraft");
        product.getStyleClass().add("ocean-installers-game-name");
        Label version = new Label(control.getTitle());
        version.getStyleClass().add("ocean-installers-game-version");
        description.getChildren().setAll(product, version);

        nameField.getStyleClass().add("ocean-installers-name-field");
        nameField.setPromptText(i18n("version.name"));
        nameField.setMinWidth(80.0);
        nameField.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(nameField, Priority.ALWAYS);

        card.getChildren().setAll(icon, description, nameField);
        HBox.setMargin(nameField, new Insets(0.0, 1.0, 0.0, 8.0));
        return card;
    }

    private static String stylesheetUrl() {
        URL resource = Objects.requireNonNull(
                OceanInstallersPageSkin.class.getResource("ocean-installers-page.css"),
                "Missing bundled Ocean Theme installers stylesheet"
        );
        return resource.toExternalForm();
    }
}
