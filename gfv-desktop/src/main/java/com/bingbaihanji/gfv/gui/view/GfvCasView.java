package com.bingbaihanji.gfv.gui.view;

import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * GFV CAS 视图（简化版 classic CAS）：输入 GeoGebra CAS 表达式，调用
 * {@code kernel.getGeoGebraCAS().evaluateGeoGebraCAS(...)}（Giac 后端），以输入/输出行呈现历史。
 * <p>
 * 与内核 GeoCasCell 的依赖绑定/绘图输出面板暂以简化方式处理（见兜底清单 M4 状态）。
 */
public final class GfvCasView extends VBox implements com.bingbaihanji.geo.common.kernel.View {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final TextField inputField = new TextField();
    private final Button evaluateButton = new Button();
    private final Button clearButton = new Button();
    private final VBox rowsBox = new VBox(2);
    private final ScrollPane scrollPane = new ScrollPane(rowsBox);
    private final Label statusLabel = new Label();
    private int rowCount;
    private String lastOutput = "";

    public GfvCasView(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        getStyleClass().add("gfv-cas-view");
        setPadding(new Insets(4));
        setSpacing(4);

        inputField.getStyleClass().add("gfv-cas-input");
        inputField.setPromptText("e.g. Factor[x^2-1], Solve[x^2-4=0, x], 2+3");
        HBox.setHgrow(inputField, Priority.ALWAYS);
        evaluateButton.setOnAction(e -> submit());
        clearButton.setOnAction(e -> clear());
        inputField.setOnAction(e -> submit());
        HBox inputRow = new HBox(4, inputField, evaluateButton, clearButton);
        inputRow.setAlignment(Pos.CENTER_LEFT);
        inputRow.getStyleClass().add("gfv-cas-toolbar");

        rowsBox.getStyleClass().add("gfv-cas-rows");
        rowsBox.setPadding(new Insets(4));
        scrollPane.setFitToWidth(true);
        scrollPane.getStyleClass().add("gfv-cas-scroll");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        statusLabel.getStyleClass().add("gfv-cas-status");
        getChildren().addAll(inputRow, scrollPane, statusLabel);
        setLabels();
    }

    public void setLabels() {
        evaluateButton.setText(loc.getMenu("Evaluate"));
        clearButton.setText(loc.getMenu("Clear"));
        statusLabel.setText("CAS: " + app.getLocalization().getMenu("CAS"));
    }

    private void submit() {
        String input = inputField.getText() == null ? "" : inputField.getText().trim();
        if (input.isEmpty()) {
            return;
        }
        evaluateInput(input);
        inputField.clear();
        inputField.requestFocus();
    }

    /**
     * 计算 CAS 输入并新增一行输出，返回结果字符串。
     */
    public String evaluateInput(String input) {
        if (!Platform.isFxApplicationThread()) {
            // 冒烟/非 FX 线程调用时同步计算，UI 更新稍后调度
        }
        String output;
        try {
            String value = app.getKernel().getGeoGebraCAS().evaluateGeoGebraCAS(
                    input, null, StringTemplate.defaultTemplate, app.getKernel());
            output = value == null || value.isEmpty() ? "?" : value;
        } catch (Throwable t) {
            com.bingbaihanji.geo.common.util.debug.Log.debug(t);
            String msg = t.getLocalizedMessage();
            output = (msg == null || msg.isEmpty()) ? t.getClass().getSimpleName() + ": " + t.getMessage()
                    : msg;
        }
        lastOutput = output;
        final String in = input;
        final String out = output;
        Runnable append = () -> appendRow(in, out);
        if (Platform.isFxApplicationThread()) {
            append.run();
        } else {
            Platform.runLater(append);
        }
        return output;
    }

    private void appendRow(String input, String output) {
        rowCount++;
        Label index = new Label(String.valueOf(rowCount));
        index.getStyleClass().add("gfv-cas-index");
        index.setMinWidth(22);
        Label inLabel = new Label(input);
        inLabel.getStyleClass().add("gfv-cas-row-input");
        inLabel.setWrapText(true);
        Label outLabel = new Label("= " + output);
        outLabel.getStyleClass().add("gfv-cas-row-output");
        outLabel.setWrapText(true);
        VBox content = new VBox(2, inLabel, outLabel);
        HBox.setHgrow(content, Priority.ALWAYS);
        HBox row = new HBox(6, index, content);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().add("gfv-cas-row");
        rowsBox.getChildren().add(row);
        scrollPane.setVvalue(1.0);
    }

    public void clear() {
        rowsBox.getChildren().clear();
        rowCount = 0;
        lastOutput = "";
        statusLabel.setText("CAS: " + loc.getMenu("CAS"));
    }

    public int getRowCount() {
        return rowCount;
    }

    public String getLastOutput() {
        return lastOutput;
    }

    public String getInputText() {
        return inputField.getText();
    }

    public void setInputText(String text) {
        inputField.setText(text);
    }

    public void dispose() {
        clear();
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
        return com.bingbaihanji.geo.common.main.App.VIEW_CAS;
    }

    @Override
    public boolean hasFocus() {
        return false;
    }

}
