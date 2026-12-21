package com.bingbaihanji.gfv.gui.view;

import com.bingbaihanji.geo.common.gui.view.probcalculator.Procedure;
import com.bingbaihanji.geo.common.gui.view.probcalculator.StatisticsCalculator;
import com.bingbaihanji.geo.common.gui.view.probcalculator.StatisticsCalculatorHTML;
import com.bingbaihanji.geo.common.gui.view.probcalculator.StatisticsCollection;
import com.bingbaihanji.geo.common.util.TextObject;
import com.bingbaihanji.gfv.GfvApp;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

/**
 * 概率计算器统计子页的 JavaFX 实现 (对照 desktop 的 StatisticsCalculatorD).
 * <p>
 * 复用公共 {@link StatisticsCalculator} 的数据校验, {@code StatisticsCalculatorProcessor} 统计检验计算与
 * {@code StatisticsCalculatorHTML} 结果表格生成, 通过 JavaFX 控件展示并支持全部单样本/双样本检验, 置信区间与卡方/拟合优度检验.
 */
public final class GfvStatisticsCalculator extends StatisticsCalculator {

    // 根滚动容器
    private final ScrollPane scroll = new ScrollPane();
    // 内容面板
    private final VBox panel = new VBox(6);
    // 检验方法下拉框
    private final ComboBox<Procedure> cbProcedure = new ComboBox<>();
    // 基础输入区域
    private final VBox basicPanel = new VBox(8);
    // 样本 1/2 区域
    private final VBox sample1Box = new VBox(3);
    private final VBox sample2Box = new VBox(3);
    private final GridPane samplesGrid = new GridPane();
    // 样本标签与输入框
    private final Label lblSampleHeader1 = new Label();
    private final Label lblSampleHeader2 = new Label();
    private final Label[] lblSampleStat1 = new Label[3];
    private final Label[] lblSampleStat2 = new Label[3];
    private final TextField[] tfSampleStat1 = new TextField[3];
    private final TextField[] tfSampleStat2 = new TextField[3];
    private final HBox[] sampleRows1 = new HBox[3];
    private final HBox[] sampleRows2 = new HBox[3];
    // 检验参数
    private final VBox testAndCiPanel = new VBox(5);
    private final Label lblNull = new Label();
    private final Label lblHypParameter = new Label();
    private final Label lblTailType = new Label();
    private final Label lblConfLevel = new Label();
    private final TextField tfNullHyp = new TextField();
    private final TextField tfConfLevel = new TextField();
    private final TextField tfSigma = new TextField();
    private final HBox nullRow = new HBox(5);
    private final HBox tailRow = new HBox(6);
    private final HBox confRow = new HBox(5);
    private final RadioButton btnLeft = new RadioButton(StatisticsCollection.tail_left);
    private final RadioButton btnRight = new RadioButton(StatisticsCollection.tail_right);
    private final RadioButton btnTwo = new RadioButton(StatisticsCollection.tail_two);
    private final ToggleGroup tailGroup = new ToggleGroup();
    private final CheckBox ckPooled = new CheckBox();
    // 结果区域
    private final Label lblResult = new Label();
    private final VBox resultBox = new VBox(4);
    // 卡方面板
    private final GfvChiSquarePanel chiSquarePanel;
    // 最近一次结果的 HTML 与纯文本
    private String resultHtml = "";
    private String resultPlainText = "";
    // 是否正在程序化更新控件
    private boolean updating;

    /**
     * 构造统计计算器.
     *
     * @param app 应用
     */
    public GfvStatisticsCalculator(GfvApp app) {
        super(app);
        s1 = new double[3];
        s2 = new double[3];
        // 创建公共计算器需要的文本对象适配器
        fldNullHyp = new TextFieldAdapter(tfNullHyp);
        fldConfLevel = new TextFieldAdapter(tfConfLevel);
        fldSigma = new TextFieldAdapter(tfSigma);
        fldSampleStat1 = new TextObject[3];
        fldSampleStat2 = new TextObject[3];
        for (int i = 0; i < 3; i++) {
            lblSampleStat1[i] = new Label();
            lblSampleStat2[i] = new Label();
            tfSampleStat1[i] = new TextField();
            tfSampleStat2[i] = new TextField();
            tfSampleStat1[i].setPrefColumnCount(7);
            tfSampleStat2[i].setPrefColumnCount(7);
            fldSampleStat1[i] = new TextFieldAdapter(tfSampleStat1[i]);
            fldSampleStat2[i] = new TextFieldAdapter(tfSampleStat2[i]);
            listenField(tfSampleStat1[i]);
            listenField(tfSampleStat2[i]);
            sampleRows1[i] = new HBox(5, lblSampleStat1[i], tfSampleStat1[i]);
            sampleRows2[i] = new HBox(5, lblSampleStat2[i], tfSampleStat2[i]);
            sampleRows1[i].setAlignment(Pos.CENTER_LEFT);
            sampleRows2[i].setAlignment(Pos.CENTER_LEFT);
        }
        listenField(tfNullHyp);
        listenField(tfConfLevel);
        tfNullHyp.setPrefColumnCount(7);
        tfConfLevel.setPrefColumnCount(7);

        btnLeft.setToggleGroup(tailGroup);
        btnRight.setToggleGroup(tailGroup);
        btnTwo.setToggleGroup(tailGroup);
        btnTwo.setSelected(true);
        btnLeft.setOnAction(e -> onUserChanged());
        btnRight.setOnAction(e -> onUserChanged());
        btnTwo.setOnAction(e -> onUserChanged());
        ckPooled.setOnAction(e -> {
            if (!updating) {
                sc.pooled = ckPooled.isSelected();
                updateResult(true);
            }
        });

        cbProcedure.setMaxWidth(Double.MAX_VALUE);
        cbProcedure.setOnAction(e -> {
            if (!updating && cbProcedure.getValue() != null) {
                onProcedureChanged(cbProcedure.getValue());
            }
        });
        configureProcedureCombo();

        sample1Box.getChildren().add(lblSampleHeader1);
        for (HBox row : sampleRows1) {
            sample1Box.getChildren().add(row);
        }
        sample2Box.getChildren().add(lblSampleHeader2);
        for (HBox row : sampleRows2) {
            sample2Box.getChildren().add(row);
        }
        samplesGrid.setHgap(24);
        samplesGrid.setVgap(0);
        samplesGrid.add(sample1Box, 0, 0);
        samplesGrid.add(sample2Box, 1, 0);

        nullRow.getChildren().addAll(lblNull, lblHypParameter, tfNullHyp);
        nullRow.setAlignment(Pos.CENTER_LEFT);
        tailRow.getChildren().addAll(lblTailType, btnLeft, btnRight, btnTwo);
        tailRow.setAlignment(Pos.CENTER_LEFT);
        confRow.getChildren().addAll(lblConfLevel, tfConfLevel);
        confRow.setAlignment(Pos.CENTER_LEFT);
        testAndCiPanel.getChildren().addAll(nullRow, tailRow, confRow, ckPooled);

        basicPanel.getChildren().addAll(samplesGrid, testAndCiPanel);
        resultBox.getChildren().add(lblResult);

        chiSquarePanel = new GfvChiSquarePanel(app.getLocalization(), this);

        panel.setPadding(new Insets(4));
        panel.getChildren().addAll(cbProcedure, basicPanel, chiSquarePanel.getNode(), resultBox);
        scroll.setContent(panel);
        scroll.setFitToWidth(true);
        scroll.setPannable(true);
        scroll.setStyle("-fx-background-color: transparent;");

        setLabels();
        updateGUI();
    }

    /**
     * 获取统计子页 JavaFX 节点.
     *
     * @return 滚动容器节点
     */
    public Node getNode() {
        return scroll;
    }

    /**
     * 获取卡方输入面板.
     *
     * @return 卡方面板
     */
    public GfvChiSquarePanel getChiSquarePanel() {
        return chiSquarePanel;
    }

    /**
     * 刷新全部本地化文案与结果.
     */
    public void setLabels() {
        lblResult.setText(loc.getMenu("Result"));
        lblNull.setText(loc.getMenu("NullHypothesis"));
        lblTailType.setText(loc.getMenu("AlternativeHypothesis"));
        lblConfLevel.setText(loc.getMenu("ConfidenceLevel"));
        ckPooled.setText(loc.getMenu("Pooled"));
        setLabelStrings();
        // 重新创建 HTML 生成器以刷新结果表格中的本地化标签
        statHTML = new StatisticsCalculatorHTML(app, this, sc);
        configureProcedureCombo();
        setHypParameterLabel();
        setSampleFieldLabels();
        chiSquarePanel.setLabels();
        recompute(false);
    }

    // 配置检验方法下拉框并刷新显示文案
    private void configureProcedureCombo() {
        updating = true;
        try {
            cbProcedure.setConverter(new StringConverter<>() {
                @Override
                public String toString(Procedure procedure) {
                    return procedure == null ? "" : loc.getMenu(procedure.getName());
                }

                @Override
                public Procedure fromString(String string) {
                    return null;
                }
            });
            cbProcedure.setItems(FXCollections.observableArrayList(StatisticsCollection.statisticalTests));
            cbProcedure.setValue(sc.getSelectedProcedure());
        } finally {
            updating = false;
        }
    }

    // 设置假设参数标签
    private void setHypParameterLabel() {
        switch (sc.getSelectedProcedure()) {
            case ZMEAN_TEST:
            case TMEAN_TEST:
                lblHypParameter.setText(loc.getMenu("HypothesizedMean.short") + " = ");
                break;
            case ZMEAN2_TEST:
            case TMEAN2_TEST:
                lblHypParameter.setText(loc.getMenu("DifferenceOfMeans.short") + " = ");
                break;
            case ZPROP_TEST:
                lblHypParameter.setText(loc.getMenu("HypothesizedProportion.short") + " = ");
                break;
            case ZPROP2_TEST:
                lblHypParameter.setText(loc.getMenu("DifferenceOfProportions.short") + " = ");
                break;
            default:
                lblHypParameter.setText(loc.getMenu(""));
                break;
        }
    }

    // 设置样本字段标签
    private void setSampleFieldLabels() {
        for (int i = 0; i < 3; i++) {
            lblSampleStat1[i].setText("");
            lblSampleStat2[i].setText("");
        }
        switch (sc.getSelectedProcedure()) {
            case ZMEAN_TEST:
            case ZMEAN_CI:
                lblSampleStat1[0].setText(strMean);
                lblSampleStat1[1].setText(strSigma);
                lblSampleStat1[2].setText(strN);
                break;
            case TMEAN_TEST:
            case TMEAN_CI:
                lblSampleStat1[0].setText(strMean);
                lblSampleStat1[1].setText(strSD);
                lblSampleStat1[2].setText(strN);
                break;
            case ZMEAN2_TEST:
            case ZMEAN2_CI:
                lblSampleStat1[0].setText(strMean);
                lblSampleStat1[1].setText(strSigma);
                lblSampleStat1[2].setText(strN);
                lblSampleStat2[0].setText(strMean);
                lblSampleStat2[1].setText(strSigma);
                lblSampleStat2[2].setText(strN);
                break;
            case TMEAN2_TEST:
            case TMEAN2_CI:
                lblSampleStat1[0].setText(strMean);
                lblSampleStat1[1].setText(strSD);
                lblSampleStat1[2].setText(strN);
                lblSampleStat2[0].setText(strMean);
                lblSampleStat2[1].setText(strSD);
                lblSampleStat2[2].setText(strN);
                break;
            case ZPROP_TEST:
            case ZPROP_CI:
                lblSampleStat1[0].setText(strSuccesses);
                lblSampleStat1[1].setText(strN);
                break;
            case ZPROP2_TEST:
            case ZPROP2_CI:
                lblSampleStat1[0].setText(strSuccesses);
                lblSampleStat1[1].setText(strN);
                lblSampleStat2[0].setText(strSuccesses);
                lblSampleStat2[1].setText(strN);
                break;
            default:
                break;
        }
    }

    // 刷新当前检验方法的控件可见性与标签
    private void updateGUI() {
        setHypParameterLabel();
        setSampleFieldLabels();
        setSampleFieldText();
        boolean[] visible1 = sampleFieldVisibility(true);
        boolean[] visible2 = sampleFieldVisibility(false);
        for (int i = 0; i < 3; i++) {
            lblSampleStat1[i].setVisible(visible1[i]);
            lblSampleStat1[i].setManaged(visible1[i]);
            tfSampleStat1[i].setVisible(visible1[i]);
            tfSampleStat1[i].setManaged(visible1[i]);
            sampleRows1[i].setVisible(visible1[i]);
            sampleRows1[i].setManaged(visible1[i]);
            lblSampleStat2[i].setVisible(visible2[i]);
            lblSampleStat2[i].setManaged(visible2[i]);
            tfSampleStat2[i].setVisible(visible2[i]);
            tfSampleStat2[i].setManaged(visible2[i]);
            sampleRows2[i].setVisible(visible2[i]);
            sampleRows2[i].setManaged(visible2[i]);
        }
        boolean hasSample1 = visible1[0];
        boolean hasSample2 = visible2[0];
        lblSampleHeader1.setVisible(hasSample1);
        lblSampleHeader1.setManaged(hasSample1);
        sample1Box.setVisible(hasSample1);
        sample1Box.setManaged(hasSample1);
        lblSampleHeader2.setVisible(hasSample2);
        lblSampleHeader2.setManaged(hasSample2);
        sample2Box.setVisible(hasSample2);
        sample2Box.setManaged(hasSample2);

        Procedure procedure = sc.getSelectedProcedure();
        boolean chiSquare = procedure == Procedure.CHISQ_TEST || procedure == Procedure.GOF_TEST;
        basicPanel.setVisible(!chiSquare);
        basicPanel.setManaged(!chiSquare);
        Node chiNode = chiSquarePanel.getNode();
        chiNode.setVisible(chiSquare);
        chiNode.setManaged(chiSquare);
        if (chiSquare) {
            chiSquarePanel.updateGUI();
        }

        boolean test = isTestProcedure(procedure);
        boolean interval = isCiProcedure(procedure);
        nullRow.setVisible(test);
        nullRow.setManaged(test);
        tailRow.setVisible(test);
        tailRow.setManaged(test);
        confRow.setVisible(interval);
        confRow.setManaged(interval);

        boolean forcedZero = forceZeroHypothesis();
        tfNullHyp.setEditable(!forcedZero);
        if (forcedZero) {
            tfNullHyp.setText("0");
        }
        boolean pooledVisible = procedure == Procedure.TMEAN2_TEST
                || procedure == Procedure.TMEAN2_CI;
        ckPooled.setVisible(pooledVisible);
        ckPooled.setManaged(pooledVisible);
    }

    // 计算样本 1/2 三个字段的可见性
    private boolean[] sampleFieldVisibility(boolean firstSample) {
        boolean[] visible = new boolean[3];
        Procedure procedure = sc.getSelectedProcedure();
        switch (procedure) {
            case ZMEAN_TEST:
            case ZMEAN_CI:
            case TMEAN_TEST:
            case TMEAN_CI:
                if (firstSample) {
                    visible[0] = true;
                    visible[1] = true;
                    visible[2] = true;
                }
                break;
            case ZMEAN2_TEST:
            case ZMEAN2_CI:
            case TMEAN2_TEST:
            case TMEAN2_CI:
                visible[0] = true;
                visible[1] = true;
                visible[2] = true;
                break;
            case ZPROP_TEST:
            case ZPROP_CI:
                if (firstSample) {
                    visible[0] = true;
                    visible[1] = true;
                }
                break;
            case ZPROP2_TEST:
            case ZPROP2_CI:
                visible[0] = true;
                visible[1] = true;
                break;
            default:
                break;
        }
        return visible;
    }

    // 判断是否为假设检验方法
    private static boolean isTestProcedure(Procedure procedure) {
        switch (procedure) {
            case ZMEAN_TEST:
            case TMEAN_TEST:
            case ZMEAN2_TEST:
            case TMEAN2_TEST:
            case ZPROP_TEST:
            case ZPROP2_TEST:
                return true;
            default:
                return false;
        }
    }

    // 判断是否为置信区间方法
    private static boolean isCiProcedure(Procedure procedure) {
        switch (procedure) {
            case ZMEAN_CI:
            case TMEAN_CI:
            case ZMEAN2_CI:
            case TMEAN2_CI:
            case ZPROP_CI:
            case ZPROP2_CI:
                return true;
            default:
                return false;
        }
    }

    // 为输入框注册回车与失焦刷新
    private void listenField(TextField field) {
        field.setOnAction(e -> onUserChanged());
        field.focusedProperty().addListener((obs, was, now) -> {
            if (was && !now) {
                onUserChanged();
            }
        });
    }

    // 用户修改输入后同步集合状态并重新计算
    private void onUserChanged() {
        if (updating) {
            return;
        }
        sc.pooled = ckPooled.isSelected();
        updateResult(true);
    }

    // 切换检验方法
    private void onProcedureChanged(Procedure procedure) {
        sc.setSelectedProcedure(procedure);
        if (procedure == Procedure.GOF_TEST || procedure == Procedure.CHISQ_TEST) {
            chiSquarePanel.onProcedureChanged();
        }
        updateGUI();
        updateResult(true);
    }

    /**
     * 以程序方式切换检验方法.
     *
     * @param procedure 检验方法
     */
    public void selectProcedure(Procedure procedure) {
        if (procedure == null) {
            return;
        }
        updating = true;
        cbProcedure.setValue(procedure);
        updating = false;
        onProcedureChanged(procedure);
    }

    /**
     * 从共享统计集合同步输入框与结果 (用于加载文件后).
     */
    public void syncFromCollection() {
        normalizeChiSquareDimensions();
        chiSquarePanel.syncFromCollection();
        setLabels();
        updateGUI();
    }

    // 修正加载文件后卡方网格行列数与数据数组维度不一致的问题
    private void normalizeChiSquareDimensions() {
        StatisticsCollection collection = getStatisticsCollection();
        String[][] data = collection.chiSquareData;
        if (data != null && data.length >= 2 && data[0] != null && data[0].length >= 2) {
            int rows = Math.max(1, data.length - 2);
            int cols = Math.max(1, data[0].length - 2);
            if (collection.rows != rows || collection.columns != cols) {
                collection.initComputation(rows, cols);
            }
        } else if (collection.rows > 0 && collection.columns > 0) {
            collection.initComputation(collection.rows, collection.columns);
        }
    }

    /**
     * 供冒烟测试执行单样本 Z 检验: 均值 0, 标准差 1, 样本量 25, 原假设 0.
     *
     * @param mean 样本均值
     * @param sd 总体标准差
     * @param n 样本量
     * @param nullHyp 原假设均值
     */
    public void setZMeanTestForTest(double mean, double sd, double n, double nullHyp) {
        selectProcedure(Procedure.ZMEAN_TEST);
        tfSampleStat1[0].setText(format(mean));
        tfSampleStat1[1].setText(format(sd));
        tfSampleStat1[2].setText(format(n));
        tfNullHyp.setText(format(nullHyp));
        tfConfLevel.setText(format(0.95));
        btnTwo.setSelected(true);
        ckPooled.setSelected(false);
        sc.pooled = false;
        updateResult(true);
    }

    /**
     * 供冒烟测试执行卡方检验.
     *
     * @param data 观测数据矩阵
     */
    public void setChiSquareTestForTest(double[][] data) {
        selectProcedure(Procedure.CHISQ_TEST);
        chiSquarePanel.setObservedForTest(data);
    }

    /**
     * 获取最近一次统计结果的纯文本.
     *
     * @return 纯文本结果
     */
    public String getResultText() {
        return resultPlainText;
    }

    /**
     * 获取最近一次统计结果的 HTML.
     *
     * @return 结果 HTML
     */
    public String getResultHtml() {
        return resultHtml;
    }

    @Override
    protected void updateTailCheckboxes(String tail) {
        boolean left = StatisticsCollection.tail_left.equals(tail);
        boolean right = StatisticsCollection.tail_right.equals(tail);
        boolean two = !left && !right;
        if (btnLeft.isSelected() != left) {
            btnLeft.setSelected(left);
        }
        if (btnRight.isSelected() != right) {
            btnRight.setSelected(right);
        }
        if (btnTwo.isSelected() != two) {
            btnTwo.setSelected(two);
        }
    }

    @Override
    protected String getSelectedTail() {
        if (btnLeft.isSelected()) {
            return StatisticsCollection.tail_left;
        }
        if (btnRight.isSelected()) {
            return StatisticsCollection.tail_right;
        }
        return StatisticsCollection.tail_two;
    }

    @Override
    protected void resetCaret() {
        // JavaFX 结果区无需恢复光标位置
    }

    @Override
    protected void updateResultText(String string) {
        resultHtml = string == null ? "" : string;
        resultPlainText = GfvStatisticsHtmlRenderer.toPlainText(resultHtml);
        Node node = GfvStatisticsHtmlRenderer.render(resultHtml);
        resultBox.getChildren().setAll(lblResult, node);
    }

    /**
     * 把 JavaFX TextField 适配为公共 TextObject 接口.
     */
    private static final class TextFieldAdapter implements TextObject {

        // 被适配的输入框
        private final TextField field;

        // 构造适配器
        private TextFieldAdapter(TextField field) {
            this.field = field;
        }

        @Override
        public String getText() {
            return field.getText();
        }

        @Override
        public void setText(String text) {
            field.setText(text == null ? "" : text);
        }

        @Override
        public void setVisible(boolean visible) {
            field.setVisible(visible);
        }

        @Override
        public void setEditable(boolean editable) {
            field.setEditable(editable);
        }

        @Override
        public void updateLabel(String labelTextKey) {
            // JavaFX 输入框由外部标签单独展示
        }
    }
}
