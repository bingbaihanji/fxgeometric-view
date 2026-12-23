package com.bingbaihanji.gfv.gui.dialog;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.gui.dialog.ToolCreationDialogModel;
import com.bingbaihanji.geo.common.kernel.Macro;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvTooltips;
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
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.StringConverter;

/**
 * 新建工具对话框 (对照 GeoGebra desktop 的 ToolCreationDialogD).
 * <p>
 * 复用公共 {@link ToolCreationDialogModel} 管理输入/输出对象, 提供列表添加/移除/上移/下移,
 * 工具名称/命令名称/帮助/图标设置, 以及基于内核 Macro 的真实创建与覆盖流程.
 */
public final class GfvToolCreationDialog {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final Stage stage;
    private final ToolCreationDialogModel model;

    private final ObservableList<GeoElement> inputItems = FXCollections.observableArrayList();
    private final ObservableList<GeoElement> outputItems = FXCollections.observableArrayList();
    private final ObservableList<GeoElement> inputCandidateItems = FXCollections.observableArrayList();
    private final ObservableList<GeoElement> outputCandidateItems = FXCollections.observableArrayList();
    private final ListView<GeoElement> inputListView;
    private final ListView<GeoElement> outputListView;
    private final ComboBox<GeoElement> inputCombo;
    private final ComboBox<GeoElement> outputCombo;
    private final TextField toolNameField = new TextField();
    private final TextField commandNameField = new TextField();
    private final TextField toolHelpField = new TextField();
    private final CheckBox showInToolBarBox = new CheckBox();
    private final ImageView iconPreview = new ImageView();
    private final Label iconPathLabel = new Label();
    private final Label errorLabel = GfvInputDialogs.createErrorLabel();

    private String iconFileName = "";
    private boolean commandNameLockedByUser;
    private boolean syncingCommandName;

    public GfvToolCreationDialog(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        this.stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("Tool.CreateNew"));
        this.stage.setResizable(true);

        this.inputListView = createGeoListView(inputItems);
        this.outputListView = createGeoListView(outputItems);
        this.inputCombo = createGeoCombo(inputCandidateItems);
        this.outputCombo = createGeoCombo(outputCandidateItems);

        toolNameField.getStyleClass().add("gfv-dialog-input");
        commandNameField.getStyleClass().add("gfv-dialog-input");
        toolHelpField.getStyleClass().add("gfv-dialog-input");
        showInToolBarBox.setText(loc.getMenu("ShowInToolBar"));
        showInToolBarBox.setSelected(true);
        iconPreview.setFitWidth(32);
        iconPreview.setFitHeight(32);
        iconPreview.setPreserveRatio(true);
        iconPreview.setSmooth(true);
        iconPathLabel.setWrapText(true);
        iconPathLabel.setMaxWidth(240);

        VBox outputSection = buildGeoSection(true);
        VBox inputSection = buildGeoSection(false);
        VBox nameSection = buildNameSection();

        VBox content = new VBox(12, outputSection, inputSection, nameSection, errorLabel);
        content.setPadding(new Insets(2));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefViewportHeight(430);
        scroll.getStyleClass().add("gfv-about-scroll");

        Button cancel = new Button(loc.getMenu("Cancel"));
        cancel.setCancelButton(true);
        cancel.setOnAction(e -> stage.close());
        Button create = new Button(loc.getMenu("Create"));
        create.setDefaultButton(true);
        create.getStyleClass().add("gfv-dialog-ok");
        create.setOnAction(e -> onCreate());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(8, spacer, cancel, create);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(10, scroll, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 600, 600));

        this.model = new ToolCreationDialogModel(app, this::onModelListsChanged);
        initDefaultName();
        bindNameFields();
        model.initAddLists();
        model.addSelectedGeosToOutput();
        if (model.getInputList().length == 0 && model.getOutputList().length > 0) {
            model.updateInputList();
        }
        refreshLists();

        if (gui != null && gui.getGfvDialogManager() != null) {
            gui.getGfvDialogManager().registerDialog(stage);
        }
        stage.show();
        toolNameField.requestFocus();
        toolNameField.selectAll();
    }

    /**
     * 显示新建工具对话框.
     *
     * @param app 应用
     * @param gui GUI 管理器
     */
    public static void show(GfvApp app, GfvGuiManager gui) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> show(app, gui));
            return;
        }
        new GfvToolCreationDialog(app, gui);
    }

    /**
     * @return 对话框窗口
     */
    public Stage getStage() {
        return stage;
    }

    // 构建输入/输出对象区域 (上方添加下拉框, 中间多选列表, 右侧移动与移除按钮)
    private VBox buildGeoSection(boolean output) {
        String headingText = loc.getMenu(output ? "OutputObjects" : "InputObjects");
        Label heading = new Label(headingText);
        heading.getStyleClass().add("gfv-prop-subtitle");
        Label hint = new Label(loc.getMenu("Tool.SelectObjects"));
        hint.setWrapText(true);

        ComboBox<GeoElement> combo = output ? outputCombo : inputCombo;
        ListView<GeoElement> listView = output ? outputListView : inputListView;
        Button addButton = new Button(I18nUtil.getString("dialog.add"));
        addButton.disableProperty().bind(combo.valueProperty().isNull());
        addButton.setOnAction(e -> {
            GeoElement geo = combo.getValue();
            if (geo == null) {
                return;
            }
            GfvInputDialogs.setErrorLabel(errorLabel, null);
            if (output) {
                model.addToOutput(geo);
            } else {
                model.addToInput(geo);
            }
        });
        HBox.setHgrow(combo, Priority.ALWAYS);
        HBox addRow = new HBox(8, combo, addButton);
        addRow.setAlignment(Pos.CENTER_LEFT);

        Button upButton = new Button("▲");
        upButton.setTooltip(GfvTooltips.create(loc.getMenu("Up")));
        upButton.setOnAction(e -> moveSelection(listView, output, true));
        Button downButton = new Button("▼");
        downButton.setTooltip(GfvTooltips.create(loc.getMenu("Down")));
        downButton.setOnAction(e -> moveSelection(listView, output, false));
        Button removeButton = new Button("✘");
        removeButton.setTooltip(GfvTooltips.create(loc.getMenu("Remove")));
        removeButton.setOnAction(e -> removeSelection(listView, output));
        VBox actionButtons = new VBox(6, upButton, downButton, removeButton);

        HBox.setHgrow(listView, Priority.ALWAYS);
        HBox listRow = new HBox(6, listView, actionButtons);
        listRow.setAlignment(Pos.TOP_LEFT);
        return new VBox(6, heading, hint, addRow, listRow);
    }

    // 构建工具名称/命令/帮助/图标设置区域
    private VBox buildNameSection() {
        Label heading = new Label(loc.getMenu("NameIcon"));
        heading.getStyleClass().add("gfv-prop-subtitle");
        GridPane grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(6);
        addFormRow(grid, 0, loc.getMenu("ToolName"), toolNameField);
        addFormRow(grid, 1, loc.getMenu("CommandName"), commandNameField);
        addFormRow(grid, 2, loc.getMenu("ToolHelp"), toolHelpField);
        GridPane.setColumnSpan(showInToolBarBox, 2);
        grid.add(showInToolBarBox, 0, 3);

        Button chooseIcon = new Button(loc.getMenu("Icon") + " ...");
        chooseIcon.setOnAction(e -> chooseIconFile());
        Button clearIcon = new Button(loc.getMenu("Remove"));
        clearIcon.setOnAction(e -> {
            iconFileName = "";
            iconPreview.setImage(null);
            iconPathLabel.setText("");
        });
        HBox iconControls = new HBox(8, iconPreview, iconPathLabel, chooseIcon, clearIcon);
        iconControls.setAlignment(Pos.CENTER_LEFT);
        Label iconLabel = new Label(loc.getMenu("Icon"));
        grid.add(iconLabel, 0, 4);
        grid.add(iconControls, 1, 4);
        GridPane.setHgrow(iconControls, Priority.ALWAYS);
        return new VBox(6, heading, grid);
    }

    // 向表单网格追加一行标签与控件
    private static void addFormRow(GridPane grid, int row, String labelText, TextField field) {
        Label label = new Label(labelText);
        grid.add(label, 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
    }

    // 创建对象列表控件
    private ListView<GeoElement> createGeoListView(ObservableList<GeoElement> items) {
        ListView<GeoElement> listView = new ListView<>(items);
        listView.setPrefHeight(112);
        listView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(GeoElement item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : describeGeo(item));
            }
        });
        return listView;
    }

    // 创建对象下拉选择控件
    private ComboBox<GeoElement> createGeoCombo(ObservableList<GeoElement> items) {
        ComboBox<GeoElement> combo = new ComboBox<>(items);
        combo.setPromptText(I18nUtil.getString("dialog.add") + " ...");
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(GeoElement object) {
                return object == null ? "" : describeGeo(object);
            }

            @Override
            public GeoElement fromString(String string) {
                return null;
            }
        });
        return combo;
    }

    // 生成对象在列表与下拉框中的纯文本描述
    private static String describeGeo(GeoElement geo) {
        if (geo == null) {
            return "";
        }
        String html = geo.getLongDescriptionHTML(true, true);
        String text = GfvIcon.toPlainText(html);
        if (text.length() > 100) {
            text = GfvIcon.toPlainText(geo.getNameDescriptionHTML(true, true));
        }
        if (text == null || text.isEmpty()) {
            text = geo.getLabelSimple();
        }
        return text;
    }

    // 初始化默认工具名称与命令名称
    private void initDefaultName() {
        int next = app.getKernel().getMacroNumber() + 1;
        String toolName = loc.getMenu("Tool") + next;
        toolNameField.setText(toolName);
        String command = deriveCommandName(toolName);
        syncingCommandName = true;
        try {
            commandNameField.setText(command.isEmpty() ? "Tool" + next : command);
        } finally {
            syncingCommandName = false;
        }
    }

    // 绑定名称输入联动, 未手动编辑命令名称时随工具名称自动更新
    private void bindNameFields() {
        toolNameField.textProperty().addListener((obs, oldText, newText) -> {
            if (commandNameLockedByUser) {
                return;
            }
            syncingCommandName = true;
            try {
                commandNameField.setText(deriveCommandName(newText));
            } finally {
                syncingCommandName = false;
            }
        });
        commandNameField.textProperty().addListener((obs, oldText, newText) -> {
            if (!syncingCommandName) {
                commandNameLockedByUser = true;
            }
        });
    }

    // 由工具名称推导合法命令名称, 失败时返回空字符串
    private String deriveCommandName(String toolName) {
        if (toolName == null) {
            return "";
        }
        String compact = toolName.trim().replaceAll("\\s+", "");
        if (compact.isEmpty()) {
            return "";
        }
        try {
            String parsed = app.getKernel().getAlgebraProcessor().parseLabel(compact);
            return parsed == null ? "" : parsed;
        } catch (Exception e) {
            Log.debug(e);
            return "";
        }
    }

    // 校验用户输入的命令名称是否为合法标识符
    private boolean isValidCommandName(String name) {
        if (name == null) {
            return false;
        }
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.contains(" ")) {
            return false;
        }
        if (!trimmed.matches("[\\p{L}_][\\p{L}\\p{N}_]*")) {
            return false;
        }
        try {
            String parsed = app.getKernel().getAlgebraProcessor().parseLabel(trimmed);
            return trimmed.equals(parsed);
        } catch (Exception e) {
            Log.debug(e);
            return false;
        }
    }

    // 模型列表变更时刷新界面列表与候选下拉项
    private void onModelListsChanged() {
        refreshLists();
    }

    // 从模型同步列表项与候选对象
    private void refreshLists() {
        inputItems.setAll(model.getInputList());
        outputItems.setAll(model.getOutputList());
        inputCandidateItems.setAll(model.getInputAddList());
        outputCandidateItems.setAll(model.getOutputAddList());
        inputCombo.setValue(null);
        outputCombo.setValue(null);
    }

    // 移动列表中的选中项
    private void moveSelection(ListView<GeoElement> listView, boolean output, boolean up) {
        ArrayList<Integer> indices = new ArrayList<>(listView.getSelectionModel().getSelectedIndices());
        if (indices.isEmpty()) {
            return;
        }
        if (up) {
            model.moveUp(indices, output);
        } else {
            model.moveDown(indices, output);
        }
        selectIndices(listView, indices);
    }

    // 移除列表中的选中项
    private void removeSelection(ListView<GeoElement> listView, boolean output) {
        ArrayList<Integer> indices = new ArrayList<>(listView.getSelectionModel().getSelectedIndices());
        if (indices.isEmpty()) {
            return;
        }
        model.removeFromList(indices, output);
        GfvInputDialogs.setErrorLabel(errorLabel, null);
    }

    // 重新选中模型中记录的索引
    private static void selectIndices(ListView<?> listView, List<Integer> indices) {
        listView.getSelectionModel().clearSelection();
        for (Integer index : indices) {
            if (index != null && index >= 0 && index < listView.getItems().size()) {
                listView.getSelectionModel().select(index.intValue());
            }
        }
    }

    // 通过 JavaFX FileChooser 选择并登记工具图标
    private void chooseIconFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(loc.getMenu("Icon"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                loc.getMenu("Image") + " (*.png, *.jpg, *.jpeg, *.gif, *.bmp)",
                "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        File file = chooser.showOpenDialog(stage);
        if (file == null) {
            return;
        }
        try {
            Image image = new Image(file.toURI().toString());
            if (image.isError() || image.getWidth() <= 0 || image.getHeight() <= 0) {
                GfvInputDialogs.setErrorLabel(errorLabel, I18nUtil.getString("tool.error.iconFailed"));
                return;
            }
            String stored = app.registerImage(image, file.getName());
            if (stored == null) {
                GfvInputDialogs.setErrorLabel(errorLabel, I18nUtil.getString("tool.error.iconFailed"));
                return;
            }
            iconFileName = stored;
            iconPreview.setImage(image);
            iconPathLabel.setText(stored);
            GfvInputDialogs.setErrorLabel(errorLabel, null);
        } catch (RuntimeException e) {
            Log.debug(e);
            GfvInputDialogs.setErrorLabel(errorLabel, I18nUtil.getString("tool.error.iconFailed"));
        }
    }

    // 校验输入并执行工具创建/覆盖流程
    private void onCreate() {
        GfvInputDialogs.setErrorLabel(errorLabel, null);
        GeoElement[] inputs = model.getInputList();
        GeoElement[] outputs = model.getOutputList();
        if (inputs.length == 0) {
            GfvInputDialogs.setErrorLabel(errorLabel, I18nUtil.getString("tool.error.noInput"));
            return;
        }
        if (outputs.length == 0) {
            GfvInputDialogs.setErrorLabel(errorLabel, I18nUtil.getString("tool.error.noOutput"));
            return;
        }
        String toolName = toolNameField.getText() == null ? "" : toolNameField.getText().trim();
        if (toolName.isEmpty()) {
            GfvInputDialogs.setErrorLabel(errorLabel, I18nUtil.getString("tool.error.nameEmpty"));
            toolNameField.requestFocus();
            return;
        }
        String commandName = commandNameField.getText() == null
                ? "" : commandNameField.getText().trim();
        if (!isValidCommandName(commandName)) {
            GfvInputDialogs.setErrorLabel(errorLabel, I18nUtil.getString("tool.error.invalidName"));
            commandNameField.requestFocus();
            return;
        }
        if (!model.createTool()) {
            GfvInputDialogs.setErrorLabel(errorLabel, loc.getError("ToolCreationFailed"));
            return;
        }

        Macro existing = app.getKernel().getMacro(commandName);
        if (existing != null && !confirmReplace(existing)) {
            return;
        }
        String help = toolHelpField.getText() == null ? "" : toolHelpField.getText().trim();
        boolean showInToolBar = showInToolBarBox.isSelected();
        boolean finished = model.finish(app, commandName, toolName, help, showInToolBar, iconFileName);
        if (!finished) {
            String message = app.getKernel().getMacro(commandName) != null
                    ? loc.getMenu("Tool.NotCompatible") : loc.getError("ToolCreationFailed");
            GfvInputDialogs.setErrorLabel(errorLabel, message);
            return;
        }
        onCreationFinished();
    }

    // 当命令名称已存在时询问是否覆盖
    private boolean confirmReplace(Macro existing) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(loc.getMenu("Question"));
        alert.setHeaderText(null);
        alert.setContentText(loc.getPlain("Tool.ReplaceQuestion", existing.getToolOrCommandName()));
        ButtonType replace = new ButtonType(loc.getMenu("Tool.Replace"),
                ButtonBar.ButtonData.OK_DONE);
        ButtonType dontReplace = new ButtonType(loc.getMenu("Tool.DontReplace"),
                ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(replace, dontReplace);
        alert.initOwner(stage);
        ButtonType result = alert.showAndWait().orElse(dontReplace);
        return result == replace;
    }

    // 创建成功后刷新工具栏, 更新命令字典并标记未保存
    private void onCreationFinished() {
        if (gui != null) {
            gui.refreshCustomToolsInToolBar();
            gui.updateToolbar();
            gui.updateMenubar();
            gui.setStatusMessage(loc.getMenu("Tool.CreationSuccess"));
        }
        app.updateCommandDictionary();
        app.setUnsaved();
        app.getKernel().notifyRepaint();
        stage.close();
    }
}
