package com.bingbaihanji.gfv.gui.view;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoList;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * GFV 数据分析视图（简化版）：对表格列或当前选中数值对象做单变量描述统计并绘制直方图。
 * <p>
 * 完整 desktop 版的多变量统计检验、回归、分布拟合等面板暂不移植（登记为 M4 简化项）。
 */
public final class GfvDataAnalysisView extends VBox implements com.bingbaihanji.geo.common.kernel.View {

    private static final int MAX_COLUMN = 10;
    private static final String[] STAT_KEYS = {
        "stats.n", "stats.mean", "stats.median", "stats.min", "stats.max",
        "stats.q1", "stats.q3", "stats.stdDev", "stats.variance", "stats.range",
        "stats.iqr", "stats.sum"
    };

    /** 数据源选项, column 为 -1 时表示当前选中对象. */
    private record DataSource(String label, int column) {
        @Override
        public String toString() {
            return label;
        }
    }

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final ComboBox<DataSource> sourceCombo = new ComboBox<>();
    private final Button refreshButton = new Button();
    private final Label errorLabel = new Label();
    private final Canvas histogram = new Canvas(380, 200);
    private final Label[] statLabels = new Label[STAT_KEYS.length];
    private final Label[] statValues = new Label[STAT_KEYS.length];
    private boolean updatingSources;

    private List<Double> values = new ArrayList<>();
    private double mean;
    private double median;
    private double min;
    private double max;
    private double q1;
    private double q3;
    private double stdDev;
    private double variance;
    private double range;
    private double iqr;
    private double sum;

    public GfvDataAnalysisView(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        getStyleClass().add("gfv-data-analysis-view");
        setPadding(new Insets(6));
        setSpacing(5);

        sourceCombo.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(sourceCombo, Priority.ALWAYS);
        sourceCombo.setOnAction(e -> {
            if (!updatingSources) {
                analyze();
            }
        });
        refreshButton.setOnAction(e -> analyze());
        HBox sourceRow = new HBox(4, sourceCombo, refreshButton);
        sourceRow.setAlignment(Pos.CENTER_LEFT);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(3);
        for (int i = 0; i < STAT_KEYS.length; i++) {
            statLabels[i] = new Label();
            statLabels[i].getStyleClass().add("gfv-stats-name");
            statValues[i] = new Label("-");
            statValues[i].getStyleClass().add("gfv-stats-value");
            grid.add(statLabels[i], 0, i);
            grid.add(statValues[i], 1, i);
        }

        errorLabel.getStyleClass().add("gfv-prop-error");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        histogram.getStyleClass().add("gfv-stats-histogram");
        widthProperty().addListener((obs, oldV, newV) -> {
            double w = Math.max(280, newV.doubleValue() - 24);
            if (Math.abs(histogram.getWidth() - w) > 1) {
                histogram.setWidth(w);
                drawHistogram();
            }
        });
        ScrollPane scroll = new ScrollPane(new VBox(histogram));
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(210);
        VBox.setVgrow(scroll, Priority.SOMETIMES);
        getChildren().addAll(sourceRow, grid, scroll, errorLabel);
        setLabels();
        analyze();
    }

    private List<DataSource> buildSources() {
        List<DataSource> list = new ArrayList<>();
        list.add(new DataSource(I18nUtil.getString("stats.source.selection"), -1));
        for (int c = 0; c < MAX_COLUMN; c++) {
            String columnName = String.valueOf((char) ('A' + c));
            list.add(new DataSource(I18nUtil.getString("stats.source.spreadsheet", columnName), c));
        }
        return list;
    }

    private static DataSource findSource(List<DataSource> sources, int column) {
        if (sources == null) {
            return null;
        }
        for (DataSource source : sources) {
            if (source.column() == column) {
                return source;
            }
        }
        return null;
    }

    private void rebuildSources() {
        DataSource previous = sourceCombo.getValue();
        int previousColumn = previous == null ? -1 : previous.column();
        updatingSources = true;
        try {
            List<DataSource> sources = buildSources();
            sourceCombo.getItems().setAll(sources);
            DataSource target = findSource(sources, previousColumn);
            sourceCombo.setValue(target == null ? sources.get(0) : target);
        } finally {
            updatingSources = false;
        }
    }

    public void setLabels() {
        refreshButton.setText("\u21BB");
        refreshButton.setTooltip(new javafx.scene.control.Tooltip(loc.getMenu("Refresh")));
        for (int i = 0; i < STAT_KEYS.length; i++) {
            statLabels[i].setText(I18nUtil.getString(STAT_KEYS[i]));
        }
        rebuildSources();
        if (values.isEmpty() && errorLabel.isVisible()) {
            setError(I18nUtil.getString("stats.noData"));
        }
        drawHistogram();
    }

    private int selectedColumn() {
        DataSource source = sourceCombo.getValue();
        return source == null ? -1 : source.column();
    }

    /**
     * 指定数据源并重新分析: "Selection"(或本地化文本) 或 "Spreadsheet: A" 等.
     */
    public boolean analyzeSource(String source) {
        if (source == null) {
            return false;
        }
        int column = parseSourceColumn(source);
        DataSource target = findSource(sourceCombo.getItems(), column);
        if (target == null) {
            return false;
        }
        updatingSources = true;
        try {
            sourceCombo.setValue(target);
        } finally {
            updatingSources = false;
        }
        return analyze();
    }

    /**
     * 将数据源名称解析为列索引.
     *
     * @param source 数据源名称
     * @return 列索引, 当前选中对象为 -1, 无法识别为 -2
     */
    private static int parseSourceColumn(String source) {
        String trimmed = source == null ? "" : source.trim();
        if (trimmed.isEmpty() || "Selection".equalsIgnoreCase(trimmed)
                || trimmed.equals(I18nUtil.getString("stats.source.selection"))) {
            return -1;
        }
        int colon = trimmed.lastIndexOf(':');
        String name = (colon >= 0 ? trimmed.substring(colon + 1) : trimmed).trim();
        if (name.isEmpty()) {
            return -2;
        }
        char first = Character.toUpperCase(name.charAt(0));
        return first >= 'A' && first < 'A' + MAX_COLUMN ? first - 'A' : -2;
    }

    public boolean analyzeColumn(int column) {
        if (column < 0 || column >= MAX_COLUMN) {
            return false;
        }
        DataSource target = findSource(sourceCombo.getItems(), column);
        if (target == null) {
            return false;
        }
        updatingSources = true;
        try {
            sourceCombo.setValue(target);
        } finally {
            updatingSources = false;
        }
        return analyze();
    }

    public boolean analyze() {
        List<Double> data = new ArrayList<>();
        try {
            int column = selectedColumn();
            if (column >= 0) {
                var model = app.getSpreadsheetTableModel();
                for (int row = 0; row < model.getRowCount(); row++) {
                    Object value = model.getValueAt(row, column);
                    if (value instanceof GeoNumberValue nv) {
                        double d = nv.getDouble();
                        if (!Double.isNaN(d) && !Double.isInfinite(d)) {
                            data.add(d);
                        }
                    }
                }
            } else {
                for (GeoElement geo : app.getSelectionManager().getSelectedGeos()) {
                    collectSelectionNumbers(geo, data, 0);
                }
            }
        } catch (RuntimeException e) {
            setError(e.getMessage() == null ? e.toString() : e.getMessage());
            return false;
        }
        values = data;
        computeStats(data);
        updateStatLabels();
        drawHistogram();
        if (data.isEmpty()) {
            setError(I18nUtil.getString("stats.noData"));
            return false;
        }
        setError(null);
        return true;
    }

    private void collectSelectionNumbers(GeoElement geo, List<Double> out, int depth) {
        if (geo == null || depth > 2) {
            return;
        }
        if (geo instanceof GeoNumberValue nv) {
            double d = nv.getDouble();
            if (!Double.isNaN(d) && !Double.isInfinite(d)) {
                out.add(d);
            }
        } else if (geo instanceof GeoList list) {
            int size = list.size();
            for (int i = 0; i < size; i++) {
                GeoElement element = list.get(i);
                collectSelectionNumbers(element, out, depth + 1);
            }
        }
    }

    private void computeStats(List<Double> data) {
        int n = data.size();
        if (n == 0) {
            mean = median = min = max = q1 = q3 = stdDev = variance = range = iqr = sum
                    = Double.NaN;
            return;
        }
        List<Double> sorted = new ArrayList<>(data);
        Collections.sort(sorted);
        sum = 0;
        for (double d : data) {
            sum += d;
        }
        mean = sum / n;
        min = sorted.get(0);
        max = sorted.get(n - 1);
        median = percentile(sorted, 0.5);
        q1 = percentile(sorted, 0.25);
        q3 = percentile(sorted, 0.75);
        range = max - min;
        iqr = q3 - q1;
        if (n > 1) {
            double var = 0;
            for (double d : data) {
                var += (d - mean) * (d - mean);
            }
            var /= (n - 1);
            variance = var;
            stdDev = Math.sqrt(var);
        } else {
            variance = 0;
            stdDev = 0;
        }
    }

    private static double percentile(List<Double> sorted, double p) {
        int n = sorted.size();
        if (n == 1) {
            return sorted.get(0);
        }
        double pos = p * (n - 1);
        int lower = (int) Math.floor(pos);
        int upper = (int) Math.ceil(pos);
        if (lower == upper) {
            return sorted.get(lower);
        }
        double frac = pos - lower;
        return sorted.get(lower) * (1 - frac) + sorted.get(upper) * frac;
    }

    private void updateStatLabels() {
        if (values.isEmpty()) {
            for (Label l : statValues) {
                l.setText("-");
            }
            return;
        }
        statValues[0].setText(String.valueOf(values.size()));
        statValues[1].setText(format(mean));
        statValues[2].setText(format(median));
        statValues[3].setText(format(min));
        statValues[4].setText(format(max));
        statValues[5].setText(format(q1));
        statValues[6].setText(format(q3));
        statValues[7].setText(format(stdDev));
        statValues[8].setText(format(variance));
        statValues[9].setText(format(range));
        statValues[10].setText(format(iqr));
        statValues[11].setText(format(sum));
    }

    private static String format(double v) {
        if (Double.isNaN(v)) {
            return "-";
        }
        if (Math.abs(v - Math.rint(v)) < 1e-9 && Math.abs(v) < 1e12) {
            return String.valueOf((long) Math.rint(v));
        }
        return String.format(java.util.Locale.ROOT, "%.4f", v);
    }

    private void drawHistogram() {
        double width = Math.max(240, histogram.getWidth());
        double height = Math.max(140, histogram.getHeight());
        GraphicsContext gc = histogram.getGraphicsContext2D();
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, width, height);
        if (values.isEmpty()) {
            gc.setFill(Color.web("#808080"));
            gc.setFont(javafx.scene.text.Font.font(12));
            gc.fillText(I18nUtil.getString("stats.noData"), 12, 24);
            return;
        }
        double left = 30;
        double right = 12;
        double top = 12;
        double bottom = 22;
        double plotW = Math.max(10, width - left - right);
        double plotH = Math.max(10, height - top - bottom);
        gc.setStroke(Color.web("#808080"));
        gc.setLineWidth(1);
        gc.strokeLine(left, top + plotH, left + plotW, top + plotH);
        gc.strokeLine(left, top, left, top + plotH);

        int bins = Math.max(1, Math.min(20, (int) Math.ceil(Math.sqrt(values.size()))));
        double range = max - min;
        int[] counts = new int[bins];
        if (range < 1e-12) {
            counts[0] = values.size();
        } else {
            for (double d : values) {
                int idx = (int) Math.floor((d - min) / range * bins);
                idx = Math.max(0, Math.min(bins - 1, idx));
                counts[idx]++;
            }
        }
        int maxCount = 1;
        for (int c : counts) {
            maxCount = Math.max(maxCount, c);
        }
        double slot = plotW / bins;
        gc.setFill(Color.color(0.30, 0.47, 0.85, 0.55));
        for (int i = 0; i < bins; i++) {
            double barH = plotH * counts[i] / maxCount;
            gc.fillRect(left + i * slot + slot * 0.08, top + plotH - barH, slot * 0.84, barH);
        }
        gc.setFill(Color.web("#606060"));
        gc.setFont(javafx.scene.text.Font.font(10));
        gc.fillText(format(min), left, top + plotH + 15);
        gc.fillText(format(max), left + plotW - 34, top + plotH + 15);
        gc.fillText("n=" + values.size(), left + plotW / 2 - 16, top + 12);
    }

    private void setError(String message) {
        boolean has = message != null && !message.isEmpty();
        errorLabel.setText(has ? message : "");
        errorLabel.setVisible(has);
        errorLabel.setManaged(has);
    }

    public int getStatsCount() {
        return values.size();
    }

    public double getStatsMean() {
        return mean;
    }

    public double getStatsStdDev() {
        return stdDev;
    }

    public double getStatsVariance() {
        return variance;
    }

    public double getStatsRange() {
        return range;
    }

    public double getStatsIqr() {
        return iqr;
    }

    public List<Double> getValues() {
        return Arrays.asList(values.toArray(new Double[0]));
    }

    public Canvas getHistogram() {
        return histogram;
    }
    // ------------------------------------------------------------------
    // 内核 View 接口（简化视图无需响应全部事件）
    // ------------------------------------------------------------------

    @Override
    public void add(com.bingbaihanji.geo.common.kernel.geos.GeoElement geo) {
    }

    @Override
    public void remove(com.bingbaihanji.geo.common.kernel.geos.GeoElement geo) {
    }

    @Override
    public void rename(com.bingbaihanji.geo.common.kernel.geos.GeoElement geo) {
    }

    @Override
    public void update(com.bingbaihanji.geo.common.kernel.geos.GeoElement geo) {
    }

    @Override
    public void updateVisualStyle(com.bingbaihanji.geo.common.kernel.geos.GeoElement geo,
            com.bingbaihanji.geo.common.kernel.geos.GProperty prop) {
    }

    @Override
    public void updateAuxiliaryObject(com.bingbaihanji.geo.common.kernel.geos.GeoElement geo) {
    }

    @Override
    public void repaintView() {
    }

    @Override
    public boolean suggestRepaint() {
        return false;
    }

    @Override
    public void reset() {
    }

    @Override
    public void clearView() {
    }

    @Override
    public void setMode(int mode, com.bingbaihanji.geo.common.kernel.ModeSetter m) {
    }

    @Override
    public int getViewID() {
        return com.bingbaihanji.geo.common.main.App.VIEW_DATA_ANALYSIS;
    }

    @Override
    public boolean hasFocus() {
        return false;
    }

}
