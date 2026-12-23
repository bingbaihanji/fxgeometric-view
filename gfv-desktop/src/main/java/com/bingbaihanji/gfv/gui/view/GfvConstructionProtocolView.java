package com.bingbaihanji.gfv.gui.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.gui.SetLabels;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView;
import com.bingbaihanji.geo.common.kernel.Construction;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.algos.ConstructionElement;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvTooltips;
import com.bingbaihanji.gfv.gui.contextmenu.GfvContextMenuGeoElement;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToolBar;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

/**
 * GFV 构图协议视图 (Construction Protocol): 复用公共 {@link ConstructionProtocolView} 与
 * {@link ConstructionTableData} 行模型, 通过 JavaFX TableView 显示构造步骤并支持逐步播放,
 * 断点勾选和拖拽重排.
 */
public final class GfvConstructionProtocolView extends ConstructionProtocolView implements SetLabels {

    // 拖拽行时使用的自定义数据格式
    private static final DataFormat ROW_DRAG_FORMAT =
            new DataFormat("application/x-gfv-consprot-row");

    private static final PseudoClass CURRENT_STEP = PseudoClass.getPseudoClass("current-step");
    private static final int NUMBER_WIDTH = 44;
    private static final int DETAIL_MIN_WIDTH = 126;

    private final GfvApp app;
    private final Localization loc;
    private final VBox root = new VBox();
    private final TableView<RowData> table = new TableView<>();
    private final ObservableList<RowData> rows = FXCollections.observableArrayList();
    private final MenuButton columnMenu = new MenuButton();
    private final GfvConstructionProtocolNavigation navigation;
    private final ToggleButton showOnlyBreakpointsButton = new ToggleButton();
    private boolean showing = true;
    private boolean structureDirty;
    private boolean contentDirty;
    private int displayedStep = Integer.MIN_VALUE;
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

        // 两个导航栏在同一模型上注册, 绘图区的导航开关不影响此页的工具栏.
        app.getGuiManager().getConstructionProtocolNavigation(GfvApp.VIEW_EUCLIDIAN);
        navigation = (GfvConstructionProtocolNavigation) app.getGuiManager()
                .getConstructionProtocolNavigation(GfvApp.VIEW_CONSTRUCTION_PROTOCOL);
        showOnlyBreakpointsButton.setFocusTraversable(false);
        showOnlyBreakpointsButton.setSelected(kernel.getConstruction().showOnlyBreakpoints());
        showOnlyBreakpointsButton.setOnAction(
                e -> setShowOnlyBreakpoints(showOnlyBreakpointsButton.isSelected()));

        ToolBar toolbar = new ToolBar(columnMenu, navigation.getNode(), showOnlyBreakpointsButton);
        toolbar.setMinWidth(0);
        toolbar.getStyleClass().add("gfv-consprot-toolbar");

        buildTable();
        VBox.setVgrow(table, Priority.ALWAYS);
        root.getChildren().addAll(toolbar, table);

        app.getGuiManager().registerConstructionProtocolView(this);
        attached = true;
        navigation.setVisible(true);
        setLabels();
    }

    // 沿用公共作图过程的列顺序, 保留定义和断点作为可选列.
    private void buildTable() {
        table.getStyleClass().add("gfv-consprot-table");
        table.setItems(rows);
        table.setEditable(true);
        table.setMinWidth(0);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setRowFactory(tv -> createDraggableRow());
        TableColumn<RowData, String> number = textColumn(Columns.NUMBER, row -> String.valueOf(row.getIndex()));
        number.setStyle("-fx-alignment: top-right;");
        number.setMinWidth(NUMBER_WIDTH);
        number.setMaxWidth(NUMBER_WIDTH);
        textColumn(Columns.NAME, RowData::getName).setMinWidth(80);
        textColumn(Columns.DESCRIPTION, RowData::getDescription);
        textColumn(Columns.DEFINITION, RowData::getDefinition);
        textColumn(Columns.VALUE, RowData::getAlgebra);
        TableColumn<RowData, String> caption = textColumn(Columns.CAPTION, RowData::getCaption);
        caption.setMinWidth(76);
        caption.setEditable(true);
        caption.setCellFactory(TextFieldTableCell.forTableColumn());
        caption.setOnEditCommit(event -> updateCaption(event.getRowValue(), event.getNewValue()));

        TableColumn<RowData, Boolean> breakpointCol = new TableColumn<>();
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

            // 复用单元格时同步对应对象的断点状态.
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
        registerColumn(Columns.BREAKPOINT, breakpointCol);

        table.addEventFilter(KeyEvent.KEY_PRESSED, this::handleNavigation);
        table.editingCellProperty().addListener((obs, oldCell, cell) -> {
            if (cell == null && contentDirty) {
                scheduleRefresh(false);
            }
        });
    }

    // 沿用桌面版的步骤方向键和首尾快捷键, 不抢占标注编辑器.
    private void handleNavigation(KeyEvent event) {
        if (table.getEditingCell() != null || event.isShortcutDown() || event.isAltDown() || event.isShiftDown()) {
            return;
        }
        switch (event.getCode()) {
            case UP, RIGHT -> navigation.navigate(this::previousStep);
            case DOWN, LEFT -> navigation.navigate(this::nextStep);
            case HOME, PAGE_UP -> navigation.navigate(() -> setConstructionStep(-1));
            case END, PAGE_DOWN -> navigation.navigate(this::lastStep);
            default -> { return; }
        }
        event.consume();
    }

    // 标注和断点列保留原生编辑行为.
    private static boolean isEditableCell(Object target) {
        while (target instanceof Node node) {
            if (node instanceof TableCell<?, ?> cell) {
                Object type = cell.getTableColumn().getUserData();
                return type == Columns.CAPTION || type == Columns.BREAKPOINT;
            }
            target = node.getParent();
        }
        return false;
    }

    // 将内核生成的 HTML 内容转换为可直接展示的文本.
    private TableColumn<RowData, String> textColumn(Columns type, Function<RowData, String> value) {
        TableColumn<RowData, String> column = new TableColumn<>();
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                GfvIcon.toPlainText(value.apply(cell.getValue()))));
        registerColumn(type, column);
        if (type == Columns.DESCRIPTION || type == Columns.VALUE || type == Columns.DEFINITION) {
            column.setMinWidth(DETAIL_MIN_WIDTH);
            column.setCellFactory(col -> new TableCell<>() {
                private final Tooltip detail = GfvTooltips.create();
                private final Text content = new Text();

                {
                    content.wrappingWidthProperty().bind(widthProperty().subtract(10));
                    content.getStyleClass().add("gfv-consprot-detail");
                    content.fontProperty().bind(fontProperty());
                }

                // 窄面板允许换行, 长公式可悬停查看完整文本.
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    content.setText(empty ? "" : item);
                    setGraphic(empty ? null : content);
                    detail.setText(item);
                    setTooltip(empty || item == null || item.isBlank() ? null : detail);
                }
            });
        }
        return column;
    }

    // 列菜单与公共模型同步可见状态, 序号列始终保留.
    private void registerColumn(Columns type, TableColumn<RowData, ?> column) {
        ColumnData model = data.columns[type.ordinal()];
        column.setUserData(type);
        column.setText(model.getTranslatedTitle());
        column.setMinWidth(model.getMinWidth());
        column.setPrefWidth(model.getPreferredWidth());
        column.setSortable(false);
        column.setReorderable(false);
        column.setEditable(false);
        column.setVisible(model.getInitShow());
        model.setVisible(column.isVisible());
        table.getColumns().add(column);
        if (type != Columns.NUMBER) {
            CheckMenuItem toggle = new CheckMenuItem();
            toggle.textProperty().bind(column.textProperty());
            toggle.setSelected(column.isVisible());
            toggle.selectedProperty().bindBidirectional(column.visibleProperty());
            column.visibleProperty().addListener((obs, oldValue, visible) -> model.setVisible(visible));
            columnMenu.getItems().add(toggle);
        }
    }

    // 提交标注时保留未修改的动态占位符, 并同步绘图区与撤销记录.
    private void updateCaption(RowData row, String text) {
        GeoElement geo = row.getGeo();
        if (Objects.equals(text, GfvIcon.toPlainText(row.getCaption()))) {
            return;
        }
        geo.setCaption(text);
        geo.updateRepaint();
        app.storeUndoInfo();
    }

    /**
     * 创建支持拖拽重排的表格行.
     *
     * @return 表格行
     */
    private TableRow<RowData> createDraggableRow() {
        TableRow<RowData> row = new TableRow<>() {
            // 同一步产生的多行共用高亮, 尚未执行的步骤显示为灰色.
            @Override
            protected void updateItem(RowData item, boolean empty) {
                super.updateItem(item, empty);
                boolean present = !empty && item != null;
                int step = kernel.getConstructionStep();
                int index = present ? item.getGeo().getConstructionIndex() : -1;
                pseudoClassStateChanged(CURRENT_STEP, present && index == step);
                setOpacity(present && getIndex() == dragSourceRow ? 0.5 : 1.0);
                if (present) {
                    GColor color = index > step ? GColor.GRAY : item.getGeo().getAlgebraColor();
                    setStyle("-gfv-protocol-text: " + GColor.getColorString(color) + ";");
                } else {
                    setStyle("");
                }
            }
        };
        row.setOnMouseClicked(e -> {
            if (!row.isEmpty() && e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2
                    && !isEditableCell(e.getTarget())) {
                navigation.navigate(() -> data.setConstructionStepForRow(row.getIndex()));
                e.consume();
            }
        });
        row.setOnContextMenuRequested(e -> {
            if (!row.isEmpty() && app.letShowPopupMenu() && table.getEditingCell() == null) {
                app.setNavBarButtonPlay();
                GfvContextMenuGeoElement menu = new GfvContextMenuGeoElement(app, app.getGfvGuiManager(),
                        new ArrayList<>(List.of(row.getItem().getGeo())));
                menu.getPopup().show(row, e.getScreenX(), e.getScreenY());
                e.consume();
            }
        });
        row.setOnDragDetected(e -> {
            if (row.isEmpty() || row.getItem() == null || isEditableCell(e.getTarget())) {
                return;
            }
            app.setNavBarButtonPlay();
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
        structureDirty = true;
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
        app.storeUndoInfo();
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
        app.setNavBarButtonPlay();
        if (kernel.getConstruction().showOnlyBreakpoints() != showOnly) {
            showOnlyBreakpointsAction();
        }
        showOnlyBreakpointsButton.setSelected(kernel.getConstruction().showOnlyBreakpoints());
        structureDirty = true;
        scrollToConstructionStep();
    }

    // 结构变化后立即同步行, 保留相同行集合的选择和滚动位置.
    private void rebuildRows() {
        structureDirty = true;
        contentDirty = true;
        flushRefresh();
    }

    // 同一轮内核通知只排队一次, 编辑期间不销毁输入框.
    private void scheduleRefresh(boolean structureChanged) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> scheduleRefresh(structureChanged));
            return;
        }
        structureDirty |= structureChanged;
        contentDirty = true;
        if (refreshScheduled || !showing) {
            return;
        }
        refreshScheduled = true;
        Platform.runLater(() -> {
            refreshScheduled = false;
            flushRefresh();
        });
    }

    // 行值变化只重绘可见单元格, 仅结构变化时比较并替换列表.
    private void flushRefresh() {
        if (!showing || !contentDirty || table.getEditingCell() != null) {
            return;
        }
        contentDirty = false;
        if (structureDirty && !rows.equals(data.getrowList())) {
            rows.setAll(data.getrowList());
        } else {
            table.refresh();
        }
        displayedStep = kernel.getConstructionStep();
        structureDirty = false;
    }

    /** 滚动到当前步骤的首行, 支持断点过滤后不连续的构造索引. */
    @Override
    public void scrollToConstructionStep() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::scrollToConstructionStep);
            return;
        }
        contentDirty = true;
        flushRefresh();
        if (!showing || rows.isEmpty() || table.getEditingCell() != null) {
            return;
        }
        int step = kernel.getConstructionStep();
        int low = 0;
        int high = rows.size();
        // 找到首个不小于当前步骤的行, 断点过滤时回退到上一个可见步骤.
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (data.getConstructionIndex(mid) < step) {
                low = mid + 1;
            } else {
                high = mid;
            }
        }
        int row = low < rows.size() && data.getConstructionIndex(low) == step ? low : low - 1;
        if (row < 0) {
            table.getSelectionModel().clearSelection();
        } else {
            table.getSelectionModel().clearAndSelect(row);
        }
        table.scrollTo(Math.max(0, row - 1));
    }

    /** 语言切换时同时刷新列名和本地化的对象描述. */
    @Override
    public void setLabels() {
        data.updateAll();
        navigation.setLabels();
        app.getGuiManager().getConstructionProtocolNavigation(GfvApp.VIEW_EUCLIDIAN).setLabels();
        showOnlyBreakpointsButton.setText(loc.getMenu("ShowOnlyBreakpoints"));
        showOnlyBreakpointsButton.setTooltip(GfvTooltips.create(loc.getMenu("ShowOnlyBreakpoints")));
        columnMenu.setText(loc.getMenu("Columns"));
        for (TableColumn<RowData, ?> column : table.getColumns()) {
            Columns type = (Columns) column.getUserData();
            column.setText(data.columns[type.ordinal()].getTranslatedTitle());
        }
    }

    /** 同步断点过滤状态和作图数据. */
    public void update() {
        showOnlyBreakpointsButton.setSelected(kernel.getConstruction().showOnlyBreakpoints());
        if (showing) {
            data.updateAll();
            scheduleRefresh(true);
        }
    }

    /**
     * 隐藏/关闭视图时调用: 停止动画并解除与内核的监听.
     */
    public void detach() {
        navigation.setVisible(false);
        dragSourceRow = -1;
        if (attached) {
            attached = false;
            navigationBars.clear();
            data.detachView();
        }
    }

    /** 返回当前模型中的行数, 不依赖异步的表格渲染. */
    public int getRowCount() {
        return data.getRowCount();
    }

    /** 返回可停靠的作图过程面板. */
    public Node getNode() {
        return root;
    }

    /** 隐藏时停止播放和表格刷新, 保留公共模型供导航栏使用. */
    public void setShowingVisible(boolean visible) {
        if (showing == visible) {
            return;
        }
        showing = visible;
        navigation.setVisible(visible);
        if (visible) {
            update();
            scrollToConstructionStep();
        }
    }

    /** 将公共模型的行事件合并到 JavaFX 刷新队列. */
    private final class ProtocolTableData extends ConstructionTableData {

        ProtocolTableData(SetLabels gui) {
            super(gui);
        }

        @Override
        protected void fireTableRowsInserted(int firstRow, int lastRow) {
            scheduleRefresh(true);
        }

        @Override
        protected void fireTableRowsDeleted(int firstRow, int lastRow) {
            scheduleRefresh(true);
        }

        @Override
        protected void fireTableRowsUpdated(int firstRow, int lastRow) {
            scheduleRefresh(false);
        }

        @Override
        public void updateAll() {
            if (!showing || isNotifyUpdateCalled()) {
                return;
            }
            for (RowData row : rowList) {
                row.updateAll();
            }
            scheduleRefresh(false);
        }

        @Override
        public void updateVisualStyle(GeoElement geo, GProperty property) {
            if (showing) {
                update(geo);
            }
        }

        @Override
        public void repaintView() {
            if (showing && displayedStep != kernel.getConstructionStep()) {
                scheduleRefresh(false);
            }
        }

        @Override
        public void notifyClear() {
            scheduleRefresh(true);
        }
    }
}
