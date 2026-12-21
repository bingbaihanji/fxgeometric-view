package com.bingbaihanji.gfv.gui.dialog;

import java.util.ArrayList;

import com.bingbaihanji.geo.common.gui.dialog.ButtonDialogModel;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

/**
 * 按钮 / 输入框创建对话框（复用 {@link ButtonDialogModel}，对照 desktop 的 ButtonDialogD）。
 */
public final class GfvButtonDialog {

    private GfvButtonDialog(GfvApp app, GfvGuiManager gui, GfvDialogManager manager,
            int x, int y, boolean textfield) {
        Localization loc = app.getLocalization();
        ButtonDialogModel model = new ButtonDialogModel(app, x, y, textfield);
        Stage stage = GfvInputDialogs.createStage(app, gui, model.getTitle());

        TextField captionField = new TextField(model.getInitString());
        captionField.getStyleClass().add("gfv-dialog-input");
        TextArea scriptArea = new TextArea(model.getClickScript());
        scriptArea.setPrefRowCount(6);
        scriptArea.setWrapText(true);
        scriptArea.getStyleClass().add("gfv-prop-textarea");
        Label errorLabel = GfvInputDialogs.createErrorLabel();

        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        Label captionLabel = new Label(loc.getMenu("Button.Caption") + ":");
        Label scriptLabel = new Label(loc.getMenu("Script") + ":");
        grid.add(captionLabel, 0, 0);
        grid.add(captionField, 1, 0);
        grid.add(scriptLabel, 0, 1);
        grid.add(scriptArea, 1, 1);
        GridPane.setHgrow(captionField, Priority.ALWAYS);
        GridPane.setHgrow(scriptArea, Priority.ALWAYS);

        ComboBox<GeoElement> linkCombo = null;
        if (model.isTextField()) {
            linkCombo = new ComboBox<>();
            ArrayList<GeoElement> options = model.getLinkableObjects();
            linkCombo.setItems(javafx.collections.FXCollections.observableArrayList(options));
            linkCombo.setConverter(new StringConverter<>() {
                @Override
                public String toString(GeoElement object) {
                    return object == null ? "" : object.getLabelSimple();
                }

                @Override
                public GeoElement fromString(String string) {
                    return null;
                }
            });
            linkCombo.getSelectionModel().selectFirst();
            final ComboBox<GeoElement> comboRef = linkCombo;
            linkCombo.setOnAction(e -> model.setLinkedGeo(comboRef.getValue()));
            grid.add(new Label(loc.getMenu("InputBox") + ":"), 0, 2);
            grid.add(linkCombo, 1, 2);
            GridPane.setHgrow(linkCombo, Priority.ALWAYS);
        }

        javafx.scene.control.Button ok = new javafx.scene.control.Button(loc.getMenu("OK"));
        ok.setDefaultButton(true);
        ok.getStyleClass().add("gfv-dialog-ok");
        javafx.scene.control.Button cancel = new javafx.scene.control.Button(loc.getMenu("Cancel"));
        cancel.setCancelButton(true);
        cancel.setOnAction(e -> stage.close());
        ok.setOnAction(e -> {
            try {
                GfvInputDialogs.setErrorLabel(errorLabel, null);
                model.apply(captionField.getText() == null ? "" : captionField.getText(),
                        scriptArea.getText() == null ? "" : scriptArea.getText());
                if (gui != null) {
                    gui.updateStyleBar();
                    gui.updateMenubar();
                }
                app.getKernel().notifyRepaint();
                stage.close();
            } catch (RuntimeException ex) {
                GfvInputDialogs.setErrorLabel(errorLabel, ex.getMessage() == null
                        ? ex.toString() : ex.getMessage());
            }
        });
        HBox buttons = new HBox(8);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.getChildren().addAll(cancel, ok);

        VBox root = new VBox(8, grid, errorLabel, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 420, 300));
        if (manager != null) {
            manager.registerDialog(stage);
        }
        stage.show();
        captionField.requestFocus();
    }

    public static boolean show(GfvApp app, GfvGuiManager gui, GfvDialogManager manager,
            int x, int y, boolean textfield) {
        new GfvButtonDialog(app, gui, manager, x, y, textfield);
        return true;
    }
}
