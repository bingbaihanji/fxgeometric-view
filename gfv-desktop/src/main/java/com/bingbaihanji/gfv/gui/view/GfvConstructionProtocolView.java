package com.bingbaihanji.gfv.gui.view;

import java.util.ArrayList;

import com.bingbaihanji.geo.common.gui.SetLabels;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.ConstructionElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * GFV 构图协议视图 (Construction Protocol): 复用公共 {@link ConstructionProtocolView} 与
 * {@link ConstructionTableData} 行模型, 通过 JavaFX TableView 显示构造步骤并支持逐步播放,
 * 断点勾选, 拖拽重排与 HTML 导出.
 */
public final class GfvConstructionProtocolView extends ConstructionProtocolView implements SetLabels {

    // 拖拽行时使用的自定义数据格式
    private static final DataFormat ROW_DRAG_FORMAT =
            new DataFormat("application/x-gfv-consprot-row");

    private final GfvApp app;
    private final Localization loc;
    private final VBox root = new VBox();
    private final TableView<RowData> table = new TableView<>();
    private final ObservableList<RowData> rows = FXCollections.observableArrayList();
    private final ArrayList<Columns> displayedColumns = new ArrayList<>();
    private final Label stepLabel = new Label();
    private final Button firstButton = new Button("|◀");
    private final Button prevButton = new Button("◀");
    private final ToggleButton playButton = new ToggleButton("▶");
    private final Button nextButton = new Button("▶");
    private final Button lastButton = new Button("▶|");
    private final ToggleButton showOnlyBreakpointsButton = new ToggleButton();
    private final Button exportHtmlButton = new Button();
    private Timeline timeline;
    private boolean syncingSelection;
    private boolean refreshScheduled;
    private boolean attached;
    private int dragSourceRow = -1;

    public GfvConstructionProtocolView(GfvApp app) {
        super(app);
        this.app = app;
        this.loc = app.getLocalization();
        data = new ProtocolTableData(this);
        useColors = true;
        addIcons = false;

        root.getStyleClass().add("gfv-consprot-view");
        root.setPadding(new Insets(4));
        root.setSpacing(4);

        firstButton.setOnAction(e -> {
            firstStep();
            scrollToConstructionStep();
        });
        prevButton.setOnAction(e -> {
            previousStep();
            scrollToConstructionStep();
        });
        nextButton.setOnAction(e -> {
            nextStep();
            scrollToConstructionStep();
        });
        lastButton.setOnAction(e -> {
            lastStep();
            scrollToConstructionStep();
        });
        playButton.setOnAction(e -> togglePlay());
        playButton.setFocusTraversable(false);
        stepLabel.getStyleClass().add("gfv-consprot-step");

        showOnlyBreakpointsButton.setFocusTraversable(false);
        showOnlyBreakpointsButton.setSelected(kernel.getConstruction().showOnlyBreakpoints());
        showOnlyBreakpointsButton.setOnAction(
                e -> setShowOnlyBreakpoints(showOnlyBreakpointsButton.isSelected()));
        exportHtmlButton.setFocusTraversable(false);
        exportHtmlButton.setOnAction(e -> GfvConstructionProtocolExportDialog.show(app, this));

        HBox toolbar = new HBox(4, firstButton, prevButton, playButton, nextButton, lastButton,
                stepLabel, showOnlyBreakpointsButton, exportHtmlButton);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.getStyleClass().add("gfv-consprot-toolbar");

        buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(toolbar, table);

        app.getGuiManager().registerConstructionProtocolView(this);
        attached = true;
        data.attachView();
        rebuildRows();
        scrollToConstructionStep();
        setLabels();
    }

    private void buildTable() {
        table.getStyleClass().add("gfv-consprot-table");
        table.setItems(rows);
        table.setEditable(true);
        table.setRowFactory(tv -> createDraggableRow());

        TableColumn<RowData, String> numberCol = new TableColumn<>("#");
        numberCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().getIndex())));
        numberCol.setPrefWidth(42);
        numberCol.setSortable(false);
        displayedColumns.add(Columns.NUMBER);

        TableColumn<RowData, String> nameCol = new TableColumn<>(loc.getMenu("Name"));
        nameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(GfvIcon.toPlainText(c.getValue().getName())));
        nameCol.setPrefWidth(120);
        nameCol.setSortable(false);
        displayedColumns.add(Columns.NAME);

        TableColumn<RowData, String> definitionCol = new TableColumn<>(loc.getMenu("Definition"));
        definitionCol.setCellValueFactory(
                c -> new ReadOnlyStringWrapper(GfvIcon.toPlainText(c.getValue().getDefinition())));
        definitionCol.setPrefWidth(180);
        definitionCol.setSortable(false);
        displayedColumns.add(Columns.DEFINITION);

        TableColumn<RowData, String> algebraCol = new TableColumn<>(loc.getMenu("Algebra"));
        algebraCol.setCellValueFactory(
                c -> new ReadOnlyStringWrapper(GfvIcon.toPlainText(c.getValue().getAlgebra())));
        algebraCol.setPrefWidth(160);
        algebraCol.setSortable(false);
        displayedColumns.add(Columns.VALUE);

        TableColumn<RowData, Boolean> breakpointCol = new TableColumn<>(loc.getMenu("Breakpoint"));
        breakpointCol.setCellValueFactory(
                c -> new SimpleBooleanProperty(c.getValue().getGeo().isConsProtocolBreakpoint()));
        breakpointCol.setCellFactory(col -> new TableCell<>() {
            private final CheckBox checkBox = new CheckBox();

            {
                checkBox.setOnAction(e -> {
                    RowData row = getTableRow() == null ? null : getTableRow().getItem();
                    toggleBreakpointRow(row);
                });
            }

            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getTableRow() == null || getTableRow().getItem() == null) {
                    setGraphic(null);
                    return;
                }
                checkBox.setSelected(item != null && item);
                setGraphic(checkBox);
            }
        });
        breakpointCol.setPrefWidth(60);
        breakpointCol.setSortable(false);
        displayedColumns.add(Columns.BREAKPOINT);

        table.getColumns().add(numberCol);
        table.getColumns().add(nameCol);
        table.getColumns().add(definitionCol);
        table.getColumns().add(algebraCol);
        table.getColumns().add(breakpointCol);

        table.getSelectionModel().selectedIndexProperty().addListener((obs, oldV, newV) -> {
            if (syncingSelection) {
                return;
            }
            int row = newV.intValue();
            if (row < 0 || row >= data.getRowCount()) {
                return;
            }
            data.setConstructionStepForRow(row);
            updateStepLabel();
            table.refresh();
            if (app.getEuclidianView1() != null) {
                app.getEuclidianView1().repaint();
            }
            if (app.getGfvGuiManager() != null) {
                app.getGfvGuiManager().updateStyleBar();
            }
        });
    }

    /**
     * 创建支持拖拽重排的表格行.
     *
     * @return 表格行
     */
    private TableRow<RowData> createDraggableRow() {
        TableRow<RowData> row = new TableRow<>() {
            @Override
            protected void updateItem(RowData item, boolean empty) {
                super.updateItem(item, empty);
                setOpacity(!empty && item != null && getIndex() == dragSourceRow ? 0.5 : 1.0);
            }
        };
        row.setOnDragDetected(e -> {
            if (row.isEmpty() || row.getItem() == null) {
                return;
            }
            dragSourceRow = row.getIndex();
            Dragboard dragboard = row.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent content = new ClipboardContent();
            content.put(ROW_DRAG_FORMAT, String.valueOf(dragSourceRow));
            dragboard.setContent(content);
            table.refresh();
            e.consume();
        });
        row.setOnDragOver(e -> {
            if (dragSourceRow < 0 || row.isEmpty() || row.getItem() == null
                    || row.getIndex() == dragSourceRow) {
                return;
            }
            if (e.getDragboard().hasContent(ROW_DRAG_FORMAT)) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });
        row.setOnDragDropped(e -> {
            if (dragSourceRow < 0 || row.isEmpty() || row.getItem() == null) {
                e.setDropCompleted(false);
                e.consume();
                return;
            }
            int sourceRow = parseDraggedRow(e.getDragboard());
            if (sourceRow < 0) {
                sourceRow = dragSourceRow;
            }
            boolean changed = moveRow(sourceRow, row.getIndex());
            e.setDropCompleted(changed);
            e.consume();
        });
        row.setOnDragDone(e -> {
            dragSourceRow = -1;
            table.refresh();
            e.consume();
        });
        return row;
    }

    /**
     * 从拖拽板解析被拖拽的行索引.
     *
     * @param dragboard 拖拽板
     * @return 行索引, 无法解析时返回 -1
     */
    private static int parseDraggedRow(Dragboard dragboard) {
        if (dragboard == null || !dragboard.hasContent(ROW_DRAG_FORMAT)) {
            return -1;
        }
        Object content = dragboard.getContent(ROW_DRAG_FORMAT);
        if (content == null) {
            return -1;
        }
        try {
            return Integer.parseInt(String.valueOf(content));
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    /**
     * 把源行拖拽到目标行并同步表数据与步骤选择.
     *
     * @param fromRow 源行索引
     * @param toRow 目标行索引
     * @return 是否实际改变了构造顺序
     */
    private boolean moveRow(int fromRow, int toRow) {
        boolean changed = moveRowInProtocol(data, kernel, fromRow, toRow);
        if (changed) {
            app.storeUndoInfo();
        }
        rebuildRows();
        scrollToConstructionStep();
        updateNavBarsAndRepaint();
        return changed;
    }

    /**
     * 在构造协议表中重排行: 调用内核移动构造元素, 成功时重排行列表, 失败时保持原顺序.
     *
     * @param tableData 表格数据
     * @param kernel 内核
     * @param fromRow 源行索引
     * @param toRow 目标行索引
     * @return 是否实际改变了构造顺序
     */
    static boolean moveRowInProtocol(ConstructionTableData tableData, Kernel kernel,
            int fromRow, int toRow) {
        if (tableData == null || kernel == null || fromRow < 0 || toRow < 0
                || fromRow >= tableData.getRowCount() || toRow >= tableData.getRowCount()
                || fromRow == toRow) {
            return false;
        }
        GeoElement geo = tableData.getRow(fromRow).getGeo();
        int targetIndex = tableData.getConstructionIndex(toRow);
        Construction construction = kernel.getConstruction();
        boolean changed = construction.moveInConstructionList(geo, targetIndex);
        if (!changed) {
            return false;
        }
        reorderRowsInTable(tableData, construction, targetIndex);
        return true;
    }

    /**
     * 内核移动构造元素后, 按新构造索引重排表格中可见的行.
     *
     * @param tableData 表格数据
     * @param construction 构造
     * @param targetIndex 移动后的构造索引
     */
    private static void reorderRowsInTable(ConstructionTableData tableData,
            Construction construction, int targetIndex) {
        ConstructionElement element = construction.getConstructionElement(targetIndex);
        if (element == null) {
            return;
        }
        GeoElementND[] elements = element.getGeoElements();
        if (elements == null) {
            return;
        }
        for (GeoElementND elementND : elements) {
            if (!(elementND instanceof GeoElement movedGeo)) {
                continue;
            }
            if (containsGeo(tableData, movedGeo)) {
                tableData.remove(movedGeo);
                tableData.add(movedGeo);
            }
        }
    }

    /**
     * 判断元素当前是否显示在表格行中.
     *
     * @param tableData 表格数据
     * @param geo 几何元素
     * @return true 表示表格中存在对应行
     */
    private static boolean containsGeo(ConstructionTableData tableData, GeoElement geo) {
        for (RowData row : tableData.getrowList()) {
            if (row.getGeo() == geo) {
                return true;
            }
        }
        return false;
    }

    /**
     * 切换断点标记并返回新状态.
     *
     * @param geo 几何元素
     * @return 切换后的断点状态
     */
    static boolean toggleBreakpoint(GeoElement geo) {
        if (geo == null) {
            return false;
        }
        boolean newValue = !geo.isConsProtocolBreakpoint();
        geo.setConsProtocolBreakpoint(newValue);
        return newValue;
    }

    /**
     * 切换表格行的断点标记并刷新行数据, 仅显示断点时取消断点会移除该行.
     *
     * @param tableData 表格数据
     * @param kernel 内核
     * @param row 行数据
     * @return 切换后的断点状态
     */
    static boolean toggleBreakpoint(ConstructionTableData tableData, Kernel kernel, RowData row) {
        if (tableData == null || kernel == null || row == null || row.getGeo() == null) {
            return false;
        }
        GeoElement geo = row.getGeo();
        boolean newValue = toggleBreakpoint(geo);
        row.updateAll();
        if (!newValue && kernel.getConstruction().showOnlyBreakpoints()) {
            tableData.remove(geo);
        }
        return newValue;
    }

    /**
     * 响应断点复选框切换.
     *
     * @param row 行数据
     */
    private void toggleBreakpointRow(RowData row) {
        if (row == null) {
            return;
        }
        toggleBreakpoint(data, kernel, row);
        rebuildRows();
        updateNavBarsAndRepaint();
        if (app.getEuclidianView1() != null) {
            app.getEuclidianView1().repaint();
        }
    }

    /**
     * 设置是否仅显示断点并刷新显示.
     *
     * @param showOnly 是否仅显示断点
     */
    public void setShowOnlyBreakpoints(boolean showOnly) {
        if (kernel.getConstruction().showOnlyBreakpoints() != showOnly) {
            showOnlyBreakpointsAction();
        }
        showOnlyBreakpointsButton.setSelected(kernel.getConstruction().showOnlyBreakpoints());
        rebuildRows();
        scrollToConstructionStep();
    }

    private void rebuildRows() {
        if (!Platform.isFxApplicationThread()) {
            scheduleRefresh();
            return;
        }
        syncingSelection = true;
        try {
            rows.setAll(data.getrowList());
        } finally {
            syncingSelection = false;
        }
        table.refresh();
        updateStepLabel();
    }

    private void scheduleRefresh() {
        if (refreshScheduled) {
            return;
        }
        refreshScheduled = true;
        Runnable task = () -> {
            refreshScheduled = false;
            rebuildRows();
        };
        if (Platform.isFxApplicationThread()) {
            task.run();
        } else {
            Platform.runLater(task);
        }
    }

    private void updateStepLabel() {
        String text = loc.getMenu("Step") + ": " + kernel.getConstructionStep() + " / "
                + Math.max(0, kernel.getLastConstructionStep());
        stepLabel.setText(text);
    }

    private void togglePlay() {
        if (playButton.isSelected()) {
            startPlay();
        } else {
            stopPlay();
        }
    }

    private void startPlay() {
        stopTimeline();
        timeline = new Timeline(new KeyFrame(Duration.seconds(1.0), e -> {
            if (kernel.getConstructionStep() >= kernel.getLastConstructionStep()) {
                stopPlay();
                return;
            }
            nextStep();
            scrollToConstructionStep();
        }));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
        playButton.setText("⏸");
    }

    private void stopPlay() {
        stopTimeline();
        playButton.setSelected(false);
        playButton.setText("▶");
    }

    private void stopTimeline() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
    }

    @Override
    public void scrollToConstructionStep() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::scrollToConstructionStep);
            return;
        }
        int rowCount = data.getRowCount();
        if (rowCount == 0) {
            updateStepLabel();
            return;
        }
        int step = kernel.getConstructionStep();
        int row = 0;
        for (int i = Math.max(step, 0); i < rowCount; i++) {
            if (data.getConstructionIndex(i) <= step) {
                row = i;
            } else {
                break;
            }
        }
        syncingSelection = true;
        try {
            table.getSelectionModel().select(row);
            table.scrollTo(Math.max(0, row - 1));
        } finally {
            syncingSelection = false;
        }
        updateStepLabel();
    }

    @Override
    public void setLabels() {
        firstButton.setTooltip(new Tooltip(I18nUtil.getString("consprot.first") + " (Home)"));
        prevButton.setTooltip(new Tooltip(I18nUtil.getString("consprot.previous") + " (↑)"));
        nextButton.setTooltip(new Tooltip(I18nUtil.getString("consprot.next") + " (↓)"));
        lastButton.setTooltip(new Tooltip(I18nUtil.getString("consprot.last")));
        showOnlyBreakpointsButton.setText(loc.getMenu("ShowOnlyBreakpoints"));
        showOnlyBreakpointsButton.setTooltip(new Tooltip(loc.getMenu("ShowOnlyBreakpoints")));
        exportHtmlButton.setText(loc.getMenu("Export") + " HTML");
        exportHtmlButton.setTooltip(new Tooltip(loc.getMenu("Export") + ": "
                + loc.getMenu("ConstructionProtocol") + " (HTML)"));
        if (table.getColumns().size() >= 5) {
            table.getColumns().get(1).setText(loc.getMenu("Name"));
            table.getColumns().get(2).setText(loc.getMenu("Definition"));
            table.getColumns().get(3).setText(loc.getMenu("Algebra"));
            table.getColumns().get(4).setText(loc.getMenu("Breakpoint"));
        }
        updateStepLabel();
    }

    /**
     * 返回当前表格显示列对应的公共导出列枚举, 供 HTML 导出使用.
     *
     * @return 可见列列表
     */
    public ArrayList<Columns> getColumns() {
        return new ArrayList<>(displayedColumns);
    }

    public void update() {
        showOnlyBreakpointsButton.setSelected(kernel.getConstruction().showOnlyBreakpoints());
        data.updateAll();
        scheduleRefresh();
        updateStepLabel();
    }

    /**
     * 隐藏/关闭视图时调用: 停止动画并解除与内核的监听.
     */
    public void detach() {
        stopPlay();
        dragSourceRow = -1;
        if (attached) {
            attached = false;
            navigationBars.clear();
            data.detachView();
        }
    }

    public int getRowCount() {
        return rows.size();
    }

    public javafx.scene.Node getNode() {
        return root;
    }

    public HBox getNavigationNodeForTest() {
        return null;
    }

    private final class ProtocolTableData extends ConstructionTableData {

        ProtocolTableData(SetLabels gui) {
            super(gui);
        }

        @Override
        protected void fireTableRowsInserted(int firstRow, int lastRow) {
            scheduleRefresh();
        }

        @Override
        protected void fireTableRowsDeleted(int firstRow, int lastRow) {
            scheduleRefresh();
        }

        @Override
        protected void fireTableRowsUpdated(int firstRow, int lastRow) {
            scheduleRefresh();
        }

        @Override
        public void updateAll() {
            if (isNotifyUpdateCalled()) {
                return;
            }
            for (RowData row : rowList) {
                row.updateAll();
            }
            scheduleRefresh();
        }

        @Override
        public void repaintView() {
            scheduleRefresh();
        }

        @Override
        public void notifyClear() {
            scheduleRefresh();
        }
    }
}
