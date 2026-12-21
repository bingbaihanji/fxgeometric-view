package com.bingbaihanji.gfv.gui.view;

import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.SpreadsheetTableModel;
import com.bingbaihanji.geo.common.main.SpreadsheetTableModelSimple;
import com.bingbaihanji.geo.common.spreadsheet.core.Spreadsheet;
import com.bingbaihanji.geo.common.spreadsheet.kernel.DefaultSpreadsheetCellProcessor;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.editor.share.event.MathFieldListener;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.algebra.GfvMathField;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Callback;

/**
 * GFV 表格视图 (Spreadsheet): JavaFX TableView + 公式栏, 复用 GeoGebra 的
 * {@link SpreadsheetTableModel} 与 {@link DefaultSpreadsheetCellProcessor}.
 * <p>
 * 单元格编辑通过 AlgebraProcessor 创建/更新对象 (例如 A1 = 1, =A1+2),
 * 单元格内容与绘图区/代数区双向同步.
 */
public final class GfvSpreadsheetView extends VBox {

    private static final int ROW_COUNT = 100;

    /** 表格行包装 (固定行号). */
    public record SpreadsheetRow(int index) {
    }

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final SpreadsheetTableModel model;
    private final TableView<SpreadsheetRow> table = new TableView<>();
    private final ObservableList<SpreadsheetRow> rows = FXCollections.observableArrayList();
    private final Label cellNameLabel = new Label("A1");
    private final TextField formulaField = new TextField();
    private final Label hintLabel = new Label();
    private int selectedRow = 0;
    private int selectedColumn = 0;

    public GfvSpreadsheetView(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.model = app.getSpreadsheetTableModel();
        getStyleClass().add("gfv-spreadsheet-view");
        setPadding(new Insets(4));

        hintLabel.getStyleClass().add("gfv-spreadsheet-hint");
        HBox.setHgrow(formulaField, Priority.ALWAYS);
        cellNameLabel.setMinWidth(52);
        cellNameLabel.setAlignment(Pos.CENTER);
        cellNameLabel.getStyleClass().add("gfv-spreadsheet-cellname");
        formulaField.getStyleClass().add("gfv-spreadsheet-formula");
        formulaField.setOnAction(e -> commitFormulaBar());
        HBox formulaBar = new HBox(4, cellNameLabel, formulaField, hintLabel);
        formulaBar.setAlignment(Pos.CENTER_LEFT);
        formulaBar.getStyleClass().add("gfv-spreadsheet-formulabar");

        buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().addAll(formulaBar, table);
        wireModelListener();
        updateFormulaBar();
        setLabels();
    }

    private void buildTable() {
        table.getStyleClass().add("gfv-spreadsheet-table");
        table.setEditable(true);
        table.setFixedCellSize(24);
        rows.clear();
        for (int r = 0; r < Math.max(ROW_COUNT, model.getRowCount()); r++) {
            rows.add(new SpreadsheetRow(r));
        }
        table.setItems(rows);

        TableColumn<SpreadsheetRow, String> indexCol = new TableColumn<>("#");
        indexCol.setCellValueFactory(data -> new ReadOnlyStringWrapper(
                String.valueOf(data.getValue().index() + 1)));
        indexCol.setSortable(false);
        indexCol.setEditable(false);
        indexCol.setPrefWidth(42);
        indexCol.setMaxWidth(42);
        indexCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                if (!getStyleClass().contains("gfv-spreadsheet-rowheader")) {
                    getStyleClass().add("gfv-spreadsheet-rowheader");
                }
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
        table.getColumns().add(indexCol);

        int cols = Math.max(10, model.getColumnCount());
        for (int c = 0; c < cols; c++) {
            final int colIndex = c;
            TableColumn<SpreadsheetRow, GeoElement> column = new TableColumn<>(
                    Spreadsheet.getColumnName(c));
            column.setSortable(false);
            column.setEditable(true);
            column.setPrefWidth(92);
            column.setCellValueFactory(data -> {
                SpreadsheetRow row = data.getValue();
                // 文件加载/清空构造期间单元格模型尺寸可能瞬时为 0, 这里安全取值
                Object value = row == null ? null : safeValueAt(model, row.index(), colIndex);
                return new ReadOnlyObjectWrapper<>(value instanceof GeoElement ? (GeoElement) value : null);
            });
            column.setCellFactory(
                    new Callback<TableColumn<SpreadsheetRow, GeoElement>, TableCell<SpreadsheetRow, GeoElement>>() {
                        @Override
                        public TableCell<SpreadsheetRow, GeoElement> call(
                                TableColumn<SpreadsheetRow, GeoElement> col) {
                            return new EditableCell(colIndex);
                        }
                    });
            table.getColumns().add(column);
        }

        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV == null) {
                return;
            }
            selectedRow = newV.index();
            TablePositionHolder pos = focusedPosition();
            selectedColumn = Math.min(Math.max(pos.column(), 0), table.getColumns().size() - 2);
            updateFormulaBar();
            syncSelectionToCell();
        });
        table.getFocusModel().focusedCellProperty().addListener((obs, oldV, newV) -> {
            if (newV == null || newV.getRow() < 0 || newV.getRow() >= rows.size()) {
                return;
            }
            SpreadsheetRow row = rows.get(newV.getRow());
            selectedRow = row.index();
            int col = Math.max(0, newV.getColumn() - 1);
            selectedColumn = Math.min(col, table.getColumns().size() - 2);
            updateFormulaBar();
            syncSelectionToCell();
        });
        // 非编辑状态下处理表格级剪贴板快捷键
        table.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (table.getEditingCell() != null) {
                return;
            }
            if (event.isShortcutDown() && event.getCode() == KeyCode.C) {
                copySelectedCellToClipboard();
                event.consume();
            } else if (event.isShortcutDown() && event.getCode() == KeyCode.V) {
                pasteClipboardToSelectedCell();
                event.consume();
            } else if (event.getCode() == KeyCode.DELETE || event.getCode() == KeyCode.BACK_SPACE) {
                clearSelectedCell();
                event.consume();
            }
        });
    }

    private record TablePositionHolder(int column) {
    }

    private TablePositionHolder focusedPosition() {
        javafx.scene.control.TablePosition<?, ?> pos = table.getFocusModel().getFocusedCell();
        return new TablePositionHolder(pos == null ? 1 : pos.getColumn());
    }

    private void wireModelListener() {
        if (model instanceof SpreadsheetTableModelSimple simple) {
            simple.setChangeListener(new SpreadsheetTableModelSimple.ChangeListener() {
                @Override
                public void dimensionChange() {
                    scheduleRefresh();
                }

                @Override
                public void valueChange() {
                    scheduleRefresh();
                }
            });
        }
    }

    private void scheduleRefresh() {
        if (Platform.isFxApplicationThread()) {
            table.refresh();
            updateFormulaBar();
        } else {
            Platform.runLater(() -> {
                table.refresh();
                updateFormulaBar();
            });
        }
    }

    /**
     * 提交单元格输入 (供公式栏, 单元格编辑器与冒烟测试调用).
     */
    public void setCellInput(int row, int column, String input) {
        if (row < 0 || column < 0) {
            return;
        }
        new DefaultSpreadsheetCellProcessor(app.getKernel().getAlgebraProcessor())
                .process(input == null ? "" : input, row, column);
        table.refresh();
        updateFormulaBar();
    }

    /**
     * 获取指定单元格的可复制文本 (公式栏输入形式).
     *
     * @param row 行索引
     * @param column 列索引
     * @return 单元格输入文本, 空单元格返回空串
     */
    public String getCellCopyText(int row, int column) {
        GeoElement geo = getGeoAt(row, column);
        return geo == null ? "" : inputForCell(geo);
    }

    /**
     * 复制当前选中单元格到系统剪贴板.
     *
     * @return 是否复制了非空内容
     */
    public boolean copySelectedCellToClipboard() {
        String text = getCellCopyText(selectedRow, selectedColumn);
        ClipboardContent content = new ClipboardContent();
        content.putString(text);
        Clipboard.getSystemClipboard().setContent(content);
        return !text.isEmpty();
    }

    /**
     * 从系统剪贴板粘贴文本到当前选中单元格 (支持多行多列制表符).
     *
     * @return 是否粘贴成功
     */
    public boolean pasteClipboardToSelectedCell() {
        Clipboard clipboard = Clipboard.getSystemClipboard();
        if (!clipboard.hasString()) {
            return false;
        }
        return pasteTextAt(selectedRow, selectedColumn, clipboard.getString()) > 0;
    }

    /**
     * 把文本粘贴到从指定单元格开始的区域, 支持换行和制表符分列.
     *
     * @param startRow 起始行
     * @param startColumn 起始列
     * @param text 待粘贴文本
     * @return 成功写入的单元格数量
     */
    public int pasteTextAt(int startRow, int startColumn, String text) {
        if (startRow < 0 || startColumn < 0 || text == null || text.isEmpty()
                || startRow >= rows.size()) {
            return 0;
        }
        String[] lines = text.split("\\r?\\n");
        int maxColumn = table.getColumns().size() - 1;
        int written = 0;
        for (int r = 0; r < lines.length; r++) {
            int row = startRow + r;
            if (row >= rows.size()) {
                break;
            }
            String[] cells = lines[r].split("\\t", -1);
            for (int c = 0; c < cells.length; c++) {
                int column = startColumn + c;
                if (column >= maxColumn) {
                    break;
                }
                String input = cells[c];
                if (input == null || input.isEmpty()) {
                    continue;
                }
                setCellInput(row, column, input);
                written++;
            }
        }
        table.refresh();
        updateFormulaBar();
        return written;
    }

    /**
     * 清空当前选中单元格.
     */
    public void clearSelectedCell() {
        setCellInput(selectedRow, selectedColumn, "");
    }

    private void commitFormulaBar() {
        setCellInput(selectedRow, selectedColumn, formulaField.getText());
        table.requestFocus();
    }

    private void updateFormulaBar() {
        if (formulaField == null || cellNameLabel == null) {
            return;
        }
        String cellName = Spreadsheet.getColumnName(selectedColumn) + (selectedRow + 1);
        if (!cellNameLabel.getText().equals(cellName)) {
            cellNameLabel.setText(cellName);
        }
        if (table == null || model == null) {
            return;
        }
        GeoElement geo = getGeoAt(selectedRow, selectedColumn);
        String text = inputForCell(geo);
        if (!formulaField.isFocused() && !text.equals(formulaField.getText())) {
            formulaField.setText(text);
        }
    }

    private void syncSelectionToCell() {
        GeoElement geo = getGeoAt(selectedRow, selectedColumn);
        app.getSelectionManager().clearSelectedGeos(false);
        if (geo != null) {
            app.getSelectionManager().addSelectedGeo(geo);
        }
        if (gui != null) {
            gui.updateStyleBar();
        }
    }

    private GeoElement getGeoAt(int row, int column) {
        if (row < 0 || column < 0) {
            return null;
        }
        Object value = safeValueAt(model, row, column);
        return value instanceof GeoElement ? (GeoElement) value : null;
    }

    /**
     * 安全读取表格模型单元格值 (模型尺寸变更期间越界返回 null).
     *
     * @param model 表格模型
     * @param row 行
     * @param column 列
     * @return 单元格值, 不可用时返回 null
     */
    private static Object safeValueAt(com.bingbaihanji.geo.common.main.SpreadsheetTableModel model,
            int row, int column) {
        try {
            return model.getValueAt(row, column);
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static String formatCell(GeoElement geo) {
        if (geo == null) {
            return "";
        }
        try {
            String s = geo.toValueString(StringTemplate.defaultTemplate);
            if (s != null) {
                return s;
            }
        } catch (RuntimeException e) {
            // 回退到定义字符串
            Log.debug(e);
        }
        try {
            String def = geo.getDefinition(StringTemplate.defaultTemplate);
            return def == null ? geo.getLabelSimple() : def;
        } catch (RuntimeException e) {
            return geo.getLabelSimple();
        }
    }

    public static String inputForCell(GeoElement geo) {
        if (geo == null) {
            return "";
        }
        try {
            if (geo.isIndependent()) {
                String value = geo.toValueString(StringTemplate.defaultTemplate);
                return value == null ? "" : value;
            }
            String def = geo.getDefinition(StringTemplate.defaultTemplate);
            return def == null ? "" : "=" + def;
        } catch (RuntimeException e) {
            return "";
        }
    }

    public void scrollToCell(int row, int column) {
        if (row < 0 || row >= rows.size()) {
            return;
        }
        selectedRow = row;
        selectedColumn = Math.max(0, column);
        table.getSelectionModel().select(row);
        table.scrollTo(Math.max(0, row - 1));
        updateFormulaBar();
    }

    public void setLabels() {
        hintLabel.setText(I18nUtil.getString("spreadsheet.hint"));
    }

    public TableView<SpreadsheetRow> getTable() {
        return table;
    }

    public SpreadsheetTableModel getModel() {
        return model;
    }

    public int getRowCount() {
        return rows.size();
    }

    public int getColumnCount() {
        return Math.max(0, table.getColumns().size() - 1);
    }

    public int getSelectedRow() {
        return selectedRow;
    }

    public int getSelectedColumn() {
        return selectedColumn;
    }

    public String getFormulaText() {
        return formulaField.getText();
    }

    private final class EditableCell extends TableCell<SpreadsheetRow, GeoElement> {

        private final int columnIndex;
        private GfvMathField editor;
        private boolean committing;

        private EditableCell(int columnIndex) {
            this.columnIndex = columnIndex;
            getStyleClass().add("gfv-spreadsheet-cell");
        }

        @Override
        protected void updateItem(GeoElement item, boolean empty) {
            super.updateItem(item, empty);
            if (empty) {
                setText(null);
                setGraphic(null);
                return;
            }
            if (isEditing() && editor != null) {
                setText(null);
                setGraphic(editor);
            } else {
                setText(formatCell(item));
                setGraphic(null);
            }
        }

        @Override
        public void startEdit() {
            if (!isEditable() || getTableRow() == null || getTableRow().getIndex() < 0) {
                return;
            }
            super.startEdit();
            if (editor == null) {
                editor = new GfvMathField(app);
                editor.getStyleClass().add("gfv-spreadsheet-editor");
                editor.setMinWidth(72);
                editor.getInternal().addMathFieldListener(new MathFieldListener() {
                    @Override
                    public void onEnter() {
                        commitFromEditor();
                    }

                    @Override
                    public void onKeyTyped(String key) {
                        // 尺寸随公式在渲染时自动更新
                    }

                    @Override
                    public boolean onArrowKeyPressed(int keyCode) {
                        return false;
                    }

                    @Override
                    public boolean onEscape() {
                        cancelEdit();
                        return true;
                    }

                    @Override
                    public boolean onTab(boolean shiftDown) {
                        return false;
                    }
                });
                editor.focusedProperty().addListener((obs, was, now) -> {
                    if (was && !now && isEditing()) {
                        commitFromEditor();
                    }
                });
            }
            editor.setText(inputForCell(getItem()));
            setText(null);
            setGraphic(editor);
            Platform.runLater(() -> {
                if (editor != null && isEditing()) {
                    editor.requestViewFocus();
                    editor.selectAll();
                }
            });
        }

        @Override
        public void cancelEdit() {
            super.cancelEdit();
            setGraphic(null);
            setText(formatCell(getItem()));
        }

        private void commitFromEditor() {
            if (committing) {
                return;
            }
            committing = true;
            try {
                int row = getTableRow() == null ? -1 : getTableRow().getIndex();
                String text = editor == null ? "" : editor.getText();
                if (row >= 0) {
                    setCellInput(row, columnIndex, text);
                }
                cancelEdit();
            } finally {
                committing = false;
            }
        }
    }
}
