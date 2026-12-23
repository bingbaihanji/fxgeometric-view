package com.bingbaihanji.gfv.gui.dialog;

import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.App.InputPosition;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvLayout;
import com.bingbaihanji.gfv.gui.GfvTooltips;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * 布局 Layout 对话框: 控制面板可见性, 输入栏与工具栏显示/位置/帮助开关并支持恢复默认.
 */
public final class GfvLayoutDialog {

    private GfvLayoutDialog(GfvApp app, GfvGuiManager gui, GfvDialogManager manager) {
        Localization loc = app.getLocalization();
        Stage stage = GfvInputDialogs.createStage(app, gui, loc.getMenu("Layout"));

        CheckBox algebra = new CheckBox(loc.getMenu("AlgebraWindow"));
        CheckBox graphics = new CheckBox(loc.getMenu("DrawingPad"));
        CheckBox graphics2 = new CheckBox(loc.getMenu("DrawingPad2"));
        CheckBox styleBar = new CheckBox(loc.getMenu("AllowStyleBar"));

        CheckBox inputBar = new CheckBox(loc.getMenu("Show"));
        RadioButton inputTop = new RadioButton("↑");
        inputTop.setTooltip(GfvTooltips.create("Top"));
        RadioButton inputBottom = new RadioButton("↓");
        inputBottom.setTooltip(GfvTooltips.create("Bottom"));
        ToggleGroup inputPositionGroup = new ToggleGroup();
        inputTop.setToggleGroup(inputPositionGroup);
        inputBottom.setToggleGroup(inputPositionGroup);
        inputTop.disableProperty().bind(inputBar.selectedProperty().not());
        inputBottom.disableProperty().bind(inputBar.selectedProperty().not());
        CheckBox inputHelp = new CheckBox(loc.getMenu("InputHelp"));

        CheckBox toolbar = new CheckBox(loc.getMenu("Show"));
        CheckBox toolbarHelp = new CheckBox(loc.getMenu("ShowToolBarHelp"));
        RadioButton north = new RadioButton("↑");
        north.setTooltip(GfvTooltips.create("North"));
        RadioButton south = new RadioButton("↓");
        south.setTooltip(GfvTooltips.create("South"));
        RadioButton west = new RadioButton("←");
        west.setTooltip(GfvTooltips.create("West"));
        RadioButton east = new RadioButton("→");
        east.setTooltip(GfvTooltips.create("East"));
        ToggleGroup toolbarPositionGroup = new ToggleGroup();
        north.setToggleGroup(toolbarPositionGroup);
        south.setToggleGroup(toolbarPositionGroup);
        west.setToggleGroup(toolbarPositionGroup);
        east.setToggleGroup(toolbarPositionGroup);
        north.disableProperty().bind(toolbar.selectedProperty().not());
        south.disableProperty().bind(toolbar.selectedProperty().not());
        west.disableProperty().bind(toolbar.selectedProperty().not());
        east.disableProperty().bind(toolbar.selectedProperty().not());

        Label hint = new Label(loc.getMenu("View") + " / " + loc.getMenu("Layout"));
        hint.getStyleClass().add("gfv-prop-subtitle");

        Label viewTitle = sectionTitle(loc.getMenu("View"));
        VBox viewSection = new VBox(6, viewTitle, algebra, graphics, graphics2, styleBar);

        Label inputTitle = sectionTitle(loc.getMenu("InputField"));
        HBox inputPositionRow = new HBox(8, inputBar, inputTop, inputBottom);
        inputPositionRow.setAlignment(Pos.CENTER_LEFT);
        VBox inputSection = new VBox(6, inputTitle, inputPositionRow, inputHelp);

        Label toolbarTitle = sectionTitle(loc.getMenu("Toolbar"));
        HBox toolbarRow = new HBox(6, toolbar, north, south, west, east);
        toolbarRow.setAlignment(Pos.CENTER_LEFT);
        VBox toolbarSection = new VBox(6, toolbarTitle, toolbarRow, toolbarHelp);

        syncControls(readState(app, gui), algebra, graphics, graphics2, styleBar, inputBar,
                inputTop, inputBottom, inputHelp, toolbar, toolbarHelp, north, south, west, east);

        Button defaults = new Button(loc.getMenu("Settings.ResetDefault"));
        defaults.getStyleClass().add("gfv-prop-button-outlined");
        defaults.setOnAction(e -> syncControls(defaultState(), algebra, graphics, graphics2,
                styleBar, inputBar, inputTop, inputBottom, inputHelp, toolbar, toolbarHelp,
                north, south, west, east));

        Button ok = new Button(loc.getMenu("OK"));
        ok.setDefaultButton(true);
        ok.getStyleClass().add("gfv-dialog-ok");
        Button cancel = new Button(loc.getMenu("Cancel"));
        cancel.setCancelButton(true);
        ok.setOnAction(e -> {
            LayoutState state = new LayoutState();
            state.algebraVisible = algebra.isSelected();
            state.graphicsVisible = graphics.isSelected();
            state.graphics2Visible = graphics2.isSelected();
            state.styleBarVisible = styleBar.isSelected();
            state.inputBarVisible = inputBar.isSelected();
            state.inputOnTop = inputTop.isSelected();
            state.inputHelpToggle = inputHelp.isSelected();
            state.toolbarVisible = toolbar.isSelected();
            state.toolbarHelpVisible = toolbarHelp.isSelected();
            state.toolbarPosition = selectedToolbarPosition(north, south, west, east);
            applyState(app, gui, state);
            stage.close();
        });
        cancel.setOnAction(e -> stage.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox buttons = new HBox(8, defaults, spacer, cancel, ok);
        buttons.setAlignment(Pos.CENTER_RIGHT);
        VBox root = new VBox(10, hint, viewSection, inputSection, toolbarSection, buttons);
        root.setPadding(new Insets(14));
        root.getStyleClass().add("gfv-dialog-root");
        stage.setScene(GfvInputDialogs.styledScene(root, 430, 500));
        if (manager != null) {
            manager.registerDialog(stage);
        }
        stage.show();
    }

    public static void show(GfvApp app, GfvGuiManager gui) {
        new GfvLayoutDialog(app, gui, gui.getGfvDialogManager());
    }

    // 布局对话框表单状态, 供界面与无 UI 测试共用.
    static final class LayoutState {
        boolean algebraVisible = true;
        boolean graphicsVisible = true;
        boolean graphics2Visible;
        boolean styleBarVisible = true;
        boolean inputBarVisible = true;
        boolean inputOnTop;
        boolean inputHelpToggle = true;
        boolean toolbarVisible = true;
        boolean toolbarHelpVisible;
        int toolbarPosition = GfvApp.TOOLBAR_POSITION_DEFAULT;
    }

    static LayoutState defaultState() {
        return new LayoutState();
    }

    // 读取应用与布局当前真实状态.
    static LayoutState readState(GfvApp app, GfvGuiManager gui) {
        LayoutState state = new LayoutState();
        GfvLayout layout = gui == null ? null : gui.getGfvLayout();
        state.algebraVisible = gui == null || gui.isAlgebraViewVisible();
        state.graphicsVisible = layout == null || layout.isGraphicsViewVisible();
        state.graphics2Visible = layout != null && layout.isGraphicsView2Visible();
        state.styleBarVisible = gui == null || gui.isStyleBarVisible();
        state.inputBarVisible = app.showAlgebraInput();
        state.inputOnTop = app.getInputPosition() == InputPosition.top;
        state.inputHelpToggle = app.showInputHelpToggle();
        state.toolbarVisible = app.showToolBar() && (layout == null || layout.isToolbarVisible());
        state.toolbarHelpVisible = app.isShowToolBarHelp();
        int position = app.getToolbarPosition();
        state.toolbarPosition = GfvApp.isValidToolbarPosition(position)
                ? position
                : GfvApp.TOOLBAR_POSITION_DEFAULT;
        return state;
    }

    // 将表单状态真正应用到应用与布局.
    static void applyState(GfvApp app, GfvGuiManager gui, LayoutState state) {
        if (app == null || gui == null || state == null) {
            return;
        }
        GfvLayout layout = gui.getGfvLayout();
        gui.setAlgebraViewVisible(state.algebraVisible);
        if (layout != null) {
            layout.setGraphicsViewVisible(state.graphicsVisible);
        }
        gui.setShowView(state.graphics2Visible, App.VIEW_EUCLIDIAN2);
        gui.setStyleBarVisible(state.styleBarVisible);
        app.setShowAlgebraInput(state.inputBarVisible, false);
        app.setInputPosition(state.inputOnTop ? InputPosition.top : InputPosition.bottom, false);
        app.setShowInputHelpToggle(state.inputHelpToggle);
        app.setShowToolBar(state.toolbarVisible, state.toolbarHelpVisible);
        int position = GfvApp.isValidToolbarPosition(state.toolbarPosition)
                ? state.toolbarPosition
                : GfvApp.TOOLBAR_POSITION_DEFAULT;
        app.setToolbarPosition(position, false);
        if (layout != null) {
            layout.setToolbarVisible(state.toolbarVisible);
            layout.updateVisibility();
        }
        gui.updateToolbar();
        gui.updateMenubar();
    }

    private static Label sectionTitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("gfv-prop-subtitle");
        return label;
    }

    private static void syncControls(LayoutState state, CheckBox algebra, CheckBox graphics,
            CheckBox graphics2, CheckBox styleBar, CheckBox inputBar, RadioButton inputTop,
            RadioButton inputBottom, CheckBox inputHelp, CheckBox toolbar, CheckBox toolbarHelp,
            RadioButton north, RadioButton south, RadioButton west, RadioButton east) {
        algebra.setSelected(state.algebraVisible);
        graphics.setSelected(state.graphicsVisible);
        graphics2.setSelected(state.graphics2Visible);
        styleBar.setSelected(state.styleBarVisible);
        inputBar.setSelected(state.inputBarVisible);
        inputTop.setSelected(state.inputOnTop);
        inputBottom.setSelected(!state.inputOnTop);
        inputHelp.setSelected(state.inputHelpToggle);
        toolbar.setSelected(state.toolbarVisible);
        toolbarHelp.setSelected(state.toolbarHelpVisible);
        setToolbarPositionSelection(state.toolbarPosition, north, south, west, east);
    }

    private static void setToolbarPositionSelection(int position, RadioButton north,
            RadioButton south, RadioButton west, RadioButton east) {
        switch (position) {
            case GfvApp.TOOLBAR_POSITION_SOUTH -> south.setSelected(true);
            case GfvApp.TOOLBAR_POSITION_WEST -> west.setSelected(true);
            case GfvApp.TOOLBAR_POSITION_EAST -> east.setSelected(true);
            case GfvApp.TOOLBAR_POSITION_NORTH -> north.setSelected(true);
            default -> north.setSelected(true);
        }
    }

    private static int selectedToolbarPosition(RadioButton north, RadioButton south,
            RadioButton west, RadioButton east) {
        if (south.isSelected()) {
            return GfvApp.TOOLBAR_POSITION_SOUTH;
        }
        if (west.isSelected()) {
            return GfvApp.TOOLBAR_POSITION_WEST;
        }
        if (east.isSelected()) {
            return GfvApp.TOOLBAR_POSITION_EAST;
        }
        return GfvApp.TOOLBAR_POSITION_NORTH;
    }
}
