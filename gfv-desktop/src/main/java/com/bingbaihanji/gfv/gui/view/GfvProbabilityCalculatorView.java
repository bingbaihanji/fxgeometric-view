package com.bingbaihanji.gfv.gui.view;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.gui.view.probcalculator.ProbabilityCalculatorView;
import com.bingbaihanji.geo.common.gui.view.probcalculator.ProbabilityManager;
import com.bingbaihanji.geo.common.gui.view.probcalculator.StatisticsCollection;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumberValue;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.kernel.statistics.AlgoDistribution;
import com.bingbaihanji.geo.common.main.GeoGebraColorConstants;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings;
import com.bingbaihanji.geo.common.main.settings.ProbabilityCalculatorSettings.Dist;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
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
 * GFV 概率计算器视图 (对照 desktop 的 ProbabilityCalculatorViewD 的 JavaFX 实现).
 * <p>
 * 复用公共 {@link ProbabilityManager} 的分布参数与概率算法, 支持连续/离散分布选择, 参数输入, 
 * 左尾/区间/右尾/双尾概率, 累计开关, Canvas 密度/CDF 图, 拖拽区间控制点, 离散分布概率表格,
 * 并通过 {@link GfvStatisticsCalculator} 提供统计检验子页, 支持把当前分布图导出到绘图区.
 */
public final class GfvProbabilityCalculatorView extends VBox implements com.bingbaihanji.geo.common.kernel.View {

    // 离散概率表格最大行数上限
    private static final int MAX_TABLE_ROWS = 500;
    // 概率表格首选宽度
    private static final double TABLE_PREF_WIDTH = 170;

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
    private final Button exportButton = new Button();
    private final TabPane tabPane = new TabPane();
    private final Tab distributionTab = new Tab();
    private final Tab statisticsTab = new Tab();
    private final GfvStatisticsCalculator statisticsCalculator;
    // 离散概率表格相关控件与状态
    private final TableView<ProbRow> table = new TableView<>();
    private final TableColumn<ProbRow, String> kColumn = new TableColumn<>();
    private final TableColumn<ProbRow, String> probColumn = new TableColumn<>();
    private final VBox tableBox = new VBox(4);
    private final ObservableList<ProbRow> tableItems = FXCollections.observableArrayList();
    private final HBox plotRow = new HBox(6);
    private boolean updatingTable;
    private boolean tableDirty = true;

    private Dist selectedDist = Dist.NORMAL;
    private GeoNumberValue[] params;
    private int probMode = 0; // PROB_INTERVAL
    private boolean cumulative = false;
    private boolean updating;
    // 是否正在把设置对象同步到视图, 避免回写设置形成递归
    private boolean syncing;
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
                tableDirty = true;
                drawPlot();
                syncSettingsFromView();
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
        exportButton.getStyleClass().add("gfv-prob-export");
        exportButton.setOnAction(e -> exportToGraphicsView());
        FlowPane modeRow = new FlowPane(4, 4, cumulativeBox, leftButton, intervalButton,
                twoTailedButton, rightButton, exportButton);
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
            updateCanvasWidth();
            drawPlot();
        });

        // 离散概率表格
        table.getStyleClass().add("gfv-prob-table");
        table.setEditable(false);
        table.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.MULTIPLE);
        table.getSelectionModel().getSelectedItems()
                .addListener((ListChangeListener<ProbRow>) c -> onTableSelectionChanged());
        kColumn.setCellValueFactory(cd -> new ReadOnlyStringWrapper(String.valueOf(cd.getValue().k)));
        probColumn.setCellValueFactory(cd -> new ReadOnlyStringWrapper(cd.getValue().probText));
        kColumn.setSortable(false);
        probColumn.setSortable(false);
        kColumn.setPrefWidth(46);
        probColumn.setPrefWidth(TABLE_PREF_WIDTH - 46);
        table.getColumns().add(kColumn);
        table.getColumns().add(probColumn);
        table.setItems(tableItems);
        table.setFixedCellSize(22);
        table.setPrefWidth(TABLE_PREF_WIDTH);
        table.setMinWidth(TABLE_PREF_WIDTH);
        table.setMaxWidth(TABLE_PREF_WIDTH);
        table.setRowFactory(tv -> new TableRow<ProbRow>() {
            @Override
            protected void updateItem(ProbRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else if (isRowHighlighted(item.k)) {
                    setStyle("-fx-background-color: rgba(120, 90, 220, 0.28);");
                } else {
                    setStyle("");
                }
            }
        });
        tableBox.getChildren().add(table);
        tableBox.setVisible(false);
        tableBox.setManaged(false);
        plotRow.getChildren().addAll(canvas, tableBox);
        plotRow.setAlignment(Pos.TOP_LEFT);

        VBox distributionPanel = new VBox(5);
        distributionPanel.getChildren().addAll(distRow, paramPane, modeRow, boundsRow, plotRow,
                resultLabel, errorLabel);
        VBox.setVgrow(plotRow, Priority.SOMETIMES);

        // 统计检验子页
        statisticsCalculator = new GfvStatisticsCalculator(app);
        distributionTab.setContent(distributionPanel);
        statisticsTab.setContent(statisticsCalculator.getNode());
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabPane.getTabs().addAll(distributionTab, statisticsTab);
        tabPane.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldTab, newTab) -> {
                    if (!updating && !syncing) {
                        syncSettingsFromView();
                    }
                });
        getChildren().add(tabPane);
        VBox.setVgrow(tabPane, Priority.ALWAYS);

        setLabels();
        if (app.getSettings().getProbCalcSettings().isIntervalSet()) {
            syncFromSettings();
        } else {
            setDistributionInternal(Dist.NORMAL, true);
        }
    }

    /**
     * 从应用设置同步概率计算器状态 (用于加载含 probabilityCalculator 的文件后).
     */
    public void syncFromSettings() {
        if (syncing) {
            return;
        }
        ProbabilityCalculatorSettings settings = app.getSettings().getProbCalcSettings();
        if (!settings.isIntervalSet()) {
            return;
        }
        syncing = true;
        try {
            updating = true;
            try {
                Dist dist = settings.getDistributionType() == null
                        ? Dist.NORMAL : settings.getDistributionType();
                selectedDist = dist;
                distCombo.getSelectionModel().select(dist);
                cumulative = settings.isCumulative();
                cumulativeBox.setSelected(cumulative);
                probMode = settings.getProbMode();
                leftButton.setSelected(probMode == PROB_LEFT);
                intervalButton.setSelected(probMode == PROB_INTERVAL);
                rightButton.setSelected(probMode == PROB_RIGHT);
                twoTailedButton.setSelected(probMode == PROB_TWO_TAILED);
                GeoNumberValue[] loadedParams = settings.getParameters();
                if (loadedParams != null && loadedParams.length > 0) {
                    params = loadedParams;
                } else {
                    params = ProbabilityManager.getDefaultParameters(dist,
                            app.getKernel().getConstruction());
                }
                updateParameterControls();
                setDefaultBounds();
                GeoNumberValue low = settings.getLow();
                GeoNumberValue high = settings.getHigh();
                if (low != null && Double.isFinite(low.getDouble())) {
                    lowField.setText(formatNumber(low.getDouble()));
                }
                if (high != null && Double.isFinite(high.getDouble())) {
                    highField.setText(formatNumber(high.getDouble()));
                }
                tableDirty = true;
            } finally {
                updating = false;
            }
            recomputeFromFields();
            drawPlot();
            if (statisticsCalculator != null) {
                StatisticsCollection collection = settings.getCollection();
                tabPane.getSelectionModel().select(
                        collection.isActive() ? statisticsTab : distributionTab);
                statisticsCalculator.syncFromCollection();
            }
        } finally {
            syncing = false;
        }
    }

    /**
     * 写出概率计算器与统计设置 XML.
     *
     * @param sb XML 构建器
     */
    public void getXML(XMLStringBuilder sb) {
        if (selectedDist == null) {
            return;
        }
        syncSettingsFromView();
        boolean statsActive = statisticsCalculator != null
                && tabPane.getSelectionModel().getSelectedItem() == statisticsTab;
        GfvProbabilityCalculatorXml.write(sb, app.getSettings().getProbCalcSettings(),
                statsActive);
    }

    /**
     * 把视图当前状态写回应用概率计算器设置, 避免保存 XML 与设置对象不一致.
     */
    private void syncSettingsFromView() {
        if (updating || syncing) {
            return;
        }
        ProbabilityCalculatorSettings settings = app.getSettings().getProbCalcSettings();
        syncing = true;
        boolean wasUpdating = updating;
        updating = true;
        try {
            if (selectedDist != null) {
                settings.setDistributionType(selectedDist);
            }
            if (params != null) {
                settings.setParameters(numericParameters(params));
            }
            settings.setCumulative(cumulative);
            Construction cons = app.getKernel().getConstruction();
            GeoNumberValue low = new GeoNumeric(cons, fieldValue(lowField, plotXMin));
            GeoNumberValue high = new GeoNumeric(cons, fieldValue(highField, plotXMax));
            settings.setProbInterval(probMode, low, high);
            if (statisticsCalculator != null) {
                StatisticsCollection collection = statisticsCalculator.getStatisticsCollection();
                settings.setCollection(collection);
                collection.setActive(tabPane.getSelectionModel().getSelectedItem()
                        == statisticsTab);
            }
        } finally {
            updating = wasUpdating;
            syncing = false;
        }
    }

    // 把视图参数数组转换为设置对象要求的 GeoNumeric 数组
    private GeoNumeric[] numericParameters(GeoNumberValue[] source) {
        if (source == null) {
            return new GeoNumeric[0];
        }
        GeoNumeric[] result = new GeoNumeric[source.length];
        Construction cons = app.getKernel().getConstruction();
        for (int i = 0; i < source.length; i++) {
            GeoNumberValue value = source[i];
            if (value instanceof GeoNumeric numeric) {
                result[i] = numeric;
            } else if (value != null) {
                result[i] = new GeoNumeric(cons, value.getDouble());
            } else {
                result[i] = new GeoNumeric(cons, Double.NaN);
            }
        }
        return result;
    }

    public void setLabels() {
        distLabel.setText(loc.getMenu("Distribution") + ":");
        cumulativeBox.setText(loc.getMenu("Cumulative"));
        leftButton.setText(loc.getMenu("LeftProb"));
        intervalButton.setText(loc.getMenu("Interval"));
        rightButton.setText(loc.getMenu("RightProb"));
        twoTailedButton.setText(loc.getMenu("TwoTailedProb"));
        distributionTab.setText(loc.getMenu("Distribution"));
        statisticsTab.setText(loc.getMenu("Statistics"));
        exportButton.setText(loc.getMenu("CopyToGraphics"));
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
        if (statisticsCalculator != null) {
            statisticsCalculator.setLabels();
        }
        updateTableHeader();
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
        tableDirty = true;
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
        syncSettingsFromView();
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
        syncSettingsFromView();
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
        tableDirty = true;
        setError(null);
        recomputeFromFields();
        drawPlot();
        syncSettingsFromView();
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
        } catch (RuntimeException e) {
            // 无法通过代数处理器解析时回退到 Double.parseDouble
            Log.debug(e);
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
     * 从下/上界输入框读取并计算当前概率, 返回计算结果(无效时为 NaN). 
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
            syncSettingsFromView();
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
        refreshProbabilityTable();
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
        } catch (RuntimeException e) {
            // 使用默认范围
            Log.debug(e);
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
            double y = continuousSampleValue(x);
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

    // ------------------------------------------------------------------
    // 概率表格
    // ------------------------------------------------------------------

    // 离散概率表格行数据
    private static final class ProbRow {

        // 取值 k
        private final int k;
        // 概率值
        private final double probability;
        // 格式化后的概率文本
        private final String probText;

        // 构造表格行
        private ProbRow(int k, double probability, String probText) {
            this.k = k;
            this.probability = probability;
            this.probText = probText;
        }
    }

    // 计算连续分布采样点的密度或累计值
    private double continuousSampleValue(double x) {
        double y;
        try {
            if (cumulative) {
                y = manager.probability(x, params, selectedDist, true);
            } else {
                // GeoGebra 的连续分布算法默认给出 CDF, 密度由数值微分得到
                double h = 1e-4 * Math.max(1.0, Math.abs(x));
                double cdfLeft = manager.probability(x - h, params, selectedDist, true);
                double cdfRight = manager.probability(x + h, params, selectedDist, true);
                y = (cdfRight - cdfLeft) / (2 * h);
            }
        } catch (RuntimeException e) {
            y = 0;
        }
        return Double.isFinite(y) ? y : 0;
    }

    // 根据视图宽度与表格可见性调整画布宽度
    private void updateCanvasWidth() {
        double avail = Math.max(300, getWidth() - 28);
        if (tableBox.isVisible() && tableBox.isManaged()) {
            avail -= TABLE_PREF_WIDTH + 10;
        }
        double w = Math.max(220, avail);
        if (Math.abs(canvas.getWidth() - w) > 1) {
            canvas.setWidth(w);
        }
    }

    // 刷新概率表格的可见性, 行数据, 高亮与选中区间
    private void refreshProbabilityTable() {
        boolean discrete = selectedDist != null && manager.isDiscrete(selectedDist);
        boolean wasVisible = tableBox.isVisible();
        tableBox.setVisible(discrete);
        tableBox.setManaged(discrete);
        if (!discrete) {
            if (!tableItems.isEmpty()) {
                updatingTable = true;
                try {
                    tableItems.clear();
                } finally {
                    updatingTable = false;
                }
            }
            updateCanvasWidth();
            return;
        }
        if (tableDirty) {
            rebuildProbabilityTable();
        }
        updateTableHeader();
        if (wasVisible != discrete) {
            updateCanvasWidth();
        }
        table.refresh();
        syncTableSelection();
    }

    // 重建概率表格行
    private void rebuildProbabilityTable() {
        updatingTable = true;
        try {
            tableItems.clear();
            if (params != null && selectedDist != null && manager.isDiscrete(selectedDist)) {
                tableItems.addAll(buildProbabilityRows());
            }
            tableDirty = false;
        } finally {
            updatingTable = false;
        }
    }

    // 计算当前离散分布的概率表格行
    private List<ProbRow> buildProbabilityRows() {
        if (params == null || selectedDist == null || !manager.isDiscrete(selectedDist)) {
            return List.of();
        }
        int[] range;
        try {
            range = discreteTableRange();
        } catch (RuntimeException e) {
            Log.debug(e);
            return List.of();
        }
        int lower = range[0];
        int upper = range[1];
        if (upper < lower) {
            return List.of();
        }
        if (upper - lower > MAX_TABLE_ROWS) {
            upper = lower + MAX_TABLE_ROWS;
        }
        Construction cons = app.getKernel().getConstruction();
        GeoNumeric xValue = new GeoNumeric(cons, lower);
        AlgoDistribution algo =
                manager.getDistributionAlgorithm(xValue, params, selectedDist, cumulative);
        List<ProbRow> rows = new ArrayList<>();
        for (int k = lower; k <= upper; k++) {
            xValue.setValue(k);
            algo.compute();
            double prob = algo.getResult().getDouble();
            if (!Double.isFinite(prob)) {
                prob = 0;
            }
            rows.add(new ProbRow(k, prob, formatNumber(prob)));
        }
        return rows;
    }

    // 计算离散分布概率表格的 k 取值范围
    private int[] discreteTableRange() {
        if (params == null) {
            return new int[] {0, -1};
        }
        switch (selectedDist) {
            case BINOMIAL:
                int n = (int) Math.round(params[0].getDouble());
                return new int[] {0, Math.max(0, Math.min(n, MAX_TABLE_ROWS))};
            case HYPERGEOMETRIC:
                int population = (int) Math.round(params[0].getDouble());
                int successes = (int) Math.round(params[1].getDouble());
                int sample = (int) Math.round(params[2].getDouble());
                int lo = Math.max(0, successes + sample - population);
                int hi = Math.min(successes, sample);
                if (hi < lo) {
                    return new int[] {0, -1};
                }
                if (hi - lo > MAX_TABLE_ROWS) {
                    hi = lo + MAX_TABLE_ROWS;
                }
                return new int[] {lo, hi};
            case POISSON:
            case PASCAL:
                Construction cons = app.getKernel().getConstruction();
                GeoNumeric xValue = new GeoNumeric(cons, 0);
                AlgoDistribution cdf =
                        manager.getDistributionAlgorithm(xValue, params, selectedDist, true);
                int upper = 0;
                for (int k = 0; k <= MAX_TABLE_ROWS; k++) {
                    xValue.setValue(k);
                    cdf.compute();
                    double p = cdf.getResult().getDouble();
                    if (Double.isNaN(p)) {
                        return new int[] {0, -1};
                    }
                    upper = k;
                    if (p >= 1 - 1e-6) {
                        break;
                    }
                }
                return new int[] {0, upper};
            default:
                return new int[] {0, -1};
        }
    }

    // 读取文本框中数值, 无效时返回兜底值
    private double fieldValue(TextField field, double fallback) {
        Double parsed = parseNumber(field.getText());
        return parsed == null ? fallback : parsed;
    }

    // 判断指定 k 是否处于当前概率区间阴影内
    private boolean isRowHighlighted(int k) {
        double low = fieldValue(lowField, plotXMin);
        double high = fieldValue(highField, plotXMax);
        return inShadedInterval(k, low, high);
    }

    // 更新概率表格列标题
    private void updateTableHeader() {
        if (probColumn == null) {
            return;
        }
        kColumn.setText("k");
        probColumn.setText(loc.getMenu("ProbabilityOf") + "X "
                + (cumulative ? "≤" : "=") + " k" + loc.getMenu("EndProbabilityOf"));
    }

    // 按当前边界同步表格选中行
    private void syncTableSelection() {
        if (updatingTable || tableItems.isEmpty()) {
            return;
        }
        updatingTable = true;
        try {
            double low = fieldValue(lowField, plotXMin);
            double high = fieldValue(highField, plotXMax);
            List<Integer> indices = new ArrayList<>();
            for (int i = 0; i < tableItems.size(); i++) {
                if (inShadedInterval(tableItems.get(i).k, low, high)) {
                    indices.add(i);
                }
            }
            if (indices.isEmpty()) {
                table.getSelectionModel().clearSelection();
            } else {
                int first = indices.get(0);
                int[] rest = new int[indices.size() - 1];
                for (int i = 1; i < indices.size(); i++) {
                    rest[i - 1] = indices.get(i);
                }
                table.getSelectionModel().selectIndices(first, rest);
            }
        } finally {
            updatingTable = false;
        }
    }

    // 用户选择表格行时更新概率区间
    private void onTableSelectionChanged() {
        if (updatingTable || tableItems.isEmpty() || probMode == PROB_TWO_TAILED) {
            return;
        }
        List<Integer> selected = new ArrayList<>(table.getSelectionModel().getSelectedIndices());
        if (selected.isEmpty()) {
            return;
        }
        int minIndex = Collections.min(selected);
        int maxIndex = Collections.max(selected);
        if (minIndex < 0 || maxIndex >= tableItems.size()) {
            return;
        }
        int minK = tableItems.get(minIndex).k;
        int maxK = tableItems.get(maxIndex).k;
        int firstK = tableItems.get(0).k;
        int lastK = tableItems.get(tableItems.size() - 1).k;
        double newLow;
        double newHigh;
        switch (probMode) {
            case PROB_LEFT:
                newLow = firstK;
                newHigh = maxK;
                break;
            case PROB_RIGHT:
                newLow = minK;
                newHigh = lastK;
                break;
            case PROB_INTERVAL:
            default:
                newLow = minK;
                newHigh = maxK;
                break;
        }
        updatingTable = true;
        try {
            lowField.setText(formatNumber(newLow));
            highField.setText(formatNumber(newHigh));
            recomputeFromFields();
            drawPlot();
        } finally {
            updatingTable = false;
        }
        table.refresh();
        syncTableSelection();
    }

    // ------------------------------------------------------------------
    // 导出到绘图区
    // ------------------------------------------------------------------

    /**
     * 把当前概率分布图与概率区间导出到主绘图区.
     *
     * @return 是否成功创建对象
     */
    public boolean exportToGraphicsView() {
        if (params == null || selectedDist == null) {
            return false;
        }
        try {
            app.storeUndoInfo();
            boolean discrete = manager.isDiscrete(selectedDist);
            int before = app.getKernel().getConstruction().steps();
            boolean ok = discrete ? exportDiscrete() : exportContinuous();
            if (!ok) {
                setError(I18nUtil.getString("prob.exportFailed"));
                return false;
            }
            double[] range = exportRange(discrete);
            if (range != null) {
                EuclidianView ev = (EuclidianView) app.getEuclidianView1();
                ev.setRealWorldCoordSystem(range[0], range[1], range[2], range[3]);
                ev.updateBackground();
                ev.repaintView();
            }
            setError(null);
            if (gui != null && gui.getGfvLayout() != null) {
                gui.getGfvLayout().setStatusMessage(loc.getMenu("CopyToGraphics"));
            }
            return app.getKernel().getConstruction().steps() > before;
        } catch (RuntimeException ex) {
            Log.debug(ex);
            setError(ex.getMessage() == null ? ex.toString() : ex.getMessage());
            return false;
        }
    }

    // 导出连续分布曲线与积分区域
    private boolean exportContinuous() {
        String command = densityCurveCommand(selectedDist, params, cumulative);
        if (command == null) {
            return false;
        }
        GeoElement curve = createGeoFromCommand(command);
        if (curve == null) {
            return false;
        }
        curve.setObjColor(GeoGebraColorConstants.PURPLE_600);
        curve.setLineThickness(4);
        curve.setLineOpacity(255);
        curve.setFixed(true);
        curve.setSelectionAllowed(false);
        curve.setEuclidianVisible(true);
        curve.setLabelVisible(false);
        curve.setAuxiliaryObject(false);
        String label = curve.getLabel(StringTemplate.maxPrecision);
        if (!cumulative) {
            double low = fieldValue(lowField, plotXMin);
            double high = fieldValue(highField, plotXMax);
            switch (probMode) {
                case PROB_LEFT:
                    createIntegral(label, plotXMin, high);
                    break;
                case PROB_RIGHT:
                    createIntegral(label, low, plotXMax);
                    break;
                case PROB_TWO_TAILED:
                    if (low > plotXMin) {
                        createIntegral(label, plotXMin, low);
                    }
                    if (high < plotXMax) {
                        createIntegral(label, high, plotXMax);
                    }
                    break;
                case PROB_INTERVAL:
                default:
                    if (high > low) {
                        createIntegral(label, low, high);
                    }
                    break;
            }
        }
        return true;
    }

    // 构造连续分布曲线命令
    private static String densityCurveCommand(Dist dist, GeoNumberValue[] params,
            boolean cumulative) {
        if (params == null || params.length == 0 || dist == null) {
            return null;
        }
        String p1 = Double.toString(params[0].getDouble());
        String p2 = params.length > 1 && params[1] != null
                ? Double.toString(params[1].getDouble()) : "1";
        String cum = cumulative ? "true" : "false";
        switch (dist) {
            case NORMAL:
                return "Normal[" + p1 + ", " + p2 + ", x, " + cum + "]";
            case STUDENT:
                return "TDistribution[" + p1 + ", x, " + cum + "]";
            case CHISQUARE:
                return "ChiSquared[" + p1 + ", x, " + cum + "]";
            case F:
                return "FDistribution[" + p1 + ", " + p2 + ", x, " + cum + "]";
            case CAUCHY:
                return "Cauchy[" + p1 + ", " + p2 + ", x, " + cum + "]";
            case EXPONENTIAL:
                return "Exponential[" + p1 + ", x, " + cum + "]";
            case BETA:
                return "BetaDist[" + p1 + ", " + p2 + ", x, " + cum + "]";
            case GAMMA:
                return "Gamma[" + p1 + ", " + p2 + ", x, " + cum + "]";
            case WEIBULL:
                return "Weibull[" + p1 + ", " + p2 + ", x, " + cum + "]";
            case LOGNORMAL:
                return "LogNormal[" + p1 + ", " + p2 + ", x, " + cum + "]";
            case LOGISTIC:
                return "Logistic[" + p1 + ", " + p2 + ", x, " + cum + "]";
            default:
                return null;
        }
    }

    // 通过代数命令创建并获取首个元素
    private GeoElement createGeoFromCommand(String command) {
        GeoElementND[] result = app.getKernel().getAlgebraProcessor()
                .processAlgebraCommandNoExceptions(command, false);
        if (result == null || result.length == 0 || result[0] == null) {
            return null;
        }
        return result[0].toGeoElement();
    }

    // 在曲线下方创建积分阴影
    private void createIntegral(String curveLabel, double from, double to) {
        if (!(to > from)) {
            return;
        }
        String command = "Integral[" + curveLabel + ", " + Double.toString(from) + ", "
                + Double.toString(to) + ", true]";
        GeoElement integral = createGeoFromCommand(command);
        if (integral != null) {
            integral.setObjColor(GeoGebraColorConstants.PURPLE_600);
            integral.setAlphaValue(0.7);
            integral.setEuclidianVisible(true);
            integral.setSelectionAllowed(false);
            integral.setLabelVisible(false);
            integral.setAuxiliaryObject(false);
        }
    }

    // 导出离散分布柱状图/阶梯图与高亮区间图
    private boolean exportDiscrete() {
        List<ProbRow> rows = buildProbabilityRows();
        if (rows.isEmpty()) {
            return false;
        }
        GeoElement full = createGeoFromCommand(
                chartCommand(joinRowValues(rows), joinRowProbabilities(rows)));
        if (full == null) {
            return false;
        }
        styleDiscreteGraph(full, 0.25);
        double low = fieldValue(lowField, plotXMin);
        double high = fieldValue(highField, plotXMax);
        List<ProbRow> shaded = new ArrayList<>();
        for (ProbRow row : rows) {
            if (inShadedInterval(row.k, low, high)) {
                shaded.add(row);
            }
        }
        if (!shaded.isEmpty()) {
            GeoElement interval = createGeoFromCommand(
                    chartCommand(joinRowValues(shaded), joinRowProbabilities(shaded)));
            if (interval != null) {
                styleDiscreteGraph(interval, 0.7);
            }
        }
        return true;
    }

    // 生成离散分布图形命令
    private String chartCommand(String values, String probabilities) {
        if (cumulative) {
            return "StepGraph[" + values + ", " + probabilities + ", true]";
        }
        return "BarChart[" + values + ", " + probabilities + ", 1]";
    }

    // 拼接 k 值列表
    private static String joinRowValues(List<ProbRow> rows) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(rows.get(i).k);
        }
        return sb.append('}').toString();
    }

    // 拼接概率列表
    private static String joinRowProbabilities(List<ProbRow> rows) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(Double.toString(rows.get(i).probability));
        }
        return sb.append('}').toString();
    }

    // 设置离散导出图形样式
    private static void styleDiscreteGraph(GeoElement geo, double alpha) {
        geo.setObjColor(GeoGebraColorConstants.PURPLE_600);
        geo.setLineThickness(4);
        geo.setAlphaValue(alpha);
        geo.setFixed(true);
        geo.setSelectionAllowed(false);
        geo.setEuclidianVisible(true);
        geo.setLabelVisible(false);
        geo.setAuxiliaryObject(false);
    }

    // 计算导出后绘图区应设置的坐标范围
    private double[] exportRange(boolean discrete) {
        if (discrete) {
            List<ProbRow> rows = buildProbabilityRows();
            if (rows.isEmpty()) {
                return null;
            }
            double maxProb = 0;
            for (ProbRow row : rows) {
                maxProb = Math.max(maxProb, row.probability);
            }
            double xMin = rows.get(0).k - 1;
            double xMax = rows.get(rows.size() - 1).k + 1;
            double yMax = cumulative ? 1.05 : Math.max(0.05, maxProb * 1.15);
            return new double[] {xMin, xMax, 0, yMax};
        }
        if (cumulative) {
            return new double[] {plotXMin, plotXMax, 0, 1.05};
        }
        int samples = 120;
        double yMax = 0;
        for (int i = 0; i <= samples; i++) {
            double x = plotXMin + (plotXMax - plotXMin) * i / samples;
            yMax = Math.max(yMax, continuousSampleValue(x));
        }
        return new double[] {plotXMin, plotXMax, 0, Math.max(0.05, yMax * 1.15)};
    }

    /**
     * 获取概率表格行数.
     *
     * @return 表格行数
     */
    public int getProbabilityTableRowCount() {
        return tableItems.size();
    }

    /**
     * 获取概率表格指定行的概率值.
     *
     * @param index 行索引
     * @return 概率值, 越界返回 NaN
     */
    public double getProbabilityTableProbability(int index) {
        if (index < 0 || index >= tableItems.size()) {
            return Double.NaN;
        }
        return tableItems.get(index).probability;
    }

    /**
     * 获取概率表格中当前处于概率区间阴影的行数.
     *
     * @return 高亮行数
     */
    public int getProbabilityTableHighlightedCount() {
        int count = 0;
        for (ProbRow row : tableItems) {
            if (isRowHighlighted(row.k)) {
                count++;
            }
        }
        return count;
    }

    /**
     * 获取概率表格控件.
     *
     * @return 概率表格
     */
    public TableView<?> getProbabilityTable() {
        return table;
    }

    /**
     * 获取统计子页计算器.
     *
     * @return 统计计算器
     */
    public GfvStatisticsCalculator getStatisticsCalculator() {
        return statisticsCalculator;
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
        syncSettingsFromView();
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
    // 内核 View 接口(简化视图无需响应全部事件)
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
