package com.bingbaihanji.gfv.gui.view;

import com.bingbaihanji.geo.common.gui.SetLabels;
import com.bingbaihanji.geo.common.gui.view.consprotocol.ConstructionProtocolView;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * GFV 构图协议视图（Construction Protocol）：复用公共 {@link ConstructionProtocolView} 与
 * {@link ConstructionTableData} 行模型，通过 JavaFX TableView 显示构造步骤并支持逐步播放。
 */
public final class GfvConstructionProtocolView extends ConstructionProtocolView implements SetLabels {

    private final GfvApp app;
    private final Localization loc;
    private final VBox root = new VBox();
    private final TableView<RowData> table = new TableView<>();
    private final ObservableList<RowData> rows = FXCollections.observableArrayList();
    private final Label stepLabel = new Label();
    private final Button firstButton = new Button("|◀");
    private final Button prevButton = new Button("◀");
    private final ToggleButton playButton = new ToggleButton("▶");
    private final Button nextButton = new Button("▶");
    private final Button lastButton = new Button("▶|");
    private Timeline timeline;
    private boolean syncingSelection;
    private boolean refreshScheduled;
    private boolean attached;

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

        HBox toolbar = new HBox(4, firstButton, prevButton, playButton, nextButton, lastButton,
                stepLabel);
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
        table.setEditable(false);

        TableColumn<RowData, String> numberCol = new TableColumn<>("#");
        numberCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().getIndex())));
        numberCol.setPrefWidth(42);
        numberCol.setSortable(false);

        TableColumn<RowData, String> nameCol = new TableColumn<>(loc.getMenu("Name"));
        nameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(GfvIcon.toPlainText(c.getValue().getName())));
        nameCol.setPrefWidth(120);
        nameCol.setSortable(false);

        TableColumn<RowData, String> definitionCol = new TableColumn<>(loc.getMenu("Definition"));
        definitionCol.setCellValueFactory(
                c -> new ReadOnlyStringWrapper(GfvIcon.toPlainText(c.getValue().getDefinition())));
        definitionCol.setPrefWidth(180);
        definitionCol.setSortable(false);

        TableColumn<RowData, String> algebraCol = new TableColumn<>(loc.getMenu("Algebra"));
        algebraCol.setCellValueFactory(
                c -> new ReadOnlyStringWrapper(GfvIcon.toPlainText(c.getValue().getAlgebra())));
        algebraCol.setPrefWidth(160);
        algebraCol.setSortable(false);

        table.getColumns().add(numberCol);
        table.getColumns().add(nameCol);
        table.getColumns().add(definitionCol);
        table.getColumns().add(algebraCol);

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
        if (table.getColumns().size() >= 4) {
            table.getColumns().get(1).setText(loc.getMenu("Name"));
            table.getColumns().get(2).setText(loc.getMenu("Definition"));
            table.getColumns().get(3).setText(loc.getMenu("Algebra"));
        }
        updateStepLabel();
    }

    public void update() {
        data.updateAll();
        scheduleRefresh();
        updateStepLabel();
    }

    /**
     * 隐藏/关闭视图时调用：停止动画并解除与内核的监听。
     */
    public void detach() {
        stopPlay();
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
