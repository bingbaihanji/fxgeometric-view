package com.bingbaihanji.gfv.gui.view;

import java.util.Locale;

import com.bingbaihanji.geo.common.gui.view.probcalculator.ProbabilityCalculatorView;
import com.bingbaihanji.geo.common.gui.view.probcalculator.ProbabilityManager;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.StringConverter;

/**
 * GFV 概率计算器视图（对照 desktop 的 ProbabilityCalculatorViewD 的 JavaFX 简化实现）。
 * <p>
 * 复用公共 {@link ProbabilityManager} 的分布参数与概率算法；支持连续/离散分布选择、参数输入、
 * 左尾/区间/右尾/双尾概率、累计开关以及 Canvas 密度/CDF 图，支持拖拽区间控制点。
 * 与完整 desktop 版相比，概率表格与统计分析子页等暂未移植（登记简化）。
 */
public final class GfvProbabilityCalculatorView extends VBox implements com.bingbaihanji.geo.common.kernel.View {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final ProbabilityManager manager;
    private final StringConverter<Dist> distConverter;
    private final ComboBox<Dist> distCombo = new ComboBox<>();
    private final Label distLabel = new Label();
    private final Label[] paramLabels = new Label[ProbabilityCalculatorView.maxParameterCount];
    private final TextField[] paramFields = new TextField[ProbabilityCalculatorView.maxParameterCount];
    private final FlowPane paramPane = new FlowPane(6, 4);
    private final CheckBox cumulativeBox = new CheckBox();
    private final ToggleButton leftButton = new ToggleButton();
    private final ToggleButton intervalButton = new ToggleButton();
    private final ToggleButton rightButton = new ToggleButton();
    private final ToggleButton twoTailedButton = new ToggleButton();
    private final ToggleGroup modeGroup = new ToggleGroup();
    private final TextField lowField = new TextField();
    private final TextField highField = new TextField();
    private final Label resultLabel = new Label();
    private final Label errorLabel = new Label();
    private final Canvas canvas = new Canvas(380, 220);

    private Dist selectedDist = Dist.NORMAL;
    private GeoNumberValue[] params;
    private int probMode = 0; // PROB_INTERVAL
    private boolean cumulative = false;
    private boolean updating;
    private double lastProbability = Double.NaN;
    private double plotXMin = -4;
    private double plotXMax = 4;
    // 最近一次绘制后的绘图区几何 (用于拖拽边界控制点)
    private double plotLeft = 26;
    private double plotWidth = 300;
    // 当前拖拽的边界 (下界/上界)
    private boolean draggingLow;
    private boolean draggingHigh;

    private static final int PROB_INTERVAL = 0;
    private static final int PROB_LEFT = 1;
    private static final int PROB_RIGHT = 2;
    private static final int PROB_TWO_TAILED = 3;

    public GfvProbabilityCalculatorView(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        this.manager = new ProbabilityManager(app, null);
        getStyleClass().add("gfv-prob-view");
        setPadding(new Insets(6));
        setSpacing(5);

        distLabel.getStyleClass().add("gfv-prob-label");
        this.distConverter = new StringConverter<>() {
            @Override
            public String toString(Dist object) {
                return object == null ? "" : distributionName(object);
            }

            @Override
            public Dist fromString(String string) {
                return null;
            }
        };
        distCombo.setConverter(distConverter);
        distCombo.setItems(FXCollections.observableArrayList(Dist.values()));
        distCombo.getSelectionModel().select(Dist.NORMAL);
        distCombo.setOnAction(e -> {
            if (!updating && distCombo.getValue() != null) {
                setDistribution(distCombo.getValue());
            }
        });
        HBox distRow = new HBox(6, distLabel, distCombo);
        distRow.setAlignment(Pos.CENTER_LEFT);

        for (int i = 0; i < ProbabilityCalculatorView.maxParameterCount; i++) {
            paramLabels[i] = new Label();
            paramFields[i] = new TextField();
            paramFields[i].setPrefColumnCount(5);
            paramFields[i].getStyleClass().add("gfv-prob-input");
            final TextField field = paramFields[i];
            field.setOnAction(e -> onParametersChanged());
            field.focusedProperty().addListener((obs, was, now) -> {
                if (was && !now) {
                    onParametersChanged();
                }
            });
        }
        paramPane.setAlignment(Pos.CENTER_LEFT);

        cumulativeBox.setOnAction(e -> {
            if (!updating) {
                cumulative = cumulativeBox.isSelected();
                drawPlot();
            }
        });

        leftButton.setToggleGroup(modeGroup);
        intervalButton.setToggleGroup(modeGroup);
        rightButton.setToggleGroup(modeGroup);
        twoTailedButton.setToggleGroup(modeGroup);
        leftButton.setOnAction(e -> selectMode(PROB_LEFT));
        intervalButton.setOnAction(e -> selectMode(PROB_INTERVAL));
        rightButton.setOnAction(e -> selectMode(PROB_RIGHT));
        twoTailedButton.setOnAction(e -> selectMode(PROB_TWO_TAILED));
        intervalButton.setSelected(true);
        FlowPane modeRow = new FlowPane(4, 4, cumulativeBox, leftButton, intervalButton,
                twoTailedButton, rightButton);
        modeRow.setAlignment(Pos.CENTER_LEFT);

        lowField.setPrefColumnCount(6);
        highField.setPrefColumnCount(6);
        lowField.getStyleClass().add("gfv-prob-input");
        highField.getStyleClass().add("gfv-prob-input");
        lowField.setOnAction(e -> recomputeFromFields());
        highField.setOnAction(e -> recomputeFromFields());
        lowField.focusedProperty().addListener((obs, was, now) -> {
            if (was && !now) {
                recomputeFromFields();
            }
        });
        highField.focusedProperty().addListener((obs, was, now) -> {
            if (was && !now) {
                recomputeFromFields();
            }
        });
        HBox boundsRow = new HBox(4, new Label("a:"), lowField, new Label("b:"), highField);
        boundsRow.setAlignment(Pos.CENTER_LEFT);

        resultLabel.getStyleClass().add("gfv-prob-result");
        resultLabel.setWrapText(true);
        errorLabel.getStyleClass().add("gfv-prop-error");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        canvas.getStyleClass().add("gfv-prob-canvas");
        canvas.setOnMousePressed(e -> beginBoundaryDrag(e.getX()));
        canvas.setOnMouseDragged(e -> updateBoundaryDrag(e.getX()));
        canvas.setOnMouseReleased(e -> {
            draggingLow = false;
            draggingHigh = false;
        });
        widthProperty().addListener((obs, oldV, newV) -> {
            double w = Math.max(300, newV.doubleValue() - 24);
            if (Math.abs(canvas.getWidth() - w) > 1) {
                canvas.setWidth(w);
                drawPlot();
            }
        });

        getChildren().addAll(distRow, paramPane, modeRow, boundsRow, canvas, resultLabel, errorLabel);
        VBox.setVgrow(canvas, Priority.SOMETIMES);
        setLabels();
        setDistributionInternal(Dist.NORMAL, true);
    }

    public void setLabels() {
        distLabel.setText(loc.getMenu("Distribution") + ":");
        cumulativeBox.setText(loc.getMenu("Cumulative"));
        leftButton.setText(loc.getMenu("LeftProb"));
        intervalButton.setText(loc.getMenu("Interval"));
        rightButton.setText(loc.getMenu("RightProb"));
        twoTailedButton.setText(loc.getMenu("TwoTailedProb"));
        updating = true;
        try {
            // 重新设置转换器以刷新分布下拉框当前项的显示文案
            Dist current = distCombo.getValue();
            distCombo.setConverter(distConverter);
            distCombo.setValue(null);
            distCombo.setValue(current);
        } finally {
            updating = false;
        }
        if (params != null && selectedDist != null) {
            updateParameterControls();
        }
    }

    private String distributionName(Dist dist) {
        String key = switch (dist) {
            case NORMAL -> "Distribution.Normal";
            case STUDENT -> "Distribution.StudentT";
            case CHISQUARE -> "Distribution.ChiSquare";
            case F -> "Distribution.F";
            case EXPONENTIAL -> "Distribution.Exponential";
            case CAUCHY -> "Distribution.Cauchy";
            case WEIBULL -> "Distribution.Weibull";
            case GAMMA -> "Distribution.Gamma";
            case BETA -> "Distribution.Beta";
            case LOGNORMAL -> "Distribution.Lognormal";
            case LOGISTIC -> "Distribution.Logistic";
            case BINOMIAL -> "Distribution.Binomial";
            case PASCAL -> "Distribution.Pascal";
            case POISSON -> "Distribution.Poisson";
            case HYPERGEOMETRIC -> "Distribution.Hypergeometric";
        };
        return loc.getMenu(key);
    }

    public void selectDistribution(Dist dist) {
        updating = true;
        distCombo.getSelectionModel().select(dist);
        updating = false;
        setDistribution(dist);
    }

    private void setDistribution(Dist dist) {
        setDistributionInternal(dist, true);
    }

    private void setDistributionInternal(Dist dist, boolean resetBounds) {
        selectedDist = dist;
        params = ProbabilityManager.getDefaultParameters(dist, app.getKernel().getConstruction());
        updateParameterControls();
        if (resetBounds) {
            setDefaultBounds();
        }
        recomputeFromFields();
        drawPlot();
        if (gui != null) {
            gui.updateStyleBar();
        }
    }

    private void updateParameterControls() {
        updating = true;
        try {
            String[][] labels = manager.getParameterLabelArray(loc);
            int count = ProbabilityManager.getParamCount(selectedDist);
            paramPane.getChildren().clear();
            for (int i = 0; i < ProbabilityCalculatorView.maxParameterCount; i++) {
                boolean visible = i < count;
                paramLabels[i].setVisible(visible);
                paramLabels[i].setManaged(visible);
                paramFields[i].setVisible(visible);
                paramFields[i].setManaged(visible);
                if (visible) {
                    paramLabels[i].setText(labels[selectedDist.ordinal()][i]);
                    paramFields[i].setText(formatNumber(params[i].getDouble()));
                    paramPane.getChildren().addAll(paramLabels[i], paramFields[i]);
                }
            }
        } finally {
            updating = false;
        }
    }

    private void setDefaultBounds() {
        Double[] measures = manager.getDistributionMeasures(selectedDist, params);
        double mean = measures != null && measures[0] != null && !measures[0].isNaN()
                ? measures[0] : 0;
        double sigma = measures != null && measures.length > 1 && measures[1] != null
                && measures[1] > 0 && !measures[1].isNaN() ? measures[1] : 1;
        plotXMin = mean - 4 * sigma;
        plotXMax = mean + 4 * sigma;
        if (selectedDist == Dist.EXPONENTIAL || selectedDist == Dist.CHISQUARE
                || selectedDist == Dist.F || selectedDist == Dist.GAMMA
                || selectedDist == Dist.WEIBULL || selectedDist == Dist.LOGNORMAL) {
            plotXMin = Math.max(0, plotXMin);
            if (plotXMax <= plotXMin) {
                plotXMax = plotXMin + 4 * sigma;
            }
        }
        double low;
        double high;
        if (manager.isDiscrete(selectedDist)) {
            low = Math.round(Math.max(0, mean - sigma));
            high = Math.round(Math.max(low + 1, mean + sigma));
        } else {
            low = mean - sigma;
            high = mean + sigma;
            if (selectedDist == Dist.EXPONENTIAL || selectedDist == Dist.CHISQUARE
                    || selectedDist == Dist.F || selectedDist == Dist.GAMMA
                    || selectedDist == Dist.WEIBULL || selectedDist == Dist.LOGNORMAL) {
                low = Math.max(0, low);
                high = Math.max(low + sigma, high);
            }
        }
        if (lowField != null) {
            lowField.setText(formatNumber(low));
            highField.setText(formatNumber(high));
        }
    }

    private void selectMode(int mode) {
        if (updating) {
            return;
        }
        probMode = mode;
        recomputeFromFields();
        drawPlot();
    }

    private void onParametersChanged() {
        if (updating) {
            return;
        }
        int count = ProbabilityManager.getParamCount(selectedDist);
        GeoNumberValue[] newParams = new GeoNumberValue[count];
        for (int i = 0; i < count; i++) {
            Double value = parseNumber(paramFields[i].getText());
            if (value == null) {
                setError(loc.getError("NumberExpected"));
                return;
            }
            newParams[i] = new GeoNumeric(app.getKernel().getConstruction(), value);
        }
        params = newParams;
        setError(null);
        recomputeFromFields();
        drawPlot();
    }

    private Double parseNumber(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            GeoNumberValue value = app.getKernel().getAlgebraProcessor()
                    .evaluateToNumeric(text.trim(), false);
            if (value != null && !Double.isNaN(value.getDouble())) {
                return value.getDouble();
            }
        } catch (RuntimeException ignored) {
            // fallback below
        }
        try {
            double d = Double.parseDouble(text.trim());
            return Double.isNaN(d) ? null : d;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void setError(String message) {
        boolean has = message != null && !message.isEmpty();
        errorLabel.setText(has ? message : "");
        errorLabel.setVisible(has);
        errorLabel.setManaged(has);
    }

    /**
     * 从下/上界输入框读取并计算当前概率，返回计算结果（无效时为 NaN）。
     */
    public double recomputeFromFields() {
        if (updating) {
            return lastProbability;
        }
        Double low = parseNumber(lowField.getText());
        Double high = parseNumber(highField.getText());
        if (low == null || high == null || params == null) {
            setError(loc.getError("NumberExpected"));
            lastProbability = Double.NaN;
            resultLabel.setText("—");
            return lastProbability;
        }
        if ((probMode == PROB_INTERVAL || probMode == PROB_TWO_TAILED) && low > high) {
            setError(I18nUtil.getString("prob.invalidInterval"));
            lastProbability = Double.NaN;
            resultLabel.setText("—");
            return lastProbability;
        }
        try {
            double probability;
            switch (probMode) {
                case PROB_LEFT:
                    probability = manager.probability(high, params, selectedDist, true);
                    break;
                case PROB_RIGHT:
                    probability = 1.0 - manager.probability(low, params, selectedDist, true);
                    break;
                case PROB_TWO_TAILED:
                    double left = manager.probability(low, params, selectedDist, true);
                    double right = manager.rightProbability(high, params, selectedDist);
                    probability = left + right;
                    break;
                case PROB_INTERVAL:
                default:
                    probability = manager.intervalProbability(low, high, selectedDist, params,
                            PROB_INTERVAL);
                    break;
            }
            if (Double.isNaN(probability) || Double.isInfinite(probability)) {
                probability = 0;
            }
            setError(null);
            lastProbability = probability;
            resultLabel.setText(buildResultText(low, high, probability));
            return probability;
        } catch (Throwable t) {
            Log.debug(t);
            setError(t.getLocalizedMessage() == null ? t.toString() : t.getLocalizedMessage());
            lastProbability = Double.NaN;
            resultLabel.setText("—");
            return lastProbability;
        }
    }

    private String buildResultText(double low, double high, double probability) {
        String result = formatNumber(probability);
        return switch (probMode) {
            case PROB_LEFT -> "P(X ≤ " + formatNumber(high) + ") = " + result;
            case PROB_RIGHT -> "P(X ≥ " + formatNumber(low) + ") = " + result;
            case PROB_TWO_TAILED -> "P(X ≤ " + formatNumber(low) + ") + P(X ≥ "
                    + formatNumber(high) + ") = " + result;
            case PROB_INTERVAL -> "P(" + formatNumber(low) + " ≤ X ≤ " + formatNumber(high)
                    + ") = " + result;
            default -> "P(" + formatNumber(low) + " ≤ X ≤ " + formatNumber(high)
                    + ") = " + result;
        };
    }

    private static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9 && Math.abs(value) < 1e12) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.6g", value);
    }

    private void drawPlot() {
        if (canvas == null || params == null) {
            return;
        }
        double width = Math.max(240, canvas.getWidth());
        double height = Math.max(160, canvas.getHeight());
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, width, height);
        double left = 26;
        double right = 14;
        double top = 12;
        double bottom = 24;
        double plotW = Math.max(10, width - left - right);
        double plotH = Math.max(10, height - top - bottom);
        plotLeft = left;
        plotWidth = plotW;

        double low = 0;
        double high = 1;
        try {
            Double parsedLow = parseNumber(lowField.getText());
            Double parsedHigh = parseNumber(highField.getText());
            if (parsedLow != null) {
                low = parsedLow;
            }
            if (parsedHigh != null) {
                high = parsedHigh;
            }
        } catch (RuntimeException ignored) {
            // 使用默认范围
        }

        // 坐标轴
        gc.setStroke(Color.web("#808080"));
        gc.setLineWidth(1);
        gc.strokeLine(left, top + plotH, left + plotW, top + plotH);
        gc.strokeLine(left, top, left, top + plotH);

        boolean discrete = manager.isDiscrete(selectedDist);
        try {
            if (discrete) {
                drawDiscretePlot(gc, left, top, plotW, plotH, low, high);
            } else {
                drawContinuousPlot(gc, left, top, plotW, plotH, low, high);
            }
        } catch (Throwable t) {
            Log.debug(t);
        }
        drawBoundaryHandles(gc, left, top, plotW, plotH, low, high);
        gc.setFill(Color.web("#606060"));
        gc.setFont(javafx.scene.text.Font.font(10));
        gc.fillText(formatNumber(plotXMin), left, top + plotH + 16);
        gc.fillText(formatNumber(plotXMax), left + plotW - 36, top + plotH + 16);
    }

    /**
     * 绘制可拖拽边界控制点.
     */
    private void drawBoundaryHandles(GraphicsContext gc, double left, double top, double plotW,
            double plotH, double low, double high) {
        boolean showLow = probMode != PROB_LEFT;
        boolean showHigh = probMode != PROB_RIGHT;
        if (showLow) {
            drawBoundaryHandle(gc, low, left, top, plotW, plotH);
        }
        if (showHigh) {
            drawBoundaryHandle(gc, high, left, top, plotW, plotH);
        }
    }

    /**
     * 绘制单个边界控制点 (位于横轴上).
     */
    private void drawBoundaryHandle(GraphicsContext gc, double value, double left, double top,
            double plotW, double plotH) {
        if (value < plotXMin || value > plotXMax) {
            return;
        }
        double px = toX(value, left, plotW);
        double py = top + plotH;
        gc.setFill(Color.web("#e08020"));
        gc.fillOval(px - 4, py - 4, 8, 8);
        gc.setStroke(Color.web("#a05010"));
        gc.setLineWidth(1);
        gc.strokeOval(px - 4, py - 4, 8, 8);
    }

    /**
     * 鼠标按下时查找最近的边界控制点.
     */
    private void beginBoundaryDrag(double px) {
        draggingLow = false;
        draggingHigh = false;
        if (params == null || plotXMax <= plotXMin || plotWidth <= 0) {
            return;
        }
        Double low = parseNumber(lowField.getText());
        Double high = parseNumber(highField.getText());
        boolean canLow = probMode != PROB_LEFT;
        boolean canHigh = probMode != PROB_RIGHT;
        double dLow = canLow && low != null
                ? Math.abs(px - plotPixel(low)) : Double.POSITIVE_INFINITY;
        double dHigh = canHigh && high != null
                ? Math.abs(px - plotPixel(high)) : Double.POSITIVE_INFINITY;
        double threshold = 14.0;
        if (Math.min(dLow, dHigh) > threshold) {
            return;
        }
        if (dLow < dHigh) {
            draggingLow = true;
        } else {
            draggingHigh = true;
            draggingLow = false;
        }
    }

    /**
     * 拖拽边界控制点并更新概率.
     */
    private void updateBoundaryDrag(double px) {
        if ((!draggingLow && !draggingHigh) || plotXMax <= plotXMin || plotWidth <= 0) {
            return;
        }
        double value = plotXMin + (px - plotLeft) / plotWidth * (plotXMax - plotXMin);
        value = Math.max(plotXMin, Math.min(plotXMax, value));
        if (manager.isDiscrete(selectedDist)) {
            value = Math.round(value);
        }
        if (draggingLow) {
            setBoundaryValue(false, value);
        } else if (draggingHigh) {
            setBoundaryValue(true, value);
        }
    }

    /**
     * 把数值映射到绘图区像素 x.
     */
    private double plotPixel(double value) {
        if (plotXMax <= plotXMin) {
            return plotLeft;
        }
        return plotLeft + (value - plotXMin) / (plotXMax - plotXMin) * plotWidth;
    }

    /**
     * 设置下界或上界并重新计算概率.
     *
     * @param upper 是否上界
     * @param value 新边界值
     * @return 是否成功更新
     */
    public boolean setBoundaryValue(boolean upper, double value) {
        if (params == null || !Double.isFinite(value)) {
            return false;
        }
        if (manager.isDiscrete(selectedDist)) {
            value = Math.round(value);
        }
        boolean boundedInterval = probMode == PROB_INTERVAL || probMode == PROB_TWO_TAILED;
        Double parsedLow = parseNumber(lowField.getText());
        Double parsedHigh = parseNumber(highField.getText());
        double low = parsedLow == null ? plotXMin : parsedLow;
        double high = parsedHigh == null ? plotXMax : parsedHigh;
        double gap = manager.isDiscrete(selectedDist) ? 1.0 : 1e-6;
        if (upper) {
            if (boundedInterval) {
                value = Math.max(value, low + gap);
            }
            value = Math.max(plotXMin, Math.min(plotXMax, value));
            highField.setText(formatNumber(value));
        } else {
            if (boundedInterval) {
                value = Math.min(value, high - gap);
            }
            value = Math.max(plotXMin, Math.min(plotXMax, value));
            lowField.setText(formatNumber(value));
        }
        recomputeFromFields();
        drawPlot();
        return true;
    }

    private void drawContinuousPlot(GraphicsContext gc, double left, double top, double plotW,
            double plotH, double low, double high) {
        int samples = 120;
        double[] xs = new double[samples + 1];
        double[] ys = new double[samples + 1];
        double yMax = 0;
        for (int i = 0; i <= samples; i++) {
            double x = plotXMin + (plotXMax - plotXMin) * i / samples;
            xs[i] = x;
            double y;
            try {
                if (cumulative) {
                    y = manager.probability(x, params, selectedDist, true);
                } else {
                    // GeoGebra 的连续分布算法默认给出 CDF，密度由数值微分得到
                    double h = 1e-4 * Math.max(1.0, Math.abs(x));
                    double cdfLeft = manager.probability(x - h, params, selectedDist, true);
                    double cdfRight = manager.probability(x + h, params, selectedDist, true);
                    y = (cdfRight - cdfLeft) / (2 * h);
                }
            } catch (RuntimeException e) {
                y = 0;
            }
            if (Double.isNaN(y) || Double.isInfinite(y)) {
                y = 0;
            }
            ys[i] = y;
            yMax = Math.max(yMax, y);
        }
        if (yMax <= 0) {
            yMax = 1;
        }
        double baseline = top + plotH;

        if (!cumulative) {
            gc.setFill(Color.color(0.45, 0.35, 0.85, 0.28));
            int i = 0;
            while (i <= samples) {
                double x = xs[i];
                boolean in = inShadedInterval(x, low, high);
                if (!in) {
                    i++;
                    continue;
                }
                int start = i;
                while (i <= samples && inShadedInterval(xs[i], low, high)) {
                    i++;
                }
                int end = Math.min(samples, i - 1);
                if (end > start) {
                    double[] px = new double[end - start + 2];
                    double[] py = new double[end - start + 2];
                    px[0] = toX(xs[start], left, plotW);
                    py[0] = baseline;
                    for (int k = start; k <= end; k++) {
                        px[k - start + 1] = toX(xs[k], left, plotW);
                        py[k - start + 1] = toY(ys[k], yMax, top, plotH);
                    }
                    px[px.length - 1] = toX(xs[end], left, plotW);
                    py[py.length - 1] = baseline;
                    gc.fillPolygon(px, py, px.length);
                }
            }
        }
        gc.setStroke(Color.web("#4d37b8"));
        gc.setLineWidth(2);
        gc.beginPath();
        for (int i = 0; i <= samples; i++) {
            double px = toX(xs[i], left, plotW);
            double py = toY(ys[i], yMax, top, plotH);
            if (i == 0) {
                gc.moveTo(px, py);
            } else {
                gc.lineTo(px, py);
            }
        }
        gc.stroke();
        gc.setStroke(Color.web("#e08020"));
        gc.setLineWidth(1);
        if (low >= plotXMin && low <= plotXMax) {
            double px = toX(low, left, plotW);
            gc.strokeLine(px, top, px, baseline);
        }
        if (high >= plotXMin && high <= plotXMax) {
            double px = toX(high, left, plotW);
            gc.strokeLine(px, top, px, baseline);
        }
    }

    private void drawDiscretePlot(GraphicsContext gc, double left, double top, double plotW,
            double plotH, double low, double high) {
        int kMin = (int) Math.floor(plotXMin);
        int kMax = (int) Math.ceil(plotXMax);
        if (kMax - kMin > 80) {
            kMax = kMin + 80;
        }
        int count = Math.max(1, kMax - kMin + 1);
        double[] values = new double[count];
        double yMax = 0;
        for (int i = 0; i < count; i++) {
            double y;
            try {
                y = manager.probability(kMin + i, params, selectedDist, cumulative);
            } catch (RuntimeException e) {
                y = 0;
            }
            if (Double.isNaN(y) || Double.isInfinite(y)) {
                y = 0;
            }
            values[i] = y;
            yMax = Math.max(yMax, y);
        }
        if (yMax <= 0) {
            yMax = 1;
        }
        double baseline = top + plotH;
        double slot = plotW / count;
        for (int i = 0; i < count; i++) {
            double k = kMin + i;
            double px = left + i * slot + slot * 0.12;
            double barW = Math.max(1, slot * 0.76);
            double barH = plotH * values[i] / yMax;
            boolean shaded = inShadedInterval(k, low, high);
            gc.setFill(shaded ? Color.color(0.45, 0.35, 0.85, 0.55) : Color.color(0.55, 0.55, 0.65, 0.35));
            gc.fillRect(px, baseline - barH, barW, barH);
        }
        gc.setStroke(Color.web("#e08020"));
        gc.setLineWidth(1);
        if (low >= kMin && low <= kMax) {
            double px = toX(low, left, plotW);
            gc.strokeLine(px, top, px, baseline);
        }
        if (high >= kMin && high <= kMax) {
            double px = toX(high, left, plotW);
            gc.strokeLine(px, top, px, baseline);
        }
    }

    private boolean inShadedInterval(double x, double low, double high) {
        if (probMode == PROB_LEFT || probMode == PROB_RIGHT) {
            if (probMode == PROB_LEFT) {
                return x <= high;
            }
            return x >= low;
        }
        if (probMode == PROB_TWO_TAILED) {
            return x <= low || x >= high;
        }
        return x >= low && x <= high;
    }

    private double toX(double x, double left, double plotW) {
        if (plotXMax <= plotXMin) {
            return left;
        }
        return left + (x - plotXMin) / (plotXMax - plotXMin) * plotW;
    }

    private double toY(double y, double yMax, double top, double plotH) {
        if (yMax <= 0) {
            return top + plotH;
        }
        return top + plotH - Math.max(0, Math.min(1, y / yMax)) * plotH;
    }

    public void setModeForTest(int mode) {
        probMode = mode;
        updating = true;
        leftButton.setSelected(mode == PROB_LEFT);
        intervalButton.setSelected(mode == PROB_INTERVAL);
        rightButton.setSelected(mode == PROB_RIGHT);
        twoTailedButton.setSelected(mode == PROB_TWO_TAILED);
        updating = false;
        recomputeFromFields();
        drawPlot();
    }

    public void setBoundsForTest(double low, double high) {
        lowField.setText(formatNumber(low));
        highField.setText(formatNumber(high));
        recomputeFromFields();
        drawPlot();
    }

    public double getLastProbability() {
        return lastProbability;
    }

    public String getResultText() {
        return resultLabel.getText();
    }

    public Dist getSelectedDistribution() {
        return selectedDist;
    }

    public Canvas getPlotCanvas() {
        return canvas;
    }

    public void redrawPlot() {
        drawPlot();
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
        return com.bingbaihanji.geo.common.main.App.VIEW_PROBABILITY_CALCULATOR;
    }

    @Override
    public boolean hasFocus() {
        return false;
    }

}
