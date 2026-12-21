package com.bingbaihanji.gfv.gui.dialog;

import java.util.ArrayList;
import java.util.LinkedHashSet;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.gui.toolbar.ToolBar;
import com.bingbaihanji.geo.common.kernel.Macro;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.ownership.GlobalScope;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * 自定义工具栏对话框 (对照 GeoGebra desktop 的 ToolbarConfigDialog).
 * <p>
 * 编辑工具栏定义字符串并通过 {@link GfvToolbarConfigModel} 校验,
 * 支持重置默认定义与应用到 {@link GfvGuiManager} 并刷新工具栏.
 */
public final class GfvToolbarConfigDialog {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final Stage stage;
    private final TextArea definitionArea;
    private final Label errorLabel = GfvInputDialogs.createErrorLabel();
    private final ObservableList<Integer> referenceItems = FXCollections.observableArrayList();
    private final ListView<Integer> referenceList;

    public GfvToolbarConfigDialog(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        this.stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("Toolbar.Customize"));
        this.stage.setResizable(true);

        String initial = gui == null ? null : gui.getToolbarDefinition();
        if (initial == null || initial.trim().isEmpty()) {
            initial = GfvToolbarConfigModel.defaultDefinition(app);
        }
        this.definitionArea = new TextArea(initial);
        definitionArea.setWrapText(true);
        definitionArea.setPrefRowCount(12);
        definitionArea.setPrefColumnCount(36);
        definitionArea.getStyleClass().add("gfv-dialog-input");
        definitionArea.textProperty().addListener((obs, oldText, newText) ->
                GfvInputDialogs.setErrorLabel(errorLabel, null));

        this.referenceList = new ListView<>(referenceItems);
        referenceList.setPrefWidth(230);
        referenceList.setPrefHeight(260);
        referenceList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Integer item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                String name = app.getToolName(item.intValue());
                setText(item + "  " + (name == null ? "" : name));
            }
        });
        referenceList.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                insertSelectedMode();
            }
        });
        Button insertButton = new Button(loc.getMenu("Insert"));
        insertButton.disableProperty().bind(referenceList.getSelectionModel()
                .selectedItemProperty().isNull());
        insertButton.setOnAction(e -> insertSelectedMode());

        Label editorTitle = new Label(loc.getMenu("Toolbar"));
        editorTitle.getStyleClass().add("gfv-prop-subtitle");
        Label hint = new Label(I18nUtil.getString("toolbar.config.hint"));
        hint.setWrapText(true);
        VBox editorBox = new VBox(6, editorTitle, hint, definitionArea, errorLabel);
        HBox.setHgrow(editorBox, Priority.ALWAYS);

        Label referenceTitle = new Label(loc.getMenu("Tools"));
        referenceTitle.getStyleClass().add("gfv-prop-subtitle");
        VBox referenceBox = new VBox(6, referenceTitle, referenceList, insertButton);

        HBox content = new HBox(12, editorBox, referenceBox);
        content.setPadding(new Insets(2));

        Button resetButton = new Button(loc.getMenu("Toolbar.ResetDefault"));
        resetButton.getStyleClass().add("gfv-prop-button-outlined");
        resetButton.setOnAction(e -> {
            definitionArea.setText(GfvToolbarConfigModel.defaultDefinition(app));
            definitionArea.positionCaret(definitionArea.getText().length());
            GfvInputDialogs.setErrorLabel(errorLabel, null);
        });
        Button closeButton = new Button(loc.getMenu("Close"));
        closeButton.setCancelButton(true);
        closeButton.setOnAction(e -> stage.close());
        Button applyButton = new Button(loc.getMenu("Apply"));
        applyButton.setDefaultButton(true);
        applyButton.getStyleClass().add("gfv-dialog-ok");
        applyButton.setOnAction(e -> applyDefinition());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(8, resetButton, spacer, closeButton, applyButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(10, content, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 680, 460));

        buildReferenceItems();
        if (gui != null && gui.getGfvDialogManager() != null) {
            gui.getGfvDialogManager().registerDialog(stage);
        }
        stage.show();
    }

    /**
     * 显示自定义工具栏对话框.
     *
     * @param app 应用
     * @param gui GUI 管理器
     */
    public static void show(GfvApp app, GfvGuiManager gui) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> show(app, gui));
            return;
        }
        new GfvToolbarConfigDialog(app, gui);
    }

    /**
     * @return 对话框窗口
     */
    public Stage getStage() {
        return stage;
    }

    // 汇总标准工具与当前宏工具编号用于参考列表
    private void buildReferenceItems() {
        LinkedHashSet<Integer> modes = new LinkedHashSet<>();
        String standard = ToolBar.getAllToolsNoMacros(app.isHTML5Applet(),
                GlobalScope.isExamActive(app), app);
        modes.addAll(GfvToolbarConfigModel.extractModes(standard));
        ArrayList<Macro> macros = app.getKernel().getAllMacros();
        if (macros != null) {
            for (int i = 0; i < macros.size(); i++) {
                modes.add(EuclidianConstants.MACRO_MODE_ID_OFFSET + i);
            }
        }
        referenceItems.setAll(modes);
    }

    // 将参考列表选中的工具编号插入编辑区光标位置
    private void insertSelectedMode() {
        Integer mode = referenceList.getSelectionModel().getSelectedItem();
        if (mode == null) {
            return;
        }
        definitionArea.replaceSelection(mode + " ");
        GfvInputDialogs.setErrorLabel(errorLabel, null);
        definitionArea.requestFocus();
    }

    // 校验定义并应用到工具栏, 非法时保留原工具栏并内联提示
    private void applyDefinition() {
        String raw = definitionArea.getText();
        String errorKey = GfvToolbarConfigModel.validate(raw, app);
        if (errorKey != null) {
            GfvInputDialogs.setErrorLabel(errorLabel, I18nUtil.getString(errorKey));
            return;
        }
        String normalized;
        try {
            normalized = GfvToolbarConfigModel.normalize(raw, app);
        } catch (IllegalArgumentException e) {
            String key = e.getMessage() == null
                    ? GfvToolbarConfigModel.ERROR_INVALID_TOOL : e.getMessage();
            GfvInputDialogs.setErrorLabel(errorLabel, I18nUtil.getString(key));
            return;
        }
        GfvInputDialogs.setErrorLabel(errorLabel, null);
        if (gui != null) {
            gui.setToolBarDefinition(normalized);
            gui.updateToolbar();
            gui.updateMenubar();
        }
        app.setUnsaved();
        definitionArea.setText(normalized);
    }
}
