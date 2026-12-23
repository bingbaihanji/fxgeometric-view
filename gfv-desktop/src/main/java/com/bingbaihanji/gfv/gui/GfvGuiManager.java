package com.bingbaihanji.gfv.gui;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.EuclidianViewInterfaceCommon;
import com.bingbaihanji.geo.common.euclidian.event.AbstractEvent;
import com.bingbaihanji.geo.common.geogebra3D.euclidianForPlane.EuclidianViewForPlaneCompanion;
import com.bingbaihanji.geo.common.gui.GuiManager;
import com.bingbaihanji.geo.common.gui.Layout;
import com.bingbaihanji.geo.common.gui.toolbar.ToolBar;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolNavigation;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvApp3DCompanion;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.GfvKeyboardSettings;
import com.bingbaihanji.gfv.euclidian.EuclidianControllerFx;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.euclidian.GfvEuclidianViewForPlaneFx;
import com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView;
import com.bingbaihanji.gfv.gui.algebra.GfvAlgebraView;
import com.bingbaihanji.gfv.gui.contextmenu.GfvContextMenuChooseGeo;
import com.bingbaihanji.gfv.gui.contextmenu.GfvContextMenuGeoElement;
import com.bingbaihanji.gfv.gui.contextmenu.GfvContextMenuGraphicsWindow;
import com.bingbaihanji.gfv.gui.dialog.GfvDialogManager;
import com.bingbaihanji.gfv.gui.inputbar.GfvAlgebraInput;
import com.bingbaihanji.gfv.gui.inputbar.GfvInputHelpPanel;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesView;
import com.bingbaihanji.gfv.gui.stylebar.GfvEuclidianStyleBar;
import com.bingbaihanji.gfv.gui.view.GfvCasView;
import com.bingbaihanji.gfv.gui.view.GfvConstructionProtocolNavigation;
import com.bingbaihanji.gfv.gui.view.GfvConstructionProtocolView;
import com.bingbaihanji.gfv.gui.view.GfvDataAnalysisView;
import com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorView;
import com.bingbaihanji.gfv.gui.view.GfvSpreadsheetView;
import com.bingbaihanji.gfv.gui.view.GfvVirtualKeyboard;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * GFV GUI 管理中心(对照 GeoGebra desktop 的 GuiManagerD 移植).
 * <p>
 * 负责组织核心面板(菜单栏, 工具栏, 代数区, 输入栏, 样式栏, 虚拟键盘)与右键菜单,
 * 并实现 {@link GuiManager} 的平台钩子以接入 GeoGebra 公共内核.
 * 文件流程, 视图协调, 导出动作, 对话框动作, 图片动作与界面刷新分别委派给对应协作类.
 */
public class GfvGuiManager extends GuiManager {

    private final GfvApp app;
    private GfvFrame frame;
    private GfvLayout layout;
    private GfvMenuBar menuBar;
    private GfvToolbar toolbar;
    private GfvAlgebraView algebraView;
    private GfvAlgebraInput algebraInput;
    private GfvInputHelpPanel inputHelpPanel;
    private GfvEuclidianStyleBar styleBar;
    private EuclidianViewFx euclidianView2;
    private GfvEuclidianStyleBar styleBar2;
    private GfvDialogManager dialogManager;
    private GfvPropertiesView propertiesView;
    private GfvVirtualKeyboard virtualKeyboard;
    private String toolbarDefinition;
    private ContextMenu openContextMenu;
    private final GfvFileWorkflow fileWorkflow;
    private final GfvViewCoordinator viewCoordinator;
    private final GfvExportActions exportActions;
    private final GfvDialogActions dialogActions;
    private final GfvImageActions imageActions;
    private final GfvUiRefreshCoordinator uiRefresh;

    public GfvGuiManager(GfvApp app) {
        super(app);
        this.app = app;
        this.toolbarDefinition = ToolBar.getAllTools(app);
        this.dialogManager = new GfvDialogManager(app, this);
        this.viewCoordinator = new GfvViewCoordinator(app, this);
        this.fileWorkflow = new GfvFileWorkflow(app, this, viewCoordinator);
        this.exportActions = new GfvExportActions(app, this, fileWorkflow);
        this.dialogActions = new GfvDialogActions(app, this);
        this.imageActions = new GfvImageActions(app, this, fileWorkflow);
        this.uiRefresh = new GfvUiRefreshCoordinator(app, this, viewCoordinator);
    }

    public GfvApp getGfvApp() {
        return app;
    }

    public void setFrame(GfvFrame frame) {
        this.frame = frame;
    }

    public GfvFrame getFrame() {
        return frame;
    }

    public Stage getStage() {
        return frame == null ? null : frame.getStage();
    }

    public GfvDialogManager getGfvDialogManager() {
        return dialogManager;
    }

    public GfvAlgebraView getAlgebraView() {
        return algebraView;
    }

    public GfvAlgebraInput getAlgebraInput() {
        return algebraInput;
    }

    public GfvEuclidianStyleBar getStyleBar() {
        return styleBar;
    }

    /**
     * 获取第二绘图区样式栏, EV2 尚未创建时返回 null.
     *
     * @return 第二样式栏
     */
    public GfvEuclidianStyleBar getStyleBar2() {
        return styleBar2;
    }

    public GfvMenuBar getGfvMenuBar() {
        return menuBar;
    }

    public GfvToolbar getGfvToolbar() {
        return toolbar;
    }

    public GfvInputHelpPanel getInputHelpPanel() {
        return inputHelpPanel;
    }

    @Override
    public void initialize() {
        layout = new GfvLayout(app, this);
        menuBar = new GfvMenuBar(app, this);
        toolbar = new GfvToolbar(app, this);
        algebraView = new GfvAlgebraView(app, this);
        algebraInput = new GfvAlgebraInput(app, this);
        inputHelpPanel = new GfvInputHelpPanel(app, this);
        styleBar = new GfvEuclidianStyleBar(app, this, (EuclidianViewFx) app.getEuclidianView1());
        virtualKeyboard = new GfvVirtualKeyboard(app, this);

        layout.setMenuBarNode(menuBar);
        layout.setToolbarNode(toolbar);
        layout.setAlgebraNode(algebraView);
        layout.setViewNode(((EuclidianViewFx) app.getEuclidianView1()).getContainer());
        layout.setStyleBarNode(styleBar);
        layout.setInputBarNode(algebraInput);
        layout.setInputHelpPanel(inputHelpPanel);
        layout.setVirtualKeyboardNode(virtualKeyboard);
        applyKeyboardSettings();
        layout.updateVisibility();
        ensurePropertiesView();
    }

    /**
     * 确保统一属性停靠视图已创建并注册到应用.
     *
     * @return 属性停靠视图
     */
    public GfvPropertiesView ensurePropertiesView() {
        if (propertiesView == null) {
            propertiesView = new GfvPropertiesView(app, this);
            app.setPropertiesView(propertiesView);
        }
        return propertiesView;
    }

    // 供对话框动作在句柄关闭后兜底隐藏未被句柄登记的直接打开停靠.
    void closePropertiesViewIfShowing() {
        if (propertiesView != null && propertiesView.isShowingAnywhere()) {
            propertiesView.closeDock();
        }
    }

    public GfvLayout getGfvLayout() {
        return layout;
    }

    // ---- 布局 / 视图开关 ----

    @Override
    public Layout getLayout() {
        return layout;
    }

    @Override
    public void setLayout(Layout layout) {
        if (layout instanceof GfvLayout) {
            this.layout = (GfvLayout) layout;
        }
    }

    @Override
    public boolean hasAlgebraView() {
        return viewCoordinator.hasAlgebraView();
    }

    @Override
    public boolean hasAlgebraViewShowing() {
        return viewCoordinator.hasAlgebraViewShowing();
    }

    @Override
    public void attachAlgebraView() {
        viewCoordinator.attachAlgebraView();
    }

    @Override
    public void detachAlgebraView() {
        viewCoordinator.detachAlgebraView();
    }

    @Override
    public boolean showView(int viewID) {
        if (isPlaneViewIdRange(viewID)) {
            GfvPlaneViewDockPanel panel = getPlaneViewPanel(viewID);
            if (panel == null || !panel.isVisible()) {
                return false;
            }
            return layout == null || layout.isExtraViewShowing(viewID);
        }
        return viewCoordinator.showView(viewID);
    }

    @Override
    public void setShowView(boolean visible, int viewId) {
        setShowView(visible, viewId, true);
    }

    @Override
    public void setShowView(boolean visible, int viewId, boolean isPermanent) {
        if (isPlaneViewIdRange(viewId)) {
            setPlaneViewVisible(visible, viewId, isPermanent);
            return;
        }
        viewCoordinator.setShowView(visible, viewId, isPermanent);
    }

    private static boolean isPlaneViewIdRange(int viewId) {
        return viewId >= App.VIEW_EUCLIDIAN_FOR_PLANE_START
                && viewId <= App.VIEW_EUCLIDIAN_FOR_PLANE_END;
    }

    private GfvApp3DCompanion get3DCompanion() {
        if (app.getCompanion() instanceof GfvApp3DCompanion companion) {
            return companion;
        }
        return null;
    }

    /**
     * @param viewId 视图编号
     * @return 平面视图实例, 不存在时返回 null
     */
    public EuclidianView getPlaneView(int viewId) {
        GfvApp3DCompanion companion3D = get3DCompanion();
        if (companion3D == null) {
            return null;
        }
        EuclidianViewForPlaneCompanion companion = companion3D.getPlaneView(viewId);
        return companion == null ? null : companion.getView();
    }

    /**
     * @param viewId 视图编号
     * @return 平面视图停靠面板, 不存在时返回 null
     */
    public GfvPlaneViewDockPanel getPlaneViewPanel(int viewId) {
        GfvApp3DCompanion companion3D = get3DCompanion();
        return companion3D == null ? null : companion3D.getPanel(viewId);
    }

    /**
     * 显示平面视图页签.
     *
     * @param viewId 视图编号
     * @return 显示成功返回 true
     */
    public boolean showPlaneView(int viewId) {
        return setPlaneViewVisible(true, viewId, true);
    }

    /**
     * 隐藏平面视图页签, 保留视图实例.
     *
     * @param viewId 视图编号
     */
    public void hidePlaneView(int viewId) {
        setPlaneViewVisible(false, viewId, true);
    }

    private boolean setPlaneViewVisible(boolean visible, int viewId, boolean isPermanent) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> setPlaneViewVisible(visible, viewId, isPermanent));
            return false;
        }
        GfvPlaneViewDockPanel panel = getPlaneViewPanel(viewId);
        if (visible) {
            if (panel == null || layout == null) {
                return false;
            }
            GfvEuclidianViewForPlaneFx view = panel.getView();
            panel.setVisible(true);
            if (!panel.isVisible()) {
                // 面板已永久关闭时不再创建页签
                return false;
            }
            layout.showClosableExtraView(
                    viewId,
                    panel.getTitle(),
                    panel.getContentNode(),
                    () -> hidePlaneView(viewId));
            if (view != null) {
                view.updateSize();
                view.updateAllDrawables(true);
                view.repaint();
            }
            updateMenubar();
            return true;
        }
        if (panel != null) {
            panel.setVisible(false);
        }
        if (layout != null) {
            layout.hideExtraView(viewId);
        }
        if (app.isActiveView(viewId)) {
            app.setActiveView(App.VIEW_EUCLIDIAN);
        }
        updateMenubar();
        return false;
    }

    /**
     * 平面视图对应的创建对象被移除后清理页签与活动视图.
     *
     * @param viewId 视图编号
     */
    public void onPlaneViewPanelClosed(int viewId) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> onPlaneViewPanelClosed(viewId));
            return;
        }
        GfvPlaneViewDockPanel panel = getPlaneViewPanel(viewId);
        if (panel != null) {
            panel.setVisible(false);
        }
        if (layout != null) {
            layout.hideExtraView(viewId);
        }
        if (app.isActiveView(viewId)) {
            app.setActiveView(App.VIEW_EUCLIDIAN);
        }
        updateMenubar();
    }

    public GfvSpreadsheetView getSpreadsheetView() {
        return viewCoordinator.getSpreadsheetView();
    }

    public GfvCasView getGfvCasView() {
        return viewCoordinator.getCasView();
    }

    public GfvConstructionProtocolView getGfvConstructionProtocolView() {
        return viewCoordinator.getConstructionProtocolView();
    }

    public GfvProbabilityCalculatorView getGfvProbabilityView() {
        return viewCoordinator.getProbabilityCalculatorView();
    }

    public GfvDataAnalysisView getGfvDataAnalysisView() {
        return viewCoordinator.getDataAnalysisView();
    }

    public GfvEuclidian3DView getGfvEuclidian3DView() {
        return viewCoordinator.getEuclidian3DView();
    }

    public GfvVirtualKeyboard getVirtualKeyboard() {
        return virtualKeyboard;
    }

    public void setVirtualKeyboardVisible(boolean visible) {
        if (layout != null) {
            layout.setVirtualKeyboardVisible(visible);
        }
        if (visible && virtualKeyboard != null) {
            virtualKeyboard.setLabels();
        }
        updateMenubar();
    }

    public boolean isVirtualKeyboardVisible() {
        return layout != null && layout.isVirtualKeyboardVisible();
    }

    /**
     * 将虚拟键盘设置中的宽度, 高度与透明度应用到键盘视图.
     */
    public void applyKeyboardSettings() {
        if (virtualKeyboard == null || app == null) {
            return;
        }
        GfvKeyboardSettings settings = app.getGfvKeyboardSettings();
        if (settings == null) {
            return;
        }
        virtualKeyboard.applyKeyboardSettings(settings);
        if (layout != null) {
            layout.updateVisibility();
        }
    }

    public boolean isAlgebraViewVisible() {
        return viewCoordinator.isAlgebraViewVisible();
    }

    public void setAlgebraViewVisible(boolean visible) {
        viewCoordinator.setAlgebraViewVisible(visible);
    }

    public boolean isStyleBarVisible() {
        return viewCoordinator.isStyleBarVisible();
    }

    public void setStyleBarVisible(boolean visible) {
        viewCoordinator.setStyleBarVisible(visible);
    }

    public void setInputBarVisible(boolean visible) {
        viewCoordinator.setInputBarVisible(visible);
    }

    public void setInputHelpVisible(boolean visible) {
        viewCoordinator.setInputHelpVisible(visible);
    }

    public boolean isInputHelpVisible() {
        return viewCoordinator.isInputHelpVisible();
    }

    public void updateApplicationLayout() {
        viewCoordinator.updateApplicationLayout();
    }

    @Override
    public EuclidianView getActiveEuclidianView() {
        return app.getActiveEuclidianView();
    }

    @Override
    public int getActiveToolbarId() {
        EuclidianView activeView = app.getActiveEuclidianView();
        return activeView == null ? GfvApp.VIEW_EUCLIDIAN : activeView.getViewID();
    }

    /**
     * 同步布局焦点视图编号, 由活动视图切换时调用.
     *
     * @param viewId 视图编号
     */
    public void onActiveViewChanged(int viewId) {
        if (layout != null) {
            layout.setFocusedViewId(viewId);
        }
    }

    // ---- 工具栏 / 样式栏 / 菜单 ----

    @Override
    public String getToolbarDefinition() {
        return toolbarDefinition;
    }

    @Override
    public void setToolBarDefinition(String toolBarDefinition) {
        this.toolbarDefinition = toolBarDefinition;
        if (toolbar != null) {
            toolbar.buildGui();
        }
    }

    @Override
    protected int setToolbarMode(int mode, ModeSetter m) {
        int actual = mode == EuclidianConstants.MODE_SELECTION_LISTENER
                ? EuclidianConstants.MODE_MOVE
                : mode;
        if (toolbar != null) {
            toolbar.setMode(actual);
        }
        return actual;
    }

    @Override
    public void updateToolbar() {
        if (toolbar != null) {
            toolbar.buildGui();
        }
        if (layout != null) {
            layout.updateVisibility();
        }
    }

    public void updateToolbarDefinition() {
        if (app.getTmpPerspective() != null) {
            String def = app.getTmpPerspective().getToolbarDefinition();
            if (def != null && !def.isEmpty()) {
                setToolBarDefinition(def);
                updateToolbar();
            }
        }
    }

    public void updateStyleBar() {
        if (styleBar != null) {
            styleBar.updateStyleBar();
        }
        if (styleBar2 != null) {
            styleBar2.updateStyleBar();
        }
    }

    @Override
    public void updateMenubar() {
        if (menuBar != null) {
            menuBar.updateMenubar();
        }
    }

    @Override
    public void updateMenubarSelection() {
        if (menuBar != null) {
            menuBar.updateSelection();
        }
    }

    @Override
    public void updateActions() {
        if (menuBar != null) {
            menuBar.updateActions();
        }
    }

    @Override
    public void startEditing(GeoElement geo) {
        if (algebraView != null) {
            algebraView.startEditItem(geo);
        }
    }

    @Override
    public void openMenuInAVFor(GeoElement geo) {
        if (algebraView != null) {
            algebraView.showContextMenuFor(geo);
        }
    }

    // ---- 右键菜单 ----

    @Override
    public void showPopupMenu(
            ArrayList<GeoElement> selectedGeos, EuclidianViewInterfaceCommon view, GPoint mouseLoc) {
        if (selectedGeos == null || selectedGeos.isEmpty() || !app.letShowPopupMenu()) {
            return;
        }
        if (app.getKernel().isAxis(selectedGeos.get(0))) {
            showDrawingPadPopup(view, mouseLoc);
            return;
        }
        app.getActiveEuclidianView().resetMode();
        GfvContextMenuGeoElement menu = new GfvContextMenuGeoElement(app, this, selectedGeos);
        openContextMenu = menu.getPopup();
        menu.showAt(view, mouseLoc);
    }

    @Override
    public void showPopupChooseGeo(
            ArrayList<GeoElement> selectedGeos,
            ArrayList<GeoElement> geos,
            EuclidianViewInterfaceCommon view,
            GPoint p) {
        if (geos == null || !app.letShowPopupMenu()) {
            return;
        }
        if (!geos.isEmpty() && app.getKernel().isAxis(geos.get(0))) {
            showDrawingPadPopup(view, p);
            return;
        }
        app.getActiveEuclidianView().resetMode();
        GfvContextMenuChooseGeo menu = new GfvContextMenuChooseGeo(app, this, selectedGeos, geos, view, p);
        openContextMenu = menu.getPopup();
        menu.showAt(view, p);
    }

    @Override
    public void showDrawingPadPopup(EuclidianViewInterfaceCommon view, GPoint mouseLoc) {
        app.getActiveEuclidianView().resetMode();
        GfvContextMenuGraphicsWindow menu = new GfvContextMenuGraphicsWindow(app, this);
        openContextMenu = menu.getPopup();
        menu.showAt(view, mouseLoc);
    }

    @Override
    public void showDrawingPadPopup3D(EuclidianViewInterfaceCommon view, GPoint mouseLoc) {
        GfvEuclidian3DView view3D = viewCoordinator.getEuclidian3DView();
        if (view3D != null) {
            double x = mouseLoc == null ? 0 : mouseLoc.x;
            double y = mouseLoc == null ? 0 : mouseLoc.y;
            view3D.showDrawingPadPopup(x, y);
        }
    }

    @Override
    public boolean noMenusOpen() {
        return openContextMenu == null || !openContextMenu.isShowing();
    }

    public void closePopups() {
        if (openContextMenu != null) {
            openContextMenu.hide();
        }
    }

    /** 关闭所有工具/属性对话框 (供 DialogManager.closeAll 调用). */
    public void closeAllDialogs() {
        closePopups();
        dialogActions.closeAllPropertyDialogs();
    }

    // ---- 输入栏 ----

    @Override
    public void updateAlgebraInput() {
        if (algebraInput != null) {
            algebraInput.setShowHelpToggle(app.showInputHelpToggle());
        }
    }

    public void clearInputbar() {
        if (algebraInput != null) {
            algebraInput.clear();
        }
    }

    @Override
    public void setInputText(String string) {
        if (algebraInput != null) {
            algebraInput.setText(string);
            algebraInput.requestFocus();
        }
    }

    @Override
    public void replaceInputSelection(String string) {
        if (algebraInput != null) {
            algebraInput.replaceSelection(string);
        }
    }

    @Override
    public void setScrollToShow(boolean scrollToShow) {
        // 单个 2D 视图无需滚动
    }

    public void openInputHelpPanel() {
        setInputHelpVisible(!isInputHelpVisible());
    }

    public void setInputHelpPanelVisible(boolean visible) {
        setInputHelpVisible(visible);
    }

    // ---- 辅助对象 / XML ----

    @Override
    public void setShowAuxiliaryObjects(boolean flag) {
        app.getSettings().getAlgebra().setShowAuxiliaryObjects(flag);
        if (algebraView != null) {
            algebraView.reloadItems();
        }
    }

    @Override
    public void getAlgebraViewXML(XMLStringBuilder sb, boolean asPreference) {
        app.getSettings().getAlgebra().getXML(sb, app.showAuxiliaryObjects());
    }

    // ---- 文件流程 (委派 GfvFileWorkflow) ----

    public List<File> getRecentFiles() {
        return fileWorkflow.getRecentFiles();
    }

    public void setRecentFilesFromPreferences(List<File> files) {
        fileWorkflow.setRecentFilesFromPreferences(files);
    }

    public int getPreferredWindowWidth() {
        return fileWorkflow.getPreferredWindowWidth();
    }

    public int getPreferredWindowHeight() {
        return fileWorkflow.getPreferredWindowHeight();
    }

    public void setPreferredWindowSize(int width, int height) {
        fileWorkflow.setPreferredWindowSize(width, height);
    }

    public boolean loadFile(File file, boolean isMacroFile) {
        return fileWorkflow.loadFile(file, isMacroFile);
    }

    public void openFile() {
        fileWorkflow.openFile();
    }

    public GfvFrame openNewWindow() {
        return fileWorkflow.openNewWindow();
    }

    public void openFileDialog() {
        fileWorkflow.openFileDialog();
    }

    public void openRecent(File file) {
        fileWorkflow.openRecent(file);
    }

    public void newFile() {
        fileWorkflow.newFile();
    }

    @Override
    public boolean save() {
        return fileWorkflow.save();
    }

    public boolean saveAs() {
        return fileWorkflow.saveAs();
    }

    public boolean saveTo(File file) {
        return fileWorkflow.saveTo(file);
    }

    public boolean saveCurrentFile() {
        return fileWorkflow.saveCurrentFile();
    }

    public void exitApplication() {
        fileWorkflow.exitApplication();
    }

    /**
     * 确认保存后关闭当前窗口, 不触发应用退出.
     *
     * @return 窗口已关闭返回 true, 用户取消保存返回 false
     */
    public boolean closeCurrentWindow() {
        return fileWorkflow.closeCurrentWindow();
    }

    /**
     * 关闭全部已打开窗口, 任一窗口取消保存时停止后续关闭.
     */
    public void exitAllApplication() {
        fileWorkflow.exitAllApplication();
    }

    @Override
    public void updateGUIafterLoadFile(boolean success, boolean isMacroFile) {
        fileWorkflow.updateGUIafterLoadFile(success, isMacroFile);
        if (styleBar2 != null) {
            styleBar2.setLabels();
            styleBar2.updateStyleBar();
        }
        if (euclidianView2 != null) {
            euclidianView2.updateFonts();
            euclidianView2.repaint();
        }
    }

    // ---- 对话框 / 属性设置 (委派 GfvDialogActions) ----

    public void showPropertiesPlaceholder() {
        dialogActions.showPropertiesPlaceholder();
    }

    public void showPropertiesForSelection() {
        dialogActions.showPropertiesForSelection();
    }

    public GfvPropertiesDialog showPropertiesForGeos(List<GeoElement> geos, OptionType type) {
        return dialogActions.showPropertiesForGeos(geos, type);
    }

    public GfvPropertiesDialog showSettingsDialog(OptionType type) {
        return dialogActions.showSettingsDialog(type);
    }

    // 关闭统一属性停靠并释放属性监听.
    void closeSettings() {
        dialogActions.closeSettings();
    }

    public int getOpenPropertyDialogCount() {
        return dialogActions.getOpenPropertyDialogCount();
    }

    public GfvPropertiesDialog getLastPropertyDialog() {
        return dialogActions.getLastPropertyDialog();
    }

    public void closeAllPropertyDialogs() {
        dialogActions.closeAllPropertyDialogs();
    }

    public Stage showAbout() {
        return dialogActions.showAbout();
    }

    public Stage showPrintPreview() {
        return dialogActions.showPrintPreview();
    }

    public void showInfo(String title, String message) {
        dialogActions.showInfo(title, message);
    }

    public void showError(String message) {
        dialogActions.showError(message);
    }

    public void confirmRestoreDefaultSettings() {
        dialogActions.confirmRestoreDefaultSettings();
    }

    public void showLayoutDialog() {
        dialogActions.showLayoutDialog();
    }

    public void showToolCreationDialog() {
        dialogActions.showToolCreationDialog();
    }

    public void showToolManagerDialog() {
        dialogActions.showToolManagerDialog();
    }

    public void showToolbarConfigDialog() {
        dialogActions.showToolbarConfigDialog();
    }

    // ---- 导出 / 图片 / 界面刷新 (委派协作类) ----

    @Override
    public void showGraphicExport() {
        exportActions.showGraphicExport();
    }

    public void show3DStlExport() {
        exportActions.show3DStlExport();
    }

    public void show3DColladaExport() {
        exportActions.show3DColladaExport();
    }

    @Override
    public void showPSTricksExport() {
        exportActions.showPSTricksExport();
    }

    public void showPGFExport() {
        exportActions.showPGFExport();
    }

    /** 公共接口保留网页导出入口, 桌面端不再提供该功能. */
    @Override
    public void showWebpageExport() {
        // 不打开导出窗口.
    }

    /** 把当前 2D 绘图区快照复制到系统剪贴板. */
    public void copyGraphicsViewToClipboard() {
        exportActions.copyGraphicsViewToClipboard();
    }

    @Override
    public void loadImage(GeoPoint loc, Object object, boolean fromClipboard, EuclidianView view) {
        imageActions.loadImage(loc, object, fromClipboard, view);
    }

    /**
     * 把已加载的 JavaFX 图像插入当前构造并创建 GeoImage (供文件/剪贴板/测试调用).
     *
     * @param image 图像
     * @param fileName 原始文件名
     * @return 是否创建成功
     */
    public boolean insertImage(Image image, String fileName) {
        return imageActions.insertImage(image, fileName);
    }

    @Override
    public void updateFonts() {
        uiRefresh.updateFonts();
        if (styleBar2 != null) {
            styleBar2.setLabels();
        }
        if (euclidianView2 != null) {
            euclidianView2.updateFonts();
            euclidianView2.repaint();
        }
        refreshPlaneViews(false);
    }

    /**
     * 语言切换后刷新所有界面文案.
     */
    public void onLanguageChanged() {
        uiRefresh.onLanguageChanged();
        if (styleBar2 != null) {
            styleBar2.setLabels();
        }
        refreshPlaneViews(true);
    }

    private void refreshPlaneViews(boolean updateTitles) {
        GfvApp3DCompanion companion3D = get3DCompanion();
        if (companion3D == null) {
            return;
        }
        for (Integer viewId : companion3D.getPlaneViewIds()) {
            GfvPlaneViewDockPanel panel = companion3D.getPanel(viewId);
            if (panel == null) {
                continue;
            }
            if (updateTitles) {
                if (layout != null && layout.isExtraViewShowing(viewId)) {
                    layout.setExtraViewTitle(viewId, panel.getTitle());
                }
            } else {
                GfvEuclidianViewForPlaneFx view = panel.getView();
                if (view != null) {
                    view.updateFonts();
                    view.repaint();
                }
            }
        }
    }

    /**
     * 恢复默认设置后刷新界面.
     */
    public void onSettingsRestored() {
        uiRefresh.onSettingsRestored();
        if (styleBar2 != null) {
            styleBar2.setLabels();
            styleBar2.updateStyleBar();
        }
        if (euclidianView2 != null) {
            euclidianView2.updateFonts();
            euclidianView2.updateBackground();
            euclidianView2.repaint();
        }
    }

    /**
     * 显示设置保存/恢复结果.
     */
    public void notifySettingsSaved(boolean ok) {
        uiRefresh.notifySettingsSaved(ok);
    }

    // ---- 视图接口实现 (委派 GfvViewCoordinator) ----

    @Override
    public boolean hasSpreadsheetView() {
        return viewCoordinator.hasSpreadsheetView();
    }

    @Override
    public com.bingbaihanji.geo.common.kernel.View getCasView() {
        return viewCoordinator.getCasView();
    }

    @Override
    public boolean hasCasView() {
        return viewCoordinator.hasCasView();
    }

    @Override
    public com.bingbaihanji.geo.common.kernel.View getProbabilityCalculator() {
        return viewCoordinator.getProbabilityCalculatorView();
    }

    @Override
    public boolean hasProbabilityCalculator() {
        return viewCoordinator.hasProbabilityCalculator();
    }

    @Override
    public void getProbabilityCalculatorXML(XMLStringBuilder sb) {
        viewCoordinator.getProbabilityCalculatorXML(sb);
    }

    @Override
    public void updateSpreadsheetColumnWidths() {
        viewCoordinator.updateSpreadsheetColumnWidths();
    }

    @Override
    public boolean isSpreadsheetFocused() {
        return viewCoordinator.isSpreadsheetFocused();
    }

    @Override
    public void scrollSpreadsheetToCell(GeoElement geo, String labelNew) {
        viewCoordinator.scrollSpreadsheetToCell(geo, labelNew);
    }

    @Override
    public boolean isUsingConstructionProtocol() {
        return viewCoordinator.isUsingConstructionProtocol();
    }

    @Override
    public void updateConstructionProtocol() {
        viewCoordinator.updateConstructionProtocol();
    }

    @Override
    public void getExtraViewsXML(XMLStringBuilder sb) {
        viewCoordinator.getExtraViewsXML(sb);
    }

    @Override
    public void applyAlgebraViewSettings() {
        viewCoordinator.applyAlgebraViewSettings();
    }

    @Override
    public com.bingbaihanji.geo.common.kernel.View getDataAnalysisView() {
        return viewCoordinator.getDataAnalysisView();
    }

    @Override
    public boolean hasDataAnalysisView() {
        return viewCoordinator.hasDataAnalysisView();
    }

    @Override
    public void attachDataAnalysisView() {
        viewCoordinator.attachDataAnalysisView();
    }

    @Override
    public void detachDataAnalysisView() {
        viewCoordinator.detachDataAnalysisView();
    }

    /** 显示 3D 绘图区 (懒创建, 复用 ZONEM OpenGL 视口). */
    public void attachEuclidian3DView() {
        viewCoordinator.attachEuclidian3DView();
    }

    /** 隐藏 3D 绘图区. */
    public void detachEuclidian3DView() {
        viewCoordinator.detachEuclidian3DView();
    }

    @Override
    public void attachCasView() {
        viewCoordinator.attachCasView();
    }

    @Override
    public void detachCasView() {
        viewCoordinator.detachCasView();
    }

    @Override
    public void attachConstructionProtocolView() {
        viewCoordinator.attachConstructionProtocolView();
    }

    @Override
    public void detachConstructionProtocolView() {
        viewCoordinator.detachConstructionProtocolView();
    }

    @Override
    public void attachProbabilityCalculatorView() {
        viewCoordinator.attachProbabilityCalculatorView();
    }

    @Override
    public void detachProbabilityCalculatorView() {
        viewCoordinator.detachProbabilityCalculatorView();
    }

    @Override
    public com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView getConstructionProtocolView() {
        return viewCoordinator.getConstructionProtocolView();
    }

    @Override
    public void attachSpreadsheetView() {
        viewCoordinator.attachSpreadsheetView();
    }

    @Override
    public void detachSpreadsheetView() {
        viewCoordinator.detachSpreadsheetView();
    }

    // ---- 平台钩子与占位实现 ----

    /** 将公共导航开关与主绘图区的底部控件同步. */
    @Override
    public void setShowConstructionProtocolNavigation(boolean show, int id) {
        if (id == GfvApp.VIEW_EUCLIDIAN && show) {
            viewCoordinator.ensureConstructionNavigation();
        }
        super.setShowConstructionProtocolNavigation(show, id);
        if (id == GfvApp.VIEW_EUCLIDIAN && layout != null) {
            GfvConstructionProtocolNavigation navigation =
                    (GfvConstructionProtocolNavigation) getConstructionProtocolNavigation(id);
            layout.setConstructionNavigation(show ? navigation.getNode() : null);
        }
    }

    @Override
    protected ConstructionProtocolNavigation newConstructionProtocolNavigation(int viewID) {
        return new GfvConstructionProtocolNavigation(app, viewID);
    }

    @Override
    public void updateCheckBoxesForShowConstructionProtocolNavigation(int id) {
        // 导航条简化版无需额外复选框
    }

    @Override
    public boolean hasEuclidianView2(int idx) {
        return idx == 1 && euclidianView2 != null && layout != null
                && layout.isGraphicsView2Visible();
    }

    @Override
    public boolean hasEuclidianView2EitherShowingOrNot(int idx) {
        return idx == 1 && euclidianView2 != null;
    }

    /**
     * 懒创建并返回第二 2D 绘图区, 拥有独立控制器与样式栏.
     *
     * @param idx 第二视图索引, 仅支持 1
     * @return EV2, 索引不支持时返回 null
     */
    @Override
    public EuclidianView getEuclidianView2(int idx) {
        if (idx != 1) {
            return null;
        }
        if (euclidianView2 == null) {
            EuclidianSettings settings2 = app.getSettings().getEuclidian(2);
            GDimension preferred = settings2.getPreferredSize();
            if (preferred == null || preferred.getWidth() <= 0 || preferred.getHeight() <= 0) {
                settings2.setPreferredSizeNoFire(AwtFactory.getPrototype().newDimension(800, 600));
            }
            boolean[] showAxes = {true, true};
            boolean showGrid = false;
            EuclidianControllerFx controller = new EuclidianControllerFx(app, app.getKernel());
            EuclidianViewFx view = new EuclidianViewFx(controller, showAxes, showGrid, 2, settings2);
            euclidianView2 = view;
            styleBar2 = new GfvEuclidianStyleBar(app, this, view);
            view.updateFonts();
        }
        return euclidianView2;
    }

    @Override
    public void setFocusedPanel(AbstractEvent event, boolean updatePropertiesView) {
        EuclidianView activeView = app.getActiveEuclidianView();
        int viewID = activeView == null ? GfvApp.VIEW_EUCLIDIAN : activeView.getViewID();
        setFocusedPanel(viewID, updatePropertiesView);
    }

    /**
     * 切换焦点面板并通知活动视图/属性停靠.
     *
     * @param viewID 视图编号
     * @param updatePropertiesView 是否刷新属性停靠
     */
    public void setFocusedPanel(int viewID, boolean updatePropertiesView) {
        if (viewID == GfvApp.VIEW_EUCLIDIAN || viewID == GfvApp.VIEW_EUCLIDIAN2
                || (isPlaneViewIdRange(viewID) && getPlaneViewPanel(viewID) != null)) {
            app.setActiveView(viewID);
        }
        if (layout != null) {
            layout.setFocusedViewId(viewID);
        }
        if (updatePropertiesView) {
            updatePropertiesView();
        }
    }

    @Override
    public void loadWebcam() {
        // 图像功能通过图片插入入口提供
    }

    public void setStatusMessage(String msg) {
        if (layout != null) {
            layout.setStatusMessage(msg);
        }
    }

    @Override
    public void updatePropertiesView() {
        ensurePropertiesView().updatePropertiesView();
    }

    @Override
    public boolean hasPropertiesView() {
        return propertiesView != null;
    }

    @Override
    public void attachPropertiesView() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::attachPropertiesView);
            return;
        }
        GfvPropertiesView view = ensurePropertiesView();
        view.attachView();
        if (!view.isDockShowing()) {
            showPropertiesForSelection();
        }
    }

    @Override
    public void detachPropertiesView() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::detachPropertiesView);
            return;
        }
        dialogActions.closeSettings();
        if (propertiesView != null) {
            propertiesView.detachView();
        }
    }

    public Node getRootNode() {
        return layout == null ? null : layout.getRoot();
    }

    @Override
    public EuclidianViewInterfaceCommon getPlotPanelEuclidianView() {
        return null;
    }

    @Override
    public boolean checkAutoCreateSliders(String s, com.bingbaihanji.geo.common.util.AsyncOperation<String[]> callback) {
        return dialogActions.checkAutoCreateSliders(s, callback);
    }

    @Override
    public void getToolImageURL(int mode, com.bingbaihanji.geo.common.kernel.geos.GeoImage gi,
            com.bingbaihanji.geo.common.util.AsyncOperation<String> callback) {
        if (callback != null) {
            callback.callback("");
        }
    }

    @Override
    public GfvPropertiesView getPropertiesView() {
        return ensurePropertiesView();
    }

    @Override
    public void mousePressedForPropertiesView() {
        if (propertiesView != null) {
            propertiesView.mousePressedForPropertiesView();
        }
    }

    @Override
    public void mouseReleasedForPropertiesView(boolean creatorMode) {
        if (propertiesView != null) {
            propertiesView.mouseReleasedForPropertiesView(creatorMode);
        }
    }

    @Override
    public void updateFrameSize() {
        if (frame != null && frame.getStage() != null) {
            frame.getStage().sizeToScene();
        }
    }

    @Override
    public void logout() {
        // 无登录
    }

    @Override
    public int getEuclidianViewCount() {
        return hasEuclidianView2EitherShowingOrNot(1) ? 2 : 1;
    }

    @Override
    public void addToToolbarDefinition(int mode) {
        toolbarDefinition = ToolBar.addMode(toolbarDefinition, mode);
        updateToolbar();
    }

    @Override
    public void updatePropertiesViewStylebar() {
        if (propertiesView != null) {
            propertiesView.updateStyleBar();
        }
    }
}
