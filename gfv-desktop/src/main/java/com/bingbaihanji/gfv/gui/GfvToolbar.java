package com.bingbaihanji.gfv.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.gui.toolbar.ToolBar;
import com.bingbaihanji.geo.common.gui.toolbar.ToolbarItem;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvTooltips;

import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * GFV 工具栏（对照 GeoGebra desktop 的 ToolbarD / ModeToggleMenuD 移植）。
 * <p>
 * 按 GeoGebra 工具栏定义字符串生成分组工具按钮：单击执行当前工具，右键或点击右下角箭头
 * 弹出该组全部工具菜单。图标与工具名复用 geo-common 资源与 {@link GfvApp} 本地化。
 * 使用 {@link FlowPane} 容器, 可在 North/South 横向排列, 在 West/East 侧边工具栏竖向排列.
 */
public class GfvToolbar extends FlowPane {

    private static final double ICON_SIZE = 32;
    private static final double HORIZONTAL_HELP_WIDTH = 320;
    private static final double VERTICAL_HELP_WIDTH = 110;

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final ToggleGroup buttonGroup = new ToggleGroup();
    private final List<ToolGroup> groups = new ArrayList<>();
    private final Label toolHelpLabel = new Label();
    private ContextMenu openPopup;
    private int selectedMode = -1;
    private boolean vertical;
    private boolean toolHelpVisible;

    public GfvToolbar(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.toolHelpVisible = app.isShowToolBarHelp();
        getStyleClass().add("gfv-toolbar");
        setAlignment(Pos.CENTER_LEFT);
        setHgap(2);
        setVgap(2);
        setMinHeight(40);
        setPrefHeight(40);
        toolHelpLabel.getStyleClass().add("gfv-toolbar-help");
        toolHelpLabel.setWrapText(true);
        toolHelpLabel.setMaxWidth(HORIZONTAL_HELP_WIDTH);
        buildGui();
    }

    /**
     * 按当前工具栏定义重新生成按钮。
     */
    public void buildGui() {
        if (openPopup != null) {
            openPopup.hide();
            openPopup = null;
        }
        getChildren().clear();
        groups.clear();
        buttonGroup.getToggles().clear();

        String definition = gui.getToolbarDefinition();
        if (definition == null || definition.trim().isEmpty()) {
            definition = ToolBar.getAllTools(app);
        }
        Vector<ToolbarItem> items;
        try {
            items = ToolBar.parseToolbarString(definition);
        } catch (Exception e) {
            Log.debug("invalid toolbar definition: " + definition);
            items = ToolBar.parseToolbarString(ToolBar.getAllTools(app));
        }

        boolean first = true;
        for (ToolbarItem item : items) {
            Vector<Integer> menu = item.getMenu();
            if (menu == null || menu.isEmpty()) {
                continue;
            }
            ToolGroup group = new ToolGroup();
            boolean needSeparator = false;
            for (Integer mode : menu) {
                if (mode < 0) {
                    if (!group.modes.isEmpty()) {
                        group.addSeparator();
                    }
                    continue;
                }
                if (!app.getToolName(mode).isEmpty()) {
                    group.addMode(mode);
                }
            }
            if (group.modes.isEmpty()) {
                continue;
            }
            if (needSeparator || !getChildren().isEmpty()) {
                Separator sep = new Separator();
                if (vertical) {
                    sep.setOrientation(Orientation.HORIZONTAL);
                    sep.setPrefWidth(30);
                } else {
                    sep.setOrientation(Orientation.VERTICAL);
                    sep.setPrefHeight(30);
                }
                getChildren().add(sep);
            }
            Node node = group.createNode();
            getChildren().add(node);
            groups.add(group);
            if (first) {
                group.select(group.modes.get(0), false);
                first = false;
            }
        }
        getChildren().add(toolHelpLabel);
        setMode(app.getMode());
        updateToolHelp();
    }

    /**
     * 同步工具栏选中状态为指定 Mode。
     */
    public void setMode(int mode) {
        int target = mode == EuclidianConstants.MODE_SELECTION_LISTENER
                ? EuclidianConstants.MODE_MOVE
                : mode;
        selectedMode = target;
        for (ToolGroup group : groups) {
            if (group.modes.contains(target)) {
                group.select(target, false);
                break;
            }
        }
        updateToolHelp();
    }

    public int getSelectedMode() {
        return selectedMode;
    }

    /**
     * 设置工具栏是否竖向排列, 用于侧边 East/West 停靠.
     *
     * @param vertical 是否竖向
     */
    public void setVertical(boolean vertical) {
        if (this.vertical == vertical) {
            return;
        }
        this.vertical = vertical;
        setOrientation(vertical ? Orientation.VERTICAL : Orientation.HORIZONTAL);
        setAlignment(vertical ? Pos.TOP_CENTER : Pos.CENTER_LEFT);
        getStyleClass().remove("gfv-toolbar-vertical");
        if (vertical) {
            getStyleClass().add("gfv-toolbar-vertical");
            setMinWidth(Region.USE_PREF_SIZE);
            setMinHeight(0);
            setPrefHeight(Region.USE_COMPUTED_SIZE);
            toolHelpLabel.setMaxWidth(VERTICAL_HELP_WIDTH);
        } else {
            setMinWidth(0);
            setMinHeight(40);
            setPrefHeight(40);
            toolHelpLabel.setMaxWidth(HORIZONTAL_HELP_WIDTH);
        }
        buildGui();
    }

    /**
     * @return 是否竖向排列
     */
    public boolean isVertical() {
        return vertical;
    }

    /**
     * 从应用同步工具栏帮助开关并刷新文本.
     */
    public void refreshToolHelp() {
        toolHelpVisible = app.isShowToolBarHelp();
        updateToolHelp();
    }

    /**
     * 设置工具栏帮助文本是否显示.
     *
     * @param visible 是否显示
     */
    public void setToolHelpVisible(boolean visible) {
        toolHelpVisible = visible;
        updateToolHelp();
    }

    /**
     * @return 工具栏帮助文本是否允许显示
     */
    public boolean isToolHelpVisible() {
        return toolHelpVisible;
    }

    /**
     * @return 工具栏帮助文本标签
     */
    public Label getToolHelpLabel() {
        return toolHelpLabel;
    }

    // 按当前工具刷新帮助文本与可见状态.
    private void updateToolHelp() {
        int mode = selectedMode >= 0 ? selectedMode : app.getMode();
        String help = mode >= 0 ? app.getToolHelp(mode) : "";
        toolHelpLabel.setText(help == null ? "" : help);
        toolHelpLabel.setWrapText(true);
        toolHelpLabel.setVisible(toolHelpVisible);
        toolHelpLabel.setManaged(toolHelpVisible);
        if (!vertical) {
            // 横向工具栏开启帮助时留出第二行高度, 避免可换行帮助文本被裁切.
            double height = toolHelpVisible ? 80 : 40;
            setMinHeight(height);
            setPrefHeight(height);
        }
    }

    /** 单组工具（主按钮 + 弹出全部工具菜单）。 */
    private final class ToolGroup {
        private final List<Integer> modes = new ArrayList<>();
        private final List<Integer> entries = new ArrayList<>();
        private ToggleButton button;
        private int currentMode = -1;
        private ContextMenu popup;

        void addMode(int mode) {
            modes.add(mode);
            entries.add(mode);
        }

        void addSeparator() {
            entries.add(ToolBar.SEPARATOR);
        }

        Node createNode() {
            button = new ToggleButton();
            button.setToggleGroup(buttonGroup);
            button.setFocusTraversable(false);
            button.setUserData(this);
            button.getStyleClass().add("gfv-tool-button");
            button.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
            button.setPrefSize(46, 38);
            button.setMaxSize(46, 38);

            updateButtonContent(currentMode);

            button.setOnAction(e -> {
                if (button.isSelected()) {
                    if (currentMode >= 0) {
                        gui.setMode(currentMode, ModeSetter.TOOLBAR);
                    }
                } else {
                    // 工具组始终保留一个选中项
                    button.setSelected(true);
                }
            });
            button.setOnMousePressed(e -> {
                if (e.getButton() == MouseButton.SECONDARY
                        || (e.getButton() == MouseButton.PRIMARY
                                && e.getX() > button.getWidth() - 13
                                && modes.size() > 1)) {
                    showPopup();
                    e.consume();
                }
            });
            button.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && modes.size() > 1) {
                    showPopup();
                    e.consume();
                }
            });
            return button;
        }

        void select(int mode, boolean notify) {
            if (!modes.contains(mode)) {
                return;
            }
            currentMode = mode;
            if (button != null) {
                button.setSelected(true);
                updateButtonContent(mode);
            }
            if (notify) {
                gui.setMode(mode, ModeSetter.TOOLBAR);
            }
        }

        private void updateButtonContent(int mode) {
            if (button == null) {
                return;
            }
            int displayMode = mode >= 0 ? mode : modes.get(0);
            if (currentMode < 0) {
                currentMode = displayMode;
            }
            ImageView icon = GfvIcon.modeView(displayMode, ICON_SIZE);
            Node graphic = icon;
            if (modes.size() > 1) {
                Region arrow = new Region();
                arrow.getStyleClass().add("gfv-tool-arrow");
                arrow.setMouseTransparent(true);
                StackPane stack = new StackPane(icon, arrow);
                StackPane.setAlignment(arrow, Pos.BOTTOM_RIGHT);
                graphic = stack;
            }
            button.setGraphic(graphic);
            Tooltip tooltip = GfvTooltips.create(GfvIcon.toPlainText(app.getToolTooltipHTML(displayMode)));
            tooltip.setWrapText(true);
            tooltip.setMaxWidth(260);
            button.setTooltip(tooltip);
        }

        private void showPopup() {
            if (popup == null) {
                popup = new ContextMenu();
                popup.getStyleClass().add("gfv-tool-popup");
            }
            popup.getItems().clear();
            for (Integer entry : entries) {
                if (entry < 0) {
                    popup.getItems().add(new SeparatorMenuItem());
                    continue;
                }
                int mode = entry;
                ImageView icon = GfvIcon.modeView(mode, 24);
                Label label = new Label(app.getToolName(mode));
                HBox box = new HBox(8, icon, label);
                box.setAlignment(Pos.CENTER_LEFT);
                CustomMenuItem item = new CustomMenuItem(box, true);
                item.setOnAction(e -> {
                    select(mode, true);
                    popup.hide();
                });
                item.setUserData(mode);
                popup.getItems().add(item);
            }
            if (openPopup != null && openPopup != popup) {
                openPopup.hide();
            }
            openPopup = popup;
            popup.show(button, javafx.geometry.Side.BOTTOM, 0, 0);
        }
    }
}
