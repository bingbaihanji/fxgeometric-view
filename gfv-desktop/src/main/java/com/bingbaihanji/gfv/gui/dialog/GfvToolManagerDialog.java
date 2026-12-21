package com.bingbaihanji.gfv.gui.dialog;

import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.gui.dialog.ToolManagerDialogModel;
import com.bingbaihanji.geo.common.gui.dialog.ToolManagerDialogModel.ToolManagerDialogListener;
import com.bingbaihanji.geo.common.gui.toolbar.ToolBar;
import com.bingbaihanji.geo.common.kernel.Macro;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * 管理工具对话框 (对照 GeoGebra desktop 的 ToolManagerDialogD).
 * <p>
 * 列出内核中全部 Macro 工具, 支持多选删除并在删除后同步工具栏定义, 命令字典与未保存状态.
 */
public final class GfvToolManagerDialog implements ToolManagerDialogListener {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final Stage stage;
    private final ToolManagerDialogModel model;
    private final ObservableList<Macro> macroItems = FXCollections.observableArrayList();
    private final ListView<Macro> macroList;
    private final Label emptyLabel = new Label();
    private final Button deleteAllButton = new Button();

    public GfvToolManagerDialog(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        this.stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("Tool.Manage"));
        this.stage.setResizable(true);
        this.model = new ToolManagerDialogModel(app, this);

        this.macroList = new ListView<>(macroItems);
        macroList.setPrefHeight(280);
        macroList.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        macroList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Macro item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                String name = item.getToolOrCommandName();
                String types = item.getMacroInput() == null ? "" : item.getNeededTypesString();
                setText(types == null || types.isEmpty() ? name : name + ": " + types);
            }
        });

        emptyLabel.setText(I18nUtil.getString("tool.manager.empty"));
        emptyLabel.setWrapText(true);
        emptyLabel.setVisible(false);
        emptyLabel.setManaged(false);

        Button deleteButton = new Button(loc.getMenu("Delete"));
        deleteButton.setOnAction(e -> deleteSelection(new ArrayList<>(
                macroList.getSelectionModel().getSelectedItems())));
        deleteAllButton.setText(loc.getMenu("Delete") + " " + loc.getMenu("All"));
        deleteAllButton.setOnAction(e -> deleteSelection(new ArrayList<>(macroItems)));
        Button closeButton = new Button(loc.getMenu("Close"));
        closeButton.setCancelButton(true);
        closeButton.setOnAction(e -> {
            app.updateCommandDictionary();
            stage.close();
        });

        Label heading = new Label(loc.getMenu("Tools"));
        heading.getStyleClass().add("gfv-prop-subtitle");
        HBox.setHgrow(heading, Priority.ALWAYS);

        VBox listBox = new VBox(6, heading, macroList, emptyLabel);
        VBox.setVgrow(macroList, Priority.ALWAYS);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(8, deleteButton, deleteAllButton, spacer, closeButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(10, listBox, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        VBox.setVgrow(listBox, Priority.ALWAYS);
        stage.setScene(GfvInputDialogs.styledScene(root, 520, 400));

        refreshMacros();
        if (gui != null && gui.getGfvDialogManager() != null) {
            gui.getGfvDialogManager().registerDialog(stage);
        }
        stage.show();
    }

    /**
     * 显示管理工具对话框.
     *
     * @param app 应用
     * @param gui GUI 管理器
     */
    public static void show(GfvApp app, GfvGuiManager gui) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> show(app, gui));
            return;
        }
        new GfvToolManagerDialog(app, gui);
    }

    /**
     * @return 对话框窗口
     */
    public Stage getStage() {
        return stage;
    }

    @Override
    public void removeMacroFromToolbar(int mode) {
        if (gui == null) {
            return;
        }
        String definition = gui.getToolbarDefinition();
        if (definition == null || definition.trim().isEmpty()) {
            definition = ToolBar.getAllTools(app);
        }
        gui.setToolBarDefinition(GfvToolbarConfigModel.removeMode(definition, mode));
    }

    @Override
    public void refreshCustomToolsInToolBar() {
        if (gui == null) {
            return;
        }
        gui.refreshCustomToolsInToolBar();
        gui.updateToolbar();
    }

    // 从内核重新读取全部宏工具并刷新列表与空状态提示
    private void refreshMacros() {
        ArrayList<Macro> macros = app.getKernel().getAllMacros();
        macroItems.setAll(macros == null ? new ArrayList<>() : macros);
        boolean empty = macroItems.isEmpty();
        emptyLabel.setVisible(empty);
        emptyLabel.setManaged(empty);
        deleteAllButton.setDisable(empty);
    }

    // 确认后删除选中的工具并刷新列表/工具栏
    private void deleteSelection(List<Macro> selection) {
        if (selection == null || selection.isEmpty()) {
            return;
        }
        if (!confirmDelete()) {
            return;
        }
        model.deleteTools(selection);
        List<Macro> deleted = model.getDeletedMacros();
        refreshMacros();
        if (!deleted.isEmpty()) {
            app.updateCommandDictionary();
            app.setUnsaved();
            if (gui != null) {
                gui.updateToolbar();
                gui.updateMenubar();
            }
            app.getKernel().notifyRepaint();
        }
    }

    // 删除前弹出确认框
    private boolean confirmDelete() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(loc.getMenu("Question"));
        alert.setHeaderText(null);
        alert.setContentText(loc.getMenu("Tool.DeleteQuestion"));
        ButtonType delete = new ButtonType(loc.getMenu("DeleteTool"),
                ButtonBar.ButtonData.OK_DONE);
        ButtonType keep = new ButtonType(loc.getMenu("DontDeleteTool"),
                ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(delete, keep);
        alert.initOwner(stage);
        ButtonType result = alert.showAndWait().orElse(keep);
        return result == delete;
    }
}
