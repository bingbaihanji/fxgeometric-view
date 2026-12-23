package com.bingbaihanji.gfv.smoke;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import com.bingbaihanji.geo.common.awt.GPoint;
import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.GfvInfo;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.algebra.GfvMathField;
import com.bingbaihanji.gfv.gui.dialog.GfvToolCreationDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvToolManagerDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvToolbarConfigDialog;
import com.bingbaihanji.gfv.gui.dialog.GfvToolbarConfigModel;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesView;

import javafx.scene.control.Menu;
import javafx.scene.control.ToggleButton;
import javafx.stage.Stage;

/**
 * GFV 冒烟测试的界面与基础交互检查.
 * <p>
 * 覆盖 2D 主视图绘制与快照, 面板/菜单/工具栏, 输入栏命令与撤销重做, 右键菜单,
 * 属性/设置/数字输入对话框, 公式编辑器, Tools 对话框, 2D 样式栏, 关于/打印预览
 * 与多窗口等检查.
 */
final class GfvSmokeUiChecks {

    private final GfvSmokeContext ctx;
    private final GfvApp app;
    private final GfvFrame frame;
    private final GfvGuiManager gui;
    private final File input;

    /**
     * 构造界面检查器.
     *
     * @param ctx 冒烟共享上下文
     */
    GfvSmokeUiChecks(GfvSmokeContext ctx) {
        this.ctx = ctx;
        this.app = ctx.app;
        this.frame = ctx.frame;
        this.gui = ctx.gui;
        this.input = ctx.input;
    }

    /**
     * 执行基础界面检查, 包括首帧绘制, 基础快照, 面板布局, 模式切换, 右键菜单,
     * 属性/设置/数字输入对话框以及输入栏命令与撤销重做.
     *
     * @throws Exception 快照保存失败
     */
    void runBasicChecks() throws Exception {
        frame.getRoot().applyCss();
        frame.getRoot().layout();
        EuclidianViewFx view = (EuclidianViewFx) app.getEuclidianView1();
        view.paintNow();
        ctx.painted = true;

        File png = new File(input.getAbsolutePath() + ".smoke.png");
        ctx.saveSnapshot(view.getCanvas(), png);
        ctx.log("GFV_SMOKE_PNG " + png.getAbsolutePath());

        File windowPng = new File(input.getAbsolutePath() + ".window.png");
        if (frame.getScene() != null) {
            ctx.saveSceneSnapshot(frame.getScene(), windowPng);
            ctx.log("GFV_SMOKE_WINDOW_PNG " + windowPng.getAbsolutePath());
        }

        ctx.menuCount = gui.getGfvMenuBar().getMenus().size();
        ctx.toolCount = (int) gui.getGfvToolbar().getChildren().stream()
                .filter(n -> n instanceof ToggleButton).count();
        ctx.algebraRows = gui.getAlgebraView().getRowCount();
        ctx.panelsOk = ctx.menuCount == 7 && ctx.toolCount > 0 && ctx.algebraRows > 0;

        // 工具栏模式切换
        app.setMode(EuclidianConstants.MODE_POINT, ModeSetter.TOOLBAR);
        ctx.modeOk = app.getMode() == EuclidianConstants.MODE_POINT
                && gui.getGfvToolbar().getSelectedMode() == EuclidianConstants.MODE_POINT;
        app.setMoveMode();

        // 右键菜单构建与关闭
        GeoElement geoA = app.getKernel().lookupLabel("A");
        if (geoA != null) {
            ArrayList<GeoElement> sel = new ArrayList<>();
            sel.add(geoA);
            app.getSelectionManager().clearSelectedGeos(false);
            app.getSelectionManager().addSelectedGeo(geoA);
            gui.showPopupMenu(sel, view, new GPoint(60, 60));
            gui.closePopups();
            gui.showDrawingPadPopup(view, new GPoint(60, 60));
            gui.closePopups();
            app.getSelectionManager().clearSelectedGeos(false);
            ctx.popupOk = gui.noMenusOpen();
        }

        // 对象属性停靠 (统一属性视图)
        if (geoA != null) {
            gui.showPropertiesForGeos(List.of(geoA), OptionType.OBJECTS);
            GfvPropertiesDialog propsDialog = gui.getLastPropertyDialog();
            if (propsDialog != null) {
                GfvPropertiesView propsView = gui.getPropertiesView();
                boolean dockVisible = gui.showView(GfvApp.VIEW_PROPERTIES)
                        && propsView != null && propsView.isObjectMode()
                        && propsDialog.getSelector() == propsView.getSelector()
                        && propsDialog.getStage() == gui.getStage();
                propsDialog.getStage().getScene().getRoot().applyCss();
                propsDialog.getStage().getScene().getRoot().layout();
                int tabs = propsDialog.getSelector().getTabTitles().size();
                File propsPng = new File(input.getAbsolutePath() + ".properties.png");
                ctx.saveSceneSnapshot(propsDialog.getStage().getScene(), propsPng);
                ctx.log("GFV_SMOKE_PROPERTIES_PNG " + propsPng.getAbsolutePath());
                if (propsDialog.getSelector().getTabTitles().size() > 1) {
                    propsDialog.getSelector().setSelectedTabIndex(1);
                    propsDialog.getStage().getScene().getRoot().applyCss();
                    propsDialog.getStage().getScene().getRoot().layout();
                    File stylePng = new File(input.getAbsolutePath()
                            + ".properties-style.png");
                    ctx.saveSceneSnapshot(propsDialog.getStage().getScene(), stylePng);
                    ctx.log("GFV_SMOKE_PROPERTIES_STYLE_PNG "
                            + stylePng.getAbsolutePath());
                }
                boolean sameManager = app.getDialogManager() == gui.getGfvDialogManager();
                propsDialog.close();
                ctx.propsOk = tabs > 0 && sameManager && dockVisible
                        && gui.getOpenPropertyDialogCount() == 0
                        && !gui.showView(GfvApp.VIEW_PROPERTIES);
            }
        }

        // 统一属性停靠设置模式 (Options > DrawingPad 设置页签)
        gui.showSettingsDialog(OptionType.EUCLIDIAN);
        GfvPropertiesDialog settingsDialog = gui.getLastPropertyDialog();
        if (settingsDialog != null) {
            GfvPropertiesView settingsView = gui.getPropertiesView();
            boolean dockVisible = gui.showView(GfvApp.VIEW_PROPERTIES)
                    && settingsView != null && !settingsView.isObjectMode()
                    && settingsDialog.getStage() == gui.getStage();
            settingsDialog.getStage().getScene().getRoot().applyCss();
            settingsDialog.getStage().getScene().getRoot().layout();
            int tabs = settingsDialog.getSelector().getTabTitles().size();
            File settingsPng = new File(input.getAbsolutePath() + ".settings.png");
            ctx.saveSceneSnapshot(settingsDialog.getStage().getScene(), settingsPng);
            ctx.log("GFV_SMOKE_SETTINGS_PNG " + settingsPng.getAbsolutePath());
            settingsDialog.close();
            ctx.settingsOk = tabs >= 2 && dockVisible
                    && gui.getOpenPropertyDialogCount() == 0
                    && !gui.showView(GfvApp.VIEW_PROPERTIES);
        }

        // 独立高级设置页 (Options > Advanced)
        gui.showSettingsDialog(OptionType.GLOBAL);
        GfvPropertiesDialog advancedDialog = gui.getLastPropertyDialog();
        if (advancedDialog != null) {
            GfvPropertiesView advancedView = gui.getPropertiesView();
            String advancedTitle = app.getLocalization().getMenu("Settings")
                    + " - " + app.getLocalization().getMenu("Advanced");
            boolean advancedVisible = gui.showView(GfvApp.VIEW_PROPERTIES)
                    && advancedView != null && advancedView.isAdvancedMode()
                    && advancedDialog.getSelector() == null
                    && advancedDialog.getStage() == gui.getStage()
                    && advancedView.getAdvancedNode() != null;
            boolean titleOk = advancedView != null
                    && advancedTitle.equals(advancedView.getDockTitle())
                    && advancedTitle.equals(gui.getGfvLayout()
                            .getExtraViewTitle(GfvApp.VIEW_PROPERTIES));
            advancedDialog.getStage().getScene().getRoot().applyCss();
            advancedDialog.getStage().getScene().getRoot().layout();
            File advancedPng = new File(input.getAbsolutePath() + ".settings-advanced.png");
            ctx.saveSceneSnapshot(advancedDialog.getStage().getScene(), advancedPng);
            ctx.log("GFV_SMOKE_SETTINGS_ADVANCED " + advancedPng.getAbsolutePath());
            advancedDialog.close();
            ctx.advancedOk = advancedVisible && titleOk
                    && gui.getOpenPropertyDialogCount() == 0
                    && !gui.showView(GfvApp.VIEW_PROPERTIES);
        }

        // 布局设置面板 (View > Layout...)
        gui.showSettingsDialog(OptionType.LAYOUT);
        GfvPropertiesDialog layoutDialog = gui.getLastPropertyDialog();
        if (layoutDialog != null) {
            GfvPropertiesView layoutView = gui.getPropertiesView();
            String layoutTitle = app.getLocalization().getMenu("Settings")
                    + " - " + app.getLocalization().getMenu("Layout");
            boolean layoutVisible = gui.showView(GfvApp.VIEW_PROPERTIES)
                    && layoutView != null && layoutView.isLayoutMode()
                    && layoutDialog.getSelector() == null
                    && layoutDialog.getStage() == gui.getStage()
                    && layoutView.getLayoutNode() != null;
            boolean layoutTitleOk = layoutView != null
                    && layoutTitle.equals(layoutView.getDockTitle())
                    && layoutTitle.equals(gui.getGfvLayout()
                            .getExtraViewTitle(GfvApp.VIEW_PROPERTIES));
            layoutDialog.getStage().getScene().getRoot().applyCss();
            layoutDialog.getStage().getScene().getRoot().layout();
            File layoutPng = new File(input.getAbsolutePath() + ".settings-layout.png");
            ctx.saveSceneSnapshot(layoutDialog.getStage().getScene(), layoutPng);
            ctx.log("GFV_SMOKE_SETTINGS_LAYOUT " + layoutPng.getAbsolutePath());
            layoutDialog.close();
            ctx.layoutOk = layoutVisible && layoutTitleOk
                    && gui.getOpenPropertyDialogCount() == 0
                    && !gui.showView(GfvApp.VIEW_PROPERTIES);
        }

        // 代数区设置面板 (设置 - 代数区)
        gui.showSettingsDialog(OptionType.ALGEBRA);
        GfvPropertiesDialog algebraDialog = gui.getLastPropertyDialog();
        if (algebraDialog != null) {
            GfvPropertiesView algebraView = gui.getPropertiesView();
            String algebraTitle = app.getLocalization().getMenu("Settings")
                    + " - " + app.getLocalization().getMenu("Algebra");
            PropertyView.TabbedPageSelector algebraSelector = algebraDialog.getSelector();
            boolean algebraVisible = gui.showView(GfvApp.VIEW_PROPERTIES)
                    && algebraView != null && !algebraView.isObjectMode()
                    && algebraView.getSelectedOptionType() == OptionType.ALGEBRA
                    && algebraSelector != null
                    && algebraTitle.equals(algebraView.getDockTitle())
                    && algebraTitle.equals(gui.getGfvLayout()
                            .getExtraViewTitle(GfvApp.VIEW_PROPERTIES));
            algebraDialog.getStage().getScene().getRoot().applyCss();
            algebraDialog.getStage().getScene().getRoot().layout();
            File algebraPng = new File(input.getAbsolutePath() + ".settings-algebra.png");
            ctx.saveSceneSnapshot(algebraDialog.getStage().getScene(), algebraPng);
            ctx.log("GFV_SMOKE_SETTINGS_ALGEBRA " + algebraPng.getAbsolutePath());
            algebraDialog.close();
            ctx.algebraSettingsOk = algebraVisible
                    && gui.getOpenPropertyDialogCount() == 0
                    && !gui.showView(GfvApp.VIEW_PROPERTIES);
        }

        // 预设设置面板 (Defaults)
        gui.showSettingsDialog(OptionType.DEFAULTS);
        GfvPropertiesDialog defaultsDialog = gui.getLastPropertyDialog();
        if (defaultsDialog != null) {
            GfvPropertiesView defaultsView = gui.getPropertiesView();
            String defaultsTitle = app.getLocalization().getMenu("Settings")
                    + " - " + app.getLocalization().getMenu("Defaults");
            boolean defaultsVisible = gui.showView(GfvApp.VIEW_PROPERTIES)
                    && defaultsView != null && defaultsView.isDefaultsMode()
                    && defaultsDialog.getSelector() == null
                    && defaultsDialog.getStage() == gui.getStage()
                    && defaultsView.getDefaultsNode() != null;
            boolean defaultsTitleOk = defaultsView != null
                    && defaultsTitle.equals(defaultsView.getDockTitle())
                    && defaultsTitle.equals(gui.getGfvLayout()
                            .getExtraViewTitle(GfvApp.VIEW_PROPERTIES));
            defaultsDialog.getStage().getScene().getRoot().applyCss();
            defaultsDialog.getStage().getScene().getRoot().layout();
            File defaultsPng = new File(input.getAbsolutePath() + ".settings-defaults.png");
            ctx.saveSceneSnapshot(defaultsDialog.getStage().getScene(), defaultsPng);
            ctx.log("GFV_SMOKE_SETTINGS_DEFAULTS " + defaultsPng.getAbsolutePath());
            defaultsDialog.close();
            ctx.defaultsOk = defaultsVisible && defaultsTitleOk
                    && gui.getOpenPropertyDialogCount() == 0
                    && !gui.showView(GfvApp.VIEW_PROPERTIES);
        }

        // 工具数字输入对话框打开与关闭
        gui.getGfvDialogManager().showNumberInputDialog("Test", "Number:", "1", value -> {
            // 测试仅验证对话框创建与关闭
        });
        ctx.inputDialogOk = gui.getGfvDialogManager().getOpenDialogCount() > 0;
        gui.getGfvDialogManager().closeAll();
        ctx.inputDialogOk = ctx.inputDialogOk
                && gui.getGfvDialogManager().getOpenDialogCount() == 0;

        // 输入栏命令 + 撤销/重做
        if (ctx.loaded) {
            int before = ctx.objectCount;
            gui.getAlgebraInput().getField().setText("Z=(5,6)");
            gui.getAlgebraInput().submit();
            frame.getRoot().applyCss();
            frame.getRoot().layout();
            view.paintNow();
            boolean created = app.getKernel().lookupLabel("Z") != null;
            int afterCreate = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
            ctx.commandOk = created && afterCreate == before + 1;

            gui.undo();
            frame.getRoot().applyCss();
            frame.getRoot().layout();
            view.paintNow();
            int afterUndo = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
            ctx.undoOk = app.getKernel().lookupLabel("Z") == null && afterUndo == before;

            gui.redo();
            frame.getRoot().applyCss();
            frame.getRoot().layout();
            view.paintNow();
            int afterRedo = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
            ctx.redoOk = app.getKernel().lookupLabel("Z") != null
                    && afterRedo == before + 1;

            // 撤销恢复原始构造后再保存往返文件
            gui.undo();
        }
    }

    /**
     * 执行数值对象输入, 输入帮助面板, 公式编辑器, Tools 对话框与 2D 样式栏检查.
     */
    void runInputHelpAndToolsChecks() {
        // 数值对象 (代数区滑块/数值行) 与输入帮助面板
        gui.getAlgebraInput().getField().setText("s=2");
        gui.getAlgebraInput().submit();
        frame.getRoot().applyCss();
        frame.getRoot().layout();
        app.getEuclidianView1().repaint();
        ctx.sliderOk = ctx.loaded && app.getKernel().lookupLabel("s") != null;
        gui.setInputHelpVisible(true);
        frame.getRoot().applyCss();
        frame.getRoot().layout();
        ctx.helpOk = gui.isInputHelpVisible()
                && gui.getInputHelpPanel().getCategoryCount() > 0;
        gui.setInputHelpVisible(false);

        // 公式编辑器 MathField 解析与渲染
        GfvMathField mathField = new GfvMathField(app);
        mathField.parse("x^2+1");
        String mathFieldText = mathField.getText();
        ctx.mathFieldOk = mathFieldText != null && !mathFieldText.isEmpty()
                && mathField.getIcon() != null
                && mathField.getIcon().getIconWidth() > 0
                && mathField.getIcon().getIconHeight() > 0;
        ctx.log("GFV_SMOKE_MATHFIELD ok=" + ctx.mathFieldOk
                + " text=" + mathFieldText);

        // Tools 菜单对话框构造与自定义工具栏模型
        try {
            boolean defValid = GfvToolbarConfigModel.isValidDefinition(
                    gui.getToolbarDefinition(), app);
            GfvToolCreationDialog tcd = new GfvToolCreationDialog(app, gui);
            GfvToolManagerDialog tmd = new GfvToolManagerDialog(app, gui);
            GfvToolbarConfigDialog tbcd = new GfvToolbarConfigDialog(app, gui);
            ctx.toolsOk = defValid && tcd.getStage() != null && tmd.getStage() != null
                    && tbcd.getStage() != null && tcd.getStage().isShowing()
                    && tmd.getStage().isShowing() && tbcd.getStage().isShowing();
            gui.getGfvDialogManager().closeAll();
            ctx.log("GFV_SMOKE_TOOLS_DIALOGS ok=" + ctx.toolsOk);
        } catch (Throwable toolsEx) {
            gui.getGfvDialogManager().closeAll();
            toolsEx.printStackTrace();
        }

        // 2D 样式栏点捕捉模式切换
        try {
            int captureBefore = app.getSettings().getEuclidian(1).getPointCapturingMode();
            app.getEuclidianView1().setPointCapturing(
                    EuclidianStyleConstants.POINT_CAPTURING_ON);
            boolean captureSet = app.getSettings().getEuclidian(1)
                    .getPointCapturingMode()
                    == EuclidianStyleConstants.POINT_CAPTURING_ON;
            app.getEuclidianView1().setPointCapturing(captureBefore);
            ctx.stylebarOk = captureSet && gui.getStyleBar() != null;
            ctx.log("GFV_SMOKE_STYLEBAR ok=" + ctx.stylebarOk);
        } catch (Throwable styleEx) {
            styleEx.printStackTrace();
        }
    }

    /**
     * 执行 M6 帮助菜单, 关于对话框与打印预览检查.
     *
     * @throws Exception 快照保存失败
     */
    void runM6MenuAboutPrintChecks() throws Exception {
        // M6 收尾: 关于对话框 (作者/邮箱/架构/图标), 去手册帮助菜单, 打印预览
        List<Menu> menus = gui.getGfvMenuBar().getMenus();
        if (!menus.isEmpty()) {
            Menu help = menus.get(menus.size() - 1);
            String aboutText = app.getLocalization().getMenu("About");
            boolean hasManual = help.getItems().stream()
                    .anyMatch(it -> "Manual".equals(it.getText())
                            || "手册".equals(it.getText()));
            ctx.helpMenuOk = !hasManual && help.getItems().size() == 1
                    && aboutText.equals(help.getItems().get(0).getText());
        }
        Stage aboutDialog = gui.showAbout();
        if (aboutDialog != null) {
            aboutDialog.getScene().getRoot().applyCss();
            aboutDialog.getScene().getRoot().layout();
            ctx.saveSceneSnapshot(aboutDialog.getScene(),
                    new File(input.getAbsolutePath() + ".about.png"));
            ctx.aboutOk = aboutDialog.isShowing();
            aboutDialog.close();
        }
        Stage printDialog = gui.showPrintPreview();
        if (printDialog != null) {
            printDialog.getScene().getRoot().applyCss();
            printDialog.getScene().getRoot().layout();
            ctx.saveSceneSnapshot(printDialog.getScene(),
                    new File(input.getAbsolutePath() + ".print-preview.png"));
            ctx.printDialogOk = printDialog.isShowing();
            printDialog.close();
        }
    }

    /**
     * 执行新窗口创建与关闭检查, 并输出 M6 新窗口汇总行.
     */
    void runNewWindowCheck() {
        // 新窗口: 独立 GfvApp/GfvFrame 窗口可创建并关闭
        GfvFrame secondFrame = gui.openNewWindow();
        if (secondFrame != null) {
            secondFrame.getRoot().applyCss();
            secondFrame.getRoot().layout();
            ctx.newWindowOk = secondFrame.getStage().isShowing()
                    && secondFrame.getScene() != null
                    && secondFrame.getStage().getTitle().startsWith(GfvInfo.APP_NAME);
            secondFrame.markClosing();
            secondFrame.getStage().close();
        }
        ctx.log("GFV_SMOKE_M6 newWindow=" + ctx.newWindowOk
                + " settings3d=" + ctx.settings3dOk + " stl=" + ctx.stlOk
                + " tex=" + ctx.texOk);
    }
}
