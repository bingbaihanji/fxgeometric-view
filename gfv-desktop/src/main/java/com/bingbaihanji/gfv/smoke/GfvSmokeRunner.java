package com.bingbaihanji.gfv.smoke;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoImage;
import com.bingbaihanji.geo.javafx.image.FxPngEncoder;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.GfvInfo;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.GfvPreferences;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.euclidian3d.Gfv3DViewport;
import com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView;
import com.bingbaihanji.gfv.export.GfvStlExporter;
import com.bingbaihanji.gfv.export.GfvTexExportService;
import com.bingbaihanji.gfv.export.GfvTexExportSettings;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * GFV 无人工干预冒烟测试执行器（由 {@code --smokeTest=<input.ggb>} 触发）。
 * <p>
 * 依次验证 2D 绘图、面板/菜单/对话框、输入命令与撤销重做、扩展视图、导出、3D 视图、
 * 网页导出兼容性、M6 收尾能力（关于/打印预览/图片插入/缩略图/多窗口），最后打印
 * {@code GFV_SMOKE_OK} 或 {@code GFV_SMOKE_FAIL} 并退出应用。
 */
public final class GfvSmokeRunner {

    private final GfvApp app;
    private final GfvFrame frame;
    private final File input;

    /**
     * 构造冒烟执行器.
     *
     * @param app 应用
     * @param frame 主窗口
     * @param input 冒烟输入 .ggb 文件
     */
    public GfvSmokeRunner(GfvApp app, GfvFrame frame, File input) {
        this.app = app;
        this.frame = frame;
        this.input = input;
    }

    /**
     * 在 JavaFX 线程启动完整冒烟测试流程.
     */
    public void run() {
        Platform.runLater(() -> {
            boolean loaded = app.loadFile(input);
            GfvGuiManager gui = app.getGfvGuiManager();
            gui.updateGUIafterLoadFile(loaded, false);
            boolean defaultZh = "文件".equals(app.getLocalization().getMenu("File"))
                    && "就绪".equals(com.bingbaihanji.gfv.i18n.I18nUtil.getString("status.ready"));

            int objectCount = app.getKernel().getConstruction().getGeoSetLabelOrder() == null
                    ? 0
                    : app.getKernel().getConstruction().getGeoSetLabelOrder().size();

            boolean painted = false;
            boolean panelsOk = false;
            boolean commandOk = false;
            boolean undoOk = false;
            boolean redoOk = false;
            boolean modeOk = false;
            boolean popupOk = false;
            boolean propsOk = false;
            boolean settingsOk = false;
            boolean inputDialogOk = false;
            int menuCount = 0;
            int toolCount = 0;
            int algebraRows = 0;
            try {
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                EuclidianViewFx view = (EuclidianViewFx) app.getEuclidianView1();
                view.paintNow();
                painted = true;

                File png = new File(input.getAbsolutePath() + ".smoke.png");
                saveSnapshot(view.getCanvas(), png);
                System.out.println("GFV_SMOKE_PNG " + png.getAbsolutePath());

                File windowPng = new File(input.getAbsolutePath() + ".window.png");
                if (frame.getScene() != null) {
                    saveSceneSnapshot(frame.getScene(), windowPng);
                    System.out.println("GFV_SMOKE_WINDOW_PNG " + windowPng.getAbsolutePath());
                }

                menuCount = gui.getGfvMenuBar().getMenus().size();
                toolCount = (int) gui.getGfvToolbar().getChildren().stream()
                        .filter(n -> n instanceof javafx.scene.control.ToggleButton).count();
                algebraRows = gui.getAlgebraView().getRowCount();
                panelsOk = menuCount == 7 && toolCount > 0 && algebraRows > 0;

                // 工具栏模式切换
                app.setMode(com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_POINT,
                        com.bingbaihanji.geo.common.kernel.ModeSetter.TOOLBAR);
                modeOk = app.getMode() == com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_POINT
                        && gui.getGfvToolbar().getSelectedMode()
                                == com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_POINT;
                app.setMoveMode();

                // 右键菜单构建与关闭
                com.bingbaihanji.geo.common.kernel.geos.GeoElement geoA =
                        app.getKernel().lookupLabel("A");
                if (geoA != null) {
                    ArrayList<com.bingbaihanji.geo.common.kernel.geos.GeoElement> sel =
                            new ArrayList<>();
                    sel.add(geoA);
                    app.getSelectionManager().clearSelectedGeos(false);
                    app.getSelectionManager().addSelectedGeo(geoA);
                    gui.showPopupMenu(sel, view, new com.bingbaihanji.geo.common.awt.GPoint(60, 60));
                    gui.closePopups();
                    gui.showDrawingPadPopup(view, new com.bingbaihanji.geo.common.awt.GPoint(60, 60));
                    gui.closePopups();
                    app.getSelectionManager().clearSelectedGeos(false);
                    popupOk = gui.noMenusOpen();
                }

                // 对象属性对话框
                if (geoA != null) {
                    gui.showPropertiesForGeos(java.util.List.of(geoA),
                            com.bingbaihanji.geo.common.main.OptionType.OBJECTS);
                    com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog propsDialog =
                            gui.getLastPropertyDialog();
                    if (propsDialog != null) {
                        propsDialog.getStage().getScene().getRoot().applyCss();
                        propsDialog.getStage().getScene().getRoot().layout();
                        int tabs = propsDialog.getSelector().getTabTitles().size();
                        File propsPng = new File(input.getAbsolutePath() + ".properties.png");
                        saveSceneSnapshot(propsDialog.getStage().getScene(), propsPng);
                        System.out.println("GFV_SMOKE_PROPERTIES_PNG " + propsPng.getAbsolutePath());
                        if (propsDialog.getSelector().getTabTitles().size() > 1) {
                            propsDialog.getSelector().setSelectedTabIndex(1);
                            propsDialog.getStage().getScene().getRoot().applyCss();
                            propsDialog.getStage().getScene().getRoot().layout();
                            File stylePng = new File(input.getAbsolutePath() + ".properties-style.png");
                            saveSceneSnapshot(propsDialog.getStage().getScene(), stylePng);
                            System.out.println("GFV_SMOKE_PROPERTIES_STYLE_PNG " + stylePng.getAbsolutePath());
                        }
                        boolean sameManager = app.getDialogManager() == gui.getGfvDialogManager();
                        propsDialog.close();
                        propsOk = tabs > 0 && sameManager && gui.getOpenPropertyDialogCount() == 0;
                    }
                }

                // 应用设置对话框（Options > Advanced）
                gui.showSettingsDialog(com.bingbaihanji.geo.common.main.OptionType.GLOBAL);
                com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog settingsDialog =
                        gui.getLastPropertyDialog();
                if (settingsDialog != null) {
                    settingsDialog.getStage().getScene().getRoot().applyCss();
                    settingsDialog.getStage().getScene().getRoot().layout();
                    int tabs = settingsDialog.getSelector().getTabTitles().size();
                    File settingsPng = new File(input.getAbsolutePath() + ".settings.png");
                    saveSceneSnapshot(settingsDialog.getStage().getScene(), settingsPng);
                    System.out.println("GFV_SMOKE_SETTINGS_PNG " + settingsPng.getAbsolutePath());
                    settingsDialog.close();
                    settingsOk = tabs >= 2 && gui.getOpenPropertyDialogCount() == 0;
                }

                // 工具数字输入对话框打开与关闭
                gui.getGfvDialogManager().showNumberInputDialog("Test", "Number:", "1", value -> {
                    // 测试仅验证对话框创建与关闭
                });
                inputDialogOk = gui.getGfvDialogManager().getOpenDialogCount() > 0;
                gui.getGfvDialogManager().closeAll();
                inputDialogOk = inputDialogOk
                        && gui.getGfvDialogManager().getOpenDialogCount() == 0;

                // 输入栏命令 + 撤销/重做
                if (loaded) {
                    int before = objectCount;
                    gui.getAlgebraInput().getField().setText("Z=(5,6)");
                    gui.getAlgebraInput().submit();
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    view.paintNow();
                    boolean created = app.getKernel().lookupLabel("Z") != null;
                    int afterCreate = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
                    commandOk = created && afterCreate == before + 1;

                    gui.undo();
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    view.paintNow();
                    int afterUndo = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
                    undoOk = app.getKernel().lookupLabel("Z") == null && afterUndo == before;

                    gui.redo();
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    view.paintNow();
                    int afterRedo = app.getKernel().getConstruction().getGeoSetLabelOrder().size();
                    redoOk = app.getKernel().lookupLabel("Z") != null && afterRedo == before + 1;

                    // 撤销恢复原始构造后再保存往返文件
                    gui.undo();
                }
            } catch (Throwable t) {
                t.printStackTrace();
            }

            File out = new File(input.getAbsolutePath() + ".roundtrip.ggb");
            boolean saved = app.saveFile(out);
            boolean sliderOk = false;
            boolean helpOk = false;
            boolean languageOk = false;
            boolean prefsOk = false;
            boolean sheetOk = false;
            boolean consprotOk = false;
            boolean casOk = false;
            boolean probOk = false;
            boolean statsOk = false;
            boolean keyboardOk = false;
            boolean scriptOk = false;
            boolean exportOk = false;
            boolean drawOk = false;
            boolean viewLangOk = false;
            boolean view3dOk = false;
            boolean pick3dOk = false;
            boolean save3dOk = false;
            boolean reload3dOk = false;
            boolean export2dCompatOk = false;
            boolean export3dCompatOk = false;
            boolean exportTextOk = false;
            boolean aboutOk = false;
            boolean printDialogOk = false;
            boolean settings3dOk = false;
            boolean stlOk = false;
            boolean texOk = false;
            boolean helpMenuOk = false;
            boolean imageOk = false;
            boolean thumbnailOk = false;
            boolean newWindowOk = false;
            boolean worksheetOk = false;
            boolean probXmlOk = false;
            boolean mathFieldOk = false;
            boolean toolsOk = false;
            boolean stylebarOk = false;
            boolean colladaOk = false;
            try {
                // 数值对象（代数区滑块/数值行）与输入帮助面板
                gui.getAlgebraInput().getField().setText("s=2");
                gui.getAlgebraInput().submit();
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                app.getEuclidianView1().repaint();
                sliderOk = loaded && app.getKernel().lookupLabel("s") != null;
                gui.setInputHelpVisible(true);
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                helpOk = gui.isInputHelpVisible()
                        && gui.getInputHelpPanel().getCategoryCount() > 0;
                gui.setInputHelpVisible(false);
                // 公式编辑器 MathField 解析与渲染
                com.bingbaihanji.gfv.gui.algebra.GfvMathField mathField =
                        new com.bingbaihanji.gfv.gui.algebra.GfvMathField(app);
                mathField.parse("x^2+1");
                String mathFieldText = mathField.getText();
                mathFieldOk = mathFieldText != null && !mathFieldText.isEmpty()
                        && mathField.getIcon() != null
                        && mathField.getIcon().getIconWidth() > 0
                        && mathField.getIcon().getIconHeight() > 0;
                System.out.println("GFV_SMOKE_MATHFIELD ok=" + mathFieldOk
                        + " text=" + mathFieldText);
                // Tools 菜单对话框构造与自定义工具栏模型
                try {
                    boolean defValid = com.bingbaihanji.gfv.gui.dialog.GfvToolbarConfigModel
                            .isValidDefinition(gui.getToolbarDefinition(), app);
                    com.bingbaihanji.gfv.gui.dialog.GfvToolCreationDialog tcd =
                            new com.bingbaihanji.gfv.gui.dialog.GfvToolCreationDialog(app, gui);
                    com.bingbaihanji.gfv.gui.dialog.GfvToolManagerDialog tmd =
                            new com.bingbaihanji.gfv.gui.dialog.GfvToolManagerDialog(app, gui);
                    com.bingbaihanji.gfv.gui.dialog.GfvToolbarConfigDialog tbcd =
                            new com.bingbaihanji.gfv.gui.dialog.GfvToolbarConfigDialog(app, gui);
                    toolsOk = defValid && tcd.getStage() != null && tmd.getStage() != null
                            && tbcd.getStage() != null && tcd.getStage().isShowing()
                            && tmd.getStage().isShowing() && tbcd.getStage().isShowing();
                    gui.getGfvDialogManager().closeAll();
                    System.out.println("GFV_SMOKE_TOOLS_DIALOGS ok=" + toolsOk);
                } catch (Throwable toolsEx) {
                    gui.getGfvDialogManager().closeAll();
                    toolsEx.printStackTrace();
                }
                // 2D 样式栏点捕捉模式切换
                try {
                    int captureBefore = app.getSettings().getEuclidian(1).getPointCapturingMode();
                    app.getEuclidianView1().setPointCapturing(
                            com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants
                                    .POINT_CAPTURING_ON);
                    boolean captureSet = app.getSettings().getEuclidian(1)
                            .getPointCapturingMode()
                            == com.bingbaihanji.geo.common.plugin.EuclidianStyleConstants
                                    .POINT_CAPTURING_ON;
                    app.getEuclidianView1().setPointCapturing(captureBefore);
                    stylebarOk = captureSet && gui.getStyleBar() != null;
                    System.out.println("GFV_SMOKE_STYLEBAR ok=" + stylebarOk);
                } catch (Throwable styleEx) {
                    styleEx.printStackTrace();
                }

                // 多语言切换与偏好设置往返
                app.setLanguage("zh-CN");
                boolean langToZh = loaded && "文件".equals(app.getLocalization().getMenu("File"))
                        && gui.getGfvMenuBar().getMenus().size() == 7;
                boolean prefsSaved = GfvPreferences.save(app);
                boolean prefsFilesExist = java.nio.file.Files.exists(GfvPreferences.getPreferencesXmlFile())
                        && java.nio.file.Files.exists(GfvPreferences.getPropertiesFile());
                app.setLanguage("en");
                boolean backEn = "File".equals(app.getLocalization().getMenu("File"))
                        && "Ready".equals(com.bingbaihanji.gfv.i18n.I18nUtil.getString("status.ready"));
                languageOk = defaultZh && langToZh && backEn;
                boolean prefsLoaded = GfvPreferences.load(app);
                boolean langRestored = app.getLocalization().getLanguageTag().startsWith("zh");
                prefsOk = prefsSaved && prefsFilesExist && prefsLoaded && langRestored;
                app.setLanguage("en");

                // ---------------- M4 扩展视图与能力 ----------------
                // 1) 表格（Spreadsheet）
                gui.setShowView(true, GfvApp.VIEW_SPREADSHEET);
                com.bingbaihanji.gfv.gui.view.GfvSpreadsheetView sheet = gui.getSpreadsheetView();
                if (sheet != null) {
                    sheet.setCellInput(0, 0, "=1+2");
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    sheet.getTable().applyCss();
                    sheet.getTable().layout();
                    Object a1 = app.getKernel().lookupLabel("A1");
                    int pastedCells = sheet.pasteTextAt(3, 1, "10\t20\n30\t40");
                    Object b4 = app.getKernel().lookupLabel("B4");
                    Object c5 = app.getKernel().lookupLabel("C5");
                    boolean pasteOk = pastedCells == 4
                            && b4 instanceof com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue b4n
                            && Math.abs(b4n.getDouble() - 10) < 1e-9
                            && c5 instanceof com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue c5n
                            && Math.abs(c5n.getDouble() - 40) < 1e-9;
                    sheetOk = gui.showView(GfvApp.VIEW_SPREADSHEET)
                            && sheet.getRowCount() >= 100 && sheet.getColumnCount() >= 10
                            && a1 instanceof com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue nv1
                            && Math.abs(nv1.getDouble() - 3) < 1e-9 && pasteOk;
                    File sheetPng = new File(input.getAbsolutePath() + ".spreadsheet.png");
                    saveNodeSnapshot(sheet, sheetPng);
                    System.out.println("GFV_SMOKE_SPREADSHEET_PNG " + sheetPng.getAbsolutePath());
                    sheet.setCellInput(1, 0, "1");
                    sheet.setCellInput(2, 0, "2");
                }
                gui.setShowView(false, GfvApp.VIEW_SPREADSHEET);

                // 2) 构图协议（Construction Protocol）
                gui.setShowView(true, GfvApp.VIEW_CONSTRUCTION_PROTOCOL);
                com.bingbaihanji.gfv.gui.view.GfvConstructionProtocolView cp =
                        gui.getGfvConstructionProtocolView();
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                if (cp != null) {
                    cp.getNode().applyCss();
                    ((javafx.scene.Parent) cp.getNode()).layout();
                    cp.firstStep();
                    cp.nextStep();
                    cp.lastStep();
                    String cpHtml = com.bingbaihanji.geo.common.gui.view.consprotocol
                            .ConstructionProtocolView.getHTML(null, app.getLocalization(),
                                    app.getKernel(), cp.getColumns(), true);
                    boolean cpBreakpointOk = false;
                    if (cp.getData() != null && cp.getData().getRowCount() > 0) {
                        var firstRow = cp.getData().getRow(0);
                        var firstGeo = firstRow.getGeo();
                        boolean oldBreak = firstGeo.isConsProtocolBreakpoint();
                        firstGeo.setConsProtocolBreakpoint(!oldBreak);
                        cp.update();
                        boolean toggled = firstGeo.isConsProtocolBreakpoint() != oldBreak;
                        firstGeo.setConsProtocolBreakpoint(oldBreak);
                        cp.update();
                        cpBreakpointOk = toggled;
                    }
                    consprotOk = gui.showView(GfvApp.VIEW_CONSTRUCTION_PROTOCOL)
                            && cp.getRowCount() > 0
                            && gui.getConstructionProtocolView() == cp
                            && cpHtml != null && cpHtml.contains("<table")
                            && cpBreakpointOk;
                    System.out.println("GFV_SMOKE_CONSPROT_HTML ok=" + consprotOk
                            + " htmlLen=" + (cpHtml == null ? 0 : cpHtml.length()));
                    File cpPng = new File(input.getAbsolutePath() + ".construction-protocol.png");
                    saveNodeSnapshot(cp.getNode(), cpPng);
                    System.out.println("GFV_SMOKE_CONSPROT_PNG " + cpPng.getAbsolutePath());
                }
                gui.setShowView(false, GfvApp.VIEW_CONSTRUCTION_PROTOCOL);

                // 3) CAS（Giac）
                gui.setShowView(true, GfvApp.VIEW_CAS);
                com.bingbaihanji.gfv.gui.view.GfvCasView cas = gui.getGfvCasView();
                if (cas != null) {
                    String casNumeric = cas.evaluateInput("2+3");
                    String casFactor = cas.evaluateInput("Factor[x^2-1]");
                    String casAssign = cas.evaluateInput("a=1");
                    String casDependent = cas.evaluateInput("a+1");
                    String casRowRef = cas.evaluateInput("$1+2");
                    com.bingbaihanji.geo.common.kernel.geos.GeoCasCell casCell =
                            app.getKernel().getConstruction().getCasCell(2);
                    boolean casTwinOk = casCell != null && casCell.hasTwinGeo();
                    boolean casDependencyOk = casAssign != null && casDependent != null
                            && "2".equals(casDependent.trim()) && casRowRef != null
                            && "7".equals(casRowRef.trim()) && casTwinOk;
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    cas.applyCss();
                    cas.layout();
                    System.out.println("GFV_SMOKE_CAS_RESULTS " + casNumeric + " | " + casFactor);
                    System.out.println("GFV_SMOKE_CAS_DEPS dep=" + casDependent
                            + " rowRef=" + casRowRef + " twin=" + casTwinOk);
                    casOk = gui.showView(GfvApp.VIEW_CAS) && cas.getRowCount() >= 5
                            && casNumeric != null && casNumeric.trim().equals("5")
                            && casFactor != null && !casFactor.startsWith("Error")
                            && !casFactor.equalsIgnoreCase("undefined")
                            && casDependencyOk;
                    File casPng = new File(input.getAbsolutePath() + ".cas.png");
                    saveNodeSnapshot(cas, casPng);
                    System.out.println("GFV_SMOKE_CAS_PNG " + casPng.getAbsolutePath());
                }
                gui.setShowView(false, GfvApp.VIEW_CAS);

                // 4) 概率计算器
                gui.setShowView(true, GfvApp.VIEW_PROBABILITY_CALCULATOR);
                com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorView prob =
                        gui.getGfvProbabilityView();
                if (prob != null) {
                    prob.selectDistribution(
                            com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.NORMAL);
                    prob.setModeForTest(0);
                    prob.setBoundsForTest(-1, 1);
                    double intervalProb = prob.getLastProbability();
                    prob.setBoundaryValue(false, -1.5);
                    double movedProb = prob.getLastProbability();
                    boolean dragOk = Math.abs(movedProb - intervalProb) > 0.01;
                    prob.setBoundaryValue(false, -1.0);
                    // 概率表格 (离散分布)
                    prob.selectDistribution(
                            com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.BINOMIAL);
                    prob.setModeForTest(0);
                    prob.setBoundsForTest(2, 4);
                    int tableRows = prob.getProbabilityTableRowCount();
                    double tableSum = 0;
                    for (int i = 0; i < tableRows; i++) {
                        tableSum += prob.getProbabilityTableProbability(i);
                    }
                    int highlightedRows = prob.getProbabilityTableHighlightedCount();
                    boolean tableOk = tableRows >= 2 && Math.abs(tableSum - 1.0) < 1e-6
                            && highlightedRows == 3;
                    boolean discreteExportOk = prob.exportToGraphicsView();
                    // 统计子页: Z 检验与卡方检验
                    com.bingbaihanji.gfv.gui.view.GfvStatisticsCalculator statCalc =
                            prob.getStatisticsCalculator();
                    statCalc.setZMeanTestForTest(0, 1, 25, 0);
                    double statP = statCalc.getStatisticsCollection().P;
                    double statZ = statCalc.getStatisticsCollection().testStat;
                    String statText = statCalc.getResultText();
                    statCalc.setChiSquareTestForTest(new double[][] {{10, 20}, {30, 40}});
                    double chiDf = statCalc.getStatisticsCollection().df;
                    double chiStat = statCalc.getStatisticsCollection().testStat;
                    boolean probStatsOk = Math.abs(statP - 1.0) < 1e-6 && Math.abs(statZ) < 1e-9
                            && statText != null && !statText.isEmpty()
                            && Math.abs(chiDf - 1.0) < 1e-9
                            && Math.abs(chiStat - 0.7936507936507937) < 1e-4;
                    // 导出到绘图区 (恢复正态分布)
                    prob.selectDistribution(
                            com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist.NORMAL);
                    prob.setBoundsForTest(-1, 1);
                    boolean probExportOk = prob.exportToGraphicsView();
                    com.bingbaihanji.geo.common.io.XMLStringBuilder probXml =
                            new com.bingbaihanji.geo.common.io.XMLStringBuilder();
                    com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorXml.write(probXml,
                            app.getSettings().getProbCalcSettings());
                    String probXmlText = probXml.toString();
                    probXmlOk = probXmlText.contains("<probabilityCalculator")
                            && probXmlText.contains("<distribution")
                            && probXmlText.contains("<interval");
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    prob.applyCss();
                    prob.layout();
                    prob.redrawPlot();
                    probOk = gui.showView(GfvApp.VIEW_PROBABILITY_CALCULATOR)
                            && Math.abs(intervalProb - 0.682689) < 0.002 && dragOk
                            && tableOk && probStatsOk && probExportOk && discreteExportOk
                            && probXmlOk;
                    System.out.println("GFV_SMOKE_PROB_RESULT " + intervalProb + " | "
                            + prob.getResultText());
                    System.out.println("GFV_SMOKE_PROB_TABLE rows=" + tableRows + " sum="
                            + tableSum + " highlighted=" + highlightedRows);
                    System.out.println("GFV_SMOKE_PROB_STATS p=" + statP + " z=" + statZ + " chiDf="
                            + chiDf + " chiStat=" + chiStat + " textLen=" + statText.length());
                    System.out.println("GFV_SMOKE_PROB_EXPORT ok=" + probExportOk
                            + " discreteOk=" + discreteExportOk + " xml=" + probXmlOk);
                    File probPng = new File(input.getAbsolutePath() + ".probability.png");
                    saveNodeSnapshot(prob, probPng);
                    System.out.println("GFV_SMOKE_PROBABILITY_PNG " + probPng.getAbsolutePath());
                }
                gui.setShowView(false, GfvApp.VIEW_PROBABILITY_CALCULATOR);

                // 5) 数据分析
                gui.setShowView(true, GfvApp.VIEW_DATA_ANALYSIS);
                com.bingbaihanji.gfv.gui.view.GfvDataAnalysisView stats = gui.getGfvDataAnalysisView();
                if (stats != null) {
                    stats.analyzeColumn(0);
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    stats.applyCss();
                    stats.layout();
                    statsOk = gui.showView(GfvApp.VIEW_DATA_ANALYSIS)
                            && stats.getStatsCount() >= 3
                            && Math.abs(stats.getStatsMean() - 2.0) < 1e-9
                            && Math.abs(stats.getStatsVariance() - 1.0) < 1e-9
                            && Math.abs(stats.getStatsRange() - 2.0) < 1e-9;
                    System.out.println("GFV_SMOKE_STATS n=" + stats.getStatsCount()
                            + " mean=" + stats.getStatsMean());
                    File statsPng = new File(input.getAbsolutePath() + ".data-analysis.png");
                    saveNodeSnapshot(stats, statsPng);
                    System.out.println("GFV_SMOKE_DATA_ANALYSIS_PNG " + statsPng.getAbsolutePath());
                }
                gui.setShowView(false, GfvApp.VIEW_DATA_ANALYSIS);

                // 6) 虚拟键盘
                gui.setVirtualKeyboardVisible(true);
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                keyboardOk = gui.isVirtualKeyboardVisible()
                        && gui.getVirtualKeyboard() != null
                        && gui.getVirtualKeyboard().getKeyButtonCount() > 0;
                if (gui.getVirtualKeyboard() != null) {
                    gui.getVirtualKeyboard().selectMathMode();
                    keyboardOk = keyboardOk && gui.getVirtualKeyboard().getKeyButtonCount() > 0;
                }
                gui.setVirtualKeyboardVisible(false);

                // 7) 脚本与 GgbAPI
                boolean jsManager = app.getScriptManager() instanceof com.bingbaihanji.gfv.script.GfvScriptManager;
                try {
                    app.evalJavaScript(app, "ggbApplet.evalCommand('K=(2,3)');", null);
                } catch (Throwable t) {
                    t.printStackTrace();
                }
                boolean ggbApiOk = false;
                try {
                    ggbApiOk = app.getGgbApi().evalCommand("L=(1,1)")
                            && app.getKernel().lookupLabel("L") != null;
                } catch (Throwable t) {
                    t.printStackTrace();
                }
                scriptOk = jsManager && app.getKernel().lookupLabel("K") != null && ggbApiOk;

                // 8) 图形导出 PNG / SVG / PDF
                com.bingbaihanji.gfv.euclidian.EuclidianViewFx ev =
                        (com.bingbaihanji.gfv.euclidian.EuclidianViewFx) app.getEuclidianView1();
                ev.paintNow();
                File expPng = new File(input.getAbsolutePath() + ".export.png");
                File expSvg = new File(input.getAbsolutePath() + ".export.svg");
                File expPdf = new File(input.getAbsolutePath() + ".export.pdf");
                boolean pngExported = com.bingbaihanji.gfv.export.GfvExportService
                        .exportPng(expPng, ev, 1.0);
                boolean svgExported = com.bingbaihanji.gfv.export.GfvExportService
                        .exportSvg(expSvg, ev, 1.0);
                boolean pdfExported = com.bingbaihanji.gfv.export.GfvExportService
                        .exportPdf(expPdf, ev, 1.0);
                boolean svgVector = false;
                boolean pdfVector = false;
                try {
                    String svgText = Files.readString(expSvg.toPath(),
                            java.nio.charset.StandardCharsets.UTF_8);
                    svgVector = svgText.contains("<svg") && svgText.contains("<path");
                    byte[] pdfBytes = Files.readAllBytes(expPdf.toPath());
                    com.itextpdf.text.pdf.PdfReader pdfReader =
                            new com.itextpdf.text.pdf.PdfReader(pdfBytes);
                    try {
                        String stream = new String(pdfReader.getPageContent(1),
                                java.nio.charset.StandardCharsets.ISO_8859_1);
                        boolean hasPathOp = false;
                        boolean hasPaintOp = false;
                        for (String token : stream.split("\\s+")) {
                            if ("m".equals(token) || "l".equals(token) || "c".equals(token)) {
                                hasPathOp = true;
                            }
                            if ("S".equals(token) || "f".equals(token) || "f*".equals(token)
                                    || "B".equals(token)) {
                                hasPaintOp = true;
                            }
                        }
                        pdfVector = hasPathOp && hasPaintOp;
                    } finally {
                        pdfReader.close();
                    }
                } catch (Exception ex) {
                    System.out.println("GFV_SMOKE_EXPORT_CHECK_ERROR " + ex);
                }
                exportOk = pngExported && svgExported && pdfExported
                        && expPng.length() > 0 && expSvg.length() > 0 && expPdf.length() > 0
                        && svgVector && pdfVector;
                System.out.println("GFV_SMOKE_EXPORT png=" + expPng.length() + " svg="
                        + expSvg.length() + " pdf=" + expPdf.length() + " svgVector=" + svgVector
                        + " pdfVector=" + pdfVector);
                try {
                    File wsFile = new File(input.getAbsolutePath() + ".worksheet.html");
                    boolean wsExported = com.bingbaihanji.gfv.export.GfvWorksheetExporter
                            .exportHtml(app, wsFile, "Worksheet above", "Worksheet below");
                    String wsText = Files.exists(wsFile.toPath())
                            ? Files.readString(wsFile.toPath(),
                                    java.nio.charset.StandardCharsets.UTF_8)
                            : "";
                    worksheetOk = wsExported && wsText.contains("deployggb.js")
                            && wsText.contains("ggbBase64")
                            && wsText.contains("Worksheet above")
                            && wsText.contains("Worksheet below");
                    System.out.println("GFV_SMOKE_WORKSHEET ok=" + worksheetOk
                            + " bytes=" + wsFile.length());
                } catch (Exception wsEx) {
                    System.out.println("GFV_SMOKE_WORKSHEET_ERROR " + wsEx);
                }

                // 9) 鼠标绘制事件回归: 拖拽创建模式在按下时提前 release 事件, 不应再触发 NPE
                try {
                    ev.paintNow();
                    app.getSelectionManager().clearSelectedGeos(false);
                    app.setMode(com.bingbaihanji.geo.common.euclidian.EuclidianConstants.MODE_SEGMENT,
                            com.bingbaihanji.geo.common.kernel.ModeSetter.TOOLBAR);
                    int px = (int) Math.max(20, ev.getCanvas().getWidth() / 2);
                    int py = (int) Math.max(20, ev.getCanvas().getHeight() / 2);
                    javafx.scene.input.MouseEvent press = new javafx.scene.input.MouseEvent(
                            javafx.scene.input.MouseEvent.MOUSE_PRESSED, px, py, px, py,
                            javafx.scene.input.MouseButton.PRIMARY, 1,
                            false, false, false, false, true, false, false, false, false, true, null);
                    javafx.scene.input.MouseEvent release = new javafx.scene.input.MouseEvent(
                            javafx.scene.input.MouseEvent.MOUSE_RELEASED, px, py, px, py,
                            javafx.scene.input.MouseButton.PRIMARY, 1,
                            false, false, false, false, false, false, false, false, false, true, null);
                    com.bingbaihanji.gfv.euclidian.EuclidianControllerFx ec =
                            (com.bingbaihanji.gfv.euclidian.EuclidianControllerFx) ev
                                    .getEuclidianController();
                    ec.mousePressed(press);
                    ec.mouseReleased(release);
                    drawOk = true;
                } catch (Throwable t) {
                    com.bingbaihanji.geo.common.util.debug.Log.debug(t);
                    drawOk = false;
                } finally {
                    app.setMoveMode();
                }

                // 10) 扩展视图打开状态下切换语言, 校验页签标题刷新与文案更新不抛异常
                gui.setShowView(true, GfvApp.VIEW_SPREADSHEET);
                gui.setShowView(true, GfvApp.VIEW_CONSTRUCTION_PROTOCOL);
                gui.setShowView(true, GfvApp.VIEW_CAS);
                gui.setShowView(true, GfvApp.VIEW_PROBABILITY_CALCULATOR);
                gui.setShowView(true, GfvApp.VIEW_DATA_ANALYSIS);
                gui.setShowView(true, GfvApp.VIEW_EUCLIDIAN3D);
                app.setLanguage("zh-CN");
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                viewLangOk = "数据区".equals(gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_SPREADSHEET))
                        && "作图过程".equals(gui.getGfvLayout()
                                .getExtraViewTitle(GfvApp.VIEW_CONSTRUCTION_PROTOCOL))
                        && "CAS 计算器".equals(gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_CAS))
                        && "概率计算器".equals(gui.getGfvLayout()
                                .getExtraViewTitle(GfvApp.VIEW_PROBABILITY_CALCULATOR))
                        && "数据分析".equals(gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_DATA_ANALYSIS))
                        && "3D绘图区".equals(gui.getGfvLayout()
                                .getExtraViewTitle(GfvApp.VIEW_EUCLIDIAN3D))
                        && "就绪".equals(gui.getGfvLayout().getStatusLabel().getText());
                File i18nPng = new File(input.getAbsolutePath() + ".i18n-window.png");
                saveSceneSnapshot(frame.getScene(), i18nPng);
                System.out.println("GFV_SMOKE_I18N_PNG " + i18nPng.getAbsolutePath());
                app.setLanguage("en");

                // 11) M5 3D 绘图区: ZONEM OpenGL 渲染、3D 对象、GPU 拾取、截图与 3D .ggb 往返
                gui.setShowView(true, GfvApp.VIEW_EUCLIDIAN3D);
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView view3d =
                        gui.getGfvEuclidian3DView();
                com.bingbaihanji.gfv.euclidian3d.Gfv3DViewport vp3d =
                        view3d == null ? null : view3d.getViewport();
                if (view3d != null && vp3d != null) {
                    String[] cmds3d = {
                        "P3=(0,0,0)", "Q3=(1,0.5,0)", "R3=(1,1,0)", "cube3=Cube(P3,Q3,R3)",
                        "sph3=Sphere((3,0,2),1)", "seg3=Segment((0,0,0),(2,2,2))",
                        "cir3=Circle((0,0,0),1.5)",
                        "HF1=(1,0,0)", "HF2=(3,0,0)", "HP=(2,1,0)",
                        "hyp3=Hyperbola(HF1,HF2,HP)",
                        "PF=(0,1,0)", "LD1=(0,-1,0)", "LD2=(1,-1,0)",
                        "dl=Line(LD1,LD2)", "par3=Parabola(PF,dl)"
                    };
                    for (String c : cmds3d) {
                        try {
                            app.getKernel().getAlgebraProcessor().processAlgebraCommand(c, false);
                        } catch (Throwable t) {
                            t.printStackTrace();
                        }
                    }
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    view3d.rebuildNow();
                    boolean firstFrame3d = vp3d.waitForFirstFrame(5000);
                    File png3d = new File(input.getAbsolutePath() + ".3d.png");
                    boolean captured3d = vp3d.captureToPng(png3d, 5000);
                    int nonBg3d = countNonBackgroundPixels(png3d);
                    System.out.println("GFV_SMOKE_3D first=" + firstFrame3d + " frames="
                            + vp3d.getFrameCount() + " objects=" + view3d.getSnapshotObjectCount()
                            + " labels=" + view3d.getLabelCount() + " pickable="
                            + view3d.getPickableCount() + " uploaded=" + vp3d.getRenderedObjectCount()
                            + " drawCalls=" + vp3d.getLastDrawCalls() + " glFailures="
                            + vp3d.getGlFailureCount() + " pngNonBg=" + nonBg3d);
                    view3dOk = firstFrame3d && captured3d && nonBg3d > 1000
                            && view3d.getSnapshotObjectCount() >= 5 && view3d.getLabelCount() > 0
                            && vp3d.getFrameCount() > 0 && vp3d.getRenderedObjectCount() > 0
                            && vp3d.getLastDrawCalls() > 0 && vp3d.getGlFailureCount() == 0
                            && gui.showView(GfvApp.VIEW_EUCLIDIAN3D);
                    // GPU 拾取球面中心投影点
                    double[] pickScreen3d = vp3d.requestPickAtGeoPoint(3, 0, 2);
                    boolean picked3d = vp3d.awaitPick(4000);
                    int pickId3d = vp3d.getLastPickId();
                    String pickedLabel3d = view3d.getGeoLabelForPickId(pickId3d);
                    System.out.println("GFV_SMOKE_3D_PICK screen="
                            + (pickScreen3d == null ? "null" : pickScreen3d[0] + "," + pickScreen3d[1])
                            + " picked=" + picked3d + " id=" + pickId3d + " label="
                            + pickedLabel3d);
                    pick3dOk = picked3d && pickId3d > 0 && "sph3".equals(pickedLabel3d);
                    // 3D 保存与 XML 校验
                    File out3d = new File(input.getAbsolutePath() + ".3d.roundtrip.ggb");
                    boolean saved3d = app.saveFile(out3d);
                    boolean xml3d = zipFileContains(out3d, "geogebra.xml", "euclidianView3D")
                            && zipFileContains(out3d, "geogebra.xml", "point3d");
                    save3dOk = saved3d && xml3d && out3d.length() > 0;
                    // 重载 3D 文件
                    boolean reloaded3d = app.loadFile(out3d);
                    gui.updateGUIafterLoadFile(reloaded3d, false);
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    view3d.rebuildNow();
                    boolean reloadedSph = app.getKernel().lookupLabel("sph3") != null;
                    // 强制渲染一帧重载后的场景快照, 并验证 GL 网格已上传
                    File png3dReload = new File(input.getAbsolutePath() + ".3d-reload.png");
                    boolean reloadCaptured = vp3d.captureToPng(png3dReload, 5000);
                    reload3dOk = reloaded3d && reloadedSph && reloadCaptured
                            && view3d.getSnapshotObjectCount() >= 5
                            && vp3d.getRenderedObjectCount() > 0;
                    System.out.println("GFV_SMOKE_3D_FILE saved=" + saved3d + " xml=" + xml3d
                            + " reloaded=" + reloaded3d + " sph=" + reloadedSph
                            + " snapshotObj=" + view3d.getSnapshotObjectCount());
                    File png3dFinal = new File(input.getAbsolutePath() + ".3d-window.png");
                    saveSceneSnapshot(frame.getScene(), png3dFinal);
                    System.out.println("GFV_SMOKE_3D_PNG " + png3dFinal.getAbsolutePath());
                }

                // 12) 兼容 web Classic 3D 导出文件: EV2 映射到 EV1 2D 视图, 自动打开 3D,
                // 渲染参数曲面 GeoSurfaceCartesian3D 与绝对定位 LaTeX 文本
                File fixture = new File(input.getParentFile(), "3d-surface-export.ggb");
                try (java.io.InputStream in = getClass()
                        .getResourceAsStream("/gfv/samples/3d-surface-export.ggb")) {
                    if (in != null) {
                        java.nio.file.Files.copy(in, fixture.toPath(),
                                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }
                }
                boolean loadedExport = fixture.exists() && gui.loadFile(fixture, false);
                frame.getRoot().applyCss();
                frame.getRoot().layout();
                GfvEuclidian3DView exportView = gui.getGfvEuclidian3DView();
                Gfv3DViewport exportVp = exportView == null ? null : exportView.getViewport();
                EuclidianViewFx evExport = (EuclidianViewFx) app.getEuclidianView1();
                evExport.paintNow();
                double ev1Scale = app.getSettings().getEuclidian(1).getXscale();
                boolean drawableF = app.getKernel().lookupLabel("f") != null
                        && evExport.getDrawableFor(app.getKernel().lookupLabel("f")) != null;
                boolean drawableA = app.getKernel().lookupLabel("a") != null
                        && evExport.getDrawableFor(app.getKernel().lookupLabel("a")) != null;
                export2dCompatOk = loadedExport && gui.getGfvLayout().isGraphicsViewVisible()
                        && !gui.isAlgebraViewVisible()
                        && Math.abs(ev1Scale - 11.06668462319021) < 0.2
                        && drawableF && drawableA;
                if (exportView != null && exportVp != null) {
                    exportView.applyViewSettingsFromStore();
                    exportView.rebuildNow();
                    boolean titleLabel = exportView.containsLabelText("Solid of Revolution");
                    boolean volumeLabel = exportView.containsLabelText("Volume");
                    GeoElement boolI = app.getKernel().lookupLabel("i");
                    boolean hiddenVolume = false;
                    if (boolI instanceof com.bingbaihanji.geo.common.kernel.geos.GeoBoolean geoBool) {
                        geoBool.setValue(false);
                        geoBool.updateCascade();
                        exportView.rebuildNow();
                        hiddenVolume = !exportView.containsLabelText("Volume");
                        geoBool.setValue(true);
                        geoBool.updateCascade();
                        exportView.rebuildNow();
                    }
                    boolean restoredVolume = exportView.containsLabelText("Volume");
                    File pngExport = new File(input.getAbsolutePath() + ".3d-export.png");
                    boolean capturedExport = exportVp.captureToPng(pngExport, 5000);
                    int nonBgExport = countNonBackgroundPixels(pngExport);
                    File pngWindowExport = new File(input.getAbsolutePath() + ".3d-export-window.png");
                    saveSceneSnapshot(frame.getScene(), pngWindowExport);
                    System.out.println("GFV_SMOKE_3D_EXPORT loaded=" + loadedExport
                            + " show3d=" + gui.showView(GfvApp.VIEW_EUCLIDIAN3D)
                            + " algebraHidden=" + !gui.isAlgebraViewVisible()
                            + " ev1Scale=" + ev1Scale + " drawableF=" + drawableF
                            + " drawableA=" + drawableA + " snap="
                            + exportView.getSnapshotObjectCount() + " labels="
                            + exportView.getLabelCount() + " pickable="
                            + exportView.getPickableCount() + " title=" + titleLabel
                            + " volume=" + volumeLabel + " hiddenVolume=" + hiddenVolume
                            + " restoredVolume=" + restoredVolume + " captured="
                            + capturedExport + " nonBg=" + nonBgExport);
                    export3dCompatOk = gui.showView(GfvApp.VIEW_EUCLIDIAN3D)
                            && exportView.getSnapshotObjectCount() >= 4
                            && exportView.getPickableCount() >= 1 && capturedExport
                            && nonBgExport > 1000 && exportVp.getGlFailureCount() == 0;
                    exportTextOk = titleLabel && volumeLabel && hiddenVolume
                            && restoredVolume;
                }

                // 13) M6 收尾: 关于对话框(作者/邮箱/架构/图标), 去手册帮助菜单, 打印预览(FX PrinterJob), 图片插入与缩略图
                try {
                    java.util.List<javafx.scene.control.Menu> menus = gui.getGfvMenuBar().getMenus();
                    if (!menus.isEmpty()) {
                        javafx.scene.control.Menu help = menus.get(menus.size() - 1);
                        String aboutText = app.getLocalization().getMenu("About");
                        boolean hasManual = help.getItems().stream()
                                .anyMatch(it -> "Manual".equals(it.getText())
                                        || "手册".equals(it.getText()));
                        helpMenuOk = !hasManual && help.getItems().size() == 1
                                && aboutText.equals(help.getItems().get(0).getText());
                    }
                    Stage aboutDialog = gui.showAbout();
                    if (aboutDialog != null) {
                        aboutDialog.getScene().getRoot().applyCss();
                        aboutDialog.getScene().getRoot().layout();
                        saveSceneSnapshot(aboutDialog.getScene(),
                                new File(input.getAbsolutePath() + ".about.png"));
                        aboutOk = aboutDialog.isShowing();
                        aboutDialog.close();
                    }
                    Stage printDialog = gui.showPrintPreview();
                    if (printDialog != null) {
                        printDialog.getScene().getRoot().applyCss();
                        printDialog.getScene().getRoot().layout();
                        saveSceneSnapshot(printDialog.getScene(),
                                new File(input.getAbsolutePath() + ".print-preview.png"));
                        printDialogOk = printDialog.isShowing();
                        printDialog.close();
                    }

                    // Options -> Advanced 在 3D 视图打开时应正常构造 3D 设置页签 (避免空 view NPE)
                    com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog settings3d =
                            gui.showSettingsDialog(com.bingbaihanji.geo.common.main.OptionType.GLOBAL);
                    if (settings3d != null) {
                        java.util.List<String> tabs = settings3d.getSelector().getTabTitles();
                        String title3d = app.getLocalization().getMenu("GraphicsView3D");
                        int index3d = tabs.indexOf(title3d);
                        if (index3d >= 0) {
                            settings3d.getSelector().setSelectedTabIndex(index3d);
                        }
                        settings3d.getStage().getScene().getRoot().applyCss();
                        settings3d.getStage().getScene().getRoot().layout();
                        saveSceneSnapshot(settings3d.getStage().getScene(),
                                new File(input.getAbsolutePath() + ".settings-3d.png"));
                        boolean had3d = index3d >= 0;
                        settings3d.close();
                        settings3dOk = had3d && gui.getOpenPropertyDialogCount() == 0
                                && gui.showView(GfvApp.VIEW_EUCLIDIAN3D);
                        // 通过 3D 设置对象切换网格/投影/颜色, 验证属性设置变化会触发场景重建
                        if (app.getSettings().getEuclidian(-1)
                                instanceof com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D s3d) {
                            boolean gridBefore = s3d.getShowGrid();
                            s3d.showGrid(!gridBefore);
                            boolean gridApplied = s3d.getShowGrid() != gridBefore;
                            s3d.showGrid(gridBefore);
                            int projectionBefore = s3d.getProjection();
                            s3d.setProjection(
                                    com.bingbaihanji.geo.common.euclidian3D.EuclidianView3DInterface
                                            .PROJECTION_PERSPECTIVE);
                            boolean perspectiveApplied = exportVp != null
                                    && !exportVp.isOrthographic();
                            s3d.setProjection(
                                    com.bingbaihanji.geo.common.euclidian3D.EuclidianView3DInterface
                                            .PROJECTION_ORTHOGRAPHIC);
                            boolean orthographicApplied = exportVp != null
                                    && exportVp.isOrthographic();
                            s3d.setProjection(projectionBefore);
                            GColor bgBefore = s3d.getBackground();
                            s3d.setBackground(GColor.newColorRGB(0x102030));
                            boolean backgroundApplied = s3d.getBackground() != null
                                    && s3d.getBackground().getRed() == 0x10;
                            s3d.setBackground(bgBefore);
                            boolean coloredBefore = s3d.getHasColoredAxes();
                            s3d.setHasColoredAxes(!coloredBefore);
                            boolean axesColorApplied = s3d.getHasColoredAxes() != coloredBefore;
                            s3d.setHasColoredAxes(coloredBefore);
                            boolean clippingBefore = s3d.showClippingCube();
                            s3d.setShowClippingCube(!clippingBefore);
                            boolean clippingApplied = s3d.showClippingCube() != clippingBefore;
                            s3d.setShowClippingCube(clippingBefore);
                            boolean angleApplied = false;
                            if (exportVp != null) {
                                double aBefore = exportVp.getPoseAngleA();
                                double bBefore = exportVp.getPoseAngleB();
                                exportVp.setViewRotationAngles(30.0, 20.0);
                                angleApplied = Math.abs(exportVp.getPoseAngleA() - 30.0) < 1e-6
                                        && Math.abs(exportVp.getPoseAngleB() - 20.0) < 1e-6;
                                exportVp.setViewRotationAngles(aBefore, bBefore);
                            }
                            settings3dOk = settings3dOk && gridApplied && perspectiveApplied
                                    && orthographicApplied && backgroundApplied
                                    && axesColorApplied && clippingApplied && angleApplied
                                    && exportView.getSnapshotObjectCount() >= 4;
                        } else {
                            settings3dOk = false;
                        }

                        // 3D STL 导出: 当前 3D 场景快照可写出 ASCII STL
                        try {
                            exportView.rebuildNow();
                            File stlFile = new File(input.getAbsolutePath() + ".3d.stl");
                            boolean stlExported = GfvStlExporter.export(
                                    exportView.getCurrentSnapshot(), stlFile, 1.0);
                            String stlText = Files.exists(stlFile.toPath())
                                    ? Files.readString(stlFile.toPath()) : "";
                            stlOk = stlExported && stlText.startsWith("solid geogebra")
                                    && stlText.contains("facet normal")
                                    && stlText.endsWith("endsolid geogebra\n");
                        } catch (Throwable t) {
                            t.printStackTrace();
                        }
                        // 3D COLLADA 导出
                        try {
                            File daeFile = new File(input.getAbsolutePath() + ".3d.dae");
                            boolean daeExported = com.bingbaihanji.gfv.export.GfvColladaExporter
                                    .export(exportView.getCurrentSnapshot(), daeFile, 1.0);
                            String daeText = Files.exists(daeFile.toPath())
                                    ? Files.readString(daeFile.toPath(),
                                            java.nio.charset.StandardCharsets.UTF_8)
                                    : "";
                            colladaOk = daeExported && daeText.contains("<COLLADA")
                                    && daeText.contains("<library_geometries")
                                    && daeText.contains("</COLLADA>");
                            System.out.println("GFV_SMOKE_COLLADA ok=" + colladaOk
                                    + " bytes=" + daeFile.length());
                        } catch (Throwable t) {
                            t.printStackTrace();
                        }

                        // PSTricks / PGF/TikZ 矢量导出与对话框
                        try {
                            EuclidianViewFx view2d = (EuclidianViewFx) app.getEuclidianView1();
                            GfvTexExportSettings pstSettings = new GfvTexExportSettings(false,
                                    view2d.getXmin(), view2d.getXmax(), view2d.getYmin(),
                                    view2d.getYmax());
                            String pstCode = GfvTexExportService.generatePstricks(app, pstSettings);
                            GfvTexExportSettings pgfSettings = new GfvTexExportSettings(true,
                                    view2d.getXmin(), view2d.getXmax(), view2d.getYmin(),
                                    view2d.getYmax());
                            String pgfCode = GfvTexExportService.generatePgf(app, pgfSettings);
                            String pstFile = GfvTexExportService.prepareTextForFile(pstCode);
                            boolean pstValid = pstCode != null && pstCode.contains("\\documentclass")
                                    && pstCode.contains("\\begin{pspicture")
                                    && pstFile.contains("\\usepackage[utf8]{inputenc}");
                            boolean pgfValid = pgfCode != null && pgfCode.contains("\\documentclass")
                                    && pgfCode.contains("\\begin{tikzpicture}");
                            gui.showPSTricksExport();
                            boolean pstDialogOpen = gui.getGfvDialogManager().getOpenDialogCount() > 0;
                            gui.getGfvDialogManager().closeAll();
                            gui.showPGFExport();
                            boolean pgfDialogOpen = gui.getGfvDialogManager().getOpenDialogCount() > 0;
                            gui.getGfvDialogManager().closeAll();
                            texOk = pstValid && pgfValid && pstDialogOpen && pgfDialogOpen
                                    && gui.getGfvDialogManager().getOpenDialogCount() == 0;
                            System.out.println("GFV_SMOKE_TEX pstLen=" + (pstCode == null ? -1
                                    : pstCode.length()) + " pgfLen=" + (pgfCode == null ? -1
                                    : pgfCode.length()) + " dialogs=" + pstDialogOpen + "/"
                                    + pgfDialogOpen);
                        } catch (Throwable t) {
                            t.printStackTrace();
                        }
                    }

                    // 图片插入: 生成测试图像并验证 GeoImage、绘图与 .ggb 内嵌图片/缩略图
                    WritableImage testImage = new WritableImage(48, 32);
                    PixelWriter writer = testImage.getPixelWriter();
                    for (int yy = 0; yy < 32; yy++) {
                        for (int xx = 0; xx < 48; xx++) {
                            writer.setColor(xx, yy, Color.rgb((xx * 5) % 256, (yy * 7) % 256, 120));
                        }
                    }
                    boolean inserted = gui.insertImage(testImage, "smoke-image.png");
                    GeoImage insertedImage = null;
                    for (GeoElement geo : app.getKernel().getConstruction().getGeoSetLabelOrder()) {
                        if (geo instanceof GeoImage geoImage) {
                            insertedImage = geoImage;
                            break;
                        }
                    }
                    evExport.paintNow();
                    boolean fillReady = insertedImage != null && insertedImage.getFillImage() != null
                            && insertedImage.getFillImage().getWidth() == 48
                            && insertedImage.getFillImage().getHeight() == 32
                            && evExport.getDrawableFor(insertedImage) != null;
                    File imageOut = new File(input.getAbsolutePath() + ".image.ggb");
                    boolean imageSaved = app.saveFile(imageOut);
                    boolean zipHasImage = zipFileHasEntryEndingWith(imageOut, "smoke-image.png");
                    // 重新加载含图片的 .ggb, 验证内嵌图片能恢复为可绘制的 MyImageFx
                    boolean imageReloaded = gui.loadFile(imageOut, false);
                    GeoImage reloadedImage = null;
                    for (GeoElement geo : app.getKernel().getConstruction().getGeoSetLabelOrder()) {
                        if (geo instanceof GeoImage geoImage) {
                            reloadedImage = geoImage;
                            break;
                        }
                    }
                    frame.getRoot().applyCss();
                    frame.getRoot().layout();
                    evExport.paintNow();
                    boolean reloadFill = reloadedImage != null
                            && reloadedImage.getFillImage() != null
                            && reloadedImage.getFillImage().getWidth() == 48
                            && evExport.getDrawableFor(reloadedImage) != null;
                    System.out.println("GFV_SMOKE_M6 helpMenu=" + helpMenuOk + " about="
                            + aboutOk + " printDialog=" + printDialogOk + " inserted="
                            + inserted + " fill=" + fillReady + " imageSaved=" + imageSaved
                            + " zipImage=" + zipHasImage + " imageReloaded=" + imageReloaded
                            + " reloadFill=" + reloadFill + " thumbnail="
                            + zipFileHasEntry(out, "geogebra_thumbnail.png"));
                    imageOk = inserted && fillReady && imageSaved && zipHasImage
                            && imageReloaded && reloadFill;
                    thumbnailOk = zipFileHasEntry(out, "geogebra_thumbnail.png");

                    // 新窗口: 独立 GfvApp/GfvFrame 窗口可创建并关闭
                    GfvFrame secondFrame = gui.openNewWindow();
                    if (secondFrame != null) {
                        secondFrame.getRoot().applyCss();
                        secondFrame.getRoot().layout();
                        newWindowOk = secondFrame.getStage().isShowing()
                                && secondFrame.getScene() != null
                                && secondFrame.getStage().getTitle().startsWith(GfvInfo.APP_NAME);
                        secondFrame.markClosing();
                        secondFrame.getStage().close();
                    }
                    System.out.println("GFV_SMOKE_M6 newWindow=" + newWindowOk
                            + " settings3d=" + settings3dOk + " stl=" + stlOk
                            + " tex=" + texOk);
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            } catch (Throwable t) {
                t.printStackTrace();
            }
            System.out.println("GFV_SMOKE loaded=" + loaded + " objects=" + objectCount
                    + " painted=" + painted + " saved=" + saved + " menus=" + menuCount
                    + " tools=" + toolCount + " algebraRows=" + algebraRows
                    + " command=" + commandOk + " undo=" + undoOk + " redo=" + redoOk
                    + " mode=" + modeOk + " popup=" + popupOk
                    + " props=" + propsOk + " settings=" + settingsOk
                    + " inputDialog=" + inputDialogOk + " language=" + languageOk
                    + " prefs=" + prefsOk
                    + " sheet=" + sheetOk + " consprot=" + consprotOk + " cas=" + casOk
                    + " prob=" + probOk + " stats=" + statsOk + " script=" + scriptOk
                    + " keyboard=" + keyboardOk + " export=" + exportOk + " draw=" + drawOk
                    + " viewLang=" + viewLangOk + " slider=" + sliderOk + " help=" + helpOk
                    + " view3d=" + view3dOk + " pick3d=" + pick3dOk + " save3d=" + save3dOk
                    + " reload3d=" + reload3dOk + " export2d=" + export2dCompatOk
                    + " export3d=" + export3dCompatOk + " exportText=" + exportTextOk
                    + " about=" + aboutOk + " printDialog=" + printDialogOk
                    + " helpMenu=" + helpMenuOk + " image=" + imageOk + " thumb=" + thumbnailOk
                    + " newWindow=" + newWindowOk + " settings3d=" + settings3dOk
                    + " stl=" + stlOk + " tex=" + texOk
                    + " worksheet=" + worksheetOk + " probXml=" + probXmlOk
                    + " mathField=" + mathFieldOk + " tools=" + toolsOk
                    + " stylebar=" + stylebarOk + " collada=" + colladaOk
                    + " out=" + out.getAbsolutePath());
            boolean ok = loaded && painted && saved && panelsOk && commandOk && undoOk && redoOk
                    && modeOk && popupOk && propsOk && settingsOk && inputDialogOk
                    && languageOk && prefsOk && sheetOk && consprotOk && casOk && probOk
                    && statsOk && scriptOk && keyboardOk && exportOk && drawOk && viewLangOk
                    && sliderOk && helpOk && view3dOk && pick3dOk && save3dOk && reload3dOk
                    && export2dCompatOk && export3dCompatOk && exportTextOk
                    && aboutOk && printDialogOk && helpMenuOk && imageOk && thumbnailOk
                    && newWindowOk && settings3dOk && stlOk && texOk && worksheetOk && probXmlOk
                    && mathFieldOk && toolsOk && stylebarOk && colladaOk;
            System.out.println(ok ? "GFV_SMOKE_OK" : "GFV_SMOKE_FAIL");
            Platform.exit();
        });
    }

    // 保存节点快照为 PNG 文件
    private static void saveNodeSnapshot(javafx.scene.Node node, File out) throws Exception {
        if (node == null || node.getBoundsInLocal().getWidth() <= 0
                || node.getBoundsInLocal().getHeight() <= 0) {
            return;
        }
        WritableImage image = node.snapshot(null, null);
        writePng(image, out);
    }

    // 保存 Canvas 快照为 PNG 文件
    private static void saveSnapshot(Canvas canvas, File out) throws Exception {
        int w = (int) Math.round(canvas.getWidth());
        int h = (int) Math.round(canvas.getHeight());
        if (w <= 0 || h <= 0) {
            return;
        }
        WritableImage fxImage = new WritableImage(w, h);
        canvas.snapshot(null, fxImage);
        writePng(fxImage, out);
    }

    // 保存场景快照为 PNG 文件
    private static void saveSceneSnapshot(Scene scene, File out) throws Exception {
        int w = (int) Math.round(scene.getWidth());
        int h = (int) Math.round(scene.getHeight());
        if (w <= 0 || h <= 0) {
            return;
        }
        WritableImage fxImage = scene.snapshot(null);
        writePng(fxImage, out);
    }

    // 统计 PNG 中非背景像素数量, 用于验证实际绘制内容
    private static int countNonBackgroundPixels(File png) {
        if (png == null || !png.exists()) {
            return 0;
        }
        try {
            Image img = new Image(png.toURI().toString());
            if (img.isError() || img.getWidth() <= 2 || img.getHeight() <= 2) {
                return 0;
            }
            PixelReader reader = img.getPixelReader();
            int width = (int) img.getWidth();
            int height = (int) img.getHeight();
            int bg = reader.getArgb(2, 2) & 0xFFFFFF;
            int br = (bg >> 16) & 0xFF;
            int bgc = (bg >> 8) & 0xFF;
            int bb = bg & 0xFF;
            int count = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int c = reader.getArgb(x, y);
                    int dr = Math.abs(((c >> 16) & 0xFF) - br);
                    int dg = Math.abs(((c >> 8) & 0xFF) - bgc);
                    int db = Math.abs((c & 0xFF) - bb);
                    if (dr + dg + db > 30) {
                        count++;
                    }
                }
            }
            return count;
        } catch (Exception e) {
            return 0;
        }
    }

    // 判断 ZIP 是否包含指定条目
    private static boolean zipFileHasEntry(File zipFile, String entryName) {
        if (zipFile == null || !zipFile.exists()) {
            return false;
        }
        try (java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zipFile)) {
            return zf.getEntry(entryName) != null;
        } catch (Exception e) {
            return false;
        }
    }

    // 判断 ZIP 是否包含以指定后缀结尾的条目
    private static boolean zipFileHasEntryEndingWith(File zipFile, String suffix) {
        if (zipFile == null || !zipFile.exists()) {
            return false;
        }
        try (java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zipFile)) {
            return zf.stream().anyMatch(entry -> entry.getName().endsWith(suffix));
        } catch (Exception e) {
            return false;
        }
    }

    // 判断 ZIP 指定文本条目是否包含目标字符串
    private static boolean zipFileContains(File zipFile, String entryName, String needle) {
        if (zipFile == null || !zipFile.exists()) {
            return false;
        }
        try (java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zipFile)) {
            java.util.zip.ZipEntry entry = zf.getEntry(entryName);
            if (entry == null) {
                return false;
            }
            try (java.io.InputStream is = zf.getInputStream(entry)) {
                String content = new String(is.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                return content.contains(needle);
            }
        } catch (Exception e) {
            return false;
        }
    }

    // 使用纯 Java PNG 编码器写出图像
    private static void writePng(WritableImage fxImage, File out) throws Exception {
        Files.write(out.toPath(), FxPngEncoder.encode(fxImage));
    }
}
