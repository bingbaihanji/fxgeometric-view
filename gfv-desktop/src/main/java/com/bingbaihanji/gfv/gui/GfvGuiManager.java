package com.bingbaihanji.gfv.gui;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.EuclidianViewInterfaceCommon;
import com.bingbaihanji.geo.common.euclidian.event.AbstractEvent;
import com.bingbaihanji.geo.common.gui.GuiManager;
import com.bingbaihanji.geo.common.gui.Layout;
import com.bingbaihanji.geo.common.gui.toolbar.ToolBar;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolNavigation;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.io.layout.DockPanelData;
import com.bingbaihanji.geo.common.io.layout.Perspective;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoImage;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian3d.Gfv3DSceneSnapshot;
import com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.export.GfvExportService;
import com.bingbaihanji.gfv.export.GfvStlExporter;
import com.bingbaihanji.gfv.i18n.I18nUtil;
import com.bingbaihanji.gfv.gui.algebra.GfvAlgebraView;
import com.bingbaihanji.gfv.gui.contextmenu.GfvContextMenuChooseGeo;
import com.bingbaihanji.gfv.gui.contextmenu.GfvContextMenuGeoElement;
import com.bingbaihanji.gfv.gui.contextmenu.GfvContextMenuGraphicsWindow;
import com.bingbaihanji.gfv.gui.dialog.GfvAboutDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvDialogManager;
import com.bingbaihanji.gfv.gui.dialog.GfvPrintPreviewDialog;
import com.bingbaihanji.gfv.gui.inputbar.GfvAlgebraInput;
import com.bingbaihanji.gfv.gui.inputbar.GfvInputHelpPanel;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog;
import com.bingbaihanji.gfv.gui.stylebar.GfvEuclidianStyleBar;
import com.bingbaihanji.gfv.gui.view.GfvCasView;
import com.bingbaihanji.gfv.gui.view.GfvConstructionProtocolNavigation;
import com.bingbaihanji.gfv.gui.view.GfvConstructionProtocolView;
import com.bingbaihanji.gfv.gui.view.GfvDataAnalysisView;
import com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorView;
import com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorXml;
import com.bingbaihanji.gfv.gui.view.GfvSpreadsheetView;
import com.bingbaihanji.gfv.gui.view.GfvVirtualKeyboard;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * GFV GUI 管理中心（对照 GeoGebra desktop 的 GuiManagerD 移植）。
 * <p>
 * 负责组织菜单栏、工具栏、代数区、输入栏、样式栏、右键菜单、对话框与文件打开保存流程，
 * 并实现 {@link GuiManager} 的平台钩子以接入 GeoGebra 公共内核。
 */
public class GfvGuiManager extends GuiManager {

    private static final int MAX_RECENT_FILES = 8;

    private final GfvApp app;
    private GfvFrame frame;
    private GfvLayout layout;
    private GfvMenuBar menuBar;
    private GfvToolbar toolbar;
    private GfvAlgebraView algebraView;
    private GfvAlgebraInput algebraInput;
    private GfvInputHelpPanel inputHelpPanel;
    private GfvEuclidianStyleBar styleBar;
    private GfvDialogManager dialogManager;
    private GfvSpreadsheetView spreadsheetView;
    private GfvCasView casView;
    private GfvConstructionProtocolView constructionProtocolView;
    private GfvProbabilityCalculatorView probabilityView;
    private GfvDataAnalysisView dataAnalysisView;
    private GfvVirtualKeyboard virtualKeyboard;
    private GfvEuclidian3DView euclidian3DView;
    private String toolbarDefinition;
    private final LinkedList<File> recentFiles = new LinkedList<>();
    private final List<GfvPropertiesDialog> propertyDialogs = new ArrayList<>();
    private File lastDirectory;
    private javafx.scene.control.ContextMenu openContextMenu;
    private int preferredWindowWidth = 1000;
    private int preferredWindowHeight = 700;

    public GfvGuiManager(GfvApp app) {
        super(app);
        this.app = app;
        this.toolbarDefinition = ToolBar.getAllTools(app);
        this.dialogManager = new GfvDialogManager(app, this);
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
        layout.updateVisibility();
    }

    public GfvLayout getGfvLayout() {
        return layout;
    }

    // ------------------------------------------------------------------
    // Layout / 视图开关
    // ------------------------------------------------------------------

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
        return algebraView != null;
    }

    @Override
    public boolean hasAlgebraViewShowing() {
        return algebraView != null && layout != null && layout.isAlgebraViewVisible();
    }

    @Override
    public void attachAlgebraView() {
        if (algebraView != null) {
            algebraView.setShowingVisible(true);
        }
    }

    @Override
    public void detachAlgebraView() {
        if (algebraView != null) {
            algebraView.setShowingVisible(false);
        }
    }

    @Override
    public boolean showView(int viewID) {
        if (viewID == GfvApp.VIEW_ALGEBRA) {
            return layout != null && layout.isAlgebraViewVisible();
        }
        if (viewID == GfvApp.VIEW_EUCLIDIAN) {
            return layout != null && layout.isGraphicsViewVisible();
        }
        if (layout == null) {
            return false;
        }
        return switch (viewID) {
            case GfvApp.VIEW_SPREADSHEET -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_CAS -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_CONSTRUCTION_PROTOCOL -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_PROBABILITY_CALCULATOR -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_DATA_ANALYSIS -> layout.isExtraViewShowing(viewID);
            case GfvApp.VIEW_EUCLIDIAN3D -> layout.isExtraViewShowing(viewID);
            default -> false;
        };
    }

    @Override
    public void setShowView(boolean visible, int viewId) {
        setShowView(visible, viewId, true);
    }

    @Override
    public void setShowView(boolean visible, int viewId, boolean isPermanent) {
        if (layout == null) {
            return;
        }
        if (viewId == GfvApp.VIEW_ALGEBRA) {
            layout.setAlgebraViewVisible(visible);
            if (algebraView != null) {
                algebraView.setShowingVisible(visible);
            }
        } else if (viewId == GfvApp.VIEW_EUCLIDIAN) {
            layout.setGraphicsViewVisible(visible);
        } else if (viewId == GfvApp.VIEW_SPREADSHEET) {
            if (visible) {
                attachSpreadsheetView();
            } else {
                detachSpreadsheetView();
            }
        } else if (viewId == GfvApp.VIEW_CAS) {
            if (visible) {
                attachCasView();
            } else {
                detachCasView();
            }
        } else if (viewId == GfvApp.VIEW_CONSTRUCTION_PROTOCOL) {
            if (visible) {
                attachConstructionProtocolView();
            } else {
                detachConstructionProtocolView();
            }
        } else if (viewId == GfvApp.VIEW_PROBABILITY_CALCULATOR) {
            if (visible) {
                attachProbabilityCalculatorView();
            } else {
                detachProbabilityCalculatorView();
            }
        } else if (viewId == GfvApp.VIEW_DATA_ANALYSIS) {
            if (visible) {
                attachDataAnalysisView();
            } else {
                detachDataAnalysisView();
            }
        } else if (viewId == GfvApp.VIEW_EUCLIDIAN3D) {
            if (visible) {
                attachEuclidian3DView();
            } else {
                detachEuclidian3DView();
            }
        }
        updateMenubar();
    }

    public GfvSpreadsheetView getSpreadsheetView() {
        return spreadsheetView;
    }

    public GfvCasView getGfvCasView() {
        return casView;
    }

    public GfvConstructionProtocolView getGfvConstructionProtocolView() {
        return constructionProtocolView;
    }

    public GfvProbabilityCalculatorView getGfvProbabilityView() {
        return probabilityView;
    }

    public GfvDataAnalysisView getGfvDataAnalysisView() {
        return dataAnalysisView;
    }

    public GfvEuclidian3DView getGfvEuclidian3DView() {
        return euclidian3DView;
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

    public boolean isAlgebraViewVisible() {
        return layout != null && layout.isAlgebraViewVisible();
    }

    public void setAlgebraViewVisible(boolean visible) {
        setShowView(visible, GfvApp.VIEW_ALGEBRA);
        if (visible && algebraView != null) {
            algebraView.requestFocus();
        }
    }

    public boolean isStyleBarVisible() {
        return layout != null && layout.isStyleBarVisible();
    }

    public void setStyleBarVisible(boolean visible) {
        if (layout != null) {
            layout.setStyleBarVisible(visible);
        }
        updateMenubar();
    }

    public void setInputBarVisible(boolean visible) {
        app.setShowAlgebraInput(visible, true);
        updateMenubar();
    }

    public void setInputHelpVisible(boolean visible) {
        if (layout != null) {
            layout.setHelpPanelVisible(visible);
        }
    }

    public boolean isInputHelpVisible() {
        return layout != null && layout.isHelpPanelVisible();
    }

    public void updateApplicationLayout() {
        if (layout != null) {
            layout.updateVisibility();
        }
        updateMenubar();
    }

    @Override
    public EuclidianView getActiveEuclidianView() {
        return app.getEuclidianView1();
    }

    @Override
    public int getActiveToolbarId() {
        return GfvApp.VIEW_EUCLIDIAN;
    }

    // ------------------------------------------------------------------
    // 工具栏
    // ------------------------------------------------------------------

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
    }

    // ------------------------------------------------------------------
    // 菜单
    // ------------------------------------------------------------------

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

    // ------------------------------------------------------------------
    // 右键菜单
    // ------------------------------------------------------------------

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
        if (euclidian3DView != null) {
            double x = mouseLoc == null ? 0 : mouseLoc.x;
            double y = mouseLoc == null ? 0 : mouseLoc.y;
            euclidian3DView.showDrawingPadPopup(x, y);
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

    /**
     * 关闭所有工具/属性对话框（供 DialogManager.closeAll 调用）。
     */
    public void closeAllDialogs() {
        closePopups();
        closeAllPropertyDialogs();
    }

    // ------------------------------------------------------------------
    // 输入栏
    // ------------------------------------------------------------------

    @Override
    public void updateAlgebraInput() {
        // JavaFX 输入栏无需重建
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

    // ------------------------------------------------------------------
    // 辅助对象 / XML
    // ------------------------------------------------------------------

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

    // ------------------------------------------------------------------
    // 文件流程
    // ------------------------------------------------------------------

    public List<File> getRecentFiles() {
        return recentFiles;
    }

    public void setRecentFilesFromPreferences(List<File> files) {
        recentFiles.clear();
        if (files != null) {
            for (File file : files) {
                if (file != null && !recentFiles.contains(file)) {
                    recentFiles.add(file);
                }
                if (recentFiles.size() >= MAX_RECENT_FILES) {
                    break;
                }
            }
        }
        updateMenubar();
    }

    public int getPreferredWindowWidth() {
        return preferredWindowWidth;
    }

    public int getPreferredWindowHeight() {
        return preferredWindowHeight;
    }

    public void setPreferredWindowSize(int width, int height) {
        if (width >= 400) {
            preferredWindowWidth = width;
        }
        if (height >= 300) {
            preferredWindowHeight = height;
        }
    }

    private void addRecentFile(File file) {
        if (file == null) {
            return;
        }
        recentFiles.remove(file);
        recentFiles.addFirst(file);
        while (recentFiles.size() > MAX_RECENT_FILES) {
            recentFiles.removeLast();
        }
        updateMenubar();
    }

    public boolean loadFile(File file, boolean isMacroFile) {
        boolean success = app.loadFile(file);
        if (success) {
            lastDirectory = file.getParentFile();
            addRecentFile(file);
        }
        updateGUIafterLoadFile(success, isMacroFile);
        app.setDefaultCursor();
        return success;
    }

    public void openFile() {
        openFileDialog();
    }

    /**
     * 打开新的应用窗口.
     *
     * @return 新窗口, 失败返回 null
     */
    public GfvFrame openNewWindow() {
        if (frame == null) {
            return null;
        }
        try {
            return frame.openNewWindow();
        } catch (RuntimeException | LinkageError e) {
            Log.debug(e);
            showError(e.getMessage() == null ? e.toString() : e.getMessage());
            return null;
        }
    }

    public void openFileDialog() {
        if (!confirmSaveIfNeeded()) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle(app.getLocalization().getMenu("Open"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "GeoGebra " + app.getLocalization().getMenu("Files") + " (*.ggb, *.ggt)",
                "*.ggb", "*.ggt"));
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        Stage stage = getStage();
        File file = stage == null ? null : chooser.showOpenDialog(stage);
        if (file != null) {
            loadFile(file, false);
        }
    }

    public void openRecent(File file) {
        if (!confirmSaveIfNeeded()) {
            return;
        }
        if (file != null && file.exists()) {
            loadFile(file, false);
        } else if (file != null) {
            app.showError(I18nUtil.getString("error.fileNotFound", file.getAbsolutePath()));
        }
    }

    public void newFile() {
        if (!confirmSaveIfNeeded()) {
            return;
        }
        app.fileNew();
        app.resetCurrentFile();
        app.setTmpPerspective(null);
        detachEuclidian3DView();
        app.setSaved();
        updateGUIafterLoadFile(true, false);
    }

    @Override
    public boolean save() {
        File current = app.getCurrentFile();
        if (current == null) {
            return saveAs();
        }
        return saveTo(current);
    }

    public boolean saveAs() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(app.getLocalization().getMenu("SaveAs"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "GeoGebra " + app.getLocalization().getMenu("Files") + " (*.ggb)", "*.ggb"));
        File current = app.getCurrentFile();
        if (current != null) {
            chooser.setInitialFileName(current.getName());
            if (current.getParentFile() != null) {
                chooser.setInitialDirectory(current.getParentFile());
            }
        } else if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        Stage stage = getStage();
        File file = stage == null ? null : chooser.showSaveDialog(stage);
        if (file == null) {
            return false;
        }
        if (!file.getName().toLowerCase().endsWith(".ggb")) {
            file = new File(file.getParentFile(), file.getName() + ".ggb");
        }
        return saveTo(file);
    }

    public boolean saveTo(File file) {
        boolean ok = app.saveFile(file);
        if (ok) {
            lastDirectory = file.getParentFile();
            addRecentFile(file);
            updateMenubar();
            if (frame != null) {
                frame.updateTitle();
            }
            if (layout != null) {
                layout.setStatusMessage(I18nUtil.getString("status.savedWithPath", file.getAbsolutePath()));
            }
        } else {
            app.showError(I18nUtil.getString("error.saveFailed", file.getAbsolutePath()));
        }
        return ok;
    }

    public boolean saveCurrentFile() {
        if (app.isSaved()) {
            return true;
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(app.getLocalization().getMenu("CloseFile"));
        alert.setHeaderText(app.getLocalization().getMenu("DoYouWantToSaveYourChanges"));
        ButtonType save = new ButtonType(app.getLocalization().getMenu("Save"), ButtonBar.ButtonData.YES);
        ButtonType dontSave =
                new ButtonType(app.getLocalization().getMenu("DontSave"), ButtonBar.ButtonData.NO);
        ButtonType cancel = new ButtonType(app.getLocalization().getMenu("Cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(save, dontSave, cancel);
        Stage stage = getStage();
        if (stage != null) {
            alert.initOwner(stage);
        }
        ButtonType result = alert.showAndWait().orElse(cancel);
        if (result == save) {
            return save();
        }
        return result == dontSave;
    }

    private boolean confirmSaveIfNeeded() {
        return app.isSaved() || saveCurrentFile();
    }

    public void exitApplication() {
        if (!confirmSaveIfNeeded()) {
            return;
        }
        if (frame != null) {
            frame.markClosing();
        }
        Platform.exit();
    }

    @Override
    public void updateGUIafterLoadFile(boolean success, boolean isMacroFile) {
        if (success && !isMacroFile) {
            if (layout != null) {
                layout.setPerspectiveOrDefault(app.getTmpPerspective());
            }
            // 按文件保存的视角自动打开/关闭 3D 绘图区
            Perspective perspective = app.getTmpPerspective();
            boolean has3DPanel = false;
            boolean show3D = false;
            if (perspective != null && perspective.getDockPanelData() != null) {
                for (DockPanelData data : perspective.getDockPanelData()) {
                    if (data.getViewId() == GfvApp.VIEW_EUCLIDIAN3D) {
                        has3DPanel = true;
                        show3D = data.isVisible();
                    }
                }
            }
            if (has3DPanel) {
                setShowView(show3D, GfvApp.VIEW_EUCLIDIAN3D);
            } else if (containsVisible3DGeo()) {
                // 没有视角信息但构造包含可见 3D 对象时自动打开 3D 绘图区
                attachEuclidian3DView();
            }
            if (euclidian3DView != null) {
                euclidian3DView.applyViewSettingsFromStore();
                euclidian3DView.rebuildNow();
            }
            if (algebraView != null) {
                algebraView.reloadItems();
            }
            if (toolbar != null) {
                toolbar.buildGui();
            }
            app.updateCommandDictionary();
            if (algebraInput != null) {
                algebraInput.getField().reloadCommands();
            }
            app.refreshViews();
            if (probabilityView != null) {
                probabilityView.syncFromSettings();
            }
        }
        updateMenubar();
        if (frame != null) {
            frame.updateTitle();
        }
        if (layout != null) {
            layout.updateVisibility();
            if (success) {
                layout.setStatusMessage(I18nUtil.getString("status.ready"));
            }
        }
        app.getScriptManager().ggbOnInit();
    }

    // ------------------------------------------------------------------
    // 对话框/帮助占位
    // ------------------------------------------------------------------

    /**
     * 打开属性对话框（兼容旧入口名）：有选中对象时显示对象属性，否则显示绘图区设置。
     */
    public void showPropertiesPlaceholder() {
        showPropertiesForSelection();
    }

    /**
     * 为当前选中对象打开属性对话框；无选中时打开绘图区设置。
     */
    public void showPropertiesForSelection() {
        List<GeoElement> selected = app.getSelectionManager().getSelectedGeos();
        if (selected != null && !selected.isEmpty()) {
            showPropertiesForGeos(selected, OptionType.OBJECTS);
        } else {
            showSettingsDialog(OptionType.EUCLIDIAN);
        }
    }

    /**
     * 为指定对象打开属性对话框。
     */
    public GfvPropertiesDialog showPropertiesForGeos(List<GeoElement> geos, OptionType type) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> showPropertiesForGeos(geos, type));
            return null;
        }
        try {
            GfvPropertiesDialog dialog = GfvPropertiesDialog.openForObjects(app, this, geos, type);
            registerPropertyDialog(dialog);
            return dialog;
        } catch (RuntimeException e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.openProperties", e.getMessage()));
            return null;
        } catch (LinkageError e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.openProperties", e.getMessage()));
            return null;
        }
    }

    /**
     * 打开应用设置（Options）对话框，定位到给定页签。
     */
    public GfvPropertiesDialog showSettingsDialog(OptionType type) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> showSettingsDialog(type));
            return null;
        }
        try {
            GfvPropertiesDialog dialog = GfvPropertiesDialog.openSettings(app, this, type);
            registerPropertyDialog(dialog);
            return dialog;
        } catch (RuntimeException e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.openSettings", e.getMessage()));
            return null;
        } catch (LinkageError e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.openSettings", e.getMessage()));
            return null;
        }
    }

    private void registerPropertyDialog(GfvPropertiesDialog dialog) {
        if (dialog == null) {
            return;
        }
        propertyDialogs.removeIf(GfvPropertiesDialog::isClosed);
        propertyDialogs.add(dialog);
    }

    public int getOpenPropertyDialogCount() {
        propertyDialogs.removeIf(GfvPropertiesDialog::isClosed);
        return propertyDialogs.size();
    }

    public GfvPropertiesDialog getLastPropertyDialog() {
        propertyDialogs.removeIf(GfvPropertiesDialog::isClosed);
        return propertyDialogs.isEmpty() ? null : propertyDialogs.get(propertyDialogs.size() - 1);
    }

    public void closeAllPropertyDialogs() {
        List<GfvPropertiesDialog> copy = new ArrayList<>(propertyDialogs);
        propertyDialogs.clear();
        for (GfvPropertiesDialog dialog : copy) {
            dialog.close();
        }
    }

    /**
     * 打开关于对话框 (含作者/邮箱/架构说明).
     *
     * @return 对话框窗口
     */
    public Stage showAbout() {
        return GfvAboutDialog.show(app, this);
    }

    /**
     * 打开打印预览对话框 (JavaFX PrinterJob 打印).
     *
     * @return 对话框窗口
     */
    public Stage showPrintPreview() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::showPrintPreview);
            return null;
        }
        return GfvPrintPreviewDialog.show(app, this);
    }

    /**
     * 把当前 2D 绘图区快照复制到系统剪贴板 (JavaFX Clipboard).
     */
    public void copyGraphicsViewToClipboard() {
        Runnable task = () -> {
            if (!(app.getEuclidianView1() instanceof EuclidianViewFx view)) {
                return;
            }
            double scale = App.getMaxScaleForClipBoard(view);
            WritableImage image = GfvExportService.snapshot(view, scale);
            if (image == null) {
                return;
            }
            ClipboardContent content = new ClipboardContent();
            content.putImage(image);
            Clipboard.getSystemClipboard().setContent(content);
            setStatusMessage(app.getLocalization().getMenu("DrawingPadToClipboard"));
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    public void showInfo(String title, String message) {
        Runnable task = () -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title == null ? "GeoFunVis" : title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            Stage stage = getStage();
            if (stage != null) {
                alert.initOwner(stage);
            }
            alert.showAndWait();
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    public void showError(String message) {
        Runnable task = () -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("GeoFunVis");
            alert.setHeaderText(null);
            alert.setContentText(message);
            Stage stage = getStage();
            if (stage != null) {
                alert.initOwner(stage);
            }
            alert.showAndWait();
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    // ------------------------------------------------------------------
    // 未实现视图（M4+）占位
    // ------------------------------------------------------------------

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
        return false;
    }

    @Override
    public boolean hasEuclidianView2EitherShowingOrNot(int idx) {
        return false;
    }

    @Override
    public EuclidianView getEuclidianView2(int idx) {
        return null;
    }

    @Override
    public void setFocusedPanel(AbstractEvent event, boolean updatePropertiesView) {
        // M2 仅单视图
    }

    public void setFocusedPanel(int viewID, boolean updatePropertiesView) {
        // M2 仅单视图
    }

    @Override
    public void loadWebcam() {
        // M4 图像功能
    }

    public void setStatusMessage(String msg) {
        if (layout != null) {
            layout.setStatusMessage(msg);
        }
    }

    @Override
    public void updatePropertiesView() {
        // M3
    }

    @Override
    public boolean hasPropertiesView() {
        return false;
    }

    @Override
    public void attachPropertiesView() {
        // M3
    }

    @Override
    public void detachPropertiesView() {
        // M3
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
        Runnable task = () -> {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle(app.getLocalization().getMenu("CreateSliders"));
            alert.setHeaderText(app.getLocalization().getPlain("CreateSlidersForA", s));
            ButtonType create = new ButtonType(app.getLocalization().getMenu("CreateSliders"),
                    ButtonBar.ButtonData.YES);
            ButtonType cancel = new ButtonType(app.getLocalization().getMenu("Cancel"),
                    ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(create, cancel);
            Stage stage = getStage();
            if (stage != null) {
                alert.initOwner(stage);
            }
            ButtonType result = alert.showAndWait().orElse(cancel);
            if (callback != null) {
                callback.callback(new String[] {result == create
                        ? com.bingbaihanji.geo.common.kernel.commands.AlgebraProcessor.CREATE_SLIDER
                        : "0"});
            }
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
        return false;
    }

    @Override
    public void getToolImageURL(int mode, com.bingbaihanji.geo.common.kernel.geos.GeoImage gi,
            com.bingbaihanji.geo.common.util.AsyncOperation<String> callback) {
        if (callback != null) {
            callback.callback("");
        }
    }

    // ------------------------------------------------------------------
    // M4+ 视图/导出等接口占位
    // ------------------------------------------------------------------

    @Override
    public void loadImage(GeoPoint loc, Object object, boolean fromClipboard, EuclidianView view) {
        Runnable task = () -> loadImageOnFx(loc, object, fromClipboard);
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    // 在 JavaFX 线程读取图片文件/剪贴板图片并创建 GeoImage
    private void loadImageOnFx(GeoPoint loc, Object object, boolean fromClipboard) {
        Image image = null;
        String imageName = null;
        boolean cancelled = false;
        if (fromClipboard) {
            try {
                Clipboard clipboard = Clipboard.getSystemClipboard();
                if (clipboard.hasImage()) {
                    image = clipboard.getImage();
                    imageName = "transferImage.png";
                } else if (clipboard.hasFiles()) {
                    for (File file : clipboard.getFiles()) {
                        if (isSupportedImageFile(file)) {
                            image = readImageFile(file);
                            imageName = file.getName();
                            break;
                        }
                    }
                }
            } catch (RuntimeException e) {
                Log.debug(e);
            }
            if (image == null) {
                // 剪贴板无可用图片
                app.setMoveMode();
                showError(I18nUtil.getString("error.pasteImageFailed"));
                return;
            }
        } else if (object instanceof File file) {
            image = readImageFile(file);
            imageName = file.getName();
        } else {
            FileChooser chooser = new FileChooser();
            chooser.setTitle(app.getLocalization().getMenu("InsertImageFrom"));
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                    app.getLocalization().getMenu("Image") + " (*.png, *.jpg, *.jpeg, *.gif, *.bmp)",
                    "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
            if (lastDirectory != null && lastDirectory.isDirectory()) {
                chooser.setInitialDirectory(lastDirectory);
            }
            Stage stage = getStage();
            File file = stage == null ? chooser.showOpenDialog(null) : chooser.showOpenDialog(stage);
            if (file == null) {
                cancelled = true;
            } else {
                image = readImageFile(file);
                imageName = file.getName();
                lastDirectory = file.getParentFile();
            }
        }
        if (cancelled) {
            app.setMoveMode();
            return;
        }
        if (image == null || image.isError()) {
            app.setMoveMode();
            showError(I18nUtil.getString("error.insertImageFailed"));
            return;
        }
        if (!insertImage(image, imageName)) {
            app.setMoveMode();
        }
    }

    /**
     * 把已加载的 JavaFX 图像插入当前构造并创建 GeoImage (供文件/剪贴板/测试调用).
     *
     * @param image 图像
     * @param fileName 原始文件名
     * @return 是否创建成功
     */
    public boolean insertImage(Image image, String fileName) {
        if (image == null || image.isError()) {
            return false;
        }
        String stored = app.registerImage(image, fileName);
        if (stored == null) {
            showError(I18nUtil.getString("error.insertImageFailed"));
            return false;
        }
        try {
            GeoImage geoImage = new GeoImage(app.getKernel().getConstruction());
            geoImage.setImageFileName(stored);
            setImageCornersFromSelection(geoImage);
            app.setUnsaved();
            app.getKernel().notifyRepaint();
            updateMenubar();
            updateStyleBar();
            return true;
        } catch (RuntimeException e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.insertImageFailed"));
            return false;
        }
    }

    // 从文件读取为同步加载的 JavaFX 图像
    private static Image readImageFile(File file) {
        if (file == null || !file.isFile()) {
            return null;
        }
        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            Image image = new Image(new ByteArrayInputStream(bytes));
            return image.isError() ? null : image;
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
            return null;
        }
    }

    // 判断文件扩展名是否为支持的位图格式
    private static boolean isSupportedImageFile(File file) {
        if (file == null || !file.isFile()) {
            return false;
        }
        String name = file.getName().toLowerCase(Locale.ROOT);
        return name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")
                || name.endsWith(".gif") || name.endsWith(".bmp");
    }

    @Override
    public void updateFonts() {
        Node root = getRootNode();
        if (root != null) {
            int size = Math.max(8, app.getGUIFontSize());
            root.setStyle("-fx-font-size: " + size + "px;");
        }
        if (algebraView != null) {
            algebraView.setLabels();
        }
        if (styleBar != null) {
            styleBar.setLabels();
        }
        if (inputHelpPanel != null) {
            inputHelpPanel.updateLabels();
        }
        if (algebraInput != null) {
            algebraInput.updateLabels();
        }
        if (toolbar != null) {
            toolbar.buildGui();
        }
    }

    /**
     * 语言切换后刷新所有界面文案。
     */
    public void onLanguageChanged() {
        if (menuBar != null) {
            menuBar.updateMenubar();
        }
        if (toolbar != null) {
            toolbar.buildGui();
        }
        if (algebraView != null) {
            algebraView.setLabels();
            algebraView.reloadItems();
        }
        if (algebraInput != null) {
            algebraInput.updateLabels();
        }
        if (inputHelpPanel != null) {
            inputHelpPanel.updateLabels();
        }
        if (styleBar != null) {
            styleBar.setLabels();
        }
        updateExtraViewLabels();
        if (frame != null) {
            frame.updateTitle();
        }
        if (layout != null) {
            layout.updateVisibility();
            layout.setStatusMessage(I18nUtil.getString("status.ready"));
        }
    }

    /**
     * 刷新所有已打开扩展视图的文案与页签标题.
     */
    private void updateExtraViewLabels() {
        if (spreadsheetView != null) {
            spreadsheetView.setLabels();
        }
        if (casView != null) {
            casView.setLabels();
        }
        if (constructionProtocolView != null) {
            constructionProtocolView.setLabels();
        }
        if (probabilityView != null) {
            probabilityView.setLabels();
        }
        if (dataAnalysisView != null) {
            dataAnalysisView.setLabels();
        }
        if (virtualKeyboard != null) {
            virtualKeyboard.setLabels();
        }
        if (euclidian3DView != null) {
            euclidian3DView.setLabels();
        }
        if (layout != null) {
            layout.setExtraViewTitle(GfvApp.VIEW_SPREADSHEET, extraViewTitle(GfvApp.VIEW_SPREADSHEET));
            layout.setExtraViewTitle(GfvApp.VIEW_CAS, extraViewTitle(GfvApp.VIEW_CAS));
            layout.setExtraViewTitle(GfvApp.VIEW_CONSTRUCTION_PROTOCOL,
                    extraViewTitle(GfvApp.VIEW_CONSTRUCTION_PROTOCOL));
            layout.setExtraViewTitle(GfvApp.VIEW_PROBABILITY_CALCULATOR,
                    extraViewTitle(GfvApp.VIEW_PROBABILITY_CALCULATOR));
            layout.setExtraViewTitle(GfvApp.VIEW_DATA_ANALYSIS,
                    extraViewTitle(GfvApp.VIEW_DATA_ANALYSIS));
            layout.setExtraViewTitle(GfvApp.VIEW_EUCLIDIAN3D,
                    extraViewTitle(GfvApp.VIEW_EUCLIDIAN3D));
        }
    }

    /**
     * 判断当前构造是否包含可见的 3D 对象.
     *
     * @return 是否存在可见 3D 对象
     */
    private boolean containsVisible3DGeo() {
        try {
            for (GeoElement geo : app.getKernel().getConstruction()
                    .getGeoSetConstructionOrder()) {
                if (geo instanceof com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoElement3D
                        && geo.isEuclidianVisible() && geo.isVisibleInView3D()) {
                    return true;
                }
            }
        } catch (RuntimeException e) {
            Log.debug(e);
        }
        return false;
    }

    /**
     * 获取扩展视图页签的本地化标题.
     *
     * @param viewId 视图编号
     * @return 本地化标题
     */
    private String extraViewTitle(int viewId) {
        return switch (viewId) {
            case GfvApp.VIEW_SPREADSHEET -> app.getLocalization().getMenu("Spreadsheet");
            case GfvApp.VIEW_CAS -> app.getLocalization().getMenu("CAS");
            case GfvApp.VIEW_CONSTRUCTION_PROTOCOL -> app.getLocalization().getMenu("ConstructionProtocol");
            case GfvApp.VIEW_PROBABILITY_CALCULATOR -> app.getLocalization().getMenu("ProbabilityCalculator");
            case GfvApp.VIEW_DATA_ANALYSIS -> app.getLocalization().getMenu("DataAnalysis");
            case GfvApp.VIEW_EUCLIDIAN3D -> app.getLocalization().getMenu("GraphicsView3D");
            default -> "";
        };
    }

    /**
     * 恢复默认设置后刷新界面。
     */
    public void onSettingsRestored() {
        if (menuBar != null) {
            menuBar.updateMenubar();
        }
        updateToolbar();
        updateFonts();
        if (styleBar != null) {
            styleBar.updateStyleBar();
        }
        if (algebraView != null) {
            algebraView.reloadItems();
        }
        if (inputHelpPanel != null) {
            inputHelpPanel.updateLabels();
        }
        if (euclidian3DView != null) {
            euclidian3DView.applyViewSettingsFromStore();
            euclidian3DView.rebuildNow();
        }
        if (layout != null) {
            layout.setStatusMessage(app.getLocalization().getMenu("RestoreSettings"));
        }
    }

    /**
     * 显示设置保存/恢复结果。
     */
    public void notifySettingsSaved(boolean ok) {
        if (layout != null) {
            String label = app.getLocalization().getMenu(ok ? "Settings.Save" : "Error");
            layout.setStatusMessage(label + (ok ? " ✓" : " ✗"));
        }
        if (frame != null) {
            frame.updateTitle();
        }
    }

    /**
     * 确认后恢复默认设置。
     */
    public void confirmRestoreDefaultSettings() {
        Runnable task = () -> {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle(app.getLocalization().getMenu("Settings.ResetDefault"));
            alert.setHeaderText(app.getLocalization().getMenu("Settings.ResetDefault"));
            ButtonType ok = new ButtonType(app.getLocalization().getMenu("OK"),
                    ButtonBar.ButtonData.OK_DONE);
            ButtonType cancel = new ButtonType(app.getLocalization().getMenu("Cancel"),
                    ButtonBar.ButtonData.CANCEL_CLOSE);
            alert.getButtonTypes().setAll(ok, cancel);
            Stage stage = getStage();
            if (stage != null) {
                alert.initOwner(stage);
            }
            if (alert.showAndWait().orElse(cancel) == ok) {
                app.restoreSettings();
            }
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    /**
     * 打开布局（Layout）对话框。
     */
    public void showLayoutDialog() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::showLayoutDialog);
            return;
        }
        com.bingbaihanji.gfv.gui.dialog.GfvLayoutDialog.show(app, this);
    }

    @Override
    public boolean hasSpreadsheetView() {
        return spreadsheetView != null;
    }

    @Override
    public com.bingbaihanji.geo.common.kernel.View getCasView() {
        return casView;
    }

    @Override
    public boolean hasCasView() {
        return casView != null;
    }

    @Override
    public com.bingbaihanji.geo.common.kernel.View getProbabilityCalculator() {
        return probabilityView;
    }

    @Override
    public boolean hasProbabilityCalculator() {
        return probabilityView != null;
    }

    @Override
    public void getProbabilityCalculatorXML(XMLStringBuilder sb) {
        if (probabilityView != null) {
            probabilityView.getXML(sb);
            return;
        }
        ProbabilityCalculatorSettings settings = app.getSettings().getProbCalcSettings();
        if (settings != null && settings.isIntervalSet()) {
            GfvProbabilityCalculatorXml.write(sb, settings);
        }
    }

    @Override
    public com.bingbaihanji.geo.common.kernel.View getPropertiesView() {
        return null;
    }

    @Override
    public void updateSpreadsheetColumnWidths() {
        if (spreadsheetView != null) {
            spreadsheetView.setLabels();
        }
    }

    @Override
    public boolean isSpreadsheetFocused() {
        return false;
    }

    @Override
    public void scrollSpreadsheetToCell(GeoElement geo, String labelNew) {
        if (spreadsheetView == null || geo == null) {
            return;
        }
        var coords = geo.getSpreadsheetCoords();
        if (coords != null) {
            spreadsheetView.scrollToCell(coords.row, coords.column);
        }
    }

    @Override
    public boolean isUsingConstructionProtocol() {
        return constructionProtocolView != null;
    }

    @Override
    public void updateConstructionProtocol() {
        if (constructionProtocolView != null) {
            constructionProtocolView.update();
        }
    }

    @Override
    public void getExtraViewsXML(XMLStringBuilder sb) {
        if (isUsingConstructionProtocol()) {
            getConsProtocolXML(sb);
        }
        // 简化版数据分析视图未实现 IDataAnalysisListener/Model XML（M4 登记）
    }

    @Override
    public void mousePressedForPropertiesView() {
        // 属性视图在 M3 接入
    }

    @Override
    public void mouseReleasedForPropertiesView(boolean creatorMode) {
        // 属性视图在 M3 接入
    }

    @Override
    public void showGraphicExport() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> com.bingbaihanji.gfv.gui.dialog.GfvExportDialog.show(app, this));
            return;
        }
        com.bingbaihanji.gfv.gui.dialog.GfvExportDialog.show(app, this);
    }

    /**
     * 导出当前 3D 绘图区场景为 ASCII STL 文件.
     */
    public void show3DStlExport() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::show3DStlExport);
            return;
        }
        GfvEuclidian3DView view3D = getGfvEuclidian3DView();
        if (view3D == null) {
            showError(I18nUtil.getString("error.exportFailed", "3D view"));
            return;
        }
        view3D.rebuildNow();
        Gfv3DSceneSnapshot snapshot = view3D.getCurrentSnapshot();
        FileChooser chooser = new FileChooser();
        chooser.setTitle(app.getLocalization().getMenu("Download.3DPrint"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("STL (*.stl)", "*.stl"));
        chooser.setInitialFileName("geogebra-export.stl");
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        Stage stage = getStage();
        File file = stage == null ? chooser.showSaveDialog(null) : chooser.showSaveDialog(stage);
        if (file == null) {
            return;
        }
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".stl")) {
            file = new File(file.getParentFile(), file.getName() + ".stl");
        }
        try {
            boolean ok = GfvStlExporter.export(snapshot, file, 1.0);
            if (ok) {
                lastDirectory = file.getParentFile();
                if (layout != null) {
                    layout.setStatusMessage(app.getLocalization().getMenu("Export") + ": "
                            + file.getAbsolutePath());
                }
            } else {
                showError(I18nUtil.getString("error.exportFailed", file.getAbsolutePath()));
            }
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.exportFailed", file.getAbsolutePath()));
        }
    }

    /**
     * 导出当前 3D 场景为 COLLADA (.dae) 文件.
     */
    public void show3DColladaExport() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::show3DColladaExport);
            return;
        }
        GfvEuclidian3DView view3D = getGfvEuclidian3DView();
        if (view3D == null) {
            showError(I18nUtil.getString("error.exportFailed", "3D view"));
            return;
        }
        view3D.rebuildNow();
        Gfv3DSceneSnapshot snapshot = view3D.getCurrentSnapshot();
        FileChooser chooser = new FileChooser();
        chooser.setTitle(app.getLocalization().getMenu("Download.ColladaDae"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("COLLADA (*.dae)", "*.dae"));
        chooser.setInitialFileName("geogebra-export.dae");
        if (lastDirectory != null && lastDirectory.isDirectory()) {
            chooser.setInitialDirectory(lastDirectory);
        }
        Stage stage = getStage();
        File file = stage == null ? chooser.showSaveDialog(null) : chooser.showSaveDialog(stage);
        if (file == null) {
            return;
        }
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".dae")) {
            file = new File(file.getParentFile(), file.getName() + ".dae");
        }
        try {
            boolean ok = com.bingbaihanji.gfv.export.GfvColladaExporter.export(snapshot, file, 1.0);
            if (ok) {
                lastDirectory = file.getParentFile();
                if (layout != null) {
                    layout.setStatusMessage(app.getLocalization().getMenu("Export") + ": "
                            + file.getAbsolutePath());
                }
            } else {
                showError(I18nUtil.getString("error.exportFailed", file.getAbsolutePath()));
            }
        } catch (IOException | RuntimeException e) {
            Log.debug(e);
            showError(I18nUtil.getString("error.exportFailed", file.getAbsolutePath()));
        }
    }

    /**
     * 打开新建工具对话框.
     */
    public void showToolCreationDialog() {
        com.bingbaihanji.gfv.gui.dialog.GfvToolCreationDialog.show(app, this);
    }

    /**
     * 打开工具管理对话框.
     */
    public void showToolManagerDialog() {
        com.bingbaihanji.gfv.gui.dialog.GfvToolManagerDialog.show(app, this);
    }

    /**
     * 打开自定义工具栏对话框.
     */
    public void showToolbarConfigDialog() {
        com.bingbaihanji.gfv.gui.dialog.GfvToolbarConfigDialog.show(app, this);
    }

    @Override
    public void showPSTricksExport() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::showPSTricksExport);
            return;
        }
        com.bingbaihanji.gfv.gui.dialog.GfvTexExportDialog.show(app, this, false);
    }

    /**
     * 打开 PGF/TikZ 代码导出对话框.
     */
    public void showPGFExport() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::showPGFExport);
            return;
        }
        com.bingbaihanji.gfv.gui.dialog.GfvTexExportDialog.show(app, this, true);
    }

    @Override
    public void showWebpageExport() {
        com.bingbaihanji.gfv.gui.dialog.GfvWorksheetExportDialog.show(app, this);
    }

    @Override
    public void applyAlgebraViewSettings() {
        if (algebraView != null) {
            algebraView.reloadItems();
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
        return 1;
    }

    @Override
    public void addToToolbarDefinition(int mode) {
        toolbarDefinition = ToolBar.addMode(toolbarDefinition, mode);
        updateToolbar();
    }

    @Override
    public void updatePropertiesViewStylebar() {
        // 属性视图在 M3 接入
    }

    private void guiPlaceholder(String featureKey) {
        showInfo(app.getLocalization().getMenu("Tools"),
                I18nUtil.getString("feature.placeholder", I18nUtil.getString(featureKey)));
    }

    @Override
    public void attachSpreadsheetView() {
        if (spreadsheetView == null) {
            spreadsheetView = new GfvSpreadsheetView(app, this);
        }
        layout.showExtraView(GfvApp.VIEW_SPREADSHEET, extraViewTitle(GfvApp.VIEW_SPREADSHEET),
                spreadsheetView);
        layout.updateVisibility();
    }

    @Override
    public void detachSpreadsheetView() {
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_SPREADSHEET);
        }
    }

    @Override
    public com.bingbaihanji.geo.common.kernel.View getDataAnalysisView() {
        return dataAnalysisView;
    }

    @Override
    public boolean hasDataAnalysisView() {
        return dataAnalysisView != null;
    }

    @Override
    public void attachDataAnalysisView() {
        if (dataAnalysisView == null) {
            dataAnalysisView = new GfvDataAnalysisView(app, this);
        } else {
            dataAnalysisView.analyze();
        }
        layout.showExtraView(GfvApp.VIEW_DATA_ANALYSIS, extraViewTitle(GfvApp.VIEW_DATA_ANALYSIS),
                dataAnalysisView);
        layout.updateVisibility();
    }

    @Override
    public void detachDataAnalysisView() {
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_DATA_ANALYSIS);
        }
    }

    /**
     * 显示 3D 绘图区 (懒创建, 复用 ZONEM OpenGL 视口).
     */
    public void attachEuclidian3DView() {
        if (euclidian3DView == null) {
            euclidian3DView = new GfvEuclidian3DView(app);
        } else {
            euclidian3DView.setLabels();
            euclidian3DView.applyViewSettingsFromStore();
        }
        layout.showExtraView(GfvApp.VIEW_EUCLIDIAN3D,
                extraViewTitle(GfvApp.VIEW_EUCLIDIAN3D), euclidian3DView);
        layout.updateVisibility();
        euclidian3DView.rebuildNow();
    }

    /**
     * 隐藏 3D 绘图区.
     */
    public void detachEuclidian3DView() {
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_EUCLIDIAN3D);
        }
    }

    @Override
    public void attachCasView() {
        if (casView == null) {
            casView = new GfvCasView(app, this);
        }
        layout.showExtraView(GfvApp.VIEW_CAS, extraViewTitle(GfvApp.VIEW_CAS), casView);
        layout.updateVisibility();
    }

    @Override
    public void detachCasView() {
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_CAS);
        }
    }

    @Override
    public void attachConstructionProtocolView() {
        if (constructionProtocolView == null) {
            constructionProtocolView = new GfvConstructionProtocolView(app);
        } else {
            constructionProtocolView.update();
        }
        layout.showExtraView(GfvApp.VIEW_CONSTRUCTION_PROTOCOL,
                extraViewTitle(GfvApp.VIEW_CONSTRUCTION_PROTOCOL), constructionProtocolView.getNode());
        layout.updateVisibility();
    }

    @Override
    public void detachConstructionProtocolView() {
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_CONSTRUCTION_PROTOCOL);
        }
    }

    @Override
    public void attachProbabilityCalculatorView() {
        if (probabilityView == null) {
            probabilityView = new GfvProbabilityCalculatorView(app, this);
        } else {
            probabilityView.redrawPlot();
        }
        layout.showExtraView(GfvApp.VIEW_PROBABILITY_CALCULATOR,
                extraViewTitle(GfvApp.VIEW_PROBABILITY_CALCULATOR), probabilityView);
        layout.updateVisibility();
    }

    @Override
    public void detachProbabilityCalculatorView() {
        if (layout != null) {
            layout.hideExtraView(GfvApp.VIEW_PROBABILITY_CALCULATOR);
        }
    }

    @Override
    public com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView getConstructionProtocolView() {
        return constructionProtocolView;
    }
}
