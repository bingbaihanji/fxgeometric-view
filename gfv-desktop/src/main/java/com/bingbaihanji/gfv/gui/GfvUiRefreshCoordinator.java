package com.bingbaihanji.gfv.gui;

import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView;
import com.bingbaihanji.gfv.gui.algebra.GfvAlgebraView;
import com.bingbaihanji.gfv.gui.inputbar.GfvAlgebraInput;
import com.bingbaihanji.gfv.gui.inputbar.GfvInputHelpPanel;
import com.bingbaihanji.gfv.gui.stylebar.GfvEuclidianStyleBar;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.scene.Node;

/**
 * GFV 界面刷新协作类.
 * <p>
 * 负责语言切换, 字体变化, 设置恢复与保存后对菜单栏, 工具栏, 代数区, 输入栏, 样式栏, 
 * 扩展视图和状态栏的统一刷新.
 */
public class GfvUiRefreshCoordinator {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final GfvViewCoordinator viewCoordinator;

    /**
     * 构造界面刷新协作类.
     *
     * @param app 应用
     * @param gui GUI 管理器
     * @param viewCoordinator 视图协调器
     */
    public GfvUiRefreshCoordinator(GfvApp app, GfvGuiManager gui, GfvViewCoordinator viewCoordinator) {
        this.app = app;
        this.gui = gui;
        this.viewCoordinator = viewCoordinator;
    }

    /**
     * 根据界面字号设置刷新根节点与各面板字体.
     */
    public void updateFonts() {
        Node root = gui.getRootNode();
        if (root != null) {
            int size = Math.max(8, app.getGUIFontSize());
            root.setStyle("-fx-font-size: " + size + "px;");
        }
        GfvAlgebraView algebraView = gui.getAlgebraView();
        if (algebraView != null) {
            algebraView.setLabels();
        }
        GfvEuclidianStyleBar styleBar = gui.getStyleBar();
        if (styleBar != null) {
            styleBar.setLabels();
        }
        GfvInputHelpPanel inputHelpPanel = gui.getInputHelpPanel();
        if (inputHelpPanel != null) {
            inputHelpPanel.updateLabels();
        }
        GfvAlgebraInput algebraInput = gui.getAlgebraInput();
        if (algebraInput != null) {
            algebraInput.updateLabels();
        }
        GfvToolbar toolbar = gui.getGfvToolbar();
        if (toolbar != null) {
            toolbar.buildGui();
        }
    }

    /**
     * 语言切换后刷新所有界面文案与扩展视图页签标题.
     */
    public void onLanguageChanged() {
        GfvMenuBar menuBar = gui.getGfvMenuBar();
        if (menuBar != null) {
            menuBar.updateMenubar();
        }
        GfvToolbar toolbar = gui.getGfvToolbar();
        if (toolbar != null) {
            toolbar.buildGui();
        }
        GfvAlgebraView algebraView = gui.getAlgebraView();
        if (algebraView != null) {
            algebraView.setLabels();
            algebraView.reloadItems();
        }
        GfvAlgebraInput algebraInput = gui.getAlgebraInput();
        if (algebraInput != null) {
            algebraInput.updateLabels();
        }
        GfvInputHelpPanel inputHelpPanel = gui.getInputHelpPanel();
        if (inputHelpPanel != null) {
            inputHelpPanel.updateLabels();
        }
        GfvEuclidianStyleBar styleBar = gui.getStyleBar();
        if (styleBar != null) {
            styleBar.setLabels();
        }
        viewCoordinator.updateExtraViewLabels();
        GfvFrame frame = gui.getFrame();
        if (frame != null) {
            frame.updateTitle();
        }
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.updateVisibility();
            layout.setStatusMessage(I18nUtil.getString("status.ready"));
        }
    }

    /**
     * 恢复默认设置后刷新界面.
     */
    public void onSettingsRestored() {
        GfvMenuBar menuBar = gui.getGfvMenuBar();
        if (menuBar != null) {
            menuBar.updateMenubar();
        }
        gui.updateToolbar();
        updateFonts();
        GfvEuclidianStyleBar styleBar = gui.getStyleBar();
        if (styleBar != null) {
            styleBar.updateStyleBar();
        }
        GfvAlgebraView algebraView = gui.getAlgebraView();
        if (algebraView != null) {
            algebraView.reloadItems();
        }
        GfvInputHelpPanel inputHelpPanel = gui.getInputHelpPanel();
        if (inputHelpPanel != null) {
            inputHelpPanel.updateLabels();
        }
        GfvEuclidian3DView euclidian3DView = gui.getGfvEuclidian3DView();
        if (euclidian3DView != null) {
            euclidian3DView.applyViewSettingsFromStore();
            euclidian3DView.rebuildNow();
        }
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            layout.setStatusMessage(app.getLocalization().getMenu("RestoreSettings"));
        }
    }

    /**
     * 显示设置保存结果.
     *
     * @param ok 是否保存成功
     */
    public void notifySettingsSaved(boolean ok) {
        GfvLayout layout = gui.getGfvLayout();
        if (layout != null) {
            String label = app.getLocalization().getMenu(ok ? "Settings.Save" : "Error");
            layout.setStatusMessage(label + (ok ? " ✓" : " ✗"));
        }
        GfvFrame frame = gui.getFrame();
        if (frame != null) {
            frame.updateTitle();
        }
    }
}
