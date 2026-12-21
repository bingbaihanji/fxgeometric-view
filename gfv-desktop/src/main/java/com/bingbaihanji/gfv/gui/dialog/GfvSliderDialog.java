package com.bingbaihanji.gfv.gui.dialog;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.gui.dialog.SliderInputDialogModel;
import com.bingbaihanji.geo.common.gui.dialog.SliderInputDialogModel.Field;
import com.bingbaihanji.geo.common.gui.dialog.SliderInputDialogModel.SliderType;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * 滑块创建对话框（复用 {@link SliderInputDialogModel}，对照 desktop 的 SliderDialogD）。
 */
public final class GfvSliderDialog {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final SliderInputDialogModel model;
    private final Stage stage;
    private final ToggleGroup typeGroup = new ToggleGroup();
    private final RadioButton numberButton;
    private final RadioButton angleButton;
    private final TextField nameField;
    private final TextField minField;
    private final TextField maxField;
    private final TextField stepField;
    private final Label errorLabel = GfvInputDialogs.createErrorLabel();
    private final boolean[] loading = {false};

    private GfvSliderDialog(GfvApp app, GfvGuiManager gui, GfvDialogManager manager, int x, int y) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        this.model = new SliderInputDialogModel(app,
                (EuclidianView) app.getActiveEuclidianView(), loc, app.getKernel(), x, y);

        stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("Slider"));
        numberButton = new RadioButton(loc.getMenu("Number"));
        numberButton.setToggleGroup(typeGroup);
        numberButton.setUserData(SliderType.NUMBER);
        angleButton = new RadioButton(loc.getMenu("Angle"));
        angleButton.setToggleGroup(typeGroup);
        angleButton.setUserData(SliderType.ANGLE);
        numberButton.setSelected(true);
        typeGroup.selectedToggleProperty().addListener((obs, oldV, newV) -> {
            if (loading[0] || newV == null) {
                return;
            }
            loadFields((SliderType) newV.getUserData());
            GfvInputDialogs.setErrorLabel(errorLabel, null);
        });

        nameField = new TextField();
        minField = new TextField();
        maxField = new TextField();
        stepField = new TextField();
        nameField.setPrefColumnCount(16);
        minField.setPrefColumnCount(16);
        maxField.setPrefColumnCount(16);
        stepField.setPrefColumnCount(16);
        nameField.getStyleClass().add("gfv-dialog-input");
        minField.getStyleClass().add("gfv-dialog-input");
        maxField.getStyleClass().add("gfv-dialog-input");
        stepField.getStyleClass().add("gfv-dialog-input");

        for (TextField field : new TextField[] {nameField, minField, maxField, stepField}) {
            field.focusedProperty().addListener((obs, was, now) -> {
                if (was && !now) {
                    validateSingle(field);
                }
            });
        }
        nameField.setOnAction(e -> validateSingle(nameField));
        minField.setOnAction(e -> validateSingle(minField));
        maxField.setOnAction(e -> validateSingle(maxField));
        stepField.setOnAction(e -> validateSingle(stepField));

        HBox typeRow = new HBox(12, numberButton, angleButton);
        typeRow.setAlignment(Pos.CENTER_LEFT);
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(6);
        addRow(grid, 0, loc.getMenu("Name"), nameField);
        addRow(grid, 1, loc.getMenu("Minimum"), minField);
        addRow(grid, 2, loc.getMenu("Maximum"), maxField);
        addRow(grid, 3, loc.getMenu("Step"), stepField);

        VBox root = new VBox(8);
        root.getStyleClass().add("gfv-dialog-root");
        root.setPadding(new Insets(14));
        root.getChildren().addAll(typeRow, grid, errorLabel,
                GfvInputDialogs.createButtonBar(this::onOk, this::onCancel, app));
        stage.setScene(GfvInputDialogs.styledScene(root, 360, 220));
        loadFields(SliderType.NUMBER);
        if (manager != null) {
            manager.registerDialog(stage);
        }
        stage.show();
        nameField.requestFocus();
    }

    private void addRow(GridPane grid, int row, String labelText, TextField field) {
        Label label = new Label(labelText);
        label.setMinWidth(80);
        grid.add(label, 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
    }

    private SliderType currentType() {
        return numberButton.isSelected() ? SliderType.NUMBER : SliderType.ANGLE;
    }

    private Field fieldOf(TextField field) {
        if (field == nameField) {
            return Field.NAME;
        }
        if (field == minField) {
            return Field.MIN;
        }
        if (field == maxField) {
            return Field.MAX;
        }
        return Field.STEP;
    }

    private TextField textFieldOf(Field field) {
        return switch (field) {
            case NAME -> nameField;
            case MIN -> minField;
            case MAX -> maxField;
            case STEP -> stepField;
        };
    }

    private void loadFields(SliderType type) {
        loading[0] = true;
        try {
            nameField.setText(model.getLastValidField(type, Field.NAME));
            minField.setText(model.getLastValidField(type, Field.MIN));
            maxField.setText(model.getLastValidField(type, Field.MAX));
            stepField.setText(model.getLastValidField(type, Field.STEP));
        } finally {
            loading[0] = false;
        }
    }

    private boolean validateSingle(TextField field) {
        if (loading[0]) {
            return true;
        }
        String error = model.validateField(currentType(), fieldOf(field), field.getText());
        if (error != null) {
            GfvInputDialogs.setErrorLabel(errorLabel, error);
            return false;
        }
        GfvInputDialogs.setErrorLabel(errorLabel, null);
        return true;
    }

    private void onOk() {
        SliderType type = currentType();
        for (Field field : new Field[] {Field.NAME, Field.MIN, Field.MAX, Field.STEP}) {
            TextField tf = textFieldOf(field);
            String error = model.validateField(type, field, tf.getText());
            if (error != null) {
                GfvInputDialogs.setErrorLabel(errorLabel, error);
                tf.requestFocus();
                return;
            }
        }
        boolean ok = model.submit(type, nameField.getText(), minField.getText(),
                maxField.getText(), stepField.getText());
        if (ok) {
            stage.close();
            if (gui != null) {
                gui.updateStyleBar();
            }
            app.getKernel().notifyRepaint();
        } else {
            GfvInputDialogs.setErrorLabel(errorLabel, loc.getError("IllegalArgument"));
        }
    }

    private void onCancel() {
        stage.close();
    }

    public static boolean show(GfvApp app, GfvGuiManager gui, GfvDialogManager manager, int x, int y) {
        new GfvSliderDialog(app, gui, manager, x, y);
        return true;
    }
}
