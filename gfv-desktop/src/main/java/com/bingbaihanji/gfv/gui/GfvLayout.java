package com.bingbaihanji.gfv.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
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
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * GFV JavaFX 经典布局（对照 GeoGebra desktop 的 LayoutD 简化实现）。
 * <p>
 * 结构: 顶部菜单栏与工具栏, 中间分割 (代数区 | 绘图区 1 | 绘图区 2 | 扩展视图 | 输入帮助),
 * 底部输入栏与状态栏. 工具栏可停靠 North/South/West/East.
 */
public class GfvLayout extends Layout {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final BorderPane root = new BorderPane();
    private final VBox topBox = new VBox();
    private final VBox bottomBox = new VBox();
    private final BorderPane graphicsPanel = new BorderPane();
    private final BorderPane graphicsPanel2 = new BorderPane();
    private final VBox algebraPanel = new VBox();
    private final HBox styleBarHolder = new HBox();
    private final HBox styleBarHolder2 = new HBox();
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
    private Node styleBar2Node;
    private Node helpPanelNode;
    private Node viewNode;
    private Node view2Node;
    private Node virtualKeyboardNode;
    private boolean virtualKeyboardVisible = false;

    private boolean algebraVisible = true;
    private boolean graphicsVisible = true;
    private boolean graphics2Visible = false;
    private boolean styleBarVisible = true;
    private boolean helpPanelVisible = false;
    private boolean toolbarVisible = true;
    // 仅面板组合变化时重设分隔条, 保留用户手动拖动的位置.
    private boolean widePanel;
    private boolean compactProtocol;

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
        graphicsPanel2.getStyleClass().add("gfv-graphics-panel");
        graphicsPanel2.setMinWidth(200);
        styleBarHolder2.setAlignment(Pos.CENTER_RIGHT);
        styleBarHolder2.setPadding(new Insets(2, 6, 2, 6));
        styleBarHolder2.getStyleClass().add("gfv-stylebar-holder");
        extraViewsPane.setTabClosingPolicy(TabPane.TabClosingPolicy.ALL_TABS);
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

    /**
     * 挂接第二绘图区节点; 同一节点重复调用不会产生双父节点.
     *
     * @param node 第二绘图区容器节点
     */
    public void setView2Node(Node node) {
        this.view2Node = node;
        if (graphicsPanel2.getCenter() != node) {
            graphicsPanel2.setCenter(node);
        }
        updateVisibility();
    }

    /** 仅在主绘图区下方显示作图步骤导航, 不占用输入栏空间. */
    public void setConstructionNavigation(Node node) {
        graphicsPanel.setBottom(node);
    }

    public void setStyleBarNode(Node node) {
        this.styleBarNode = node;
        styleBarHolder.getChildren().setAll(node);
        updateVisibility();
    }

    /**
     * 挂接第二绘图区样式栏节点.
     *
     * @param node 第二样式栏节点
     */
    public void setStyleBar2Node(Node node) {
        this.styleBar2Node = node;
        if (styleBarHolder2.getChildren().size() != 1
                || styleBarHolder2.getChildren().get(0) != node) {
            if (node == null) {
                styleBarHolder2.getChildren().clear();
            } else {
                styleBarHolder2.getChildren().setAll(node);
            }
        }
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
            if (viewId == App.VIEW_CONSTRUCTION_PROTOCOL) {
                tab.selectedProperty().addListener((obs, oldValue, selected) -> {
                    if (gui.getGfvConstructionProtocolView() != null) {
                        gui.getGfvConstructionProtocolView().setShowingVisible(selected);
                    }
                });
            }
            extraViewTabs.put(viewId, tab);
            extraViewsPane.getTabs().add(tab);
        } else {
            tab.setContent(content);
            tab.setText(tabTitle);
        }
        extraViewsPane.getSelectionModel().select(tab);
        updateVisibility();
    }

    /**
     * 在扩展视图区域显示可关闭页签, 关闭事件被消费后交由回调处理.
     *
     * @param viewId 视图编号
     * @param title 页签标题
     * @param content 视图内容节点
     * @param onClose 关闭回调
     */
    public void showClosableExtraView(int viewId, String title, Node content, Runnable onClose) {
        String tabTitle = title == null ? "" : title;
        Tab tab = extraViewTabs.get(viewId);
        if (tab == null) {
            Node tabContent = detachFromParent(content);
            tab = new Tab(tabTitle, tabContent);
            tab.setUserData(viewId);
            extraViewTabs.put(viewId, tab);
            extraViewsPane.getTabs().add(tab);
        } else {
            if (tab.getContent() != content) {
                tab.setContent(detachFromParent(content));
            }
            tab.setText(tabTitle);
        }
        tab.setClosable(true);
        tab.setOnCloseRequest(event -> {
            event.consume();
            if (onClose != null) {
                onClose.run();
            }
        });
        extraViewsPane.getSelectionModel().select(tab);
        updateVisibility();
    }

    private static Node detachFromParent(Node node) {
        if (node == null) {
            return null;
        }
        Parent parent = node.getParent();
        if (parent instanceof Pane pane) {
            pane.getChildren().remove(node);
        } else if (parent instanceof Group group) {
            group.getChildren().remove(node);
        }
        return node;
    }

    /**
     * 将统一属性停靠(设置或对象属性)显示到扩展区, 页签 X 与程序关闭走同一回调.
     *
     * @param title 页签标题
     * @param content 停靠内容
     * @param close 统一关闭回调
     */
    public void showSettingsView(String title, Node content, Runnable close) {
        showExtraView(App.VIEW_PROPERTIES, title, content);
        Tab tab = extraViewTabs.get(App.VIEW_PROPERTIES);
        if (tab == null) {
            return;
        }
        tab.setClosable(true);
        tab.setOnCloseRequest(event -> {
            event.consume();
            close.run();
        });
    }

    // 移除指定视图并恢复主面板的可用空间.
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
        boolean toolbarShown = toolbarNode != null && app.showToolBar() && toolbarVisible;
        int toolbarPosition = app.getToolbarPosition();
        if (!GfvApp.isValidToolbarPosition(toolbarPosition)) {
            toolbarPosition = GfvApp.TOOLBAR_POSITION_DEFAULT;
        }
        int toolbarPlace = toolbarShown ? toolbarPosition : 0;
        if (toolbarNode != null) {
            if (root.getLeft() == toolbarNode
                    && toolbarPlace != GfvApp.TOOLBAR_POSITION_WEST) {
                root.setLeft(null);
            }
            if (root.getRight() == toolbarNode
                    && toolbarPlace != GfvApp.TOOLBAR_POSITION_EAST) {
                root.setRight(null);
            }
            if (toolbarPlace != GfvApp.TOOLBAR_POSITION_NORTH) {
                topBox.getChildren().remove(toolbarNode);
            }
            if (toolbarPlace != GfvApp.TOOLBAR_POSITION_SOUTH) {
                bottomBox.getChildren().remove(toolbarNode);
            }
            if (toolbarNode instanceof GfvToolbar gfvToolbar) {
                gfvToolbar.setVertical(toolbarPlace == GfvApp.TOOLBAR_POSITION_EAST
                        || toolbarPlace == GfvApp.TOOLBAR_POSITION_WEST);
                gfvToolbar.refreshToolHelp();
            }
        }
        boolean inputShown = app.showAlgebraInput() && inputBarNode != null;
        boolean inputAtTop = inputShown && app.getInputPosition() == InputPosition.top;
        if (inputBarNode != null) {
            // 切换上下位置前先脱离旧容器, 避免同一节点挂在两个父容器下.
            if (inputAtTop && bottomBox.getChildren().contains(inputBarNode)) {
                bottomBox.getChildren().remove(inputBarNode);
            } else if (!inputAtTop && topBox.getChildren().contains(inputBarNode)) {
                topBox.getChildren().remove(inputBarNode);
            }
        }

        // 顶部: 菜单栏 + 工具栏 (North) + 输入栏置顶
        List<Node> top = new ArrayList<>();
        if (menuBarNode != null && app.showMenuBar()) {
            top.add(menuBarNode);
        }
        if (toolbarPlace == GfvApp.TOOLBAR_POSITION_NORTH) {
            top.add(toolbarNode);
        }
        if (inputAtTop) {
            top.add(inputBarNode);
        }
        if (!sameNodes(topBox.getChildren(), top)) {
            topBox.getChildren().setAll(top);
        }
        topBox.setVisible(!top.isEmpty());
        topBox.setManaged(!top.isEmpty());

        // 底部: 虚拟键盘 (可选) + 工具栏 (South) + 输入栏 (默认) + 状态栏
        List<Node> bottom = new ArrayList<>();
        if (virtualKeyboardVisible && virtualKeyboardNode != null) {
            bottom.add(virtualKeyboardNode);
        }
        if (toolbarPlace == GfvApp.TOOLBAR_POSITION_SOUTH) {
            bottom.add(toolbarNode);
        }
        if (inputShown && !inputAtTop) {
            bottom.add(inputBarNode);
        }
        bottom.add(statusLabel);
        if (!sameNodes(bottomBox.getChildren(), bottom)) {
            bottomBox.getChildren().setAll(bottom);
        }

        if (toolbarPlace == GfvApp.TOOLBAR_POSITION_WEST) {
            if (root.getLeft() != toolbarNode) {
                root.setLeft(toolbarNode);
            }
        } else if (toolbarPlace == GfvApp.TOOLBAR_POSITION_EAST) {
            if (root.getRight() != toolbarNode) {
                root.setRight(toolbarNode);
            }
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
        if (graphics2Visible && view2Node != null) {
            Node desiredTop2 = styleBarVisible && styleBar2Node != null ? styleBarHolder2 : null;
            if (graphicsPanel2.getTop() != desiredTop2) {
                graphicsPanel2.setTop(desiredTop2);
            }
            styleBarHolder2.setVisible(styleBarVisible);
            central.add(graphicsPanel2);
        }
        if (!extraViewsPane.getTabs().isEmpty()) {
            central.add(extraViewsPane);
        }
        if (helpPanelVisible && helpPanelNode != null) {
            central.add(helpPanelNode);
        }
        boolean changed = !sameNodes(centerSplit.getItems(), central);
        if (changed) {
            centerSplit.getItems().setAll(central);
        }
        boolean protocol = isExtraViewShowing(App.VIEW_CONSTRUCTION_PROTOCOL);
        boolean wide = protocol || isExtraViewShowing(App.VIEW_EUCLIDIAN3D)
                || isExtraViewShowing(App.VIEW_PROPERTIES) || hasPlaneViewTab();
        boolean compact = protocol && centerSplit.getWidth() < 1200;
        if (changed || widePanel != wide || compactProtocol != compact) {
            widePanel = wide;
            compactProtocol = compact;
            updateSplitDivider();
        }
    }

    private boolean hasPlaneViewTab() {
        for (Integer viewId : extraViewTabs.keySet()) {
            if (viewId >= App.VIEW_EUCLIDIAN_FOR_PLANE_START
                    && viewId <= App.VIEW_EUCLIDIAN_FOR_PLANE_END) {
                return true;
            }
        }
        return false;
    }

    // 为 3D, 作图过程, 设置与第二绘图区分配宽度, 所有分隔条位置均在 (0,1) 内且严格递增.
    private void updateSplitDivider() {
        List<Node> items = centerSplit.getItems();
        int n = items.size();
        if (n < 2) {
            return;
        }
        if (widePanel) {
            extraViewsPane.setMinWidth(300);
            extraViewsPane.setPrefWidth(640);
        } else {
            extraViewsPane.setMinWidth(260);
            extraViewsPane.setPrefWidth(380);
        }
        int dividerCount = Math.min(centerSplit.getDividers().size(), n - 1);
        if (dividerCount < 1) {
            return;
        }
        boolean hasAlgebra = items.contains(algebraPanel);
        boolean hasExtra = items.contains(extraViewsPane);
        boolean hasHelp = helpPanelNode != null && items.contains(helpPanelNode);
        int graphicsCount = (items.contains(graphicsPanel) ? 1 : 0)
                + (items.contains(graphicsPanel2) ? 1 : 0);
        boolean hasGraphics = graphicsCount > 0;
        double algebraWeight = hasAlgebra ? (widePanel ? 0.18 : 0.32) : 0.0;
        double extraWeight = 0.0;
        if (hasExtra) {
            if (widePanel) {
                if (hasAlgebra) {
                    extraWeight = compactProtocol ? 0.50 : 0.42;
                } else if (hasGraphics) {
                    extraWeight = 0.60;
                } else {
                    extraWeight = 1.0;
                }
            } else if (hasAlgebra && hasGraphics) {
                extraWeight = 0.36;
            } else if (hasGraphics) {
                extraWeight = 0.45;
            } else if (hasAlgebra) {
                extraWeight = 0.68;
            } else {
                extraWeight = 1.0;
            }
        }
        double helpWeight = hasHelp ? 0.12 : 0.0;
        double reserved = algebraWeight + extraWeight + helpWeight;
        double graphicsTotal = hasGraphics ? Math.max(0.05, 1.0 - reserved) : 0.0;
        double graphicsEach = graphicsCount > 0 ? graphicsTotal / graphicsCount : 0.0;
        double[] weights = new double[n];
        double total = 0.0;
        for (int i = 0; i < n; i++) {
            Node item = items.get(i);
            double weight;
            if (item == algebraPanel) {
                weight = algebraWeight;
            } else if (item == graphicsPanel || item == graphicsPanel2) {
                weight = graphicsEach;
            } else if (item == extraViewsPane) {
                weight = extraWeight;
            } else if (item == helpPanelNode) {
                weight = helpWeight;
            } else {
                weight = 0.1;
            }
            weights[i] = Math.max(0.01, weight);
            total += weights[i];
        }
        double prev = 0.0;
        double cumulative = 0.0;
        double minGap = 0.04;
        for (int i = 0; i < dividerCount; i++) {
            cumulative += weights[i];
            double fraction = total > 0 ? cumulative / total : (i + 1.0) / n;
            double remainingDividers = dividerCount - 1 - i;
            double minAllowed = prev + minGap;
            double maxAllowed = Math.max(minAllowed, 1.0 - (remainingDividers + 1) * minGap);
            double position = Math.max(minAllowed, Math.min(maxAllowed, fraction));
            position = Math.max(0.0, Math.min(1.0, position));
            centerSplit.getDividers().get(i).setPosition(position);
            prev = position;
        }
    }

    public boolean isAlgebraViewVisible() {
        return algebraVisible && algebraNode != null;
    }

    public boolean isGraphicsViewVisible() {
        return graphicsVisible && viewNode != null;
    }

    /**
     * @return 第二绘图区是否已创建节点且处于显示状态
     */
    public boolean isGraphicsView2Visible() {
        return graphics2Visible && view2Node != null;
    }

    public void setAlgebraViewVisible(boolean visible) {
        this.algebraVisible = visible;
        updateVisibility();
    }

    public void setGraphicsViewVisible(boolean visible) {
        this.graphicsVisible = visible;
        updateVisibility();
    }

    /**
     * 设置第二绘图区显示状态.
     *
     * @param visible 是否显示
     */
    public void setGraphicsView2Visible(boolean visible) {
        this.graphics2Visible = visible;
        updateVisibility();
    }

    public boolean isStyleBarVisible() {
        return styleBarVisible;
    }

    public void setStyleBarVisible(boolean visible) {
        this.styleBarVisible = visible;
        if (settings != null && settings.isAllowingStyleBar() != visible) {
            settings.setAllowStyleBar(visible);
        }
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
        Perspective base = null;
        if (getDefaultPerspectivesLength() > 0) {
            base = getDefaultPerspectives(0);
            if (base != null) {
                p.setSplitPaneData(base.getSplitPaneData());
                p.setToolBarPosition(base.getToolBarPosition());
                p.setShowToolBarHelp(base.getShowToolBarHelp());
            }
        }
        DockPanelData[] baseDocks = base == null ? null : base.getDockPanelData();
        List<DockPanelData> docks = new ArrayList<>();
        boolean hasEv2 = false;
        GRectangle defaultBounds = null;
        if (baseDocks != null) {
            for (DockPanelData data : baseDocks) {
                if (data == null) {
                    continue;
                }
                if (defaultBounds == null) {
                    defaultBounds = data.getFrameBounds();
                }
                if (data.getViewId() == App.VIEW_EUCLIDIAN2) {
                    hasEv2 = true;
                    docks.add(createEv2DockPanel(defaultBounds));
                } else if (data.getViewId() == App.VIEW_EUCLIDIAN) {
                    docks.add(copyDockPanel(data, isGraphicsViewVisible()));
                } else if (data.getViewId() == App.VIEW_ALGEBRA) {
                    docks.add(copyDockPanel(data, isAlgebraViewVisible()));
                } else {
                    docks.add(data);
                }
            }
        }
        boolean includeEv2 = gui != null && (gui.hasEuclidianView2EitherShowingOrNot(1)
                || isGraphicsView2Visible());
        if (includeEv2 && !hasEv2) {
            docks.add(createEv2DockPanel(defaultBounds));
        }
        if (!docks.isEmpty()) {
            p.setDockPanelData(docks.toArray(new DockPanelData[0]));
        }
        p.setToolbarDefinition(gui.getToolbarDefinition());
        p.setShowToolBar(app.showToolBar() && toolbarVisible);
        p.setShowAxes(app.getSettings().getEuclidian(1).getShowAxis(0));
        p.setShowGrid(app.getSettings().getEuclidian(1).getShowGrid());
        p.setShowInputPanel(app.showAlgebraInput());
        p.setShowInputPanelCommands(gui.getLayout() != null && helpPanelVisible);
        p.setInputPosition(app.getInputPosition());
        p.setToolBarPosition(app.getToolbarPosition());
        p.setShowToolBarHelp(app.isShowToolBarHelp());
        return p;
    }

    // 构建第二绘图区停靠数据, 保存当前可见性与样式栏状态.
    private DockPanelData createEv2DockPanel(GRectangle defaultBounds) {
        GRectangle bounds = defaultBounds != null
                ? defaultBounds
                : AwtFactory.getPrototype().newRectangle(100, 100, 600, 400);
        return new DockPanelData(
                App.VIEW_EUCLIDIAN2,
                null,
                isGraphicsView2Visible(),
                false,
                styleBarVisible,
                bounds,
                "1,1",
                300);
    }

    // 复制停靠数据并替换可见性, 不修改默认视角的原始对象.
    private static DockPanelData copyDockPanel(DockPanelData source, boolean visible) {
        DockPanelData copy = new DockPanelData(
                source.getViewId(),
                source.getToolbarString(),
                visible,
                source.isOpenInFrame(),
                source.showStyleBar(),
                source.getFrameBounds(),
                source.getEmbeddedDef(),
                source.getEmbeddedSize(),
                source.getPlane());
        copy.setTabId(source.getTabId());
        return copy;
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
        toolbarVisible = perspective.getShowToolBar();
        app.setShowToolBarHelpNoUpdate(perspective.getShowToolBarHelp());
        app.setToolbarPosition(perspective.getToolBarPosition(), false);
        app.setShowAlgebraInput(perspective.getShowInputPanel(), false);
        app.setInputPosition(perspective.getInputPosition(), false);
        boolean showEv2 = graphics2Visible;
        boolean hasEvPanels = false;
        DockPanelData[] dockPanels = perspective.getDockPanelData();
        if (dockPanels != null) {
            boolean foundEv1 = false;
            boolean visibleEv1 = false;
            boolean foundEv2 = false;
            boolean visibleEv2 = false;
            for (DockPanelData data : dockPanels) {
                if (data == null) {
                    continue;
                }
                if (data.getViewId() == App.VIEW_ALGEBRA) {
                    algebraVisible = data.isVisible();
                } else if (data.getViewId() == App.VIEW_EUCLIDIAN) {
                    foundEv1 = true;
                    visibleEv1 = data.isVisible();
                } else if (data.getViewId() == App.VIEW_EUCLIDIAN2) {
                    foundEv2 = true;
                    visibleEv2 = data.isVisible();
                }
            }
            if (foundEv1 || foundEv2) {
                hasEvPanels = true;
                // web Classic 3D 导出文件以 EV2 作为唯一 2D 视图, 保留映射到 EV1 的回退语义
                boolean ev2AsMain = foundEv2 && visibleEv2 && (!foundEv1 || !visibleEv1);
                if (ev2AsMain) {
                    graphicsVisible = true;
                    graphics2Visible = false;
                } else {
                    graphicsVisible = foundEv1 && visibleEv1;
                    graphics2Visible = foundEv2 && visibleEv2;
                }
                showEv2 = graphics2Visible;
            }
        }
        if (!hasEvPanels) {
            showEv2 = graphics2Visible;
        }
        gui.setShowView(showEv2, App.VIEW_EUCLIDIAN2);
        boolean changed = setEVsettingsFromPerspective(app, perspective);
        gui.updateToolbar();
        gui.updateMenubar();
        updateVisibility();
        if (app.getEuclidianView1() != null) {
            app.getEuclidianView1().repaint();
        }
        if (gui.hasEuclidianView2EitherShowingOrNot(1)) {
            EuclidianView ev2 = app.getEuclidianView2(1);
            if (ev2 != null) {
                ev2.repaint();
            }
        }
        return changed;
    }

    @Override
    public boolean isOnlyVisible(int viewID) {
        if (viewID == App.VIEW_ALGEBRA) {
            return algebraVisible && !graphicsVisible && !graphics2Visible;
        }
        if (viewID == App.VIEW_EUCLIDIAN) {
            return graphicsVisible && !algebraVisible && !graphics2Visible;
        }
        if (viewID == App.VIEW_EUCLIDIAN2) {
            return graphics2Visible && !algebraVisible && !graphicsVisible;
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
            if (focusedViewId >= App.VIEW_EUCLIDIAN_FOR_PLANE_START
                    && focusedViewId <= App.VIEW_EUCLIDIAN_FOR_PLANE_END
                    && gui != null && gui.getPlaneViewPanel(focusedViewId) != null) {
                final int planeViewId = focusedViewId;
                return () -> planeViewId;
            }
            if (focusedViewId == App.VIEW_EUCLIDIAN2 && graphics2Visible && view2Node != null) {
                return () -> App.VIEW_EUCLIDIAN2;
            }
            if (graphicsVisible && viewNode != null) {
                return () -> App.VIEW_EUCLIDIAN;
            }
            if (graphics2Visible && view2Node != null) {
                return () -> App.VIEW_EUCLIDIAN2;
            }
            return null;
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
            if (graphics2Visible) {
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
