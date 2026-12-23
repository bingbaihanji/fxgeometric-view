package com.bingbaihanji.gfv.gui.property;

import com.bingbaihanji.geo.common.main.App.InputPosition;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvLayout;
import com.bingbaihanji.gfv.gui.GfvTooltips;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * 布局设置面板, 对照 GeoGebra desktop 的 OptionsLayoutD.
 * <p>
 * 分区依次为指令栏, 工具栏与视图: 指令栏支持显示, 上下位置与指令帮助; 工具栏支持显示,
 * 四个停靠方向与工具帮助; 视图支持标题栏与样式栏设置. 每次修改立即应用到
 * {@link GfvApp}, {@link GfvGuiManager} 与 {@link GfvLayout}.
 */
public final class GfvLayoutSettingsPanel {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final Node root;

    private final CheckBox showInputBarCheck;
    private final ToggleButton inputBarTopToggle;
    private final ToggleButton inputBarBottomToggle;
    private final CheckBox showInputHelpCheck;

    private final CheckBox showToolbarCheck;
    private final ToggleButton toolbarNorthToggle;
    private final ToggleButton toolbarSouthToggle;
    private final ToggleButton toolbarWestToggle;
    private final ToggleButton toolbarEastToggle;
    private final CheckBox showToolbarHelpCheck;

    private final CheckBox showTitleBarCheck;
    private final CheckBox allowStyleBarCheck;

    private final ToggleGroup inputPositionGroup = new ToggleGroup();
    private final ToggleGroup toolbarPositionGroup = new ToggleGroup();

    // 模型回填控件时抑制事件回调.
    private boolean refreshing;
    // 面板释放后忽略残留事件.
    private boolean disposed;

    /**
     * 构造布局设置面板.
     *
     * @param app 应用
     * @param gui GUI 管理器
     */
    public GfvLayoutSettingsPanel(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();

        this.showInputBarCheck = createCheckBox(loc.getMenu("Show"), this::onInputBarChanged);
        this.inputBarTopToggle = createPositionToggle(inputPositionGroup,
                "icons/png/layout_north.png", "Top", () -> onInputPositionChanged(true));
        this.inputBarBottomToggle = createPositionToggle(inputPositionGroup,
                "icons/png/layout_south.png", "Bottom", () -> onInputPositionChanged(false));
        this.showInputHelpCheck = createCheckBox(loc.getMenu("CmdList"), this::onInputHelpChanged);

        this.showToolbarCheck = createCheckBox(loc.getMenu("Show"), this::onToolbarVisibilityChanged);
        this.toolbarNorthToggle = createPositionToggle(toolbarPositionGroup,
                "icons/png/layout_north.png", "North", () -> onToolbarPositionChanged(GfvApp.TOOLBAR_POSITION_NORTH));
        this.toolbarSouthToggle = createPositionToggle(toolbarPositionGroup,
                "icons/png/layout_south.png", "South", () -> onToolbarPositionChanged(GfvApp.TOOLBAR_POSITION_SOUTH));
        this.toolbarWestToggle = createPositionToggle(toolbarPositionGroup,
                "icons/png/layout_west.png", "West", () -> onToolbarPositionChanged(GfvApp.TOOLBAR_POSITION_WEST));
        this.toolbarEastToggle = createPositionToggle(toolbarPositionGroup,
                "icons/png/layout_east.png", "East", () -> onToolbarPositionChanged(GfvApp.TOOLBAR_POSITION_EAST));
        this.showToolbarHelpCheck = createCheckBox(loc.getMenu("ShowToolBarHelp"),
                this::onToolbarVisibilityChanged);

        this.showTitleBarCheck = createCheckBox(loc.getMenu("ShowTitleBar"),
                this::onShowTitleBarChanged);
        this.allowStyleBarCheck = createCheckBox(loc.getMenu("AllowStyleBar"),
                this::onAllowStyleBarChanged);

        HBox inputRow = new HBox(8, showInputBarCheck, inputBarTopToggle, inputBarBottomToggle);
        inputRow.setAlignment(Pos.CENTER_LEFT);
        HBox inputHelpRow = new HBox(20, showInputHelpCheck);
        inputHelpRow.setAlignment(Pos.CENTER_LEFT);
        inputHelpRow.setPadding(new Insets(0, 0, 0, 8));
        VBox inputSection = section(loc.getMenu("InputField"),
                inputRow, inputHelpRow);

        HBox toolbarRow = new HBox(6, showToolbarCheck, toolbarNorthToggle, toolbarSouthToggle,
                toolbarWestToggle, toolbarEastToggle);
        toolbarRow.setAlignment(Pos.CENTER_LEFT);
        HBox toolbarHelpRow = new HBox(20, showToolbarHelpCheck);
        toolbarHelpRow.setAlignment(Pos.CENTER_LEFT);
        toolbarHelpRow.setPadding(new Insets(0, 0, 0, 8));
        VBox toolbarSection = section(loc.getMenu("Toolbar"), toolbarRow, toolbarHelpRow);

        VBox viewSection = section(loc.getMenu("View"),
                new VBox(8, showTitleBarCheck, allowStyleBarCheck));

        VBox page = new VBox(10, inputSection, toolbarSection, viewSection);
        page.getStyleClass().add("gfv-prop-page");
        page.setPadding(new Insets(10));

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("gfv-prop-scroll");

        VBox wrapper = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        wrapper.getStyleClass().add("gfv-settings");
        this.root = wrapper;
        refreshFromModel();
    }

    /**
     * 获取面板根节点.
     *
     * @return 面板节点
     */
    public Node getNode() {
        return root;
    }

    /**
     * 释放面板事件监听.
     */
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        showInputBarCheck.setOnAction(null);
        inputBarTopToggle.setOnAction(null);
        inputBarBottomToggle.setOnAction(null);
        showInputHelpCheck.setOnAction(null);
        showToolbarCheck.setOnAction(null);
        toolbarNorthToggle.setOnAction(null);
        toolbarSouthToggle.setOnAction(null);
        toolbarWestToggle.setOnAction(null);
        toolbarEastToggle.setOnAction(null);
        showToolbarHelpCheck.setOnAction(null);
        showTitleBarCheck.setOnAction(null);
        allowStyleBarCheck.setOnAction(null);
    }

    /**
     * 将当前应用与布局状态同步到控件.
     */
    public void refreshFromModel() {
        if (disposed || app == null) {
            return;
        }
        refreshing = true;
        try {
            GfvLayout layout = gui == null ? null : gui.getGfvLayout();
            showInputBarCheck.setSelected(app.showAlgebraInput());
            boolean inputOnTop = app.getInputPosition() == InputPosition.top;
            inputBarTopToggle.setSelected(inputOnTop);
            inputBarBottomToggle.setSelected(!inputOnTop);
            showInputHelpCheck.setSelected(app.showInputHelpToggle());
            inputBarTopToggle.setDisable(!showInputBarCheck.isSelected());
            inputBarBottomToggle.setDisable(!showInputBarCheck.isSelected());

            boolean toolbarShown = app.showToolBar()
                    && (layout == null || layout.isToolbarVisible());
            showToolbarCheck.setSelected(toolbarShown);
            showToolbarHelpCheck.setSelected(app.isShowToolBarHelp());
            int position = app.getToolbarPosition();
            if (!GfvApp.isValidToolbarPosition(position)) {
                position = GfvApp.TOOLBAR_POSITION_DEFAULT;
            }
            toolbarNorthToggle.setSelected(position == GfvApp.TOOLBAR_POSITION_NORTH);
            toolbarSouthToggle.setSelected(position == GfvApp.TOOLBAR_POSITION_SOUTH);
            toolbarWestToggle.setSelected(position == GfvApp.TOOLBAR_POSITION_WEST);
            toolbarEastToggle.setSelected(position == GfvApp.TOOLBAR_POSITION_EAST);
            toolbarNorthToggle.setDisable(!showToolbarCheck.isSelected());
            toolbarSouthToggle.setDisable(!showToolbarCheck.isSelected());
            toolbarWestToggle.setDisable(!showToolbarCheck.isSelected());
            toolbarEastToggle.setDisable(!showToolbarCheck.isSelected());

            showTitleBarCheck.setSelected(app.getSettings().getLayout().showTitleBar());
            allowStyleBarCheck.setSelected(layout != null
                    ? layout.isStyleBarVisible()
                    : app.getSettings().getLayout().isAllowingStyleBar());
        } finally {
            refreshing = false;
        }
    }

    // ------------------------------------------------------------------
    // 控件构建
    // ------------------------------------------------------------------

    private CheckBox createCheckBox(String text, Runnable onAction) {
        CheckBox check = new CheckBox(text == null ? "" : text);
        check.getStyleClass().add("gfv-prop-checkbox");
        check.setOnAction(event -> {
            if (!refreshing && !disposed) {
                onAction.run();
            }
        });
        return check;
    }

    private ToggleButton createPositionToggle(ToggleGroup group, String iconPath,
            String accessibleText, Runnable onAction) {
        ToggleButton button = new ToggleButton();
        button.setToggleGroup(group);
        button.getStyleClass().add("gfv-prop-icon-toggle");
        button.setFocusTraversable(false);
        button.setAccessibleText(accessibleText);
        button.setTooltip(GfvTooltips.create(accessibleText));
        Image image = GfvIcon.load(iconPath, 16);
        if (image != null) {
            ImageView view = new ImageView(image);
            view.setFitWidth(16);
            view.setFitHeight(16);
            view.setPreserveRatio(true);
            button.setGraphic(view);
        } else {
            button.setText(accessibleText.substring(0, 1));
        }
        button.setOnAction(event -> {
            if (refreshing || disposed || !button.isSelected()) {
                return;
            }
            onAction.run();
        });
        return button;
    }

    private static VBox section(String title, Node... content) {
        VBox box = new VBox(8);
        box.getStyleClass().add("gfv-settings-section");
        Label heading = new Label(title == null ? "" : title);
        heading.getStyleClass().add("gfv-prop-subtitle");
        box.getChildren().add(heading);
        box.getChildren().addAll(content);
        return box;
    }

    // ------------------------------------------------------------------
    // 应用到应用与布局
    // ------------------------------------------------------------------

    private void onInputBarChanged() {
        app.setShowAlgebraInput(showInputBarCheck.isSelected(), false);
        applyLayoutChange();
    }

    private void onInputPositionChanged(boolean top) {
        app.setInputPosition(top ? InputPosition.top : InputPosition.bottom, false);
        applyLayoutChange();
    }

    private void onInputHelpChanged() {
        app.setShowInputHelpToggle(showInputHelpCheck.isSelected());
        applyLayoutChange();
    }

    private void onToolbarVisibilityChanged() {
        boolean visible = showToolbarCheck.isSelected();
        boolean help = showToolbarHelpCheck.isSelected();
        app.setShowToolBar(visible, help);
        GfvLayout layout = gui == null ? null : gui.getGfvLayout();
        if (layout != null) {
            layout.setToolbarVisible(visible);
        }
        applyLayoutChange();
    }

    private void onToolbarPositionChanged(int position) {
        app.setToolbarPosition(position, false);
        applyLayoutChange();
    }

    private void onShowTitleBarChanged() {
        app.getSettings().getLayout().setShowTitleBar(showTitleBarCheck.isSelected());
    }

    private void onAllowStyleBarChanged() {
        boolean visible = allowStyleBarCheck.isSelected();
        if (gui != null) {
            gui.setStyleBarVisible(visible);
        } else {
            app.getSettings().getLayout().setAllowStyleBar(visible);
        }
        applyLayoutChange();
    }

    // 修改后统一刷新布局可见性与菜单状态.
    private void applyLayoutChange() {
        GfvLayout layout = gui == null ? null : gui.getGfvLayout();
        if (layout != null) {
            layout.updateVisibility();
        }
        if (gui != null) {
            gui.updateToolbar();
            gui.updateMenubar();
            gui.updateStyleBar();
        } else {
            app.updateApplicationLayout();
            app.updateMenubar();
        }
        refreshFromModel();
    }

    // ------------------------------------------------------------------
    // 供同包测试检查控件状态
    // ------------------------------------------------------------------

    CheckBox getShowInputBarCheck() {
        return showInputBarCheck;
    }

    ToggleButton getInputBarTopToggle() {
        return inputBarTopToggle;
    }

    ToggleButton getInputBarBottomToggle() {
        return inputBarBottomToggle;
    }

    CheckBox getShowInputHelpCheck() {
        return showInputHelpCheck;
    }

    CheckBox getShowToolbarCheck() {
        return showToolbarCheck;
    }

    ToggleButton getToolbarNorthToggle() {
        return toolbarNorthToggle;
    }

    ToggleButton getToolbarSouthToggle() {
        return toolbarSouthToggle;
    }

    ToggleButton getToolbarWestToggle() {
        return toolbarWestToggle;
    }

    ToggleButton getToolbarEastToggle() {
        return toolbarEastToggle;
    }

    CheckBox getShowToolbarHelpCheck() {
        return showToolbarHelpCheck;
    }

    CheckBox getShowTitleBarCheck() {
        return showTitleBarCheck;
    }

    CheckBox getAllowStyleBarCheck() {
        return allowStyleBarCheck;
    }
}
