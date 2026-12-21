package com.bingbaihanji.gfv.gui.view;

import java.util.Locale;

import com.bingbaihanji.geo.common.gui.view.probcalculator.ChiSquareCell;
import com.bingbaihanji.geo.common.gui.view.probcalculator.ChiSquarePanel;
import com.bingbaihanji.geo.common.gui.view.probcalculator.Procedure;
import com.bingbaihanji.geo.common.gui.view.probcalculator.StatisticsCollection;
import com.bingbaihanji.geo.common.main.Localization;

import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * 卡方检验与拟合优度检验的 JavaFX 输入网格面板 (对照 desktop 的 ChiSquarePanelD).
 * <p>
 * 复用公共 {@link ChiSquarePanel} 的单元格可见性与计算结果回填逻辑, 提供行列数选择, 表头, 观测值输入与期望/贡献/百分比展示.
 */
public final class GfvChiSquarePanel extends ChiSquarePanel {

    // 支持的最小与最大行列数
    private static final int MIN_SIZE = 2;
    private static final int MAX_SIZE = 12;

    // 所属统计计算器
    private final GfvStatisticsCalculator calculator;
    // 根面板
    private final VBox root = new VBox(6);
    // 行列数标签
    private final Label lblRows = new Label();
    private final Label lblColumns = new Label();
    // 行列数下拉框
    private final ComboBox<String> rowCombo = new ComboBox<>();
    private final ComboBox<String> colCombo = new ComboBox<>();
    // 展示选项
    private final CheckBox ckExpected = new CheckBox();
    private final CheckBox ckChiDiff = new CheckBox();
    private final CheckBox ckRowPercent = new CheckBox();
    private final CheckBox ckColPercent = new CheckBox();
    // 单元格网格
    private final GridPane grid = new GridPane();
    // 网格滚动容器
    private final ScrollPane scroll = new ScrollPane(grid);
    // 当前单元格矩阵
    private GfvChiSquareCell[][] cells;
    // 是否正在程序化更新控件
    private boolean updating;

    /**
     * 构造卡方面板.
     *
     * @param loc 本地化对象
     * @param statCalc 统计计算器
     */
    GfvChiSquarePanel(Localization loc, GfvStatisticsCalculator statCalc) {
        super(loc, statCalc);
        this.calculator = statCalc;
        String[] sizes = new String[MAX_SIZE - MIN_SIZE + 1];
        for (int i = 0; i < sizes.length; i++) {
            sizes[i] = String.valueOf(i + MIN_SIZE);
        }
        rowCombo.setItems(FXCollections.observableArrayList(sizes));
        colCombo.setItems(FXCollections.observableArrayList(sizes));
        int defaultRows = Math.max(MIN_SIZE, Math.min(MAX_SIZE, getSc().rows));
        int defaultCols = Math.max(MIN_SIZE, Math.min(MAX_SIZE, getSc().columns));
        rowCombo.setValue(String.valueOf(defaultRows));
        colCombo.setValue(String.valueOf(defaultCols));
        rowCombo.setOnAction(e -> onSizeChanged());
        colCombo.setOnAction(e -> onSizeChanged());
        rowCombo.setPrefWidth(70);
        colCombo.setPrefWidth(70);

        HBox sizeRow = new HBox(6, lblRows, rowCombo, lblColumns, colCombo);
        sizeRow.setAlignment(Pos.CENTER_LEFT);

        ckExpected.setOnAction(e -> onShowFlagsChanged());
        ckChiDiff.setOnAction(e -> onShowFlagsChanged());
        ckRowPercent.setOnAction(e -> onShowFlagsChanged());
        ckColPercent.setOnAction(e -> onShowFlagsChanged());
        FlowPane optionRow = new FlowPane(8, 4, ckRowPercent, ckColPercent, ckExpected, ckChiDiff);
        optionRow.setAlignment(Pos.CENTER_LEFT);

        grid.setHgap(0);
        grid.setVgap(0);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(190);
        scroll.setPannable(true);
        scroll.setStyle("-fx-background-color: transparent;");

        root.getChildren().addAll(sizeRow, optionRow, scroll);
        setLabels();
        rebuildGrid();
        updateVisibility();
    }

    /**
     * 获取面板节点.
     *
     * @return 面板节点
     */
    public Node getNode() {
        return root;
    }

    /**
     * 更新本地化文案.
     */
    public void setLabels() {
        lblRows.setText(getMenu("Rows"));
        lblColumns.setText(getMenu("Columns"));
        ckExpected.setText(getMenu("ExpectedCount"));
        ckChiDiff.setText(getMenu("ChiSquaredContribution"));
        ckRowPercent.setText(getMenu("RowPercent"));
        ckColPercent.setText(getMenu("ColumnPercent"));
        if (calculator.getSelectedProcedure() == Procedure.GOF_TEST && cells != null
                && cells.length > 0 && cells[0].length > 2) {
            cells[0][1].setLabelText(0, getMenu("ObservedCount"));
            cells[0][2].setLabelText(0, getMenu("ExpectedCount"));
        }
    }

    /**
     * 按当前行列数重建数据集合与单元格网格 (会重置数据).
     */
    public void updateCollection() {
        int rows = parseSize(rowCombo.getValue(), getSc().rows);
        int cols = parseSize(colCombo.getValue(), getSc().columns);
        if (calculator.getSelectedProcedure() == Procedure.GOF_TEST) {
            updating = true;
            colCombo.setValue("2");
            updating = false;
            cols = 2;
        }
        getSc().setChiSqData(rows, cols);
        rebuildGrid();
    }

    /**
     * 切换检验方法后刷新控件可见性与网格.
     */
    public void onProcedureChanged() {
        updateCollection();
        updateGUI();
    }

    /**
     * 按共享统计集合中的当前行列数重建网格并回填数据 (用于加载文件后).
     */
    public void syncFromCollection() {
        int rows = Math.max(MIN_SIZE, Math.min(MAX_SIZE, getSc().rows));
        int cols = Math.max(MIN_SIZE, Math.min(MAX_SIZE, getSc().columns));
        updating = true;
        rowCombo.setValue(String.valueOf(rows));
        colCombo.setValue(String.valueOf(cols));
        updating = false;
        rebuildGrid();
        updateGUI();
    }

    /**
     * 当前检验方法变化后刷新控件可见性, 文案与计算结果.
     */
    public void updateGUI() {
        boolean isChiSquare = calculator.getSelectedProcedure() == Procedure.CHISQ_TEST;
        boolean isGof = calculator.getSelectedProcedure() == Procedure.GOF_TEST;
        lblColumns.setVisible(isChiSquare);
        colCombo.setVisible(isChiSquare);
        ckRowPercent.setVisible(isChiSquare);
        ckExpected.setVisible(isChiSquare);
        ckChiDiff.setVisible(isChiSquare);
        if (isGof) {
            updating = true;
            colCombo.setValue("2");
            updating = false;
        }
        setLabels();
        updateVisibility();
    }

    /**
     * 供冒烟测试直接设置观测数据矩阵并重新计算.
     *
     * @param data 观测数据 (行 x 列)
     */
    public void setObservedForTest(double[][] data) {
        if (data == null || data.length == 0 || data[0] == null || data[0].length == 0) {
            return;
        }
        int rows = Math.min(MAX_SIZE, Math.max(MIN_SIZE, data.length));
        int cols = Math.min(MAX_SIZE, Math.max(MIN_SIZE, data[0].length));
        updating = true;
        rowCombo.setValue(String.valueOf(rows));
        colCombo.setValue(String.valueOf(cols));
        updating = false;
        getSc().setChiSqData(rows, cols);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double value = r < data.length && c < data[r].length ? data[r][c] : 0;
                getSc().chiSquareData[r + 1][c + 1] = formatCellNumber(value);
            }
        }
        rebuildGrid();
        updateVisibility();
        calculator.updateResult(true);
        updateVisibility();
    }

    // 格式化测试单元格数值
    private static String formatCellNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 1e-9) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.6g", value);
    }

    // 行列数下拉框变化时刷新数据与结果
    private void onSizeChanged() {
        if (updating) {
            return;
        }
        updateCollection();
        calculator.updateResult(true);
        updateVisibility();
    }

    // 展示选项变化时更新集合标志与单元格显示
    private void onShowFlagsChanged() {
        getSc().showExpected = ckExpected.isSelected();
        getSc().showDiff = ckChiDiff.isSelected();
        getSc().showRowPercent = ckRowPercent.isSelected();
        getSc().showColPercent = ckColPercent.isSelected();
        updateVisibility();
    }

    // 解析下拉框中的行列数
    private static int parseSize(String text, int fallback) {
        try {
            int value = Integer.parseInt(text);
            return Math.min(MAX_SIZE, Math.max(MIN_SIZE, value));
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    // 重建全部单元格及角色
    private void rebuildGrid() {
        int rows = getSc().rows;
        int cols = getSc().columns;
        if (rows <= 0 || cols <= 0) {
            return;
        }
        grid.getChildren().clear();
        cells = new GfvChiSquareCell[rows + 2][cols + 2];
        for (int r = 0; r < rows + 2; r++) {
            for (int c = 0; c < cols + 2; c++) {
                GfvChiSquareCell cell = new GfvChiSquareCell(getSc(), this, r, c);
                cells[r][c] = cell;
                grid.add(cell.getNode(), c, r);
            }
        }
        cells[0][0].setMarginCell(true);
        for (int c = 1; c < cols + 2; c++) {
            cells[0][c].setHeaderCell(true);
            cells[rows + 1][c].setMarginCell(true);
        }
        for (int r = 1; r < rows + 1; r++) {
            cells[r][0].setHeaderCell(true);
            cells[r][cols + 1].setMarginCell(true);
        }
        cells[rows + 1][0].hideAll();
        cells[0][cols + 1].hideAll();
        if (calculator.getSelectedProcedure() == Procedure.GOF_TEST) {
            cells[0][1].setMarginCell(true);
            cells[0][2].setMarginCell(true);
            cells[0][1].setLabelText(0, getMenu("ObservedCount"));
            cells[0][2].setLabelText(0, getMenu("ExpectedCount"));
        }
    }

    @Override
    protected ChiSquareCell getCell(int i, int j) {
        return cells[i][j];
    }

    /**
     * 卡方网格单元格的 JavaFX 实现: 输入框 + 展示标签.
     */
    private static final class GfvChiSquareCell extends ChiSquareCell {

        // 所属面板
        private final GfvChiSquarePanel panel;
        // 单元格根容器
        private final VBox node = new VBox(1);
        // 输入框
        private final TextField input = new TextField();
        // 展示标签 (0 汇总/表头, 1 期望, 2 贡献, 3 行百分比, 4 列百分比)
        private final Label[] labels = new Label[5];
        // 是否已隐藏
        private boolean hidden;

        // 构造单元格
        private GfvChiSquareCell(StatisticsCollection sc, GfvChiSquarePanel panel,
                int row, int column) {
            super(sc);
            this.panel = panel;
            init(row, column);
            input.setPrefColumnCount(5);
            input.setAlignment(Pos.CENTER);
            input.setOnAction(e -> commitInput());
            input.focusedProperty().addListener((obs, was, now) -> {
                if (was && !now) {
                    commitInput();
                }
            });
            node.setAlignment(Pos.CENTER);
            node.getChildren().add(input);
            for (int i = 0; i < labels.length; i++) {
                Label label = new Label();
                label.setAlignment(Pos.CENTER);
                label.setVisible(false);
                label.setManaged(false);
                labels[i] = label;
                node.getChildren().add(label);
            }
            setVisualStyle();
        }

        // 获取单元格节点
        private Node getNode() {
            return node;
        }

        // 提交输入框内容并刷新计算结果
        private void commitInput() {
            if (hidden || isMarginCell()) {
                return;
            }
            updateCellData(input.getText());
            panel.calculator.updateResult(true);
            panel.updateVisibility();
        }

        @Override
        protected void setVisualStyle() {
            if (hidden) {
                return;
            }
            if (isMarginCell()) {
                input.setVisible(false);
                input.setManaged(false);
                labels[0].setVisible(true);
                labels[0].setManaged(true);
                node.setStyle("-fx-border-color: #b0b0b0; -fx-padding: 2 4 2 4;"
                        + " -fx-alignment: center; -fx-background-color: #f2f2f8;");
            } else if (isHeaderCell()) {
                input.setVisible(true);
                input.setManaged(true);
                labels[0].setVisible(false);
                labels[0].setManaged(false);
                node.setStyle("-fx-border-color: #808080; -fx-padding: 1;"
                        + " -fx-alignment: center;");
                input.setStyle("-fx-background-color: #e4e4ee;");
            } else {
                input.setVisible(true);
                input.setManaged(true);
                labels[0].setVisible(false);
                labels[0].setManaged(false);
                node.setStyle("-fx-border-color: #808080; -fx-padding: 1;"
                        + " -fx-alignment: center;");
                input.setStyle("-fx-background-color: white;");
            }
        }

        // 完全隐藏单元格
        private void hideAll() {
            hidden = true;
            input.setVisible(false);
            input.setManaged(false);
            for (Label label : labels) {
                label.setVisible(false);
                label.setManaged(false);
            }
            node.setVisible(false);
            node.setManaged(false);
        }

        @Override
        public void setLabelVisible(int i, boolean show) {
            if (i < 0 || i >= labels.length) {
                return;
            }
            labels[i].setVisible(show);
            labels[i].setManaged(show);
        }

        @Override
        public void setLabelText(int i, String label) {
            if (i < 0 || i >= labels.length) {
                return;
            }
            labels[i].setText(label == null ? "" : label);
        }

        @Override
        public void setValue(String value) {
            if (isMarginCell()) {
                return;
            }
            input.setText(value == null ? "" : value);
        }
    }
}
