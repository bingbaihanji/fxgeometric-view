package com.bingbaihanji.gfv.gui.view;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import com.bingbaihanji.geo.common.cas.view.CASInputHandler;
import com.bingbaihanji.geo.common.cas.view.CASTable;
import com.bingbaihanji.geo.common.cas.view.CASTableCellEditor;
import com.bingbaihanji.geo.common.cas.view.MarbleRenderer;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.arithmetic.ArbitraryConstantRegistry;
import com.bingbaihanji.geo.common.kernel.geos.GeoCasCell;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.algebra.LatexRenderer;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * GFV CAS 表格:实现公共 {@link CASTable}, 以自绘 JavaFX 行列表展示真实 {@link GeoCasCell}.
 * <p>
 * 行数据与构造中的 CAS 单元格保持一致, 支持编辑状态, 多选删除, 行引用插入与 twin geo 显隐切换;
 * 界面节点延迟创建, 无界面测试可直接操作模型方法.
 */
public final class GfvCasTable implements CASTable {

    private final GfvCasView.CasController controller;
    private final App app;
    private final Kernel kernel;
    private final Localization loc;
    private final List<GeoCasCell> cells = new ArrayList<>();
    private final List<Integer> selectedRows = new ArrayList<>();
    private final GfvCasCellEditor editor;
    private final AtomicBoolean uiRefreshQueued = new AtomicBoolean(false);
    private boolean editing;
    private int editingRow = -1;
    private GeoCasCell editingCell;
    private String inputOnEditingStart = "";
    private volatile VBox rowsBox;
    private volatile ScrollPane scrollPane;

    GfvCasTable(GfvCasView.CasController controller, App app) {
        this.controller = controller;
        this.app = app;
        this.kernel = app.getKernel();
        this.loc = app.getLocalization();
        this.editor = new GfvCasCellEditor(this);
    }

    /**
     * 获取或延迟创建表格的 JavaFX 节点.
     *
     * @return 包含行列表的滚动容器
     */
    public Node getNode() {
        if (scrollPane == null) {
            VBox box = new VBox(2);
            box.getStyleClass().add("gfv-cas-rows");
            box.setPadding(new Insets(4));
            box.setOnMouseClicked(this::handleEmptyAreaClick);
            ScrollPane pane = new ScrollPane(box);
            pane.setFitToWidth(true);
            pane.getStyleClass().add("gfv-cas-scroll");
            pane.addEventFilter(KeyEvent.KEY_PRESSED, this::handleKeyPressed);
            rowsBox = box;
            scrollPane = pane;
            rebuildRowsUi();
        }
        return scrollPane;
    }

    /**
     * 请求刷新全部行界面.
     */
    public void refreshUi() {
        if (rowsBox == null) {
            return;
        }
        if (Platform.isFxApplicationThread()) {
            uiRefreshQueued.set(false);
            rebuildRowsUi();
        } else {
            scheduleUiRefresh();
        }
    }

    @Override
    public int getRowCount() {
        return cells.size();
    }

    @Override
    public void setLabels() {
        // 行内文本与上下文菜单在重建时读取当前本地化资源
    }

    @Override
    public GeoCasCell getGeoCasCell(int n) {
        if (n < 0 || n >= cells.size()) {
            return null;
        }
        return cells.get(n);
    }

    @Override
    public App getApplication() {
        return app;
    }

    @Override
    public void deleteAllRows() {
        editing = false;
        editingRow = -1;
        editingCell = null;
        inputOnEditingStart = "";
        editor.unbindField();
        cells.clear();
        selectedRows.clear();
        scheduleUiRefresh();
    }

    @Override
    public void insertRow(int row, GeoCasCell casCell, boolean startEditing) {
        if (startEditing) {
            stopEditing();
        }
        int targetRow = Math.max(0, Math.min(row, cells.size()));
        GeoCasCell toInsert = casCell;
        Construction cons = kernel.getConstruction();
        if (toInsert == null) {
            toInsert = new GeoCasCell(cons);
            if (targetRow != cells.size()) {
                cons.setCasCellRow(toInsert, targetRow);
            } else if (targetRow != 0) {
                GeoCasCell last = cells.get(targetRow - 1);
                if (last != null && last.isEmpty()) {
                    cons.addToConstructionList(last, true);
                }
            }
        }
        controller.updateAfterInsertArbConstTable(targetRow);
        cells.add(targetRow, toInsert);
        if (editing && editingRow >= targetRow) {
            editingRow++;
        }
        List<Integer> shifted = new ArrayList<>();
        for (int selected : selectedRows) {
            shifted.add(selected >= targetRow ? selected + 1 : selected);
        }
        selectedRows.clear();
        selectedRows.addAll(shifted);
        scheduleUiRefresh();
        if (startEditing) {
            startEditingRow(targetRow);
        }
    }

    @Override
    public int[] getSelectedRows() {
        if (selectedRows.isEmpty()) {
            return new int[0];
        }
        List<Integer> sorted = new ArrayList<>(selectedRows);
        Collections.sort(sorted);
        int[] result = new int[sorted.size()];
        for (int i = 0; i < sorted.size(); i++) {
            result[i] = sorted.get(i);
        }
        return result;
    }

    @Override
    public int getSelectedRow() {
        if (selectedRows.isEmpty()) {
            return -1;
        }
        return Collections.min(selectedRows);
    }

    /**
     * 选中单行.
     *
     * @param row 行号, 从 0 开始
     */
    public void selectRow(int row) {
        setSelectionSingle(row);
        scheduleUiRefresh();
    }

    /**
     * 选中多行.
     *
     * @param rows 行号数组
     */
    public void selectRows(int... rows) {
        selectedRows.clear();
        if (rows != null) {
            for (int row : rows) {
                if (row >= 0 && row < cells.size() && !selectedRows.contains(row)) {
                    selectedRows.add(row);
                }
            }
            Collections.sort(selectedRows);
        }
        scheduleUiRefresh();
    }

    /**
     * 切换指定行的选中状态, 用于 Ctrl 多选.
     *
     * @param row 行号
     */
    public void toggleRowSelection(int row) {
        if (row < 0 || row >= cells.size()) {
            return;
        }
        if (!selectedRows.remove(Integer.valueOf(row))) {
            selectedRows.add(row);
            Collections.sort(selectedRows);
        }
        scheduleUiRefresh();
    }

    /**
     * 从最后一个已选行扩展到目标行, 用于 Shift 连选.
     *
     * @param row 目标行号
     */
    public void extendSelection(int row) {
        if (row < 0 || row >= cells.size()) {
            return;
        }
        int anchor = selectedRows.isEmpty() ? row : selectedRows.get(selectedRows.size() - 1);
        int from = Math.min(anchor, row);
        int to = Math.max(anchor, row);
        selectedRows.clear();
        for (int current = from; current <= to; current++) {
            selectedRows.add(current);
        }
        scheduleUiRefresh();
    }

    /**
     * 清空当前选择.
     */
    public void clearSelection() {
        selectedRows.clear();
        scheduleUiRefresh();
    }

    @Override
    public void stopEditing() {
        if (!editing) {
            return;
        }
        int row = editingRow;
        GeoCasCell cell = editingCell != null ? editingCell : getGeoCasCell(row);
        String newInput = editor.getInput();
        if (cell != null && !newInput.equals(inputOnEditingStart)) {
            cell.setInput(newInput);
        }
        editing = false;
        editingRow = -1;
        editingCell = null;
        inputOnEditingStart = "";
        editor.unbindField();
        scheduleUiRefresh();
    }

    /**
     * 取消当前编辑并恢复显示, 不提交编辑框文本.
     */
    public void cancelEditing() {
        if (!editing) {
            return;
        }
        editing = false;
        editingRow = -1;
        editingCell = null;
        inputOnEditingStart = "";
        editor.unbindField();
        scheduleUiRefresh();
    }

    @Override
    public void startEditingRow(int selectedRow) {
        if (selectedRow >= cells.size()) {
            controller.insertRow(null, true);
            return;
        }
        if (selectedRow < 0) {
            return;
        }
        if (editing && editingRow == selectedRow) {
            setSelectionSingle(selectedRow);
            scheduleUiRefresh();
            return;
        }
        if (editing) {
            stopEditing();
        }
        if (selectedRow >= cells.size()) {
            return;
        }
        setSelectionSingle(selectedRow);
        editing = true;
        editingRow = selectedRow;
        editingCell = cells.get(selectedRow);
        inputOnEditingStart = editingCell == null ? "" : editingCell.getLocalizedInput();
        editor.setInput(inputOnEditingStart);
        scheduleUiRefresh();
    }

    @Override
    public CASTableCellEditor getEditor() {
        return editor;
    }

    @Override
    public void deleteRow(int rowNumber) {
        if (rowNumber < 0 || rowNumber >= cells.size()) {
            return;
        }
        if (editing && editingRow == rowNumber) {
            editing = false;
            editingRow = -1;
            editingCell = null;
            inputOnEditingStart = "";
            editor.unbindField();
        } else if (editing && editingRow > rowNumber) {
            editingRow--;
        }
        cells.remove(rowNumber);
        List<Integer> shifted = new ArrayList<>();
        for (int selected : selectedRows) {
            if (selected == rowNumber) {
                continue;
            }
            shifted.add(selected > rowNumber ? selected - 1 : selected);
        }
        selectedRows.clear();
        selectedRows.addAll(shifted);
        if (editingCell != null) {
            int index = cells.indexOf(editingCell);
            if (index >= 0) {
                editingRow = index;
            }
        }
        updateAfterDeleteArbConstTable(rowNumber);
        scheduleUiRefresh();
    }

    @Override
    public void setRow(int row, GeoCasCell casCell) {
        if (row < 0 || casCell == null) {
            return;
        }
        int rowCount = cells.size();
        if (row < rowCount) {
            GeoCasCell old = cells.get(row);
            if (old == casCell) {
                scheduleUiRefresh();
                return;
            }
            if (editing && editingRow == row) {
                editing = false;
                editingRow = -1;
                editingCell = null;
                inputOnEditingStart = "";
                editor.unbindField();
            }
            cells.set(row, casCell);
            scheduleUiRefresh();
            return;
        }
        Construction cons = kernel.getConstruction();
        for (int pos = rowCount; pos < row; pos++) {
            cells.add(new GeoCasCell(cons));
        }
        cells.add(casCell);
        scheduleUiRefresh();
    }

    @Override
    public boolean isEditing() {
        return editing;
    }

    @Override
    public void resetRowNumbers(int from) {
        kernel.getConstruction().updateCasCellRows();
        scheduleUiRefresh();
    }

    @Override
    public boolean hasEditor() {
        return true;
    }

    @Override
    public boolean keepEditing(boolean failure, int rowNum) {
        return failure;
    }

    /**
     * 切换指定行 twin geo 在绘图区的可见性; 若尚不存在则尝试创建.
     *
     * @param row 行号
     * @return 切换后的绘图区可见状态
     */
    public boolean toggleTwinGeoVisible(int row) {
        GeoCasCell cell = getGeoCasCell(row);
        if (cell == null) {
            return false;
        }
        cell.toggleTwinGeoEuclidianVisible();
        scheduleUiRefresh();
        return isTwinGeoVisible(row);
    }

    /**
     * 查询指定行 twin geo 是否在绘图区可见.
     *
     * @param row 行号
     * @return 绘图区可见且可显示时为 true
     */
    public boolean isTwinGeoVisible(int row) {
        GeoCasCell cell = getGeoCasCell(row);
        if (cell == null || !cell.hasTwinGeo()) {
            return false;
        }
        GeoElement twin = cell.getTwinGeo();
        return twin != null && twin.isEuclidianVisible() && twin.isEuclidianShowable();
    }

    /**
     * 若指定单元格在表格中则调度界面刷新.
     *
     * @param cell CAS 单元格
     */
    void refreshForCell(GeoCasCell cell) {
        if (cell != null && cells.contains(cell)) {
            scheduleUiRefresh();
        }
    }

    void handleEditorEnter(boolean explicit) {
        if (!editing) {
            return;
        }
        controller.processInput("Evaluate", explicit);
    }

    private void setSelectionSingle(int row) {
        selectedRows.clear();
        if (row >= 0 && row < cells.size()) {
            selectedRows.add(row);
        }
    }

    private void updateAfterDeleteArbConstTable(int row) {
        Construction cons = kernel.getConstruction();
        ArbitraryConstantRegistry arbConst = cons.getArbitraryConsTable().remove(row);
        if (arbConst != null) {
            for (GeoNumeric geoNum : arbConst.getConstList()) {
                cons.removeFromConstructionList(geoNum);
                cons.removeLabel(geoNum);
                kernel.notifyRemove(geoNum);
            }
        }
        if (!cons.getArbitraryConsTable().isEmpty()) {
            Integer max = Collections.max(cons.getArbitraryConsTable().keySet());
            for (int key = row + 1; key <= max; key++) {
                ArbitraryConstantRegistry myArbConst = cons.getArbitraryConsTable().get(key);
                if (myArbConst != null) {
                    cons.getArbitraryConsTable().remove(key);
                    cons.getArbitraryConsTable().put(key - 1, myArbConst);
                }
            }
        }
    }

    private void scheduleUiRefresh() {
        VBox box = rowsBox;
        if (box == null) {
            return;
        }
        if (Platform.isFxApplicationThread()) {
            uiRefreshQueued.set(false);
            rebuildRowsUi();
            return;
        }
        if (uiRefreshQueued.compareAndSet(false, true)) {
            try {
                Platform.runLater(() -> {
                    uiRefreshQueued.set(false);
                    rebuildRowsUi();
                });
            } catch (IllegalStateException e) {
                uiRefreshQueued.set(false);
                Log.debug(e);
            }
        }
    }

    private void rebuildRowsUi() {
        VBox box = rowsBox;
        if (box == null) {
            return;
        }
        editor.unbindField();
        box.getChildren().clear();
        List<GeoCasCell> snapshot = new ArrayList<>(cells);
        List<Integer> selectionSnapshot = new ArrayList<>(selectedRows);
        int editIndex = editing ? editingRow : -1;
        TextField focusField = null;
        for (int i = 0; i < snapshot.size(); i++) {
            int rowIndex = i;
            GeoCasCell cell = snapshot.get(i);
            HBox row = new HBox(6);
            row.setAlignment(Pos.TOP_LEFT);
            row.getStyleClass().add("gfv-cas-row");
            if (selectionSnapshot.contains(rowIndex)) {
                row.getStyleClass().add("gfv-cas-row-selected");
            }
            Label index = new Label(String.valueOf(rowIndex + 1));
            index.getStyleClass().add("gfv-cas-index");
            index.setMinWidth(22);
            Node marble = createMarbleNode(cell);
            if (marble != null) {
                marble.setOnMouseClicked(e -> {
                    if (e.getButton() == MouseButton.PRIMARY) {
                        toggleTwinGeoVisible(rowIndex);
                        e.consume();
                    }
                });
            }
            VBox content = new VBox(2);
            HBox.setHgrow(content, Priority.ALWAYS);
            if (editIndex == rowIndex) {
                TextField field = new TextField(editor.getInput());
                field.getStyleClass().add("gfv-cas-row-input");
                HBox.setHgrow(field, Priority.ALWAYS);
                field.setOnAction(e -> editor.onEnter(true));
                field.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
                    if (e.getCode() == KeyCode.ESCAPE) {
                        cancelEditing();
                        e.consume();
                    }
                });
                editor.bindField(field);
                content.getChildren().add(field);
                focusField = field;
            } else {
                String inputText = cell == null ? "" : cell.getLocalizedInput();
                Label inLabel = new Label(inputText);
                inLabel.getStyleClass().add("gfv-cas-row-input");
                inLabel.setWrapText(true);
                content.getChildren().add(inLabel);
            }
            Node outputNode = createOutputNode(cell);
            if (outputNode != null) {
                outputNode.setOnMouseClicked(e -> {
                    if (e.getButton() == MouseButton.PRIMARY && !e.isShortcutDown() && !e.isShiftDown()
                            && isEditing() && editingRow != rowIndex) {
                        editor.insertText("$" + (rowIndex + 1));
                        e.consume();
                    }
                });
                content.getChildren().add(outputNode);
            }
            row.getChildren().add(index);
            if (marble != null) {
                row.getChildren().add(marble);
            }
            row.getChildren().add(content);
            row.setOnMouseClicked(e -> handleRowClick(e, rowIndex));
            ContextMenu menu = createRowContextMenu(rowIndex);
            row.setOnContextMenuRequested(e -> {
                if (!selectedRows.contains(rowIndex)) {
                    setSelectionSingle(rowIndex);
                }
                menu.setOnHidden(event -> scheduleUiRefresh());
                menu.show(row, e.getScreenX(), e.getScreenY());
                e.consume();
            });
            box.getChildren().add(row);
        }
        if (focusField != null) {
            TextField fieldToFocus = focusField;
            Platform.runLater(fieldToFocus::requestFocus);
        }
    }

    private Node createMarbleNode(GeoCasCell cell) {
        if (cell == null || cell.isEmpty()) {
            return null;
        }
        MarbleState state = new MarbleState();
        CASInputHandler.handleMarble(cell, state);
        if (!state.visible) {
            return null;
        }
        Circle marble = new Circle(5);
        marble.getStyleClass().add("gfv-cas-marble");
        if (state.value) {
            marble.setFill(Color.web("#2563eb"));
            marble.setStroke(Color.web("#1e40af"));
        } else {
            marble.setFill(Color.TRANSPARENT);
            marble.setStroke(Color.web("#6b7280"));
        }
        return marble;
    }

    private Node createOutputNode(GeoCasCell cell) {
        if (cell == null || cell.isEmpty()) {
            return null;
        }
        if (!cell.showOutput() && !cell.isError()) {
            return null;
        }
        String outputText = cell.getOutput(StringTemplate.defaultTemplate);
        if (outputText == null) {
            outputText = "";
        }
        if (cell.isError()) {
            Label label = new Label("= " + outputText);
            label.setWrapText(true);
            label.getStyleClass().add("gfv-cas-row-error");
            return label;
        }
        if (app instanceof GfvApp gfvApp && !outputText.isEmpty()) {
            String latex = cell.getLaTeXOutput(false);
            if (latex != null && !latex.isEmpty()) {
                Node rendered = LatexRenderer.render(gfvApp, latex, 14, cell.getAlgebraColor(), false, false);
                rendered.getStyleClass().add("gfv-cas-row-output");
                return rendered;
            }
        }
        Label label = new Label("= " + outputText);
        label.setWrapText(true);
        label.getStyleClass().add("gfv-cas-row-output");
        return label;
    }

    private void handleRowClick(MouseEvent event, int rowIndex) {
        if (event.getButton() != MouseButton.PRIMARY) {
            return;
        }
        if (event.isShortcutDown()) {
            toggleRowSelection(rowIndex);
            return;
        }
        if (event.isShiftDown()) {
            extendSelection(rowIndex);
            return;
        }
        if (isEditing() && editingRow == rowIndex) {
            return;
        }
        startEditingRow(rowIndex);
    }

    private void handleEmptyAreaClick(MouseEvent event) {
        if (event.getTarget() == rowsBox && event.getButton() == MouseButton.PRIMARY) {
            startEditingRow(cells.size());
        }
    }

    private void handleKeyPressed(KeyEvent event) {
        if (event.getCode() == KeyCode.DELETE && !isEditing()) {
            controller.deleteSelectedRows();
            event.consume();
        }
    }

    private ContextMenu createRowContextMenu(int rowIndex) {
        ContextMenu menu = new ContextMenu();
        String deleteText = loc.getMenu("Delete");
        if (deleteText == null || deleteText.isEmpty()) {
            deleteText = "Delete";
        }
        MenuItem deleteItem = new MenuItem(deleteText);
        deleteItem.setOnAction(e -> {
            if (!selectedRows.contains(rowIndex)) {
                setSelectionSingle(rowIndex);
            }
            controller.deleteSelectedRows();
        });
        menu.getItems().add(deleteItem);
        return menu;
    }

    private static final class MarbleState implements MarbleRenderer {
        private boolean value;
        private boolean visible;

        @Override
        public void setMarbleValue(boolean marbleValue) {
            value = marbleValue;
        }

        @Override
        public void setMarbleVisible(boolean marbleVisible) {
            visible = marbleVisible;
        }
    }
}
