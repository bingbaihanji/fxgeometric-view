package com.bingbaihanji.gfv.smoke;

import java.io.File;

import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.euclidian3d.GfvEuclidian3DView;
import com.bingbaihanji.gfv.export.GfvColladaExporter;
import com.bingbaihanji.gfv.export.GfvExportService;
import com.bingbaihanji.gfv.export.GfvStlExporter;
import com.bingbaihanji.gfv.export.GfvTexExportService;
import com.bingbaihanji.gfv.export.GfvTexExportSettings;
import com.bingbaihanji.gfv.export.GfvWorksheetExporter;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.view.GfvConstructionProtocolView;
import com.itextpdf.text.pdf.PdfReader;

/**
 * GFV 冒烟测试的导出检查.
 * <p>
 * 覆盖 2D PNG/SVG/PDF 导出, 网页导出, 构图协议 HTML 生成, 3D STL/COLLADA 导出
 * 以及 PSTricks/PGF 矢量导出与对话框检查.
 */
final class GfvSmokeExportChecks {

    private final GfvSmokeContext ctx;
    private final GfvApp app;
    private final GfvGuiManager gui;
    private final File input;

    /**
     * 构造导出检查器.
     *
     * @param ctx 冒烟共享上下文
     */
    GfvSmokeExportChecks(GfvSmokeContext ctx) {
        this.ctx = ctx;
        this.app = ctx.app;
        this.gui = ctx.gui;
        this.input = ctx.input;
    }

    /**
     * 执行 2D PNG/SVG/PDF 与网页导出检查.
     *
     * @throws Exception 导出写入失败
     */
    void run2DExportChecks() throws Exception {
        // 图形导出 PNG / SVG / PDF
        EuclidianViewFx ev = (EuclidianViewFx) app.getEuclidianView1();
        ev.paintNow();
        File expPng = new File(input.getAbsolutePath() + ".export.png");
        File expSvg = new File(input.getAbsolutePath() + ".export.svg");
        File expPdf = new File(input.getAbsolutePath() + ".export.pdf");
        boolean pngExported = GfvExportService.exportPng(expPng, ev, 1.0);
        boolean svgExported = GfvExportService.exportSvg(expSvg, ev, 1.0);
        boolean pdfExported = GfvExportService.exportPdf(expPdf, ev, 1.0);
        boolean svgVector = false;
        boolean pdfVector = false;
        try {
            String svgText = ctx.readText(expSvg);
            svgVector = svgText.contains("<svg") && svgText.contains("<path");
            byte[] pdfBytes = ctx.readBytes(expPdf);
            PdfReader pdfReader = new PdfReader(pdfBytes);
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
            ctx.log("GFV_SMOKE_EXPORT_CHECK_ERROR " + ex);
        }
        ctx.exportOk = pngExported && svgExported && pdfExported
                && expPng.length() > 0 && expSvg.length() > 0 && expPdf.length() > 0
                && svgVector && pdfVector;
        ctx.log("GFV_SMOKE_EXPORT png=" + expPng.length() + " svg="
                + expSvg.length() + " pdf=" + expPdf.length() + " svgVector=" + svgVector
                + " pdfVector=" + pdfVector);

        // 网页导出 (Worksheet HTML)
        try {
            File wsFile = new File(input.getAbsolutePath() + ".worksheet.html");
            boolean wsExported = GfvWorksheetExporter.exportHtml(app, wsFile,
                    "Worksheet above", "Worksheet below");
            String wsText = ctx.readTextIfExists(wsFile);
            ctx.worksheetOk = wsExported && wsText.contains("deployggb.js")
                    && wsText.contains("ggbBase64")
                    && wsText.contains("Worksheet above")
                    && wsText.contains("Worksheet below");
            ctx.log("GFV_SMOKE_WORKSHEET ok=" + ctx.worksheetOk
                    + " bytes=" + wsFile.length());
        } catch (Exception wsEx) {
            ctx.log("GFV_SMOKE_WORKSHEET_ERROR " + wsEx);
        }
    }

    /**
     * 生成构图协议 HTML 内容.
     *
     * @param cp 构图协议视图
     * @return HTML 文本
     */
    String generateConstructionProtocolHtml(GfvConstructionProtocolView cp) {
        return ConstructionProtocolView.getHTML(null, app.getLocalization(),
                app.getKernel(), cp.getColumns(), true);
    }

    /**
     * 执行 3D STL 导出检查.
     *
     * @param exportView 3D 视图
     */
    void runStlExportCheck(GfvEuclidian3DView exportView) {
        // 3D STL 导出: 当前 3D 场景快照可写出 ASCII STL
        try {
            exportView.rebuildNow();
            File stlFile = new File(input.getAbsolutePath() + ".3d.stl");
            boolean stlExported = GfvStlExporter.export(
                    exportView.getCurrentSnapshot(), stlFile, 1.0);
            String stlText = ctx.readTextIfExists(stlFile);
            ctx.stlOk = stlExported && stlText.startsWith("solid geogebra")
                    && stlText.contains("facet normal")
                    && stlText.endsWith("endsolid geogebra\n");
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    /**
     * 执行 3D COLLADA 导出检查.
     *
     * @param exportView 3D 视图
     */
    void runColladaExportCheck(GfvEuclidian3DView exportView) {
        // 3D COLLADA 导出
        try {
            File daeFile = new File(input.getAbsolutePath() + ".3d.dae");
            boolean daeExported = GfvColladaExporter.export(
                    exportView.getCurrentSnapshot(), daeFile, 1.0);
            String daeText = ctx.readTextIfExists(daeFile);
            ctx.colladaOk = daeExported && daeText.contains("<COLLADA")
                    && daeText.contains("<library_geometries")
                    && daeText.contains("</COLLADA>");
            ctx.log("GFV_SMOKE_COLLADA ok=" + ctx.colladaOk
                    + " bytes=" + daeFile.length());
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    /**
     * 执行 PSTricks 与 PGF/TikZ 矢量导出及对话框检查.
     */
    void runTexExportCheck() {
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
            ctx.texOk = pstValid && pgfValid && pstDialogOpen && pgfDialogOpen
                    && gui.getGfvDialogManager().getOpenDialogCount() == 0;
            ctx.log("GFV_SMOKE_TEX pstLen=" + (pstCode == null ? -1
                    : pstCode.length()) + " pgfLen=" + (pgfCode == null ? -1
                    : pgfCode.length()) + " dialogs=" + pstDialogOpen + "/"
                    + pgfDialogOpen);
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
}
