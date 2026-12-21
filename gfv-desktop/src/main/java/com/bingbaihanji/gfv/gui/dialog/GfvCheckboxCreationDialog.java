package com.bingbaihanji.gfv.gui.dialog;

import java.util.List;
import java.util.TreeSet;

import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.kernel.CircularDefinitionException;
import com.bingbaihanji.geo.common.kernel.geos.GeoBoolean;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;

/**
 * 复选框（显示/隐藏对象）创建对话框（对照 desktop 的 CheckboxCreationDialog）。
 */
public final class GfvCheckboxCreationDialog {

    private GfvCheckboxCreationDialog(GfvApp app, GfvGuiManager gui, GfvDialogManager manager,
            GPoint corner, GeoBoolean existing) {
        Localization loc = app.getLocalization();
        Stage stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("CheckBoxTitle"));

        ObservableList<GeoElement> selected = FXCollections.observableArrayList();
        for (GeoElement geo : app.getSelectionManager().getSelectedGeos()) {
            if (geo.isEuclidianShowable() && !selected.contains(geo)) {
                selected.add(geo);
            }
        }

        TextField captionField = new TextField(existing == null ? ""
                : existing.getCaption(com.bingbaihanji.geo.common.kernel.StringTemplate.defaultTemplate));
        captionField.getStyleClass().add("gfv-dialog-input");
        captionField.setPromptText(loc.getMenu("Button.Caption"));

        ListView<GeoElement> listView = new ListView<>(selected);
        listView.setPrefHeight(140);
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(GeoElement item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getLabelSimple());
            }
        });

        ComboBox<GeoElement> addCombo = new ComboBox<>();
        StringConverter<GeoElement> converter = new StringConverter<>() {
            @Override
            public String toString(GeoElement object) {
                return object == null ? "" : object.getLabelSimple();
            }

            @Override
            public GeoElement fromString(String string) {
                return null;
            }
        };
        addCombo.setConverter(converter);
        addCombo.setPromptText(loc.getMenu("Add") + " ...");
        addCombo.setMaxWidth(Double.MAX_VALUE);
        TreeSet<GeoElement> sorted = app.getKernel().getConstruction().getGeoSetNameDescriptionOrder();
        ObservableList<GeoElement> candidates = FXCollections.observableArrayList();
        for (GeoElement geo : sorted) {
            if (geo.isEuclidianShowable() && !selected.contains(geo)) {
                candidates.add(geo);
            }
        }
        addCombo.setItems(candidates);
        boolean[] adding = {false};
        addCombo.setOnAction(e -> {
            if (adding[0]) {
                return;
            }
            GeoElement chosen = addCombo.getValue();
            if (chosen != null) {
                adding[0] = true;
                if (!selected.contains(chosen)) {
                    selected.add(chosen);
                }
                candidates.remove(chosen);
                addCombo.setValue(null);
                adding[0] = false;
            }
        });

        Label captionLabel = new Label(loc.getMenu("Button.Caption") + ":");
        HBox captionRow = new HBox(8, captionLabel, captionField);
        captionRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(captionField, Priority.ALWAYS);
        Label listLabel = new Label(loc.getMenu("Objects") + " ("
                + loc.getMenu("ShowObject") + "/" + loc.getMenu("Hide") + ")");
        Label errorLabel = GfvInputDialogs.createErrorLabel();

        Button apply = new Button(loc.getMenu("Apply"));
        apply.setDefaultButton(true);
        apply.getStyleClass().add("gfv-dialog-ok");
        Button cancel = new Button(loc.getMenu("Cancel"));
        cancel.setCancelButton(true);
        cancel.setOnAction(e -> stage.close());
        apply.setOnAction(e -> {
            GeoBoolean target = existing;
            try {
                if (target == null) {
                    target = new GeoBoolean(app.getKernel().getConstruction());
                    target.setAbsoluteScreenLoc(corner == null ? 100 : corner.x,
                            corner == null ? 100 : corner.y);
                    target.setLabel(null);
                }
                for (GeoElement geo : selected) {
                    geo.setShowObjectCondition(target);
                }
                String caption = captionField.getText() == null ? "" : captionField.getText().trim();
                if (!caption.isEmpty()) {
                    target.setCaption(caption);
                }
                target.setValue(true);
                target.setEuclidianVisible(true);
                target.setLabelVisible(true);
                target.updateRepaint();
                app.storeUndoInfo();
                app.getKernel().notifyRepaint();
                if (gui != null) {
                    gui.updateStyleBar();
                    gui.updateMenubar();
                }
                stage.close();
            } catch (CircularDefinitionException ex) {
                GfvInputDialogs.setErrorLabel(errorLabel,
                        app.getLocalization().getError("CircularDefinition") == null
                                ? loc.getMenu("CircularDefinition")
                                : app.getLocalization().getError("CircularDefinition"));
            } catch (RuntimeException ex) {
                GfvInputDialogs.setErrorLabel(errorLabel, ex.getMessage() == null
                        ? ex.toString() : ex.getMessage());
            }
        });

        HBox buttons = new HBox(8);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        buttons.getChildren().addAll(cancel, apply);
        VBox root = new VBox(8, captionRow, listLabel, listView, addCombo, errorLabel, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        VBox.setVgrow(listView, Priority.ALWAYS);
        stage.setScene(GfvInputDialogs.styledScene(root, 380, 360));
        if (manager != null) {
            manager.registerDialog(stage);
        }
        stage.show();
        captionField.requestFocus();
    }

    public static void show(GfvApp app, GfvGuiManager gui, GfvDialogManager manager,
            GPoint corner, GeoBoolean bool) {
        new GfvCheckboxCreationDialog(app, gui, manager, corner == null ? new GPoint(100, 100) : corner,
                bool);
    }
}
