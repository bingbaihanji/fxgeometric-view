package com.bingbaihanji.gfv.smoke;

import java.io.File;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.kernel.geos.GeoCasCell;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoImage;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianControllerFx;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.view.GfvCasView;
import com.bingbaihanji.gfv.gui.view.GfvConstructionProtocolView;
import com.bingbaihanji.gfv.gui.view.GfvDataAnalysisView;
import com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorView;
import com.bingbaihanji.gfv.gui.view.GfvProbabilityCalculatorXml;
import com.bingbaihanji.gfv.gui.view.GfvSpreadsheetView;
import com.bingbaihanji.gfv.gui.view.GfvStatisticsCalculator;
import com.bingbaihanji.gfv.script.GfvScriptManager;

import javafx.scene.Parent;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;

/**
 * GFV 冒烟测试的扩展视图与能力检查.
 * <p>
 * 覆盖表格, 构图协议, CAS, 概率计算器, 数据分析, 虚拟键盘, 脚本与 GgbAPI,
 * 鼠标绘制事件回归以及图片插入与缩略图往返等检查.
 */
final class GfvSmokeViewChecks {

    private final GfvSmokeContext ctx;
    private final GfvApp app;
    private final GfvGuiManager gui;
    private final File input;
    private final GfvSmokeExportChecks exportChecks;

    /**
     * 构造扩展视图检查器.
     *
     * @param ctx 冒烟共享上下文
     * @param exportChecks 导出检查器, 用于生成构图协议 HTML
     */
    GfvSmokeViewChecks(GfvSmokeContext ctx, GfvSmokeExportChecks exportChecks) {
        this.ctx = ctx;
        this.app = ctx.app;
        this.gui = ctx.gui;
        this.input = ctx.input;
        this.exportChecks = exportChecks;
    }

    /**
     * 执行表格 (Spreadsheet) 扩展视图检查.
     *
     * @throws Exception 快照保存失败
     */
    void runSpreadsheetCheck() throws Exception {
        // 表格 (Spreadsheet)
        gui.setShowView(true, GfvApp.VIEW_SPREADSHEET);
        GfvSpreadsheetView sheet = gui.getSpreadsheetView();
        if (sheet != null) {
            sheet.setCellInput(0, 0, "=1+2");
            ctx.frame.getRoot().applyCss();
            ctx.frame.getRoot().layout();
            sheet.getTable().applyCss();
            sheet.getTable().layout();
            Object a1 = app.getKernel().lookupLabel("A1");
            int pastedCells = sheet.pasteTextAt(3, 1, "10\t20\n30\t40");
            Object b4 = app.getKernel().lookupLabel("B4");
            Object c5 = app.getKernel().lookupLabel("C5");
            boolean pasteOk = pastedCells == 4
                    && b4 instanceof GeoNumberValue b4n
                    && Math.abs(b4n.getDouble() - 10) < 1e-9
                    && c5 instanceof GeoNumberValue c5n
                    && Math.abs(c5n.getDouble() - 40) < 1e-9;
            ctx.sheetOk = gui.showView(GfvApp.VIEW_SPREADSHEET)
                    && sheet.getRowCount() >= 100 && sheet.getColumnCount() >= 10
                    && a1 instanceof GeoNumberValue nv1
                    && Math.abs(nv1.getDouble() - 3) < 1e-9 && pasteOk;
            File sheetPng = new File(input.getAbsolutePath() + ".spreadsheet.png");
            ctx.saveNodeSnapshot(sheet, sheetPng);
            ctx.log("GFV_SMOKE_SPREADSHEET_PNG " + sheetPng.getAbsolutePath());
            sheet.setCellInput(1, 0, "1");
            sheet.setCellInput(2, 0, "2");
        }
        gui.setShowView(false, GfvApp.VIEW_SPREADSHEET);
    }

    /**
     * 执行构图协议 (Construction Protocol) 扩展视图与断点检查.
     *
     * @throws Exception 快照保存失败
     */
    void runConstructionProtocolCheck() throws Exception {
        // 构图协议 (Construction Protocol)
        gui.setShowView(true, GfvApp.VIEW_CONSTRUCTION_PROTOCOL);
        GfvConstructionProtocolView cp = gui.getGfvConstructionProtocolView();
        ctx.frame.getRoot().applyCss();
        ctx.frame.getRoot().layout();
        if (cp != null) {
            cp.getNode().applyCss();
            ((Parent) cp.getNode()).layout();
            cp.firstStep();
            cp.nextStep();
            cp.lastStep();
            String cpHtml = exportChecks.generateConstructionProtocolHtml(cp);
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
            ctx.consprotOk = gui.showView(GfvApp.VIEW_CONSTRUCTION_PROTOCOL)
                    && cp.getRowCount() > 0
                    && gui.getConstructionProtocolView() == cp
                    && cpHtml != null && cpHtml.contains("<table")
                    && cpBreakpointOk;
            ctx.log("GFV_SMOKE_CONSPROT_HTML ok=" + ctx.consprotOk
                    + " htmlLen=" + (cpHtml == null ? 0 : cpHtml.length()));
            File cpPng = new File(input.getAbsolutePath()
                    + ".construction-protocol.png");
            ctx.saveNodeSnapshot(cp.getNode(), cpPng);
            ctx.log("GFV_SMOKE_CONSPROT_PNG " + cpPng.getAbsolutePath());
        }
        gui.setShowView(false, GfvApp.VIEW_CONSTRUCTION_PROTOCOL);
    }

    /**
     * 执行 CAS (Giac) 扩展视图检查.
     *
     * @throws Exception 快照保存失败
     */
    void runCasCheck() throws Exception {
        // CAS (Giac)
        gui.setShowView(true, GfvApp.VIEW_CAS);
        GfvCasView cas = gui.getGfvCasView();
        if (cas != null) {
            String casNumeric = cas.evaluateInput("2+3");
            String casFactor = cas.evaluateInput("Factor[x^2-1]");
            String casAssign = cas.evaluateInput("a=1");
            String casDependent = cas.evaluateInput("a+1");
            String casRowRef = cas.evaluateInput("$1+2");
            GeoCasCell casCell = app.getKernel().getConstruction().getCasCell(2);
            boolean casTwinOk = casCell != null && casCell.hasTwinGeo();
            boolean casDependencyOk = casAssign != null && casDependent != null
                    && "2".equals(casDependent.trim()) && casRowRef != null
                    && "7".equals(casRowRef.trim()) && casTwinOk;
            ctx.frame.getRoot().applyCss();
            ctx.frame.getRoot().layout();
            cas.applyCss();
            cas.layout();
            ctx.log("GFV_SMOKE_CAS_RESULTS " + casNumeric + " | " + casFactor);
            ctx.log("GFV_SMOKE_CAS_DEPS dep=" + casDependent
                    + " rowRef=" + casRowRef + " twin=" + casTwinOk);
            ctx.casOk = gui.showView(GfvApp.VIEW_CAS) && cas.getRowCount() >= 5
                    && casNumeric != null && casNumeric.trim().equals("5")
                    && casFactor != null && !casFactor.startsWith("Error")
                    && !casFactor.equalsIgnoreCase("undefined")
                    && casDependencyOk;
            File casPng = new File(input.getAbsolutePath() + ".cas.png");
            ctx.saveNodeSnapshot(cas, casPng);
            ctx.log("GFV_SMOKE_CAS_PNG " + casPng.getAbsolutePath());
        }
        gui.setShowView(false, GfvApp.VIEW_CAS);
    }

    /**
     * 执行概率计算器 (含统计子页与 XML 写出) 检查.
     *
     * @throws Exception 快照保存失败
     */
    void runProbabilityCheck() throws Exception {
        // 概率计算器
        gui.setShowView(true, GfvApp.VIEW_PROBABILITY_CALCULATOR);
        GfvProbabilityCalculatorView prob = gui.getGfvProbabilityView();
        if (prob != null) {
            prob.selectDistribution(ProbabilityCalculatorSettings.Dist.NORMAL);
            prob.setModeForTest(0);
            prob.setBoundsForTest(-1, 1);
            double intervalProb = prob.getLastProbability();
            prob.setBoundaryValue(false, -1.5);
            double movedProb = prob.getLastProbability();
            boolean dragOk = Math.abs(movedProb - intervalProb) > 0.01;
            prob.setBoundaryValue(false, -1.0);
            // 概率表格 (离散分布)
            prob.selectDistribution(ProbabilityCalculatorSettings.Dist.BINOMIAL);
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
            GfvStatisticsCalculator statCalc = prob.getStatisticsCalculator();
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
            prob.selectDistribution(ProbabilityCalculatorSettings.Dist.NORMAL);
            prob.setBoundsForTest(-1, 1);
            boolean probExportOk = prob.exportToGraphicsView();
            XMLStringBuilder probXml = new XMLStringBuilder();
            GfvProbabilityCalculatorXml.write(probXml,
                    app.getSettings().getProbCalcSettings());
            String probXmlText = probXml.toString();
            ctx.probXmlOk = probXmlText.contains("<probabilityCalculator")
                    && probXmlText.contains("<distribution")
                    && probXmlText.contains("<interval");
            ctx.frame.getRoot().applyCss();
            ctx.frame.getRoot().layout();
            prob.applyCss();
            prob.layout();
            prob.redrawPlot();
            ctx.probOk = gui.showView(GfvApp.VIEW_PROBABILITY_CALCULATOR)
                    && Math.abs(intervalProb - 0.682689) < 0.002 && dragOk
                    && tableOk && probStatsOk && probExportOk && discreteExportOk
                    && ctx.probXmlOk;
            ctx.log("GFV_SMOKE_PROB_RESULT " + intervalProb + " | "
                    + prob.getResultText());
            ctx.log("GFV_SMOKE_PROB_TABLE rows=" + tableRows + " sum="
                    + tableSum + " highlighted=" + highlightedRows);
            ctx.log("GFV_SMOKE_PROB_STATS p=" + statP + " z=" + statZ + " chiDf="
                    + chiDf + " chiStat=" + chiStat + " textLen=" + statText.length());
            ctx.log("GFV_SMOKE_PROB_EXPORT ok=" + probExportOk
                    + " discreteOk=" + discreteExportOk + " xml=" + ctx.probXmlOk);
            File probPng = new File(input.getAbsolutePath() + ".probability.png");
            ctx.saveNodeSnapshot(prob, probPng);
            ctx.log("GFV_SMOKE_PROBABILITY_PNG " + probPng.getAbsolutePath());
        }
        gui.setShowView(false, GfvApp.VIEW_PROBABILITY_CALCULATOR);
    }

    /**
     * 执行数据分析扩展视图检查.
     *
     * @throws Exception 快照保存失败
     */
    void runDataAnalysisCheck() throws Exception {
        // 数据分析
        gui.setShowView(true, GfvApp.VIEW_DATA_ANALYSIS);
        GfvDataAnalysisView stats = gui.getGfvDataAnalysisView();
        if (stats != null) {
            stats.analyzeColumn(0);
            ctx.frame.getRoot().applyCss();
            ctx.frame.getRoot().layout();
            stats.applyCss();
            stats.layout();
            ctx.statsOk = gui.showView(GfvApp.VIEW_DATA_ANALYSIS)
                    && stats.getStatsCount() >= 3
                    && Math.abs(stats.getStatsMean() - 2.0) < 1e-9
                    && Math.abs(stats.getStatsVariance() - 1.0) < 1e-9
                    && Math.abs(stats.getStatsRange() - 2.0) < 1e-9;
            ctx.log("GFV_SMOKE_STATS n=" + stats.getStatsCount()
                    + " mean=" + stats.getStatsMean());
            File statsPng = new File(input.getAbsolutePath() + ".data-analysis.png");
            ctx.saveNodeSnapshot(stats, statsPng);
            ctx.log("GFV_SMOKE_DATA_ANALYSIS_PNG " + statsPng.getAbsolutePath());
        }
        gui.setShowView(false, GfvApp.VIEW_DATA_ANALYSIS);
    }

    /**
     * 执行虚拟键盘显示与按键布局检查.
     */
    void runVirtualKeyboardCheck() {
        // 虚拟键盘
        gui.setVirtualKeyboardVisible(true);
        ctx.frame.getRoot().applyCss();
        ctx.frame.getRoot().layout();
        ctx.keyboardOk = gui.isVirtualKeyboardVisible()
                && gui.getVirtualKeyboard() != null
                && gui.getVirtualKeyboard().getKeyButtonCount() > 0;
        if (gui.getVirtualKeyboard() != null) {
            gui.getVirtualKeyboard().selectMathMode();
            ctx.keyboardOk = ctx.keyboardOk
                    && gui.getVirtualKeyboard().getKeyButtonCount() > 0;
        }
        gui.setVirtualKeyboardVisible(false);
    }

    /**
     * 执行脚本与 GgbAPI 检查.
     */
    void runScriptCheck() {
        // 脚本与 GgbAPI
        boolean jsManager = app.getScriptManager() instanceof GfvScriptManager;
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
        ctx.scriptOk = jsManager && app.getKernel().lookupLabel("K") != null && ggbApiOk;
    }

    /**
     * 执行鼠标拖拽绘制事件回归检查.
     */
    void runMouseDrawCheck() {
        // 鼠标绘制事件回归: 拖拽创建模式在按下时提前 release 事件, 不应再触发 NPE
        EuclidianViewFx ev = (EuclidianViewFx) app.getEuclidianView1();
        try {
            ev.paintNow();
            app.getSelectionManager().clearSelectedGeos(false);
            app.setMode(EuclidianConstants.MODE_SEGMENT, ModeSetter.TOOLBAR);
            int px = (int) Math.max(20, ev.getCanvas().getWidth() / 2);
            int py = (int) Math.max(20, ev.getCanvas().getHeight() / 2);
            MouseEvent press = new MouseEvent(
                    MouseEvent.MOUSE_PRESSED, px, py, px, py,
                    MouseButton.PRIMARY, 1,
                    false, false, false, false, true, false, false, false, false, true,
                    null);
            MouseEvent release = new MouseEvent(
                    MouseEvent.MOUSE_RELEASED, px, py, px, py,
                    MouseButton.PRIMARY, 1,
                    false, false, false, false, false, false, false, false, false, true,
                    null);
            EuclidianControllerFx ec = (EuclidianControllerFx) ev
                    .getEuclidianController();
            ec.mousePressed(press);
            ec.mouseReleased(release);
            ctx.drawOk = true;
        } catch (Throwable t) {
            Log.debug(t);
            ctx.drawOk = false;
        } finally {
            app.setMoveMode();
        }
    }

    /**
     * 执行图片插入与缩略图往返检查, 并输出 M6 图片汇总行.
     *
     * @param evExport 兼容导出检查阶段捕获的 2D 绘图区引用
     */
    void runImageAndThumbnailCheck(EuclidianViewFx evExport) {
        // 图片插入: 生成测试图像并验证 GeoImage, 绘图与 .ggb 内嵌图片/缩略图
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
        boolean fillReady = insertedImage != null
                && insertedImage.getFillImage() != null
                && insertedImage.getFillImage().getWidth() == 48
                && insertedImage.getFillImage().getHeight() == 32
                && evExport.getDrawableFor(insertedImage) != null;
        File imageOut = new File(input.getAbsolutePath() + ".image.ggb");
        boolean imageSaved = app.saveFile(imageOut);
        boolean zipHasImage = ctx.zipFileHasEntryEndingWith(imageOut, "smoke-image.png");
        // 重新加载含图片的 .ggb, 验证内嵌图片能恢复为可绘制的 MyImageFx
        boolean imageReloaded = gui.loadFile(imageOut, false);
        GeoImage reloadedImage = null;
        for (GeoElement geo : app.getKernel().getConstruction().getGeoSetLabelOrder()) {
            if (geo instanceof GeoImage geoImage) {
                reloadedImage = geoImage;
                break;
            }
        }
        ctx.frame.getRoot().applyCss();
        ctx.frame.getRoot().layout();
        evExport.paintNow();
        boolean reloadFill = reloadedImage != null
                && reloadedImage.getFillImage() != null
                && reloadedImage.getFillImage().getWidth() == 48
                && evExport.getDrawableFor(reloadedImage) != null;
        ctx.log("GFV_SMOKE_M6 helpMenu=" + ctx.helpMenuOk + " about="
                + ctx.aboutOk + " printDialog=" + ctx.printDialogOk + " inserted="
                + inserted + " fill=" + fillReady + " imageSaved=" + imageSaved
                + " zipImage=" + zipHasImage + " imageReloaded=" + imageReloaded
                + " reloadFill=" + reloadFill + " thumbnail="
                + ctx.zipFileHasEntry(ctx.out, "geogebra_thumbnail.png"));
        ctx.imageOk = inserted && fillReady && imageSaved && zipHasImage
                && imageReloaded && reloadFill;
        ctx.thumbnailOk = ctx.zipFileHasEntry(ctx.out, "geogebra_thumbnail.png");
    }
}
