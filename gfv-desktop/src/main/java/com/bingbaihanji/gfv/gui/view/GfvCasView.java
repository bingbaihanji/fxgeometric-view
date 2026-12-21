package com.bingbaihanji.gfv.gui.view;

import java.util.Arrays;

import com.bingbaihanji.geo.common.cas.view.CASInputHandler;
import com.bingbaihanji.geo.common.cas.view.CASView;
import com.bingbaihanji.geo.common.cas.view.CASTableCellEditor;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.View;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoCasCell;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * GFV CAS 视图:保持 JavaFX {@link VBox} 节点形态, 内部组合继承公共 {@link CASView} 的控制器
 * {@link CasController}, 通过 {@link CASInputHandler} 与 {@code CASView.processInput} 处理输入,
 * 行数据由 {@link GfvCasTable} 持有真实 {@link GeoCasCell}.
 * <p>
 * 支持赋值与依赖单元格, 行引用, LaTeX/文本输出, 行编辑与删除, 空行自动补齐以及 twin geo 显隐切换;
 * 非 FX 线程调用 {@link #evaluateInput(String)} 时同步计算并调度 JavaFX 界面刷新.
 */
public final class GfvCasView extends VBox implements View {

    private final GfvApp app;
    private final Localization loc;
    private final CasController controller;
    private final GfvCasTable table;
    private final TextField inputField = new TextField();
    private final Button evaluateButton = new Button();
    private final Button deleteButton = new Button();
    private final Button clearButton = new Button();
    private final Label statusLabel = new Label();
    private String inputText = "";

    public GfvCasView(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.loc = app.getLocalization();
        getStyleClass().add("gfv-cas-view");
        setPadding(new Insets(4));
        setSpacing(4);

        this.controller = new CasController((App) app);
        this.table = controller.getConsoleTable();

        inputField.getStyleClass().add("gfv-cas-input");
        HBox.setHgrow(inputField, Priority.ALWAYS);
        inputField.textProperty().addListener((obs, oldV, newV) -> inputText = newV == null ? "" : newV);
        inputField.setOnAction(e -> submit());
        evaluateButton.setOnAction(e -> submit());
        deleteButton.setOnAction(e -> deleteSelectedRows());
        clearButton.setOnAction(e -> clear());
        HBox inputRow = new HBox(4, inputField, evaluateButton, deleteButton, clearButton);
        inputRow.setAlignment(Pos.CENTER_LEFT);
        inputRow.getStyleClass().add("gfv-cas-toolbar");

        Node tableNode = table.getNode();
        VBox.setVgrow(tableNode, Priority.ALWAYS);

        statusLabel.getStyleClass().add("gfv-cas-status");
        getChildren().addAll(inputRow, tableNode, statusLabel);
        setLabels();
    }

    /**
     * 更新工具栏与状态标签文本.
     */
    public void setLabels() {
        controller.setLabels();
        inputField.setPromptText(I18nUtil.getString("cas.prompt"));
        evaluateButton.setText(loc.getMenu("Evaluate"));
        deleteButton.setText(loc.getMenu("Delete"));
        clearButton.setText(loc.getMenu("Clear"));
        statusLabel.setText(loc.getMenu("CAS"));
    }

    private void submit() {
        String input = getInputText().trim();
        if (input.isEmpty()) {
            return;
        }
        evaluateInput(input);
        inputField.clear();
        inputField.requestFocus();
    }

    /**
     * 计算 CAS 输入并返回输出文本.
     *
     * @param input 输入表达式
     * @return 输出文本或本地化错误文本
     */
    public String evaluateInput(String input) {
        String output = controller.evaluateInput(input);
        scheduleStatusUpdate();
        return output;
    }

    /**
     * 处理当前选中行的 CAS 输入.
     *
     * @param ggbcmd 命令名称, 如 Evaluate
     * @param focus 是否保持编辑状态
     */
    public void processInput(String ggbcmd, boolean focus) {
        controller.processInput(ggbcmd, focus);
        scheduleStatusUpdate();
    }

    /**
     * 删除当前选中的一行或多行 CAS 单元格.
     *
     * @return 是否发生删除
     */
    public boolean deleteSelectedRows() {
        boolean deleted = controller.deleteSelectedRows();
        scheduleStatusUpdate();
        return deleted;
    }

    /**
     * 删除指定行号的 CAS 单元格.
     *
     * @param selRows 待删除行号数组
     * @return 是否需要撤销记录
     */
    public boolean deleteCasCells(int[] selRows) {
        boolean deleted = controller.deleteCasCells(selRows);
        scheduleStatusUpdate();
        return deleted;
    }

    /**
     * 清空 CAS 表格并移除构造中的所有 CAS 单元格及其 twin geo.
     */
    public void clear() {
        controller.clearAll();
        inputText = "";
        runOnFxUi(() -> {
            inputField.clear();
            statusLabel.setText(loc.getMenu("CAS"));
            table.refreshUi();
        });
    }

    public int getRowCount() {
        return controller.getRowCount();
    }

    /**
     * 获取最近一次计算的输出文本.
     *
     * @return 输出文本
     */
    public String getLastOutput() {
        return controller.getLastOutput();
    }

    /**
     * 获取输入框当前文本.
     *
     * @return 输入文本
     */
    public String getInputText() {
        return inputText;
    }

    /**
     * 设置输入框文本.
     *
     * @param text 输入文本
     */
    public void setInputText(String text) {
        String value = text == null ? "" : text;
        inputText = value;
        runOnFxUi(() -> inputField.setText(value));
    }

    /**
     * 解除内核监听并清理视图状态.
     */
    public void dispose() {
        controller.dispose();
        inputText = "";
        runOnFxUi(() -> {
            inputField.clear();
            statusLabel.setText(loc.getMenu("CAS"));
            table.refreshUi();
        });
    }

    /**
     * 获取内部的 CAS 表格模型与界面.
     *
     * @return CAS 表格
     */
    public GfvCasTable getConsoleTable() {
        return table;
    }

    @Override
    public void add(GeoElement geo) {
        controller.add(geo);
    }

    @Override
    public void remove(GeoElement geo) {
        controller.remove(geo);
    }

    @Override
    public void rename(GeoElement geo) {
        controller.rename(geo);
    }

    @Override
    public void update(GeoElement geo) {
        controller.update(geo);
    }

    @Override
    public void updateVisualStyle(GeoElement geo, GProperty prop) {
        controller.updateVisualStyle(geo, prop);
    }

    @Override
    public void updateAuxiliaryObject(GeoElement geo) {
        controller.updateAuxiliaryObject(geo);
    }

    @Override
    public void repaintView() {
        controller.repaintView();
    }

    @Override
    public boolean suggestRepaint() {
        return false;
    }

    @Override
    public void reset() {
        controller.reset();
    }

    @Override
    public void clearView() {
        controller.clearView();
    }

    @Override
    public void setMode(int mode, ModeSetter m) {
        controller.setMode(mode, m);
    }

    @Override
    public int getViewID() {
        return App.VIEW_CAS;
    }

    @Override
    public boolean hasFocus() {
        return isFocused() || inputField.isFocused() || table.getEditor().hasFocus();
    }

    private void scheduleStatusUpdate() {
        runOnFxUi(() -> {
            statusLabel.setText(loc.getMenu("CAS"));
            table.refreshUi();
        });
    }

    private void runOnFxUi(Runnable task) {
        try {
            if (Platform.isFxApplicationThread()) {
                task.run();
            } else {
                Platform.runLater(task);
            }
        } catch (IllegalStateException e) {
            Log.debug(e);
        }
    }

    /**
     * 规范化简单变量赋值: CAS 解析器把 {@code a=1} 解析为方程, 这里按 GFV 输入习惯转为 {@code a:=1}.
     *
     * @param input 原始输入
     * @return 规范化后的输入
     */
    static String normalizeCasInput(String input) {
        String trimmed = input == null ? "" : input.trim();
        if (trimmed.isEmpty() || trimmed.contains(":=") || trimmed.contains("=:")) {
            return trimmed;
        }
        int equalPos = findSingleTopLevelEquals(trimmed);
        if (equalPos <= 0) {
            return trimmed;
        }
        String lhs = trimmed.substring(0, equalPos).trim();
        String rhs = trimmed.substring(equalPos + 1).trim();
        if (rhs.isEmpty() || !isSimpleVariableName(lhs) || containsRelationOperator(rhs)
                || isEquationVariable(lhs)) {
            return trimmed;
        }
        return lhs + ":=" + rhs;
    }

    private static int findSingleTopLevelEquals(String text) {
        int depth = 0;
        int found = -1;
        boolean inString = false;
        char quote = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (c == '\\') {
                    i++;
                    continue;
                }
                if (c == quote) {
                    inString = false;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                inString = true;
                quote = c;
                continue;
            }
            if (c == '(' || c == '[' || c == '{') {
                depth++;
                continue;
            }
            if (c == ')' || c == ']' || c == '}') {
                if (depth > 0) {
                    depth--;
                }
                continue;
            }
            if (c == '=' && depth == 0) {
                char prev = i > 0 ? text.charAt(i - 1) : 0;
                char next = i + 1 < text.length() ? text.charAt(i + 1) : 0;
                if (prev == ':' || prev == '<' || prev == '>' || prev == '!' || prev == '=' || next == '=') {
                    continue;
                }
                if (found >= 0) {
                    return -1;
                }
                found = i;
            }
        }
        return found;
    }

    private static boolean isSimpleVariableName(String value) {
        if (value.isEmpty()) {
            return false;
        }
        char first = value.charAt(0);
        if (!Character.isLetter(first)) {
            return false;
        }
        for (int i = 1; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_' && c != '\'') {
                return false;
            }
        }
        return true;
    }

    private static boolean containsRelationOperator(String value) {
        return value.indexOf('=') >= 0 || value.indexOf('<') >= 0 || value.indexOf('>') >= 0
                || value.indexOf('≤') >= 0 || value.indexOf('≥') >= 0 || value.indexOf('≠') >= 0;
    }

    private static boolean isEquationVariable(String label) {
        return "x".equals(label) || "y".equals(label) || "z".equals(label);
    }

    /**
     * 内部 CAS 控制器: 复用公共 CASView/CASInputHandler 流程, 操作真实 GeoCasCell 并驱动 GfvCasTable.
     */
    static final class CasController extends CASView {

        private final App app;
        private final Localization loc;
        private final GfvCasTable table;
        private String lastOutput = "";

        CasController(App app) {
            super(app.getKernel());
            this.app = app;
            this.loc = app.getLocalization();
            this.table = new GfvCasTable(this, app);
            setCasInputHandler(new CASInputHandler(this));
            attachView();
            setLabels();
        }

        @Override
        public GfvCasTable getConsoleTable() {
            return table;
        }

        @Override
        public App getApp() {
            return app;
        }

        String evaluateInput(String input) {
            String raw = input == null ? "" : input.trim();
            if (raw.isEmpty()) {
                lastOutput = "";
                return lastOutput;
            }
            String normalized = normalizeCasInput(raw);
            table.stopEditing();
            int row = getRowCount() - 1;
            if (row < 0 || !isRowEmpty(row)) {
                insertRow(null, false);
                row = getRowCount() - 1;
            }
            if (row < 0) {
                lastOutput = "?";
                return lastOutput;
            }
            GeoCasCell cell = table.getGeoCasCell(row);
            if (cell == null) {
                cell = new GeoCasCell(app.getKernel().getConstruction());
                table.setRow(row, cell);
            }
            cell.setInput(normalized);
            table.selectRow(row);
            table.startEditingRow(row);
            CASTableCellEditor editor = table.getEditor();
            editor.setInput(cell.getLocalizedInput());
            editor.setInputSelectionStart(editor.getInput().length());
            editor.setInputSelectionEnd(editor.getInput().length());
            processInput("Evaluate", false);
            GeoCasCell resultCell = table.getGeoCasCell(row);
            if (resultCell == null) {
                resultCell = cell;
            }
            String output = resultCell.getOutput(StringTemplate.defaultTemplate);
            if (resultCell.isError()) {
                if (output == null || output.isEmpty()) {
                    String fallback = loc.getMenu("Error");
                    output = fallback == null || fallback.isEmpty() ? "Error" : fallback;
                }
            } else if (output == null || output.isEmpty()) {
                output = "?";
            }
            if (resultCell.isError() && !table.isEditing()) {
                int errorRow = resultCell.getRowNumber();
                if (errorRow >= 0 && errorRow < table.getRowCount()) {
                    table.startEditingRow(errorRow);
                } else {
                    table.startEditingRow(row);
                }
            }
            ensureOneEmptyRow();
            lastOutput = output;
            return output;
        }

        @Override
        public void processInput(String ggbcmd, boolean focus) {
            if (table.isEditing()) {
                CASTableCellEditor editor = table.getEditor();
                String raw = editor.getInput();
                String normalized = normalizeCasInput(raw);
                if (!normalized.equals(raw)) {
                    editor.setInput(normalized);
                    editor.setInputSelectionStart(normalized.length());
                    editor.setInputSelectionEnd(normalized.length());
                }
            }
            int row = table.getSelectedRow();
            try {
                super.processInput(ggbcmd, focus);
            } catch (Throwable t) {
                // CAS 评估异常转为单元格错误, 保持该行可继续编辑
                Log.debug(t);
                GeoCasCell cell = row >= 0 ? table.getGeoCasCell(row) : null;
                if (cell != null) {
                    String message = t.getLocalizedMessage();
                    if (message == null || message.isEmpty()) {
                        message = t.getClass().getSimpleName();
                    }
                    cell.setError(message);
                    if (!table.isEditing()) {
                        table.startEditingRow(row);
                    }
                    table.refreshUi();
                }
            }
        }

        boolean deleteSelectedRows() {
            int[] rows = table.getSelectedRows();
            if (rows.length == 0) {
                return false;
            }
            boolean undoNeeded = deleteCasCells(rows);
            if (undoNeeded) {
                app.storeUndoInfo();
            }
            lastOutput = "";
            return undoNeeded;
        }

        @Override
        public boolean deleteCasCells(int[] selRows) {
            if (selRows == null || selRows.length == 0) {
                return false;
            }
            table.stopEditing();
            Construction cons = app.getKernel().getConstruction();
            int[] rows = selRows.clone();
            Arrays.sort(rows);
            boolean undoNeeded = false;
            for (int i = rows.length - 1; i >= 0; i--) {
                int row = rows[i];
                if (row < 0 || row >= table.getRowCount()) {
                    continue;
                }
                GeoCasCell cell = table.getGeoCasCell(row);
                if (cell == null) {
                    table.deleteRow(row);
                    undoNeeded = true;
                    continue;
                }
                if (cons.isInConstructionList(cell)) {
                    cell.remove();
                } else {
                    table.deleteRow(row);
                }
                undoNeeded = true;
            }
            table.clearSelection();
            ensureOneEmptyRow();
            return undoNeeded;
        }

        void clearAll() {
            table.stopEditing();
            Construction cons = app.getKernel().getConstruction();
            boolean changed = false;
            int guard = table.getRowCount() + 4;
            while (guard-- > 0) {
                GeoCasCell target = null;
                for (int i = 0; i < table.getRowCount(); i++) {
                    GeoCasCell candidate = table.getGeoCasCell(i);
                    if (candidate != null && cons.isInConstructionList(candidate)) {
                        target = candidate;
                        break;
                    }
                }
                if (target == null) {
                    break;
                }
                target.remove();
                changed = true;
            }
            clearView();
            lastOutput = "";
            if (changed) {
                app.storeUndoInfo();
            }
        }

        void dispose() {
            table.stopEditing();
            kernel.detach(this);
            table.deleteAllRows();
            lastOutput = "";
        }

        String getLastOutput() {
            return lastOutput;
        }

        @Override
        public void update(GeoElement geo) {
            if (geo instanceof GeoCasCell casCell) {
                super.update(geo);
                table.refreshForCell(casCell);
            } else {
                GeoCasCell casCell = geo.getCorrespondingCasCell();
                if (casCell != null) {
                    table.refreshForCell(casCell);
                }
            }
        }

        @Override
        public void showSubstituteDialog(String prefix, String evalText, String postfix, int selRow) {
            // GFV CAS 视图暂不弹出替换对话框, 保持输入行状态
        }

        @Override
        public void repaintView() {
            table.refreshUi();
        }

        @Override
        public boolean suggestRepaint() {
            return false;
        }

        @Override
        public boolean hasFocus() {
            return false;
        }
    }
}
