package com.bingbaihanji.gfv.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.bingbaihanji.geo.common.gui.Layout;
import com.bingbaihanji.geo.common.gui.layout.DockManager;
import com.bingbaihanji.geo.common.io.layout.DockPanelData;
import com.bingbaihanji.geo.common.io.layout.Perspective;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.App.InputPosition;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * GFV JavaFX 经典布局（对照 GeoGebra desktop 的 LayoutD 简化实现）。
 * <p>
 * 结构：顶部菜单栏+工具栏，中间分割（代数区 | 绘图区 [样式栏 + Canvas] | 输入帮助），底部输入栏+状态栏。
 * 完整可拖拽停靠与多视图由 M3 之后的阶段替换；本阶段保证经典 5 桌面版的默认布局与视图开关。
 */
public class GfvLayout extends Layout {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final BorderPane root = new BorderPane();
    private final VBox topBox = new VBox();
    private final VBox bottomBox = new VBox();
    private final BorderPane graphicsPanel = new BorderPane();
    private final VBox algebraPanel = new VBox();
    private final HBox styleBarHolder = new HBox();
    private final SplitPane centerSplit = new SplitPane();
    private final Label statusLabel = new Label();
    private final TabPane extraViewsPane = new TabPane();
    private final Map<Integer, Tab> extraViewTabs = new HashMap<>();
    private final Map<String, Tab> pluginViewTabs = new HashMap<>();

    private Node menuBarNode;
    private Node toolbarNode;
    private Node algebraNode;
    private Node inputBarNode;
    private Node styleBarNode;
    private Node helpPanelNode;
    private Node viewNode;
    private Node virtualKeyboardNode;
    private boolean virtualKeyboardVisible = false;

    private boolean algebraVisible = true;
    private boolean graphicsVisible = true;
    private boolean styleBarVisible = true;
    private boolean helpPanelVisible = false;
    private boolean toolbarVisible = true;

    public GfvLayout(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;

        initializeCommon(app);
        initializeDefaultPerspectives(app, 0.32);

        root.getStyleClass().add("gfv-root");
        topBox.getStyleClass().add("gfv-top");
        bottomBox.getStyleClass().add("gfv-bottom");
        centerSplit.setOrientation(Orientation.HORIZONTAL);
        centerSplit.getStyleClass().add("gfv-center-split");
        algebraPanel.getStyleClass().add("gfv-algebra-panel");
        algebraPanel.setMinWidth(180);
        graphicsPanel.getStyleClass().add("gfv-graphics-panel");
        graphicsPanel.setMinWidth(200);
        styleBarHolder.setAlignment(Pos.CENTER_RIGHT);
        styleBarHolder.setPadding(new Insets(2, 6, 2, 6));
        styleBarHolder.getStyleClass().add("gfv-stylebar-holder");
        extraViewsPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        extraViewsPane.getStyleClass().add("gfv-extra-views");
        extraViewsPane.setMinWidth(260);
        extraViewsPane.setPrefWidth(380);
        statusLabel.getStyleClass().add("gfv-status");
        statusLabel.setPadding(new Insets(2, 8, 2, 8));
        statusLabel.setText(I18nUtil.getString("status.ready"));

        root.setTop(topBox);
        root.setCenter(centerSplit);
        root.setBottom(bottomBox);
        updateVisibility();
    }

    private static boolean sameNodes(List<Node> current, List<Node> desired) {
        if (current.size() != desired.size()) {
            return false;
        }
        for (int i = 0; i < desired.size(); i++) {
            if (current.get(i) != desired.get(i)) {
                return false;
            }
        }
        return true;
    }

    public BorderPane getRoot() {
        return root;
    }

    public Label getStatusLabel() {
        return statusLabel;
    }

    public void setStatusMessage(String message) {
        statusLabel.setText(message);
    }

    // ------------------------------------------------------------------
    // 组件挂接
    // ------------------------------------------------------------------

    public void setMenuBarNode(Node node) {
        this.menuBarNode = node;
        updateVisibility();
    }

    public void setToolbarNode(Node node) {
        this.toolbarNode = node;
        updateVisibility();
    }

    public void setAlgebraNode(Node node) {
        this.algebraNode = node;
        algebraPanel.getChildren().setAll(node);
        VBox.setVgrow(node, Priority.ALWAYS);
        updateVisibility();
    }

    public void setViewNode(Node node) {
        this.viewNode = node;
        graphicsPanel.setCenter(node);
        updateVisibility();
    }

    public void setStyleBarNode(Node node) {
        this.styleBarNode = node;
        styleBarHolder.getChildren().setAll(node);
        updateVisibility();
    }

    public void setInputBarNode(Node node) {
        this.inputBarNode = node;
        updateVisibility();
    }

    public void setInputHelpPanel(Node node) {
        this.helpPanelNode = node;
        updateVisibility();
    }

    public void setVirtualKeyboardNode(Node node) {
        this.virtualKeyboardNode = node;
        updateVisibility();
    }

    public void setVirtualKeyboardVisible(boolean visible) {
        this.virtualKeyboardVisible = visible;
        updateVisibility();
    }

    public boolean isVirtualKeyboardVisible() {
        return virtualKeyboardVisible;
    }

    /**
     * 在扩展视图区域显示/更新一个视图页签（Spreadsheet/CAS/Construction Protocol/...）。
     */
    public void showExtraView(int viewId, String title, Node content) {
        String tabTitle = title == null ? "" : title;
        Tab tab = extraViewTabs.get(viewId);
        if (tab == null) {
            tab = new Tab(tabTitle, content);
            tab.setClosable(false);
            tab.setUserData(viewId);
            extraViewTabs.put(viewId, tab);
            extraViewsPane.getTabs().add(tab);
        } else {
            tab.setContent(content);
            tab.setText(tabTitle);
        }
        extraViewsPane.getSelectionModel().select(tab);
        updateVisibility();
    }

    public void hideExtraView(int viewId) {
        Tab tab = extraViewTabs.remove(viewId);
        if (tab != null) {
            extraViewsPane.getTabs().remove(tab);
        }
        updateVisibility();
    }

    /**
     * 在扩展视图区域显示或更新插件提供的视图页签.
     *
     * @param viewId 视图唯一标识
     * @param title 页签标题
     * @param content 视图内容节点
     */
    public void showPluginView(String viewId, String title, Node content) {
        if (viewId == null || viewId.isBlank()) {
            throw new IllegalArgumentException("viewId must not be blank");
        }
        if (content == null) {
            throw new IllegalArgumentException("content must not be null");
        }
        String tabTitle = title == null || title.isBlank() ? viewId : title;
        Tab tab = pluginViewTabs.get(viewId);
        if (tab == null) {
            tab = new Tab(tabTitle, content);
            tab.setClosable(false);
            tab.setUserData("plugin:" + viewId);
            pluginViewTabs.put(viewId, tab);
            extraViewsPane.getTabs().add(tab);
        } else {
            tab.setContent(content);
            tab.setText(tabTitle);
        }
        extraViewsPane.getSelectionModel().select(tab);
        updateVisibility();
    }

    /**
     * 隐藏插件视图页签并移除其引用.
     *
     * @param viewId 视图唯一标识
     */
    public void hidePluginView(String viewId) {
        Tab tab = viewId == null ? null : pluginViewTabs.remove(viewId);
        if (tab != null) {
            extraViewsPane.getTabs().remove(tab);
        }
        updateVisibility();
    }

    /**
     * 判断插件视图页签是否正在显示.
     *
     * @param viewId 视图唯一标识
     * @return 页签存在且包含内容返回 true
     */
    public boolean isPluginViewShowing(String viewId) {
        Tab tab = pluginViewTabs.get(viewId);
        return tab != null && extraViewsPane.getTabs().contains(tab) && tab.getContent() != null;
    }

    /**
     * 获取当前插件视图页签数量.
     *
     * @return 页签数量
     */
    public int getPluginViewCount() {
        return pluginViewTabs.size();
    }

    public boolean isExtraViewShowing(int viewId) {
        Tab tab = extraViewTabs.get(viewId);
        return tab != null && tab.getContent() != null;
    }

    public int getExtraViewCount() {
        return extraViewTabs.size();
    }

    public void setExtraViewTitle(int viewId, String title) {
        Tab tab = extraViewTabs.get(viewId);
        if (tab != null) {
            tab.setText(title == null ? "" : title);
        }
    }

    /**
     * @param viewId 视图编号
     * @return 扩展视图页签标题, 未显示时返回 null
     */
    public String getExtraViewTitle(int viewId) {
        Tab tab = extraViewTabs.get(viewId);
        return tab == null ? null : tab.getText();
    }

    public void setHelpPanelVisible(boolean visible) {
        this.helpPanelVisible = visible;
        updateVisibility();
    }

    public boolean isHelpPanelVisible() {
        return helpPanelVisible;
    }

    // ------------------------------------------------------------------
    // 可见性
    // ------------------------------------------------------------------

    public void updateVisibility() {
        // 顶部：菜单栏 + 工具栏（+ 输入栏置顶时）
        List<Node> top = new ArrayList<>();
        if (menuBarNode != null && app.showMenuBar()) {
            top.add(menuBarNode);
        }
        if (toolbarNode != null && app.showToolBar() && toolbarVisible) {
            top.add(toolbarNode);
        }
        boolean inputAtTop = app.showAlgebraInput() && inputBarNode != null
                && app.getInputPosition() == InputPosition.top;
        if (inputAtTop) {
            top.add(inputBarNode);
        }
        if (!sameNodes(topBox.getChildren(), top)) {
            topBox.getChildren().setAll(top);
        }
        topBox.setVisible(!top.isEmpty());
        topBox.setManaged(!top.isEmpty());

        // 底部：虚拟键盘（可选）+ 输入栏（默认）+ 状态栏
        List<Node> bottom = new ArrayList<>();
        if (virtualKeyboardVisible && virtualKeyboardNode != null) {
            bottom.add(virtualKeyboardNode);
        }
        if (app.showAlgebraInput() && inputBarNode != null && !inputAtTop) {
            bottom.add(inputBarNode);
        }
        bottom.add(statusLabel);
        if (!sameNodes(bottomBox.getChildren(), bottom)) {
            bottomBox.getChildren().setAll(bottom);
        }

        // 中央分割
        List<Node> central = new ArrayList<>();
        if (algebraVisible && algebraNode != null) {
            central.add(algebraPanel);
        }
        if (graphicsVisible && viewNode != null) {
            Node desiredTop = styleBarVisible && styleBarNode != null ? styleBarHolder : null;
            if (graphicsPanel.getTop() != desiredTop) {
                graphicsPanel.setTop(desiredTop);
            }
            styleBarHolder.setVisible(styleBarVisible);
            central.add(graphicsPanel);
        }
        if (!extraViewsPane.getTabs().isEmpty()) {
            central.add(extraViewsPane);
        }
        if (helpPanelVisible && helpPanelNode != null) {
            central.add(helpPanelNode);
        }
        if (!central.isEmpty() && !sameNodes(centerSplit.getItems(), central)) {
            centerSplit.getItems().setAll(central);
        }
        if (helpPanelVisible && helpPanelNode != null && !centerSplit.getItems().contains(helpPanelNode)) {
            centerSplit.getItems().add(helpPanelNode);
        }
        updateSplitDivider();
    }

    /**
     * 按当前可见面板调整中央分割比例; 3D 视图打开时为 2D/3D 并排留出空间.
     */
    private void updateSplitDivider() {
        List<Node> items = centerSplit.getItems();
        if (items.size() < 2) {
            return;
        }
        boolean has3d = isExtraViewShowing(GfvApp.VIEW_EUCLIDIAN3D);
        if (has3d) {
            extraViewsPane.setMinWidth(300);
            extraViewsPane.setPrefWidth(640);
            if (items.size() == 2) {
                double pos = items.get(0) == graphicsPanel ? 0.40 : 0.30;
                centerSplit.getDividers().get(0).setPosition(pos);
            } else if (items.size() == 3
                    && items.get(0) == algebraPanel && items.get(1) == graphicsPanel
                    && items.get(2) == extraViewsPane) {
                centerSplit.getDividers().get(0).setPosition(0.18);
                centerSplit.getDividers().get(1).setPosition(0.58);
            } else {
                centerSplit.getDividers().get(0).setPosition(0.30);
            }
        } else {
            extraViewsPane.setMinWidth(260);
            extraViewsPane.setPrefWidth(380);
            if (items.size() >= 2 && algebraVisible && graphicsVisible) {
                centerSplit.getDividers().get(0).setPosition(0.32);
            }
        }
    }

    public boolean isAlgebraViewVisible() {
        return algebraVisible && algebraNode != null;
    }

    public boolean isGraphicsViewVisible() {
        return graphicsVisible && viewNode != null;
    }

    public void setAlgebraViewVisible(boolean visible) {
        this.algebraVisible = visible;
        updateVisibility();
    }

    public void setGraphicsViewVisible(boolean visible) {
        this.graphicsVisible = visible;
        updateVisibility();
    }

    public boolean isStyleBarVisible() {
        return styleBarVisible;
    }

    public void setStyleBarVisible(boolean visible) {
        this.styleBarVisible = visible;
        updateVisibility();
    }

    public boolean isToolbarVisible() {
        return toolbarVisible;
    }

    public void setToolbarVisible(boolean visible) {
        this.toolbarVisible = visible;
        updateVisibility();
    }

    @Override
    public void settingsChanged(com.bingbaihanji.geo.common.main.settings.LayoutSettings settings) {
        // 设置变化（如允许样式栏）时同步
        styleBarVisible = settings.isAllowingStyleBar();
        updateVisibility();
    }

    // ------------------------------------------------------------------
    // Layout 抽象方法
    // ------------------------------------------------------------------

    @Override
    public Perspective createPerspective() {
        Perspective p = new Perspective();
        if (getDefaultPerspectivesLength() > 0) {
            Perspective base = getDefaultPerspectives(0);
            if (base != null) {
                p.setSplitPaneData(base.getSplitPaneData());
                p.setDockPanelData(base.getDockPanelData());
                p.setToolBarPosition(base.getToolBarPosition());
                p.setShowToolBarHelp(base.getShowToolBarHelp());
            }
        }
        p.setToolbarDefinition(gui.getToolbarDefinition());
        p.setShowToolBar(app.showToolBar());
        p.setShowAxes(app.getSettings().getEuclidian(1).getShowAxis(0));
        p.setShowGrid(app.getSettings().getEuclidian(1).getShowGrid());
        p.setShowInputPanel(app.showAlgebraInput());
        p.setShowInputPanelCommands(gui.getLayout() != null && helpPanelVisible);
        p.setInputPosition(app.getInputPosition());
        return p;
    }

    @Override
    public boolean applyPerspective(Perspective perspective) {
        if (perspective == null) {
            return false;
        }
        String toolbarDefinition = perspective.getToolbarDefinition();
        if (toolbarDefinition != null && !toolbarDefinition.isEmpty()) {
            gui.setToolBarDefinition(toolbarDefinition);
        }
        app.setShowToolBar(perspective.getShowToolBar());
        app.setShowToolBarHelpNoUpdate(perspective.getShowToolBarHelp());
        app.setToolbarPosition(perspective.getToolBarPosition(), false);
        app.setShowAlgebraInput(perspective.getShowInputPanel(), false);
        app.setInputPosition(perspective.getInputPosition(), false);
        DockPanelData[] dockPanels = perspective.getDockPanelData();
        if (dockPanels != null) {
            boolean foundEv1 = false;
            boolean visibleEv1 = false;
            boolean foundEv2 = false;
            boolean visibleEv2 = false;
            for (DockPanelData data : dockPanels) {
                if (data.getViewId() == App.VIEW_ALGEBRA) {
                    algebraVisible = data.isVisible();
                } else if (data.getViewId() == App.VIEW_EUCLIDIAN) {
                    foundEv1 = true;
                    visibleEv1 = data.isVisible();
                } else if (data.getViewId() == App.VIEW_EUCLIDIAN2) {
                    // web Classic 3D 导出文件使用 EV2 作为 2D 绘图区
                    foundEv2 = true;
                    visibleEv2 = data.isVisible();
                }
            }
            if (foundEv1 || foundEv2) {
                graphicsVisible = visibleEv1 || visibleEv2;
            }
        }
        boolean changed = setEVsettingsFromPerspective(app, perspective);
        gui.updateToolbar();
        gui.updateMenubar();
        updateVisibility();
        if (app.getEuclidianView1() != null) {
            app.getEuclidianView1().repaint();
        }
        return changed;
    }

    @Override
    public boolean isOnlyVisible(int viewID) {
        if (viewID == App.VIEW_ALGEBRA) {
            return algebraVisible && !graphicsVisible;
        }
        if (viewID == App.VIEW_EUCLIDIAN) {
            return graphicsVisible && !algebraVisible;
        }
        return false;
    }

    @Override
    public DockManager getDockManager() {
        return dockManager;
    }

    public void setFocusedViewId(int viewId) {
        if (dockManager != null) {
            dockManager.focusedViewId = viewId;
        }
    }

    private final GfvDockManager dockManager = new GfvDockManager();

    /**
     * 简化版 DockManager：维护当前焦点视图，供公共代码查询焦点面板/视图 ID。
     * 完整可拖拽停靠系统将在 M3 之后替换。
     */
    private final class GfvDockManager extends DockManager {
        private int focusedViewId = App.VIEW_EUCLIDIAN;

        @Override
        public com.bingbaihanji.geo.common.euclidian.GetViewId getFocusedEuclidianPanel() {
            if (!graphicsVisible) {
                return null;
            }
            return () -> App.VIEW_EUCLIDIAN;
        }

        @Override
        public boolean setFocusedPanel(int panel) {
            focusedViewId = panel;
            return true;
        }

        @Override
        public void unRegisterPanel(com.bingbaihanji.geo.common.gui.layout.DockPanel dockPanel) {
            // 单视图布局无面板注册表
        }

        @Override
        public com.bingbaihanji.geo.common.gui.layout.DockPanel getPanel(int viewId) {
            return null;
        }

        @Override
        public int getNumberOfOpenViews() {
            int count = 0;
            if (algebraVisible) {
                count++;
            }
            if (graphicsVisible) {
                count++;
            }
            return Math.max(1, count);
        }

        @Override
        public int getFocusedViewId() {
            return focusedViewId;
        }

        @Override
        public void setLabels() {
            // 无标签
        }
    }
}
