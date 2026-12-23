package com.bingbaihanji.gfv.gui.property;

import java.net.URL;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.bingbaihanji.geo.common.gui.view.properties.PropertiesView;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.properties.ObjectSettingsSession;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.geo.common.properties.PropertyViewFactory;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvInfo;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvLayout;
import com.bingbaihanji.gfv.gui.GfvTooltips;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Modality;
import javafx.stage.Stage;

/**
 * GFV 统一属性停靠视图.
 * <p>
 * 与 GeoGebra desktop 的 PropertiesViewD 语义一致: 顶部图标条在对象属性,
 * 绘图区设置, 布局, 预设, 代数区与高级设置之间切换, 同一个停靠面板可停靠在主窗口
 * 右侧或在独立浮动窗口中显示. 对象属性页签与绘图区等设置页复用公共属性树渲染,
 * 布局, 预设与高级设置使用独立面板; 有可选中的对象时显示对象属性页签, 选区清空时
 * 切回上次的设置页签; 显式打开设置或对象属性时先保持显式模式, 直到选区发生实际变化.
 * 布局, 预设与高级设置模式下选区变化不会自动切走. 所有界面重建均在 JavaFX 线程执行,
 * 选区刷新通过 Platform.runLater 合并, 避免内核线程回调与频繁重建导致的界面抖动.
 */
public final class GfvPropertiesView extends PropertiesView {

    // 浮动属性窗口默认尺寸.
    private static final double FLOATING_STAGE_WIDTH = 420;
    private static final double FLOATING_STAGE_HEIGHT = 600;

    private final GfvApp gfvApp;
    private final GfvGuiManager gui;

    // 选区刷新合并锁与待处理状态.
    private final Object updateLock = new Object();
    private long updateEpoch;
    private boolean updateScheduled;
    private ArrayList<GeoElement> pendingSelection;

    // 当前停靠选择器与对象属性页签节点.
    private PropertyView.TabbedPageSelector currentSelector;
    private PropertyView.TabbedPageSelector lastSelector;
    private TabPane currentTabPane;
    private ChangeListener<Tab> currentTabListener;
    private Node currentContentNode;
    private boolean objectMode;
    private volatile boolean dockShowing;

    // 独立高级/布局/预设设置面板状态.
    private GfvLayoutSettingsPanel layoutPanel;
    private Node layoutNode;
    private GfvDefaultsSettingsPanel defaultsPanel;
    private Node defaultsNode;
    private GfvAdvancedSettingsPanel advancedPanel;
    private Node advancedNode;

    // 统一属性内容根节点, 顶部模式图标条与浮动切换按钮.
    private BorderPane contentRoot;
    private Button floatToggleButton;
    private final Map<OptionType, ToggleButton> modeButtons = new EnumMap<>(OptionType.class);
    private ToggleGroup modeToggleGroup;
    private Region viewGroupSeparator;

    // 独立浮动属性窗口状态.
    private volatile boolean floatingShowing;
    private Stage floatingStage;
    private boolean suppressFloatingClose;

    // 当前对象属性列表与显式模式抑制选区.
    private final List<GeoElement> currentObjectGeos = new ArrayList<>();
    private final List<GeoElement> suppressedSelection = new ArrayList<>();
    private boolean suppressAutoSwitch;
    private ArrayList<GeoElement> pendingObjectSelection;

    // 记忆的设置页与页签, 供选区清空后恢复.
    private OptionType rememberedSettingsOption = OptionType.EUCLIDIAN;
    private String rememberedSettingsTabTitle;

    // 打开会话编号, 供对话框句柄区分当前停靠.
    private long sessionCounter;
    private long activeSessionId = -1;

    /**
     * 构造统一属性视图.
     *
     * @param app 应用
     * @param gui GUI 管理器
     */
    public GfvPropertiesView(GfvApp app, GfvGuiManager gui) {
        super(app);
        this.gfvApp = app;
        this.gui = gui;
    }

    // ------------------------------------------------------------------
    // 对外入口与状态
    // ------------------------------------------------------------------

    /**
     * 显式以设置模式打开停靠并定位到给定选项类型面板.
     *
     * @param type 选项类型, GLOBAL 打开高级设置页, LAYOUT 打开布局页,
     *             DEFAULTS 打开预设页, OBJECTS 回退到绘图区设置页
     */
    public void showSettings(OptionType type) {
        if (!Platform.isFxApplicationThread()) {
            runOnFx(() -> showSettings(type));
            return;
        }
        showSettingsInternal(type, null, true);
    }

    /**
     * 显式以对象属性模式打开停靠并展示给定对象.
     *
     * @param geos 对象列表
     * @param initialType 初始选项类型, 可为 null
     * @return 成功构造对象属性选择器时返回 true
     */
    public boolean showObjects(List<GeoElement> geos, OptionType initialType) {
        if (!Platform.isFxApplicationThread()) {
            runOnFx(() -> showObjects(geos, initialType));
            return false;
        }
        return showObjectsInternal(copyNonNull(geos), initialType, true);
    }

    /**
     * 按当前选区打开或恢复停靠内容.
     */
    public void showForSelection() {
        if (!Platform.isFxApplicationThread()) {
            runOnFx(this::showForSelection);
            return;
        }
        if (isCustomPanelMode()) {
            return;
        }
        ArrayList<GeoElement> selected = filterShowable(snapshotSelectedGeos());
        if (!selected.isEmpty()) {
            showObjectsInternal(selected, OptionType.OBJECTS, true);
        } else {
            showSettingsInternal(rememberedSettingsOption, null, true);
        }
    }

    /**
     * 关闭停靠与浮动窗口并释放当前选择器及设置面板的属性监听.
     */
    public void closeDock() {
        if (!Platform.isFxApplicationThread()) {
            runOnFx(this::closeDock);
            return;
        }
        boolean wasShowing = dockShowing || floatingShowing;
        boolean hadSelector = currentSelector != null;
        boolean hadCustom = isCustomPanelMode();
        cancelPendingUpdate();
        if (floatingStage != null || floatingShowing) {
            hideFloatingStage();
        }
        floatingShowing = false;
        dockShowing = false;
        activeSessionId = -1;
        disposeCurrentSelector();
        disposeCustomPanels();
        if (contentRoot != null) {
            contentRoot.setCenter(null);
        }
        currentContentNode = null;
        updateFloatToggleButton();
        objectMode = false;
        selectedOptionType = rememberedSettingsOption == null
                ? OptionType.EUCLIDIAN : rememberedSettingsOption;
        currentObjectGeos.clear();
        clearSuppression();
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_PROPERTIES);
        }
        detachDockContent();
        detachFromKernel();
        if (wasShowing || hadSelector || hadCustom) {
            notifyDockClosed();
        }
    }

    /**
     * 重新显示已准备好的停靠或浮动内容.
     */
    public void showDockIfPrepared() {
        if (!Platform.isFxApplicationThread()) {
            runOnFx(this::showDockIfPrepared);
            return;
        }
        if (isPrepared()) {
            openDockInternal();
        }
    }

    /**
     * 获取当前显示的选择器, 关闭后回退为最后显示的选择器.
     * 高级/布局/预设设置模式下没有选择器, 返回 null.
     *
     * @return 属性选择器
     */
    public PropertyView.TabbedPageSelector getSelector() {
        if (isCustomPanelMode()) {
            return null;
        }
        return currentSelector != null ? currentSelector : lastSelector;
    }

    /**
     * 获取当前显示的选择器.
     *
     * @return 属性选择器
     */
    public PropertyView.TabbedPageSelector getCurrentSelector() {
        return currentSelector;
    }

    /**
     * 当前是否处于对象属性模式.
     *
     * @return 对象属性模式返回 true
     */
    public boolean isObjectMode() {
        return objectMode;
    }

    /**
     * 停靠页签是否正在显示.
     *
     * @return 停靠显示时返回 true
     */
    public boolean isDockShowing() {
        return dockShowing;
    }

    /**
     * 属性窗口是否显示在任意位置 (停靠或浮动).
     *
     * @return 停靠或浮动显示时返回 true
     */
    public boolean isShowingAnywhere() {
        return dockShowing || floatingShowing;
    }

    /**
     * 浮动属性窗口是否正在显示.
     *
     * @return 浮动显示时返回 true
     */
    public boolean isFloatingShowing() {
        return floatingShowing;
    }

    /**
     * 当前属性视图所在的宿主窗口.
     *
     * @return 浮动时为浮动 Stage, 停靠时为主窗口 Stage
     */
    public Stage getHostStage() {
        if (floatingShowing && floatingStage != null) {
            return floatingStage;
        }
        return gui == null ? null : gui.getStage();
    }

    /**
     * 当前是否处于高级设置模式.
     *
     * @return 高级设置模式返回 true
     */
    public boolean isAdvancedMode() {
        return selectedOptionType == OptionType.GLOBAL && advancedPanel != null;
    }

    /**
     * 当前是否处于布局设置模式.
     *
     * @return 布局设置模式返回 true
     */
    public boolean isLayoutMode() {
        return selectedOptionType == OptionType.LAYOUT && layoutPanel != null;
    }

    /**
     * 当前是否处于预设设置模式.
     *
     * @return 预设设置模式返回 true
     */
    public boolean isDefaultsMode() {
        return selectedOptionType == OptionType.DEFAULTS && defaultsPanel != null;
    }

    /**
     * 获取高级设置面板节点.
     *
     * @return 高级面板节点, 未创建时为 null
     */
    public Node getAdvancedNode() {
        return advancedNode;
    }

    /**
     * 获取布局设置面板节点.
     *
     * @return 布局面板节点, 未创建时为 null
     */
    public Node getLayoutNode() {
        return layoutNode;
    }

    /**
     * 获取预设设置面板节点.
     *
     * @return 预设面板节点, 未创建时为 null
     */
    public Node getDefaultsNode() {
        return defaultsNode;
    }

    /**
     * 在停靠与浮动窗口之间切换属性面板.
     */
    public void toggleFloating() {
        if (!Platform.isFxApplicationThread()) {
            runOnFx(this::toggleFloating);
            return;
        }
        if (!isShowingAnywhere()) {
            return;
        }
        setFloatingInternal(!floatingShowing);
    }

    /**
     * 设置属性面板以停靠或浮动方式显示.
     *
     * @param floating true 切换为浮动窗口, false 切回停靠页签
     */
    public void setFloating(boolean floating) {
        if (!Platform.isFxApplicationThread()) {
            runOnFx(() -> setFloating(floating));
            return;
        }
        if (!isShowingAnywhere()) {
            return;
        }
        setFloatingInternal(floating);
    }

    /**
     * 当前属性面板标题 (停靠页签与浮动窗口共用).
     *
     * @return 对象属性标题或设置 - 选项标题
     */
    public String getDockTitle() {
        return composeTitle();
    }

    /**
     * 获取高级设置面板实例, 供同包测试检查控件状态.
     *
     * @return 高级设置面板, 未显示高级页时为 null
     */
    GfvAdvancedSettingsPanel getAdvancedPanel() {
        return advancedPanel;
    }

    /**
     * 获取布局设置面板实例, 供同包测试检查控件状态.
     *
     * @return 布局设置面板, 未显示布局页时为 null
     */
    GfvLayoutSettingsPanel getLayoutPanel() {
        return layoutPanel;
    }

    /**
     * 获取预设设置面板实例, 供同包测试检查控件状态.
     *
     * @return 预设设置面板, 未显示预设页时为 null
     */
    GfvDefaultsSettingsPanel getDefaultsPanel() {
        return defaultsPanel;
    }

    /**
     * 获取顶部模式图标按钮, 供测试检查样式栏状态.
     *
     * @param type 选项类型
     * @return 模式切换按钮, 不存在时返回 null
     */
    ToggleButton getModeButton(OptionType type) {
        return modeButtons.get(type);
    }

    // ------------------------------------------------------------------
    // 会话与生命周期
    // ------------------------------------------------------------------

    /**
     * 开始一次停靠打开会话.
     *
     * @return 会话编号
     */
    public long beginSession() {
        activeSessionId = ++sessionCounter;
        return activeSessionId;
    }

    /**
     * 判断会话编号是否为当前活动会话.
     *
     * @param sessionId 会话编号
     * @return 活动会话返回 true
     */
    public boolean isSessionActive(long sessionId) {
        return sessionId > 0 && activeSessionId == sessionId;
    }

    /**
     * 释放尚未成功打开的会话.
     *
     * @param sessionId 会话编号
     */
    public void releaseSession(long sessionId) {
        if (activeSessionId == sessionId) {
            activeSessionId = -1;
        }
    }

    /**
     * 结束指定会话所属的停靠; 已被新会话替代时不做操作.
     *
     * @param sessionId 会话编号
     */
    public void closeDockForSession(long sessionId) {
        if (sessionId != activeSessionId) {
            return;
        }
        closeDock();
    }

    @Override
    public void attachView() {
        if (!Platform.isFxApplicationThread()) {
            runOnFx(this::attachView);
            return;
        }
        if (isAttached()) {
            return;
        }
        gfvApp.setPropertiesView(this);
        if (kernel != null) {
            kernel.attach(this);
        }
        setAttached(true);
    }

    @Override
    public void detachView() {
        if (!Platform.isFxApplicationThread()) {
            runOnFx(this::detachView);
            return;
        }
        if (isShowingAnywhere() || currentSelector != null || isCustomPanelMode()) {
            closeDock();
            return;
        }
        cancelPendingUpdate();
        activeSessionId = -1;
        disposeCurrentSelector();
        disposeCustomPanels();
        detachFromKernel();
    }

    // 从 kernel 卸载视图并保留可重新附加的实例.
    private void detachFromKernel() {
        if (isAttached()) {
            if (kernel != null) {
                kernel.detach(this);
            }
            setAttached(false);
        }
    }

    // ------------------------------------------------------------------
    // 设置与对象模式的构建
    // ------------------------------------------------------------------

    /**
     * 判断选项类型是否使用独立设置面板 (布局/预设/高级).
     *
     * @param type 选项类型
     * @return 独立设置面板类型返回 true
     */
    private static boolean isCustomPanelType(OptionType type) {
        return type == OptionType.LAYOUT || type == OptionType.DEFAULTS
                || type == OptionType.GLOBAL;
    }

    // 当前是否显示布局, 预设或高级独立设置面板.
    private boolean isCustomPanelMode() {
        return layoutPanel != null || defaultsPanel != null || advancedPanel != null;
    }

    // explicit 表示来自显式入口, 需在选区未变化前保持当前模式.
    private void showSettingsInternal(OptionType requested, Integer subType, boolean explicit) {
        if (isCustomPanelType(requested)) {
            if (explicit) {
                cancelPendingUpdate();
            }
            clearSuppression();
            enterCustomPanel(requested);
            openDockInternal();
            return;
        }
        if (explicit) {
            cancelPendingUpdate();
            setSuppressionFromCurrentSelection();
        } else {
            clearSuppression();
        }
        disposeCustomPanels();
        OptionType target = requested;
        if (explicit && (target == null || target == OptionType.OBJECTS)) {
            target = OptionType.EUCLIDIAN;
        }
        boolean wasObjectMode = objectMode;
        objectMode = false;
        currentObjectGeos.clear();
        if (currentSelector != null && !wasObjectMode) {
            selectSettingsTabOnCurrentSelector(target, subType);
        } else {
            rebuildSettingsSelector(target, subType, !explicit);
        }
        openDockInternal();
    }

    // 进入布局/预设/高级独立设置面板, 释放旧选择器并刷新面板实际设置值.
    private void enterCustomPanel(OptionType type) {
        disposeCurrentSelector();
        objectMode = false;
        currentObjectGeos.clear();
        if (type != OptionType.LAYOUT) {
            disposeLayoutPanel();
        }
        if (type != OptionType.DEFAULTS) {
            disposeDefaultsPanel();
        }
        if (type != OptionType.GLOBAL) {
            disposeAdvancedPanel();
        }
        selectedOptionType = type;
        Node node;
        switch (type) {
            case LAYOUT -> {
                if (layoutPanel == null) {
                    layoutPanel = new GfvLayoutSettingsPanel(gfvApp, gui);
                    layoutNode = layoutPanel.getNode();
                }
                layoutPanel.refreshFromModel();
                node = layoutNode;
            }
            case DEFAULTS -> {
                if (defaultsPanel == null) {
                    defaultsPanel = new GfvDefaultsSettingsPanel(gfvApp, gui);
                    defaultsNode = defaultsPanel.getNode();
                }
                defaultsPanel.refreshFromModel();
                node = defaultsNode;
            }
            case GLOBAL -> {
                if (advancedPanel == null) {
                    advancedPanel = new GfvAdvancedSettingsPanel(gfvApp);
                    advancedNode = advancedPanel.getNode();
                }
                advancedPanel.refreshFromModel();
                node = advancedNode;
            }
            default -> {
                return;
            }
        }
        setContent(node);
        updateModeButtons();
        updateDockTitle();
    }

    // 释放布局/预设/高级设置面板并清空节点引用.
    private void disposeCustomPanels() {
        disposeLayoutPanel();
        disposeDefaultsPanel();
        disposeAdvancedPanel();
    }

    private void disposeLayoutPanel() {
        if (layoutPanel != null) {
            layoutPanel.dispose();
            layoutPanel = null;
        }
        layoutNode = null;
    }

    private void disposeDefaultsPanel() {
        if (defaultsPanel != null) {
            defaultsPanel.dispose();
            defaultsPanel = null;
        }
        defaultsNode = null;
    }

    private void disposeAdvancedPanel() {
        if (advancedPanel != null) {
            advancedPanel.dispose();
            advancedPanel = null;
        }
        advancedNode = null;
    }

    // 布局, 预设与高级设置模式与公共视图语义一致, 选区变化时停留在当前面板.
    @Override
    protected boolean stayInCurrentPanel() {
        return isCustomPanelMode() || super.stayInCurrentPanel();
    }

    // 设置模式已存在选择器时仅切换页签, 不重建面板.
    private void selectSettingsTabOnCurrentSelector(OptionType target, Integer subType) {
        if (currentSelector == null) {
            rebuildSettingsSelector(target, subType, false);
            return;
        }
        int index = resolveSettingsTabIndex(currentSelector, target, subType);
        if (index < 0) {
            rebuildSettingsSelector(target, subType, false);
            return;
        }
        if (currentSelector.getSelectedTabIndex() != index) {
            currentSelector.setSelectedTabIndex(index);
        } else {
            handleSettingsTabChanged();
        }
    }

    private void rebuildSettingsSelector(OptionType target, Integer subType,
            boolean preferRemembered) {
        detachCurrentSelector();
        PropertyView.TabbedPageSelector selector = PropertyViewFactory.propertyViewOfAppSettings(
                gfvApp, gfvApp.appScope.propertiesRegistry, false);
        int index = -1;
        if (preferRemembered) {
            index = findRememberedSettingsTabIndex(selector);
        }
        if (index < 0) {
            index = resolveSettingsTabIndex(selector, target, subType);
        }
        if (index >= 0) {
            selector.setSelectedTabIndex(index);
        }
        installSettingsSelector(selector);
    }

    // 安装设置选择器并渲染当前选中的设置页.
    private void installSettingsSelector(PropertyView.TabbedPageSelector selector) {
        currentSelector = selector;
        lastSelector = selector;
        currentTabPane = null;
        selector.setConfigurationUpdateDelegate(() -> {
            if (currentSelector == selector) {
                handleSettingsTabChanged();
            }
        });
        handleSettingsTabChanged();
    }

    // 设置选择器页签变化后同步标题, 状态与页内容.
    private void handleSettingsTabChanged() {
        if (currentSelector == null) {
            return;
        }
        syncSettingsStateFromPane();
        renderSettingsPageContent();
        updateModeButtons();
        updateDockTitle();
    }

    // 渲染当前设置选择器中选中的设置页.
    private void renderSettingsPageContent() {
        if (currentSelector == null) {
            return;
        }
        GfvPropertyPanel renderer = new GfvPropertyPanel(gfvApp, getHostStage());
        Node page = renderer.renderSettingsPage(currentSelector,
                currentSelector.getSelectedTabIndex());
        setContent(page);
    }

    private int resolveSettingsTabIndex(PropertyView.TabbedPageSelector selector,
            OptionType target, Integer subType) {
        if (selector == null) {
            return -1;
        }
        if (target != null) {
            int index = findSettingsTabIndex(selector, target);
            if (index >= 0) {
                return index;
            }
        }
        if (subType != null && subType.intValue() >= 0
                && subType.intValue() < selector.getTabTitles().size()) {
            return subType.intValue();
        }
        return -1;
    }

    private int findRememberedSettingsTabIndex(PropertyView.TabbedPageSelector selector) {
        List<String> titles = selector.getTabTitles();
        if (rememberedSettingsTabTitle != null) {
            int index = titles.indexOf(rememberedSettingsTabTitle);
            if (index >= 0) {
                return index;
            }
        }
        if (rememberedSettingsOption != null) {
            return findSettingsTabIndex(selector, rememberedSettingsOption);
        }
        return -1;
    }

    private int findSettingsTabIndex(PropertyView.TabbedPageSelector selector, OptionType type) {
        if (selector == null || type == null) {
            return -1;
        }
        List<String> titles = selector.getTabTitles();
        String localized = loc.getMenu(type.getName());
        int index = titles.indexOf(localized);
        if (index >= 0) {
            return index;
        }
        return titles.indexOf(type.getName());
    }

    private OptionType optionTypeForTabTitle(String title) {
        if (title == null || title.isEmpty()) {
            return null;
        }
        for (OptionType type : OptionType.values()) {
            if (type == OptionType.OBJECTS || type == OptionType.GLOBAL
                    || isCustomPanelType(type)) {
                continue;
            }
            if (title.equals(loc.getMenu(type.getName())) || title.equals(type.getName())) {
                return type;
            }
        }
        return null;
    }

    private boolean showObjectsInternal(List<GeoElement> geos, OptionType initialType,
            boolean explicit) {
        if (geos == null || geos.isEmpty()) {
            return false;
        }
        if (explicit) {
            cancelPendingUpdate();
            setSuppressionFromCurrentSelection();
        } else {
            clearSuppression();
        }
        List<GeoElement> elements = copyNonNull(geos);
        if (elements.isEmpty()) {
            return false;
        }
        disposeCustomPanels();
        if (objectMode && currentSelector != null && sameGeoList(elements, currentObjectGeos)) {
            selectObjectInitialTab(initialType);
            openDockInternal();
            return true;
        }
        PropertyView.TabbedPageSelector previous = objectMode ? currentSelector : null;
        PropertyView.TabbedPageSelector selector = PropertyViewFactory.propertyViewOfObjectSettings(
                gfvApp, elements, new ObjectSettingsSession.Context());
        if (selector == null) {
            return false;
        }
        if (currentSelector != null) {
            detachCurrentSelector();
        }
        if (previous != null && previous != selector) {
            try {
                PropertyViewFactory.restorePresentation(previous, selector);
            } catch (RuntimeException e) {
                Log.debug(e);
            }
        }
        if (initialType != null && initialType != OptionType.OBJECTS) {
            int index = findSettingsTabIndex(selector, initialType);
            if (index >= 0) {
                selector.setSelectedTabIndex(index);
            }
        }
        objectMode = true;
        currentObjectGeos.clear();
        currentObjectGeos.addAll(elements);
        selectedOptionType = OptionType.OBJECTS;
        installSelector(selector, true);
        updateDockTitle();
        openDockInternal();
        return true;
    }

    private void selectObjectInitialTab(OptionType initialType) {
        if (initialType == null || initialType == OptionType.OBJECTS || currentSelector == null) {
            return;
        }
        int index = findSettingsTabIndex(currentSelector, initialType);
        if (index >= 0 && currentSelector.getSelectedTabIndex() != index) {
            currentSelector.setSelectedTabIndex(index);
        }
    }

    private void installSelector(PropertyView.TabbedPageSelector selector, boolean objectSelector) {
        GfvPropertyPanel panel = new GfvPropertyPanel(gfvApp, getHostStage());
        TabPane pane = panel.renderSettings(selector);
        currentSelector = selector;
        lastSelector = selector;
        currentTabPane = pane;
        if (objectSelector) {
            selectedOptionType = OptionType.OBJECTS;
        }
        setContent(pane);
        ChangeListener<Tab> listener = (obs, oldTab, newTab) -> {
            updateDockTitle();
        };
        currentTabListener = listener;
        if (pane != null) {
            pane.getSelectionModel().selectedItemProperty().addListener(listener);
        }
        updateModeButtons();
    }

    private void syncSettingsStateFromPane() {
        if (currentSelector == null) {
            return;
        }
        List<String> titles = currentSelector.getTabTitles();
        int index = currentSelector.getSelectedTabIndex();
        if (index < 0 || index >= titles.size()) {
            return;
        }
        String title = titles.get(index);
        rememberedSettingsTabTitle = title;
        OptionType mapped = optionTypeForTabTitle(title);
        if (mapped != null) {
            rememberedSettingsOption = mapped;
            selectedOptionType = mapped;
        } else if (!objectMode) {
            selectedOptionType = rememberedSettingsOption;
        }
    }

    private void detachCurrentSelector() {
        if (currentTabPane != null && currentTabListener != null) {
            currentTabPane.getSelectionModel().selectedItemProperty().removeListener(currentTabListener);
        }
        currentTabListener = null;
        if (currentSelector != null) {
            currentSelector.detach();
        }
        currentSelector = null;
        currentTabPane = null;
    }

    private void disposeCurrentSelector() {
        detachCurrentSelector();
    }

    // 检查当前模式是否具备可显示的属性内容.
    private boolean isPrepared() {
        if (contentRoot == null || currentContentNode == null) {
            return false;
        }
        if (advancedPanel != null) {
            return advancedNode != null;
        }
        if (layoutPanel != null) {
            return layoutNode != null;
        }
        if (defaultsPanel != null) {
            return defaultsNode != null;
        }
        if (objectMode) {
            return currentSelector != null && currentTabPane != null;
        }
        return currentSelector != null;
    }

    // 设置内容根节点中央内容.
    private void setContent(Node node) {
        currentContentNode = node;
        ensureContentRoot();
        if (contentRoot != null) {
            contentRoot.setCenter(node);
        }
    }

    private void openDockInternal() {
        if (!isPrepared()) {
            return;
        }
        if (!isAttached()) {
            attachView();
        }
        ensureContentRoot();
        if (advancedPanel != null) {
            advancedPanel.refreshFromModel();
        } else if (layoutPanel != null) {
            layoutPanel.refreshFromModel();
        } else if (defaultsPanel != null) {
            defaultsPanel.refreshFromModel();
        }
        if (currentContentNode != null) {
            contentRoot.setCenter(currentContentNode);
        }
        updateModeButtons();
        updateFloatToggleButton();
        if (floatingShowing) {
            showFloatingStage();
            updateDockTitle();
            return;
        }
        GfvLayout layout = gui.getGfvLayout();
        if (layout == null) {
            return;
        }
        dockShowing = true;
        layout.showSettingsView(composeTitle(), contentRoot, this::closeDock);
        updateDockTitle();
    }

    // ------------------------------------------------------------------
    // 顶部模式图标条
    // ------------------------------------------------------------------

    // 创建统一内容根节点, 顶部为模式图标条与浮动/停靠切换按钮.
    private void ensureContentRoot() {
        if (contentRoot != null) {
            return;
        }
        BorderPane root = new BorderPane();
        root.getStyleClass().add("gfv-prop-root");
        HBox toolbar = new HBox(2);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.getStyleClass().add("gfv-prop-toolbar");
        modeToggleGroup = new ToggleGroup();
        addModeButton(toolbar, OptionType.OBJECTS);
        toolbar.getChildren().add(createModeSeparator());
        addModeButton(toolbar, OptionType.EUCLIDIAN);
        addModeButton(toolbar, OptionType.EUCLIDIAN2);
        addModeButton(toolbar, OptionType.CAS);
        addModeButton(toolbar, OptionType.SPREADSHEET);
        viewGroupSeparator = createModeSeparator();
        toolbar.getChildren().add(viewGroupSeparator);
        addModeButton(toolbar, OptionType.LAYOUT);
        addModeButton(toolbar, OptionType.DEFAULTS);
        addModeButton(toolbar, OptionType.ALGEBRA);
        addModeButton(toolbar, OptionType.GLOBAL);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        floatToggleButton = new Button();
        floatToggleButton.getStyleClass().add("gfv-prop-float-toggle");
        floatToggleButton.setFocusTraversable(false);
        floatToggleButton.setOnAction(event -> toggleFloating());
        toolbar.getChildren().addAll(spacer, floatToggleButton);
        root.setTop(toolbar);
        contentRoot = root;
        updateFloatToggleButton();
        updateModeButtons();
    }

    private void addModeButton(HBox toolbar, OptionType type) {
        ToggleButton button = new ToggleButton();
        button.setToggleGroup(modeToggleGroup);
        button.setFocusTraversable(false);
        button.getStyleClass().add("gfv-prop-mode-button");
        Image image = modeIcon(type);
        if (image != null) {
            ImageView view = new ImageView(image);
            view.setFitWidth(20);
            view.setFitHeight(20);
            view.setPreserveRatio(true);
            view.setSmooth(true);
            button.setGraphic(view);
        } else {
            button.setText(type.getName().substring(0, 1));
        }
        Tooltip tooltip = GfvTooltips.create(modeTooltipText(type));
        button.setTooltip(tooltip);
        button.setAccessibleText(modeTooltipText(type));
        button.setOnAction(event -> onModeButton(type, button));
        modeButtons.put(type, button);
        toolbar.getChildren().add(button);
    }

    private static Region createModeSeparator() {
        Region separator = new Region();
        separator.getStyleClass().add("gfv-prop-mode-separator");
        separator.setMinWidth(1);
        separator.setPrefWidth(1);
        separator.setMaxWidth(1);
        separator.setMinHeight(16);
        separator.setPrefHeight(18);
        separator.setMaxHeight(18);
        HBox.setMargin(separator, new Insets(0, 4, 0, 4));
        return separator;
    }

    // 模式图标资源对照 GeoGebra PropertiesViewD.getTypeIcon.
    private static Image modeIcon(OptionType type) {
        String path = switch (type) {
            case OBJECTS -> "icons/png/options-objects24.png";
            case EUCLIDIAN -> "icons_64px/menu_view_graphics.png";
            case EUCLIDIAN2 -> "icons_64px/menu_view_graphics2.png";
            case CAS -> "icons_64px/menu_view_cas.png";
            case SPREADSHEET -> "icons_64px/menu_view_spreadsheet.png";
            case LAYOUT -> "icons/png/web/general/options-layout24.png";
            case DEFAULTS -> "icons/png/properties_defaults_3.png";
            case ALGEBRA -> "icons_64px/menu_view_algebra.png";
            case GLOBAL -> "icons/png/web/general/options-advanced24.png";
            default -> null;
        };
        return path == null ? null : GfvIcon.load(path, 20);
    }

    private String modeTooltipText(OptionType type) {
        if (type == OptionType.OBJECTS) {
            return composeObjectTitle();
        }
        return loc.getMenu("Settings") + " - " + loc.getMenu(type.getName());
    }

    private void onModeButton(OptionType type, ToggleButton button) {
        if (!button.isSelected()) {
            updateModeButtons();
            return;
        }
        if (type == OptionType.OBJECTS) {
            // 基础类入口按当前选区或首个对象显示属性, 无可显示对象时保持当前面板.
            setOptionPanel(OptionType.OBJECTS);
        } else {
            showSettingsInternal(type, null, true);
        }
        updateModeButtons();
    }

    // 刷新模式图标条可见性, 选中态与对象按钮可用性.
    private void updateModeButtons() {
        if (modeButtons.isEmpty()) {
            return;
        }
        boolean ev1Visible = gui != null && gui.showView(GfvApp.VIEW_EUCLIDIAN);
        boolean ev2Visible = gui != null && gui.showView(GfvApp.VIEW_EUCLIDIAN2);
        boolean casVisible = gui != null && gui.showView(GfvApp.VIEW_CAS);
        boolean spreadsheetVisible = gui != null && gui.showView(GfvApp.VIEW_SPREADSHEET);
        setModeButtonVisible(OptionType.EUCLIDIAN, ev1Visible);
        setModeButtonVisible(OptionType.EUCLIDIAN2, ev2Visible);
        setModeButtonVisible(OptionType.CAS, casVisible);
        setModeButtonVisible(OptionType.SPREADSHEET, spreadsheetVisible);
        if (viewGroupSeparator != null) {
            boolean show = casVisible || spreadsheetVisible;
            viewGroupSeparator.setVisible(show);
            viewGroupSeparator.setManaged(show);
        }
        OptionType selected = selectedOptionType;
        boolean kernelEmpty = gfvApp.getKernel() == null || gfvApp.getKernel().isEmpty();
        for (Map.Entry<OptionType, ToggleButton> entry : modeButtons.entrySet()) {
            ToggleButton button = entry.getValue();
            button.setSelected(entry.getKey() == selected);
            if (entry.getKey() == OptionType.OBJECTS) {
                button.setDisable(kernelEmpty);
                String text = composeObjectTitle();
                button.setAccessibleText(text);
                Tooltip tooltip = button.getTooltip();
                if (tooltip != null) {
                    tooltip.setText(text);
                }
            }
        }
    }

    private void setModeButtonVisible(OptionType type, boolean visible) {
        ToggleButton button = modeButtons.get(type);
        if (button == null) {
            return;
        }
        button.setVisible(visible);
        button.setManaged(visible);
    }

    // ------------------------------------------------------------------
    // 停靠 / 浮动切换
    // ------------------------------------------------------------------

    // 刷新浮动切换按钮的图标与提示文本.
    private void updateFloatToggleButton() {
        if (floatToggleButton == null) {
            return;
        }
        boolean floating = floatingShowing;
        String iconPath = floating
                ? "icons/png/view_unwindow.png" : "icons/png/view_window.png";
        Image image = GfvIcon.load(iconPath, 14);
        if (image != null) {
            ImageView view = new ImageView(image);
            view.setFitWidth(14);
            view.setFitHeight(14);
            view.setPreserveRatio(true);
            view.setSmooth(true);
            floatToggleButton.setGraphic(view);
            floatToggleButton.setText(null);
        } else {
            floatToggleButton.setGraphic(null);
            floatToggleButton.setText(floating ? "▣" : "◱");
        }
        String key = floating ? "ViewCloseExtraWindow" : "ViewOpenExtraWindow";
        floatToggleButton.setTooltip(GfvTooltips.create(loc.getMenu(key)));
        floatToggleButton.setAccessibleText(loc.getMenu(key));
    }

    private void setFloatingInternal(boolean floating) {
        if (floating == floatingShowing) {
            return;
        }
        if (floating) {
            floatFromDocked();
        } else {
            dockFromFloating();
        }
    }

    // 从停靠页签切换到独立浮动窗口, 保留选择器与内核附加状态.
    private void floatFromDocked() {
        if (floatingShowing || !dockShowing || contentRoot == null) {
            return;
        }
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_PROPERTIES);
        }
        detachDockContent();
        dockShowing = false;
        floatingShowing = true;
        updateFloatToggleButton();
        openDockInternal();
    }

    // 从浮动窗口切回停靠页签.
    private void dockFromFloating() {
        if (!floatingShowing) {
            return;
        }
        hideFloatingStage();
        floatingShowing = false;
        updateFloatToggleButton();
        openDockInternal();
    }

    // 创建或显示浮动属性 Stage, 内容根节点保持为当前属性内容.
    private void showFloatingStage() {
        if (contentRoot == null) {
            return;
        }
        if (floatingStage == null) {
            detachDockContent();
            Stage stage = new Stage();
            Stage owner = gui == null ? null : gui.getStage();
            if (owner != null) {
                stage.initOwner(owner);
            }
            stage.initModality(Modality.NONE);
            stage.setResizable(true);
            stage.setWidth(FLOATING_STAGE_WIDTH);
            stage.setHeight(FLOATING_STAGE_HEIGHT);
            GfvInfo.applyIcon(stage);
            Scene scene = new Scene(contentRoot, FLOATING_STAGE_WIDTH, FLOATING_STAGE_HEIGHT);
            URL css = GfvPropertiesView.class.getResource("/gfv/gfv.css");
            if (css != null) {
                scene.getStylesheets().add(css.toExternalForm());
            }
            stage.setScene(scene);
            stage.setOnCloseRequest(event -> {
                if (suppressFloatingClose) {
                    return;
                }
                event.consume();
                closeDock();
            });
            floatingStage = stage;
        }
        floatingStage.setTitle(composeTitle());
        if (!floatingStage.isShowing()) {
            floatingStage.show();
        }
    }

    // 释放浮动窗口中内容根节点并关闭窗口.
    private void hideFloatingStage() {
        Stage stage = floatingStage;
        floatingStage = null;
        if (stage == null) {
            return;
        }
        suppressFloatingClose = true;
        try {
            stage.hide();
            Scene scene = stage.getScene();
            if (scene != null && scene.getRoot() == contentRoot) {
                scene.setRoot(new StackPane());
            }
            stage.setScene(null);
            stage.close();
        } finally {
            suppressFloatingClose = false;
        }
    }

    // 从停靠页签或皮肤父容器中移除内容根节点.
    private void detachDockContent() {
        if (contentRoot == null) {
            return;
        }
        Parent parent = contentRoot.getParent();
        if (parent instanceof Pane pane && pane.getChildren().contains(contentRoot)) {
            pane.getChildren().remove(contentRoot);
        }
    }

    // 关闭后刷新关联视图, 与旧停靠清理路径保持一致.
    private void notifyDockClosed() {
        if (gfvApp.getKernel() != null) {
            gfvApp.getKernel().notifyRepaint();
        }
        if (gui != null) {
            gui.updateMenubar();
            gui.updateStyleBar();
            if (gui.getAlgebraView() != null) {
                gui.getAlgebraView().refreshRows();
            }
        }
    }

    private String composeObjectTitle() {
        if (currentObjectGeos.isEmpty()) {
            return loc.getMenu("Properties");
        }
        String description = currentObjectGeos.size() > 1
                ? loc.getMenu("Selection")
                : currentObjectGeos.get(0).getNameDescriptionHTML(false, false);
        return loc.getPlain("PropertiesOfA", description);
    }

    private String composeTitle() {
        if (objectMode) {
            return composeObjectTitle();
        }
        if (isCustomPanelMode()) {
            return loc.getMenu("Settings") + " - " + loc.getMenu(selectedOptionType.getName());
        }
        PropertyView.TabbedPageSelector selector =
                currentSelector != null ? currentSelector : lastSelector;
        if (selector == null) {
            return loc.getMenu("Settings");
        }
        String tabTitle = null;
        List<String> titles = selector.getTabTitles();
        int index = selector.getSelectedTabIndex();
        if (index >= 0 && index < titles.size()) {
            tabTitle = titles.get(index);
        }
        if (tabTitle == null || tabTitle.isEmpty()) {
            return selector.getTitle();
        }
        return selector.getTitle() + " - " + tabTitle;
    }

    private void updateDockTitle() {
        String title = composeTitle();
        if (dockShowing) {
            GfvLayout layout = gui.getGfvLayout();
            if (layout != null) {
                layout.setExtraViewTitle(GfvApp.VIEW_PROPERTIES, title);
            }
        }
        if (floatingShowing && floatingStage != null) {
            floatingStage.setTitle(title);
        }
    }

    // ------------------------------------------------------------------
    // 选区更新与合并调度
    // ------------------------------------------------------------------

    @Override
    public void updateSelection() {
        scheduleSelectionUpdate(null);
    }

    @Override
    public void updateSelection(ArrayList<GeoElement> geos) {
        ArrayList<GeoElement> copy = geos == null ? null : copyNonNull(geos);
        if (!Platform.isFxApplicationThread()) {
            scheduleSelectionUpdate(copy);
            return;
        }
        if (!isShowingAnywhere() || isReloading()) {
            return;
        }
        ArrayList<GeoElement> source = copy != null ? copy : snapshotSelectedGeos();
        if (source != null) {
            applySelectionInternal(source);
        }
    }

    @Override
    public void mouseReleasedForPropertiesView(boolean creatorMode) {
        if (!Platform.isFxApplicationThread()) {
            scheduleSelectionUpdate(null);
            return;
        }
        if (!isShowingAnywhere() || isReloading()) {
            return;
        }
        ArrayList<GeoElement> selected = snapshotSelectedGeos();
        if (selected != null) {
            applySelectionInternal(selected);
        }
    }

    @Override
    public void mousePressedForPropertiesView() {
        // 停靠面板无需记录新建对象, 选区变化由 App 统一通知.
    }

    @Override
    public void updatePropertiesView() {
        if (!Platform.isFxApplicationThread()) {
            scheduleSelectionUpdate(null);
            return;
        }
        if (!isShowingAnywhere() || isReloading()) {
            return;
        }
        ArrayList<GeoElement> selected = snapshotSelectedGeos();
        if (selected == null) {
            return;
        }
        applySelectionInternal(selected);
    }

    @Override
    public void updateStyleBar() {
        updatePropertiesView();
    }

    private void scheduleSelectionUpdate(ArrayList<GeoElement> override) {
        if (!isShowingAnywhere()) {
            return;
        }
        long epoch;
        synchronized (updateLock) {
            pendingSelection = override;
            if (updateScheduled) {
                return;
            }
            updateScheduled = true;
            epoch = updateEpoch;
        }
        try {
            Platform.runLater(() -> runScheduledUpdate(epoch));
        } catch (IllegalStateException e) {
            synchronized (updateLock) {
                updateScheduled = false;
            }
            Log.debug(e);
        }
    }

    private void runScheduledUpdate(long epoch) {
        ArrayList<GeoElement> override;
        synchronized (updateLock) {
            if (epoch != updateEpoch) {
                return;
            }
            updateScheduled = false;
            override = pendingSelection;
            pendingSelection = null;
        }
        if (!isShowingAnywhere() || isReloading()) {
            return;
        }
        ArrayList<GeoElement> selected = override != null ? override : snapshotSelectedGeos();
        if (selected == null) {
            return;
        }
        applySelectionInternal(selected);
    }

    private void cancelPendingUpdate() {
        synchronized (updateLock) {
            updateEpoch++;
            updateScheduled = false;
            pendingSelection = null;
        }
    }

    private void applySelectionInternal(List<GeoElement> source) {
        if (stayInCurrentPanel()) {
            return;
        }
        ArrayList<GeoElement> showable = filterShowable(source);
        if (suppressAutoSwitch) {
            if (sameGeoList(showable, suppressedSelection)) {
                return;
            }
            clearSuppression();
        }
        if (!showable.isEmpty()) {
            if (!objectMode || !sameGeoList(showable, currentObjectGeos)) {
                showObjectsInternal(showable, OptionType.OBJECTS, false);
            }
            return;
        }
        if (objectMode) {
            showSettingsInternal(rememberedSettingsOption, null, false);
        }
    }

    private void setSuppressionFromCurrentSelection() {
        suppressAutoSwitch = true;
        suppressedSelection.clear();
        suppressedSelection.addAll(filterShowable(snapshotSelectedGeos()));
    }

    private void clearSuppression() {
        suppressAutoSwitch = false;
        suppressedSelection.clear();
    }

    private ArrayList<GeoElement> snapshotSelectedGeos() {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                if (gfvApp.getSelectionManager() == null) {
                    return new ArrayList<>();
                }
                ArrayList<GeoElement> selected = gfvApp.getSelectionManager().getSelectedGeos();
                return selected == null ? new ArrayList<>() : new ArrayList<>(selected);
            } catch (ConcurrentModificationException e) {
                Log.debug(e);
            }
        }
        return null;
    }

    private ArrayList<GeoElement> filterShowable(List<GeoElement> source) {
        if (source == null || source.isEmpty()) {
            return new ArrayList<>();
        }
        ArrayList<GeoElement> cleaned = new ArrayList<>();
        for (GeoElement geo : new ArrayList<>(source)) {
            if (geo != null) {
                cleaned.add(geo);
            }
        }
        if (cleaned.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            ArrayList<GeoElement> filtered = removeAllConstants(cleaned);
            return filtered == null ? new ArrayList<>() : filtered;
        } catch (RuntimeException e) {
            Log.debug(e);
            return new ArrayList<>();
        }
    }

    private static ArrayList<GeoElement> copyNonNull(List<GeoElement> source) {
        ArrayList<GeoElement> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (GeoElement geo : source) {
            if (geo != null) {
                result.add(geo);
            }
        }
        return result;
    }

    private static boolean sameGeoList(List<GeoElement> left, List<GeoElement> right) {
        if (left == right) {
            return true;
        }
        if (left == null || right == null || left.size() != right.size()) {
            return false;
        }
        for (int i = 0; i < left.size(); i++) {
            if (left.get(i) != right.get(i)) {
                return false;
            }
        }
        return true;
    }

    private boolean isReloading() {
        Construction construction = kernel == null ? null : kernel.getConstruction();
        if (construction == null) {
            return false;
        }
        if (construction.isFileLoading() || construction.isRemovingGeoToReplaceIt()) {
            return true;
        }
        try {
            return construction.getUndoManager() != null
                    && construction.getUndoManager().isReloading();
        } catch (RuntimeException e) {
            Log.debug(e);
            return false;
        }
    }

    private void runOnFx(Runnable action) {
        try {
            Platform.runLater(action);
        } catch (IllegalStateException e) {
            Log.debug(e);
        }
    }

    // ------------------------------------------------------------------
    // PropertiesView 抽象方法
    // ------------------------------------------------------------------

    @Override
    protected void setOptionPanel(OptionType type, ArrayList<GeoElement> geos) {
        if (type == null) {
            return;
        }
        if (type == OptionType.OBJECTS) {
            updateObjectPanelSelection(geos);
            setObjectsToolTip();
            setOptionPanelWithoutCheck(type);
            return;
        }
        super.setOptionPanel(type, geos);
    }

    @Override
    public void setOptionPanel(OptionType type, int subType) {
        if (type == null) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            runOnFx(() -> setOptionPanel(type, subType));
            return;
        }
        if (type == OptionType.OBJECTS) {
            pendingObjectSelection = null;
            clearSuppression();
            ArrayList<GeoElement> geos = filterShowable(snapshotSelectedGeos());
            if (geos.isEmpty()) {
                showSettingsInternal(rememberedSettingsOption, null, true);
                return;
            }
            showObjectsInternal(geos, OptionType.OBJECTS, true);
            if (subType > 0 && currentSelector != null
                    && subType < currentSelector.getTabTitles().size()) {
                currentSelector.setSelectedTabIndex(subType);
            }
            return;
        }
        showSettingsInternal(type, subType, true);
    }

    @Override
    protected void setOptionPanelWithoutCheck(OptionType type) {
        if (type == null) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            runOnFx(() -> setOptionPanelWithoutCheck(type));
            return;
        }
        if (type == OptionType.OBJECTS) {
            ArrayList<GeoElement> geos = pendingObjectSelection == null
                    ? new ArrayList<>() : new ArrayList<>(pendingObjectSelection);
            pendingObjectSelection = null;
            if (geos.isEmpty()) {
                geos = filterShowable(snapshotSelectedGeos());
            }
            if (geos.isEmpty()) {
                showSettingsInternal(rememberedSettingsOption, null, true);
                return;
            }
            showObjectsInternal(geos, OptionType.OBJECTS, true);
            return;
        }
        showSettingsInternal(type, null, true);
    }

    @Override
    protected void setObjectsToolTip() {
        updateModeButtons();
    }

    @Override
    protected void updateObjectPanelSelection(ArrayList<GeoElement> geos) {
        pendingObjectSelection = geos == null ? null : new ArrayList<>(geos);
    }

    @Override
    protected void setSelectedTab(OptionType type) {
        if (type == null) {
            return;
        }
        if (objectMode || currentSelector == null || isCustomPanelMode()) {
            if (type != OptionType.OBJECTS && type != OptionType.GLOBAL
                    && !isCustomPanelType(type)) {
                rememberedSettingsOption = type;
            }
            return;
        }
        int index = findSettingsTabIndex(currentSelector, type);
        if (index >= 0) {
            currentSelector.setSelectedTabIndex(index);
        }
    }

    // ------------------------------------------------------------------
    // View 接口
    // ------------------------------------------------------------------

    @Override
    public void add(GeoElement geo) {
        scheduleModeButtonRefresh();
    }

    @Override
    public void remove(GeoElement geo) {
        scheduleModeButtonRefresh();
    }

    // 对象增删后刷新模式图标条的对象按钮可用性.
    private void scheduleModeButtonRefresh() {
        if (modeButtons.isEmpty()) {
            return;
        }
        if (Platform.isFxApplicationThread()) {
            updateModeButtons();
        } else {
            runOnFx(this::updateModeButtons);
        }
    }

    @Override
    public void rename(GeoElement geo) {
        // 标题基于对象描述动态计算, 无需在此刷新.
    }

    @Override
    public void update(GeoElement geo) {
        // 属性控件通过配置委托自行刷新.
    }

    @Override
    public void updateVisualStyle(GeoElement geo, GProperty prop) {
        // 属性控件通过配置委托自行刷新.
    }

    @Override
    public void updateAuxiliaryObject(GeoElement geo) {
        // 辅助对象变化后按需合并刷新选区.
        if (isShowingAnywhere() && !isReloading()) {
            scheduleSelectionUpdate(null);
        }
    }

    @Override
    public void repaintView() {
        // 属性面板不参与绘图区重绘.
    }

    @Override
    public boolean suggestRepaint() {
        return false;
    }

    @Override
    public void reset() {
        // 构造重置时保留停靠视图, 后续选区更新负责刷新.
    }

    @Override
    public void clearView() {
        if (isReloading()) {
            cancelPendingUpdate();
            return;
        }
        scheduleSelectionUpdate(null);
    }

    @Override
    public void setMode(int mode, ModeSetter m) {
        // 属性视图不关心工具模式.
    }

    @Override
    public int getViewID() {
        return GfvApp.VIEW_PROPERTIES;
    }

    @Override
    public boolean hasFocus() {
        return false;
    }
}
