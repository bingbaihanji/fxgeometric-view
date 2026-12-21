package com.bingbaihanji.gfv.export;

import com.bingbaihanji.geo.common.export.pstricks.GeoGebraExport;
import com.bingbaihanji.geo.common.export.pstricks.GeoGebraToPgf;
import com.bingbaihanji.geo.common.export.pstricks.GeoGebraToPstricks;
import com.bingbaihanji.gfv.GfvApp;

/**
 * GFV 的 PSTricks / PGF/TikZ 矢量导出服务 (复用 geo-common 导出器).
 */
public final class GfvTexExportService {

    // 工具类禁止实例化
    private GfvTexExportService() {
    }

    /**
     * 生成 PSTricks 代码.
     *
     * @param app 应用
     * @param settings 导出设置
     * @return 生成的 TeX 代码
     */
    public static String generatePstricks(GfvApp app, GfvTexExportSettings settings) {
        GeoGebraToPstricks exporter = new GeoGebraToPstricks(app, new GfvExportGraphicsFactory());
        applySettings(exporter, settings);
        exporter.setBeamer(settings.isBeamer());
        exporter.generateAllCode();
        return settings.getCode();
    }

    /**
     * 生成 PGF/TikZ 代码.
     *
     * @param app 应用
     * @param settings 导出设置
     * @return 生成的 TeX 代码
     */
    public static String generatePgf(GfvApp app, GfvTexExportSettings settings) {
        GeoGebraToPgf exporter = new GeoGebraToPgf(app, new GfvExportGraphicsFactory());
        applySettings(exporter, settings);
        exporter.setBeamer(settings.isBeamer());
        exporter.generateAllCode();
        return settings.getCode();
    }

    /**
     * 把导出设置同步到公共导出器.
     *
     * @param exporter 导出器
     * @param settings 导出设置
     */
    private static void applySettings(GeoGebraExport exporter, GfvTexExportSettings settings) {
        exporter.setFrame(settings);
        exporter.setXunit(settings.getXUnit());
        exporter.setYunit(settings.getYUnit());
        exporter.setxmin(settings.getXMin());
        exporter.setxmax(settings.getXMax());
        exporter.setymin(settings.getYMin());
        exporter.setymax(settings.getYMax());
    }

    /**
     * 准备保存到文件的 TeX 文本, 补充 UTF-8 输入编码声明.
     *
     * @param code 生成的代码
     * @return 调整后的代码
     */
    public static String prepareTextForFile(String code) {
        if (code == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(code);
        int pkg = sb.indexOf("\\usepackage{");
        if (pkg >= 0) {
            sb.insert(pkg, "\\usepackage[utf8]{inputenc}\n");
            return sb.toString();
        }
        int module = sb.indexOf("\\usemodule[");
        if (module >= 0) {
            sb.insert(module, "\\enableregime[utf]\n");
        }
        return sb.toString();
    }
}
