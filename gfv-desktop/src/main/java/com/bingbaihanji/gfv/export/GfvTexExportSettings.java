package com.bingbaihanji.gfv.export;

import com.bingbaihanji.geo.common.export.pstricks.ExportSettings;

/**
 * GFV 的 PSTricks/PGF 导出设置 (替代 desktop 的 Swing ExportFrame 设置部分).
 */
public final class GfvTexExportSettings implements ExportSettings {

    // 是否 PGF 导出 (否则为 PSTricks)
    private final boolean pgf;
    // 输出格式索引
    private int format;
    // 文档字号
    private int fontSize = 10;
    // 单位换算
    private double xUnit = 1.0;
    private double yUnit = 1.0;
    // 导出代码中的 LaTeX 宽高 (cm)
    private double latexWidth;
    private double latexHeight;
    // 是否灰度
    private boolean grayscale;
    // 是否显示点符号
    private boolean exportPointSymbol = true;
    // 是否保留点颜色
    private boolean keepDotColors;
    // 是否显示坐标轴/网格
    private boolean showAxes = true;
    // 是否使用对象成对名称
    private boolean usePairNames;
    // 填充类型
    private int fillType = FILL_NONE;
    // Asymptote 紧凑选项 (本导出不使用)
    private boolean asyCompact;
    private boolean asyCompactCse5;
    // PGF 是否强制 Gnuplot
    private boolean gnuplot;
    // 导出区域
    private double xMin;
    private double xMax;
    private double yMin;
    private double yMax;
    // 导出回调写入的代码
    private String code = "";

    /**
     * 构造导出设置.
     *
     * @param pgf 是否 PGF 导出
     * @param xMin x 下界
     * @param xMax x 上界
     * @param yMin y 下界
     * @param yMax y 上界
     */
    public GfvTexExportSettings(boolean pgf, double xMin, double xMax, double yMin, double yMax) {
        this.pgf = pgf;
        this.xMin = xMin;
        this.xMax = xMax;
        this.yMin = yMin;
        this.yMax = yMax;
        updateLatexSize();
    }

    /**
     * 更新 LaTeX 画布尺寸 (cm).
     */
    public void updateLatexSize() {
        latexWidth = Math.abs(xMax - xMin) * xUnit;
        latexHeight = Math.abs(yMax - yMin) * yUnit;
    }

    /**
     * @return 是否 PGF 导出
     */
    public boolean isPgf() {
        return pgf;
    }

    /**
     * @return 是否使用 beamer 格式
     */
    public boolean isBeamer() {
        return pgf ? format == 3 : format == 1;
    }

    /**
     * @return 生成的导出代码
     */
    public String getCode() {
        return code == null ? "" : code;
    }

    /**
     * @return x 下界
     */
    public double getXMin() {
        return xMin;
    }

    /**
     * 设置 x 下界.
     *
     * @param xMin x 下界
     */
    public void setXMin(double xMin) {
        this.xMin = xMin;
        updateLatexSize();
    }

    /**
     * @return x 上界
     */
    public double getXMax() {
        return xMax;
    }

    /**
     * 设置 x 上界.
     *
     * @param xMax x 上界
     */
    public void setXMax(double xMax) {
        this.xMax = xMax;
        updateLatexSize();
    }

    /**
     * @return y 下界
     */
    public double getYMin() {
        return yMin;
    }

    /**
     * 设置 y 下界.
     *
     * @param yMin y 下界
     */
    public void setYMin(double yMin) {
        this.yMin = yMin;
        updateLatexSize();
    }

    /**
     * @return y 上界
     */
    public double getYMax() {
        return yMax;
    }

    /**
     * 设置 y 上界.
     *
     * @param yMax y 上界
     */
    public void setYMax(double yMax) {
        this.yMax = yMax;
        updateLatexSize();
    }

    /**
     * 设置输出格式索引.
     *
     * @param format 格式索引
     */
    public void setFormat(int format) {
        this.format = format;
    }

    /**
     * 设置文档字号.
     *
     * @param fontSize 字号 pt
     */
    public void setFontSize(int fontSize) {
        this.fontSize = fontSize;
    }

    /**
     * 设置 x 单位换算.
     *
     * @param xUnit x 单位
     */
    public void setXUnit(double xUnit) {
        this.xUnit = xUnit;
        updateLatexSize();
    }

    /**
     * 设置 y 单位换算.
     *
     * @param yUnit y 单位
     */
    public void setYUnit(double yUnit) {
        this.yUnit = yUnit;
        updateLatexSize();
    }

    /**
     * 设置灰度模式.
     *
     * @param grayscale 是否灰度
     */
    public void setGrayscale(boolean grayscale) {
        this.grayscale = grayscale;
    }

    /**
     * 设置是否显示点符号.
     *
     * @param exportPointSymbol 是否显示
     */
    public void setExportPointSymbol(boolean exportPointSymbol) {
        this.exportPointSymbol = exportPointSymbol;
    }

    /**
     * 设置是否保留点颜色.
     *
     * @param keepDotColors 是否保留
     */
    public void setKeepDotColors(boolean keepDotColors) {
        this.keepDotColors = keepDotColors;
    }

    /**
     * 设置是否显示坐标轴网格.
     *
     * @param showAxes 是否显示
     */
    public void setShowAxes(boolean showAxes) {
        this.showAxes = showAxes;
    }

    /**
     * 设置是否使用成对名称.
     *
     * @param usePairNames 是否使用
     */
    public void setUsePairNames(boolean usePairNames) {
        this.usePairNames = usePairNames;
    }

    /**
     * 设置填充类型.
     *
     * @param fillType 填充类型
     */
    public void setFillType(int fillType) {
        this.fillType = fillType;
    }

    /**
     * 设置 Asymptote 紧凑模式.
     *
     * @param asyCompact 是否紧凑
     */
    public void setAsyCompact(boolean asyCompact) {
        this.asyCompact = asyCompact;
    }

    /**
     * 设置 Asymptote CSE5 模式.
     *
     * @param asyCompactCse5 是否 CSE5
     */
    public void setAsyCompactCse5(boolean asyCompactCse5) {
        this.asyCompactCse5 = asyCompactCse5;
    }

    /**
     * 设置 PGF 是否使用 Gnuplot.
     *
     * @param gnuplot 是否使用
     */
    public void setGnuplot(boolean gnuplot) {
        this.gnuplot = gnuplot;
    }

    @Override
    public double getLatexHeight() {
        return latexHeight;
    }

    @Override
    public int getFontSize() {
        return fontSize;
    }

    @Override
    public double getYUnit() {
        return yUnit;
    }

    @Override
    public boolean isGrayscale() {
        return grayscale;
    }

    @Override
    public double getXUnit() {
        return xUnit;
    }

    @Override
    public boolean getKeepDotColors() {
        return keepDotColors;
    }

    @Override
    public int getFormat() {
        return format;
    }

    @Override
    public double textYmaxValue() {
        return yMax;
    }

    @Override
    public double textYminValue() {
        return yMin;
    }

    @Override
    public void write(StringBuilder code1) {
        this.code = code1 == null ? "" : code1.toString();
    }

    @Override
    public boolean getAsyCompactCse5() {
        return asyCompactCse5;
    }

    @Override
    public boolean getAsyCompact() {
        return asyCompact;
    }

    @Override
    public int getFillType() {
        return fillType;
    }

    @Override
    public boolean getExportPointSymbol() {
        return exportPointSymbol;
    }

    @Override
    public double getLatexWidth() {
        return latexWidth;
    }

    @Override
    public boolean getShowAxes() {
        return showAxes;
    }

    @Override
    public boolean getUsePairNames() {
        return usePairNames;
    }

    @Override
    public boolean getGnuplot() {
        return gnuplot;
    }
}
