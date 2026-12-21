package com.bingbaihanji.gfv.gui.algebra;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraItem;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraView;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraViewItem;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraViewItems;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraViewUIAdapter;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraViewUIDelegate;
import com.bingbaihanji.geo.common.gui.view.algebra.SuggestionIntersectExtremum;
import com.bingbaihanji.geo.common.gui.view.algebra.SuggestionSolve;
import com.bingbaihanji.geo.common.gui.view.algebra.SuggestionSolveForSymbolic;
import com.bingbaihanji.geo.common.gui.view.algebra.SuggestionStatistics;
import com.bingbaihanji.geo.common.gui.view.algebra.contextmenu.impl.CreateSlider;
import com.bingbaihanji.geo.common.gui.view.algebra.contextmenu.impl.RemoveSlider;
import com.bingbaihanji.geo.common.contextmenu.AlgebraContextMenuItem;
import com.bingbaihanji.geo.common.contextmenu.ContextMenuFactory;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.kernel.StringTemplate;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoNumeric;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.AlgebraSettings;
import com.bingbaihanji.geo.common.main.settings.SettingListener;
import com.bingbaihanji.geo.common.scientific.LabelController;
import com.bingbaihanji.geo.common.util.AsyncOperation;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.editor.share.event.MathFieldListener;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Slider;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * GFV 代数区 (对照 GeoGebra desktop 的 AlgebraViewD / AlgebraTree 移植).
 * <p>
 * 数据层复用公共 {@link AlgebraViewUIAdapter} 与 {@link AlgebraViewItems}; 本类负责 JavaFX
 * 渲染 (LaTeX 行, 显隐大理石, 滑块, 分组标题), 行内编辑, 选择同步与右键菜单.
 */
public class GfvAlgebraView extends VBox implements AlgebraView, AlgebraViewUIDelegate,
        AlgebraViewItems.Listener, SettingListener<AlgebraSettings> {


    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final AlgebraViewUIAdapter adapter;
    private final AlgebraViewItems items;
    private final GfvAlgebraHelperBar helperBar;
    private final ScrollPane scrollPane;
    private final VBox rowsBox = new VBox();
    private final Map<Integer, RowNode> rowsById = new HashMap<>();
    private final List<GeoElement> visibleOrder = new ArrayList<>();

    private boolean showingVisible = true;
    private boolean editActive;
    private GeoElement lastSelectedGeo;
    private RowNode editingRow;
    private GeoElement editingGeo;
    private GfvMathField editor;

    private boolean rebuildScheduled;

    public GfvAlgebraView(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();
        getStyleClass().add("gfv-algebra-view");
        setFillWidth(true);

        this.adapter = new AlgebraViewUIAdapter(app);
        this.items = adapter.getItems();
        adapter.setDelegates(this, this);
        adapter.setVisible(true);

        this.helperBar = new GfvAlgebraHelperBar(app, gui);
        this.scrollPane = new ScrollPane(rowsBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setStyle("-fx-background: white; -fx-background-color: white;");
        rowsBox.getStyleClass().add("gfv-algebra-rows");

        getChildren().addAll(helperBar, scrollPane);
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        app.getSelectionManager().addListener(updateProperties -> runOnFx(this::syncSelectionHighlight));
        app.getSettings().getAlgebra().addListener(this);
    }

    // ------------------------------------------------------------------
    // 公共操作
    // ------------------------------------------------------------------

    public Node getNode() {
        return this;
    }

    public void setShowingVisible(boolean visible) {
        this.showingVisible = visible;
        if (!visible) {
            // 保持 adapter 可见以继续维护 items; 仅在 UI 状态上反映隐藏
        }
    }

    /**
     * 重新同步全部对象 (辅助对象开关, 文件加载, 设置变化后调用).
     */
    public void reloadItems() {
        runOnFx(() -> {
            cancelEditing();
            try {
                adapter.reload();
            } catch (RuntimeException e) {
                Log.debug(e);
            }
            rebuildRowsNow();
            helperBar.updateLabels();
        });
    }

    public void refreshRows() {
        scheduleRebuild();
    }

    public GfvAlgebraHelperBar getHelperBar() {
        return helperBar;
    }

    /**
     * @return 当前显示的对象行数 (用于冒烟测试/诊断)
     */
    public int getRowCount() {
        return rowsById.size();
    }

    /**
     * @return 当前 adapter 中的对象条目数
     */
    public int getItemCount() {
        return items.getNumberOfItems();
    }

    // ------------------------------------------------------------------
    // AlgebraViewItems.Listener
    // ------------------------------------------------------------------

    @Override
    public void itemsChanged(boolean forceReload) {
        scheduleRebuild();
    }

    @Override
    public void itemChanged(AlgebraViewItem item) {
        if (item == null || item.getId() == null) {
            scheduleRebuild();
            return;
        }
        runOnFx(() -> {
            RowNode row = rowsById.get(item.getId());
            if (row == null) {
                scheduleRebuild();
                return;
            }
            if (row.isBlockingUpdates()) {
                return;
            }
            if (editActive && editingRow == row) {
                return;
            }
            row.refreshContent(item);
            syncSelectionHighlight();
        });
    }

    // ------------------------------------------------------------------
    // AlgebraViewUIDelegate
    // ------------------------------------------------------------------

    @Override
    public void clearInputField() {
        gui.clearInputbar();
    }

    @Override
    public void updatePreviewFromInputBar(GeoElement[] geos, GeoElement original) {
        // 预览行由输入栏处理; 代数区刷新现有对象
        scheduleRebuild();
    }

    // ------------------------------------------------------------------
    // SettingListener<AlgebraSettings>
    // ------------------------------------------------------------------

    @Override
    public void settingsChanged(AlgebraSettings settings) {
        runOnFx(() -> {
            boolean showAux = app.showAuxiliaryObjects();
            if (settings.getShowAuxiliaryObjects() != showAux) {
                // 设置变化 (例如文件加载)时同步到 app 标记
                app.setShowAuxiliaryObjects(settings.getShowAuxiliaryObjects());
            }
            adapter.reload();
            rebuildRowsNow();
            helperBar.updateLabels();
        });
    }

    // ------------------------------------------------------------------
    // 行构建
    // ------------------------------------------------------------------

    private void scheduleRebuild() {
        if (rebuildScheduled) {
            return;
        }
        rebuildScheduled = true;
        runOnFx(() -> {
            rebuildScheduled = false;
            rebuildRowsNow();
            syncSelectionHighlight();
        });
    }

    private void rebuildRowsNow() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::rebuildRowsNow);
            return;
        }
        if (editActive) {
            // 延迟到编辑结束后重建
            scheduleRebuild();
            return;
        }
        rowsBox.getChildren().clear();
        rowsById.clear();
        visibleOrder.clear();

        List<AlgebraViewItem> all = new ArrayList<>();
        int count = items.getNumberOfItems();
        for (int i = 0; i < count; i++) {
            AlgebraViewItem item = items.getItem(i);
            GeoElement geo = item.geo;
            if (geo == null) {
                continue;
            }
            if (!geo.isLabelSet() || !geo.isSetAlgebraVisible()) {
                continue;
            }
            if (geo.isAuxiliaryObject() && !app.showAuxiliaryObjects()) {
                continue;
            }
            all.add(item);
        }

        SortMode mode = app.getSettings().getAlgebra().getTreeMode();
        if (mode == SortMode.ORDER) {
            for (AlgebraViewItem item : all) {
                addRow(item);
            }
        } else {
            Map<String, List<AlgebraViewItem>> groups = new LinkedHashMap<>();
            if (mode == SortMode.DEPENDENCY) {
                // 固定分组顺序
                groups.put(loc.getMenu("FreeObjects"), new ArrayList<>());
                groups.put(loc.getMenu("DependentObjects"), new ArrayList<>());
                groups.put(loc.getMenu("AuxiliaryObjects"), new ArrayList<>());
            }
            for (AlgebraViewItem item : all) {
                GeoElement geo = item.geo;
                String key;
                switch (mode) {
                    case DEPENDENCY:
                        if (geo.isAuxiliaryObject()) {
                            key = loc.getMenu("AuxiliaryObjects");
                        } else if (geo.isIndependent()) {
                            key = loc.getMenu("FreeObjects");
                        } else {
                            key = loc.getMenu("DependentObjects");
                        }
                        break;
                    case TYPE:
                        String type = geo.translatedTypeStringForAlgebraView();
                        key = type == null || type.isEmpty() ? geo.getTypeStringForAlgebraView() : type;
                        break;
                    case LAYER:
                    default:
                        key = loc.getMenu("Layer") + " " + geo.getLayer();
                        break;
                }
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
            }
            if (mode == SortMode.DEPENDENCY) {
                // DEPENDENCY 以固定顺序输出
                for (String fixed : new String[] {loc.getMenu("FreeObjects"),
                        loc.getMenu("DependentObjects"), loc.getMenu("AuxiliaryObjects")}) {
                    List<AlgebraViewItem> list = groups.get(fixed);
                    if (list == null || list.isEmpty()) {
                        continue;
                    }
                    list.sort((a, b) -> compareLabels(a.geo, b.geo));
                    addSection(fixed);
                    for (AlgebraViewItem item : list) {
                        addRow(item);
                    }
                }
            } else if (mode == SortMode.TYPE) {
                List<String> keys = new ArrayList<>(groups.keySet());
                keys.sort(String::compareTo);
                for (String key : keys) {
                    List<AlgebraViewItem> list = groups.get(key);
                    list.sort((a, b) -> compareLabels(a.geo, b.geo));
                    addSection(key);
                    for (AlgebraViewItem item : list) {
                        addRow(item);
                    }
                }
            } else {
                // LAYER 按层号升序
                List<Integer> layers = new ArrayList<>();
                for (String key : groups.keySet()) {
                    layers.add(parseLayer(key));
                }
                layers.sort(Integer::compareTo);
                for (Integer layer : layers) {
                    String key = loc.getMenu("Layer") + " " + layer;
                    List<AlgebraViewItem> list = groups.get(key);
                    if (list == null) {
                        continue;
                    }
                    list.sort((a, b) -> compareLabels(a.geo, b.geo));
                    addSection(key);
                    for (AlgebraViewItem item : list) {
                        addRow(item);
                    }
                }
            }
        }
        if (rowsBox.getChildren().isEmpty()) {
            Label empty = new Label();
            empty.getStyleClass().add("gfv-alg-empty");
            rowsBox.getChildren().add(empty);
        }
        rowsBox.requestLayout();
    }

    private int parseLayer(String key) {
        int idx = key.lastIndexOf(' ');
        if (idx >= 0) {
            try {
                return Integer.parseInt(key.substring(idx + 1).trim());
            } catch (NumberFormatException e) {
                // 无法解析图层编号时回退为 0
                Log.debug(e);
            }
        }
        return 0;
    }

    private static int compareLabels(GeoElement a, GeoElement b) {
        return GeoElement.compareLabels(
                a.getLabel(StringTemplate.defaultTemplate),
                b.getLabel(StringTemplate.defaultTemplate));
    }

    private void addSection(String title) {
        Label header = new Label(title);
        header.getStyleClass().add("gfv-alg-section-header");
        header.setMaxWidth(Double.MAX_VALUE);
        header.setPadding(new Insets(4, 6, 2, 6));
        rowsBox.getChildren().add(header);
    }

    private void addRow(AlgebraViewItem item) {
        RowNode row = new RowNode(item);
        rowsById.put(item.getId(), row);
        visibleOrder.add(item.geo);
        rowsBox.getChildren().add(row);
    }

    // ------------------------------------------------------------------
    // 选择同步
    // ------------------------------------------------------------------

    private void syncSelectionHighlight() {
        for (RowNode row : rowsById.values()) {
            row.updateSelectionStyle();
        }
    }

    private void selectRow(RowNode row, boolean ctrl, boolean shift) {
        GeoElement geo = row.item.geo;
        com.bingbaihanji.geo.common.main.SelectionManager selection = app.getSelectionManager();
        if (ctrl) {
            selection.toggleSelectedGeo(geo);
            if (selection.getSelectedGeos().contains(geo)) {
                lastSelectedGeo = geo;
            }
        } else if (shift && lastSelectedGeo != null) {
            ArrayList<GeoElement> between = geosBetween(lastSelectedGeo, geo);
            selection.clearSelectedGeos(false);
            selection.addSelectedGeos(between, true);
        } else {
            selection.clearSelectedGeos(false);
            selection.addSelectedGeo(geo);
            lastSelectedGeo = geo;
            euclidianViewClicked(geo, row);
        }
        syncSelectionHighlight();
    }

    private void euclidianViewClicked(GeoElement geo, RowNode row) {
        // M2 仅选择同步; 模式点击在后续阶段补全
    }

    private ArrayList<GeoElement> geosBetween(GeoElement a, GeoElement b) {
        int i1 = visibleOrder.indexOf(a);
        int i2 = visibleOrder.indexOf(b);
        ArrayList<GeoElement> ret = new ArrayList<>();
        if (i1 < 0 || i2 < 0) {
            ret.add(b);
            return ret;
        }
        int from = Math.min(i1, i2);
        int to = Math.max(i1, i2);
        for (int i = from; i <= to; i++) {
            ret.add(visibleOrder.get(i));
        }
        return ret;
    }

    // ------------------------------------------------------------------
    // 行内编辑
    // ------------------------------------------------------------------

    @Override
    public void startEditItem(GeoElement geo) {
        if (geo == null) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> startEditItem(geo));
            return;
        }
        if (!geo.isAlgebraViewEditable()) {
            gui.showPropertiesPlaceholder();
            return;
        }
        RowNode row = findRow(geo);
        if (row == null) {
            // 可能被分组过滤, 重新定位
            rebuildRowsNow();
            row = findRow(geo);
        }
        if (row == null) {
            return;
        }
        cancelEditing();
        String text;
        if ((geo.isPointOnPath() || geo.isPointInRegion()) && geo.isChangeable()) {
            text = geo.toString(StringTemplate.defaultTemplate);
        } else if (geo.isChangeable()) {
            text = geo.getDefinitionForInputBar();
        } else {
            text = geo.getDefinition(StringTemplate.defaultTemplate);
        }
        editActive = true;
        editingRow = row;
        editingGeo = geo;
        GfvMathField field = new GfvMathField(app);
        field.getStyleClass().add("gfv-alg-editor");
        field.setMinWidth(180);
        field.setText(text == null ? "" : text);
        field.getInternal().addMathFieldListener(new MathFieldListener() {
            @Override
            public void onEnter() {
                commitEditing();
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
                cancelEditing();
                return true;
            }

            @Override
            public boolean onTab(boolean shiftDown) {
                return false;
            }
        });
        field.focusedProperty().addListener((obs, oldV, newV) -> {
            if (Boolean.FALSE.equals(newV) && editActive && field == editor && !field.isFocused()) {
                // 失焦取消, 避免无意重定义
                Platform.runLater(() -> {
                    if (editActive && field == editor && !field.isFocused()) {
                        cancelEditing();
                    }
                });
            }
        });
        editor = field;
        row.showEditor(field);
        field.requestViewFocus();
        field.selectAll();
    }

    private void commitEditing() {
        if (!editActive || editingGeo == null) {
            return;
        }
        GeoElement geo = editingGeo;
        String newValue = editor == null ? "" : editor.getText();
        finishEditing();
        boolean redefine = !geo.isPointOnPath();
        AsyncOperation<GeoElementND> callback = result -> {
            if (result != null) {
                lastSelectedGeo = result.toGeoElement();
            }
            scheduleRebuild();
        };
        com.bingbaihanji.geo.common.main.error.ErrorHandler handler =
                app.getDialogManager() instanceof com.bingbaihanji.geo.common.main.error.ErrorHandler
                        ? (com.bingbaihanji.geo.common.main.error.ErrorHandler) app.getDialogManager()
                        : app.getDefaultErrorHandler();
        app.getKernel().getAlgebraProcessor().changeGeoElement(
                geo, newValue, redefine, true, handler, callback);
    }

    private void cancelEditing() {
        if (!editActive) {
            return;
        }
        finishEditing();
    }

    private void finishEditing() {
        RowNode row = editingRow;
        editActive = false;
        editingRow = null;
        editingGeo = null;
        editor = null;
        if (row != null) {
            row.hideEditor();
        }
    }

    @Override
    public boolean isEditItem() {
        return editActive;
    }

    private RowNode findRow(GeoElement geo) {
        for (RowNode row : rowsById.values()) {
            if (row.item.geo == geo) {
                return row;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 右键菜单
    // ------------------------------------------------------------------

    public void showContextMenuFor(GeoElement geo) {
        if (geo == null || !Platform.isFxApplicationThread()) {
            return;
        }
        RowNode row = findRow(geo);
        if (row == null) {
            return;
        }
        app.getSelectionManager().clearSelectedGeos(false);
        app.getSelectionManager().addSelectedGeo(geo);
        syncSelectionHighlight();
        ContextMenu menu = buildContextMenu(geo);
        menu.show(row, javafx.geometry.Side.RIGHT, 0, 0);
    }

    public void showContextMenuForGeometry(GeoElement geo) {
        // 兼容命名: 供外部调用
        showContextMenuFor(geo);
    }

    private ContextMenu buildContextMenu(GeoElement geo) {
        ContextMenu menu = new ContextMenu();
        List<AlgebraContextMenuItem> entries = ContextMenuFactory.makeAlgebraContextMenu(
                geo, app.getKernel().getAlgebraProcessor(), app.getConfig().getAppCode(),
                app.getSettings().getAlgebra(), Set.of());
        for (AlgebraContextMenuItem entry : entries) {
            if (entry == null) {
                menu.getItems().add(new SeparatorMenuItem());
                continue;
            }
            MenuItem item = new MenuItem(
                    entry.getLocalizedTitle(loc).toString());
            item.setOnAction(e -> handleContextMenuAction(entry, geo));
            menu.getItems().add(item);
        }
        return menu;
    }

    private void handleContextMenuAction(AlgebraContextMenuItem action, GeoElement geo) {
        switch (action) {
            case Delete:
                geo.remove();
                app.storeUndoInfo();
                break;
            case DuplicateInput:
                gui.setInputText(AlgebraItem.getDuplicateFormulaForGeoElement(geo));
                break;
            case DuplicateOutput:
                gui.setInputText(app.getGeoElementValueConverter()
                        .toOutputValueString(geo, StringTemplate.algebraTemplate));
                break;
            case Settings:
                app.getSelectionManager().clearSelectedGeos();
                app.getSelectionManager().addSelectedGeo(geo);
                gui.showPropertiesPlaceholder();
                break;
            case SpecialPoints:
                if (SuggestionIntersectExtremum.get(geo) != null) {
                    SuggestionIntersectExtremum.get(geo).execute(geo);
                }
                break;
            case Statistics:
                if (SuggestionStatistics.get(geo) != null) {
                    SuggestionStatistics.get(geo).execute(geo);
                }
                break;
            case Solve:
                com.bingbaihanji.geo.common.gui.view.algebra.Suggestion solve =
                        SuggestionSolveForSymbolic.isValid(geo)
                                ? SuggestionSolveForSymbolic.get(geo)
                                : SuggestionSolve.get(geo);
                if (solve != null) {
                    solve.execute(geo);
                }
                break;
            case CreateSlider:
                new CreateSlider(app.getKernel().getAlgebraProcessor(), new LabelController()).execute(geo);
                break;
            case RemoveSlider:
                new RemoveSlider(app.getKernel().getAlgebraProcessor()).execute(geo);
                break;
            case RemoveLabel:
            case AddLabel:
            case CreateTableValues:
            default:
                gui.showInfo(loc.getMenu("Settings"), I18nUtil.getString("feature.unavailable"));
                break;
        }
    }

    // ------------------------------------------------------------------
    // AlgebraView 接口实现
    // ------------------------------------------------------------------

    @Override
    public boolean isShowing() {
        return showingVisible && getScene() != null && isVisible();
    }

    @Override
    public GeoElement getDraggedGeo() {
        return null;
    }

    @Override
    public void setFocus(boolean b) {
        if (b) {
            requestFocus();
        }
    }

    @Override
    public GeoElement getLastSelectedGeo() {
        return lastSelectedGeo;
    }

    @Override
    public void setLastSelectedGeo(GeoElement geo) {
        this.lastSelectedGeo = geo;
    }

    @Override
    public boolean isAttachedToKernel() {
        return true;
    }

    @Override
    public SortMode getTreeMode() {
        return app.getSettings().getAlgebra().getTreeMode();
    }

    @Override
    public void setTreeMode(SortMode sortMode) {
        app.getSettings().getAlgebra().setTreeMode(sortMode);
    }

    @Override
    public void setShowAlgebraInput(boolean visible) {
        gui.setInputBarVisible(visible);
    }

    @Override
    public void doRemove(GeoElement geo) {
        // 由 adapter 内部处理; 此处保持兼容
    }

    // View 接口 (wrapper 不直接注册到 kernel, 转发/空实现)

    @Override
    public void add(GeoElement geo) {
        scheduleRebuild();
    }

    @Override
    public void remove(GeoElement geo) {
        scheduleRebuild();
    }

    @Override
    public void rename(GeoElement geo) {
        scheduleRebuild();
    }

    @Override
    public void update(GeoElement geo) {
        scheduleRebuild();
    }

    @Override
    public void updateVisualStyle(GeoElement geo, GProperty prop) {
        scheduleRebuild();
    }

    @Override
    public void updateAuxiliaryObject(GeoElement geo) {
        scheduleRebuild();
    }

    @Override
    public void repaintView() {
        scheduleRebuild();
    }

    @Override
    public boolean suggestRepaint() {
        return false;
    }

    @Override
    public void reset() {
        gui.clearInputbar();
        scheduleRebuild();
    }

    @Override
    public void clearView() {
        scheduleRebuild();
    }

    @Override
    public void setMode(int mode, ModeSetter m) {
        // 无操作
    }

    @Override
    public int getViewID() {
        return GfvApp.VIEW_ALGEBRA;
    }

    @Override
    public boolean hasFocus() {
        return isFocused();
    }

    @Override
    public void setLabels() {
        helperBar.updateLabels();
        scheduleRebuild();
    }

    private int latexFontSize() {
        return Math.max(10, app.getFontSize() + 3);
    }

    private static void runOnFx(Runnable runnable) {
        if (Platform.isFxApplicationThread()) {
            runnable.run();
        } else {
            Platform.runLater(runnable);
        }
    }

    // ------------------------------------------------------------------
    // 行节点
    // ------------------------------------------------------------------

    private final class RowNode extends HBox {
        private final AlgebraViewItem item;
        private final Button marbleButton;
        private final VBox contentBox = new VBox();
        private Node inputRowNode;
        private Node outputRowNode;
        private Node sliderRowNode;
        private boolean updatingSlider;
        private boolean editing;

        RowNode(AlgebraViewItem item) {
            this.item = item;
            getStyleClass().add("gfv-alg-row");
            setAlignment(Pos.CENTER_LEFT);
            setSpacing(4);
            setPadding(new Insets(3, 6, 3, 6));

            marbleButton = new Button();
            marbleButton.getStyleClass().add("gfv-alg-marble");
            marbleButton.setFocusTraversable(false);
            marbleButton.setPadding(new Insets(0));
            marbleButton.setMinSize(20, 20);
            marbleButton.setPrefSize(20, 20);
            marbleButton.setMaxSize(20, 20);
            marbleButton.setTooltip(new Tooltip(loc.getMenu("ShowObject")));
            marbleButton.setOnAction(e -> {
                if (item.geo == null) {
                    return;
                }
                try {
                    items.marblePressed(item);
                } catch (RuntimeException ex) {
                    Log.debug(ex);
                }
            });
            marbleButton.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.SECONDARY) {
                    return;
                }
                // 阻止点击大理石触发整行选择
                e.consume();
            });
            updateMarbleGraphic();

            contentBox.setSpacing(0);
            HBox.setHgrow(contentBox, Priority.ALWAYS);
            contentBox.setFillWidth(true);
            getChildren().addAll(marbleButton, contentBox);
            refreshContent(item);

            setOnMouseClicked(e -> {
                if (editing) {
                    return;
                }
                if (e.getButton() == MouseButton.SECONDARY) {
                    showContextMenuFor(item.geo);
                    e.consume();
                    return;
                }
                if (e.getButton() == MouseButton.PRIMARY) {
                    if (e.getClickCount() == 2) {
                        startEditItem(item.geo);
                        e.consume();
                        return;
                    }
                    selectRow(this, e.isControlDown() || e.isMetaDown(), e.isShiftDown());
                    e.consume();
                }
            });
            setOnContextMenuRequested(e -> {
                showContextMenuFor(item.geo);
                e.consume();
            });
            updateSelectionStyle();
        }

        boolean isBlockingUpdates() {
            return updatingSlider || editing;
        }

        void updateMarbleGraphic() {
            AlgebraViewItem.HeaderState header = item.getHeader();
            AlgebraViewItem.MarbleState state = header.getMarbleState();
            int fillArgb = header.getMarbleFillColorARGB();
            int outlineArgb = header.getMarbleOutlineColorARGB();
            Circle circle = new Circle(5.5);
            Color outline = argbToColor(outlineArgb, 1.0);
            Color fill = argbToColor(fillArgb, 1.0);
            if (state == AlgebraViewItem.MarbleState.ACTIVE) {
                circle.setFill(fill);
                circle.setStroke(outline);
            } else if (state == AlgebraViewItem.MarbleState.ENABLED) {
                circle.setFill(Color.TRANSPARENT);
                circle.setStroke(outline);
            } else {
                circle.setFill(Color.TRANSPARENT);
                circle.setStroke(Color.rgb(190, 190, 190));
            }
            circle.setStrokeWidth(1.2);
            marbleButton.setGraphic(circle);
        }

        private Color argbToColor(int argb, double alphaMul) {
            int a = (argb >>> 24) & 0xff;
            int r = (argb >>> 16) & 0xff;
            int g = (argb >>> 8) & 0xff;
            int b = argb & 0xff;
            double alpha = (a == 0 ? 1.0 : a / 255.0) * alphaMul;
            return Color.rgb(r, g, b, alpha);
        }

        void refreshContent(AlgebraViewItem freshItem) {
            updateMarbleGraphic();
            contentBox.getChildren().clear();
            inputRowNode = null;
            outputRowNode = null;
            sliderRowNode = null;

            AlgebraViewItem.InputRowState inputState = freshItem.getInputRow();
            if (inputState.isVisible()) {
                HBox row = new HBox(2);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("gfv-alg-input-row");
                Node latex = LatexRenderer.render(app,
                        inputState.getPreviewLaTex(), latexFontSize(), GColor.BLACK, false, false);
                row.getChildren().add(latex);
                if (inputState.isMoreButtonVisible()) {
                    Button more = new Button("⋯");
                    more.getStyleClass().add("gfv-alg-more");
                    more.setFocusTraversable(false);
                    more.setMinSize(18, 18);
                    more.setPrefSize(18, 18);
                    more.setOnAction(e -> {
                        ContextMenu menu = buildContextMenu(freshItem.geo);
                        menu.show(more, javafx.geometry.Side.BOTTOM, 0, 0);
                    });
                    more.setOnMouseClicked(e -> e.consume());
                    HBox.setMargin(more, new Insets(0, 0, 0, 4));
                    row.getChildren().add(more);
                }
                inputRowNode = row;
                contentBox.getChildren().add(row);
            }

            AlgebraViewItem.SliderRowState sliderState = freshItem.getSliderRow();
            if (sliderState.isVisible()) {
                HBox row = new HBox(4);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("gfv-alg-slider-row");
                Slider slider = new Slider(sliderState.getMin(), sliderState.getMax(), sliderState.getValue());
                double step = sliderState.getStep();
                if (step > 0 && Double.isFinite(step)) {
                    slider.setMajorTickUnit(step);
                    slider.setBlockIncrement(step);
                }
                slider.setPrefWidth(110);
                slider.setFocusTraversable(false);
                slider.valueProperty().addListener((obs, oldV, newV) -> {
                    if (updatingSlider) {
                        return;
                    }
                    if (Math.abs(newV.doubleValue() - oldV.doubleValue()) < 1e-9) {
                        return;
                    }
                    updatingSlider = true;
                    try {
                        items.sliderValueChanged(freshItem, newV.doubleValue());
                    } finally {
                        updatingSlider = false;
                    }
                });
                Button play = new Button();
                play.getStyleClass().add("gfv-alg-play");
                play.setFocusTraversable(false);
                play.setPadding(new Insets(0));
                Image playIcon = GfvIcon.load(
                        sliderState.isPlaying() ? "icons_play/p24/nav_pause_circle.png"
                                : "icons_play/p24/nav_play_circle.png", 18);
                if (playIcon != null) {
                    play.setGraphic(new ImageView(playIcon));
                } else {
                    play.setText(sliderState.isPlaying() ? "⏸" : "▶");
                }
                play.setOnAction(e -> items.playButtonPressed(freshItem));
                play.setOnMouseClicked(e -> e.consume());
                row.getChildren().addAll(slider, play);
                sliderRowNode = row;
                contentBox.getChildren().add(row);
            }

            AlgebraViewItem.OutputRowState outputState = freshItem.getOutputRow();
            if (outputState.isVisible()) {
                HBox row = new HBox(2);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("gfv-alg-output-row");
                AlgebraOutputFormat_next next = new AlgebraOutputFormat_next(outputState, freshItem, row);
                next.build();
                outputRowNode = row;
                contentBox.getChildren().add(row);
            }

            if (contentBox.getChildren().isEmpty()) {
                Node latex = LatexRenderer.render(app,
                        AlgebraItem.getPreviewLatexForGeoElement(freshItem.geo),
                        latexFontSize(), GColor.BLACK, false, false);
                contentBox.getChildren().add(latex);
            }
        }

        void showEditor(Node field) {
            editing = true;
            contentBox.getChildren().setAll(field);
            setVisible(true);
        }

        void hideEditor() {
            editing = false;
            refreshContent(item);
            updateSelectionStyle();
        }

        void updateSelectionStyle() {
            boolean selected = item.geo != null && item.geo.isSelected();
            if (selected) {
                if (!getStyleClass().contains("gfv-alg-selected")) {
                    getStyleClass().add("gfv-alg-selected");
                }
            } else {
                getStyleClass().remove("gfv-alg-selected");
            }
        }
    }

    /**
     * 输出行辅助: 输出格式符号与切换按钮.
     */
    private final class AlgebraOutputFormat_next {
        private final AlgebraViewItem.OutputRowState state;
        private final AlgebraViewItem item;
        private final HBox row;

        AlgebraOutputFormat_next(AlgebraViewItem.OutputRowState state, AlgebraViewItem item, HBox row) {
            this.state = state;
            this.item = item;
            this.row = row;
        }

        void build() {
            String symbol = "=";
            if (state.getOutputFormat() == com.bingbaihanji.geo.common.gui.view.algebra.AlgebraOutputOperator.APPROXIMATELY_EQUALS) {
                symbol = "≈";
            }
            if (state.getNextOutputFormat() != null) {
                Button toggle = new Button(symbol);
                toggle.getStyleClass().add("gfv-alg-format-toggle");
                toggle.setFocusTraversable(false);
                toggle.setPadding(new Insets(0, 3, 0, 3));
                toggle.setOnAction(e -> items.outputFormatToggleButtonPressed(item));
                toggle.setOnMouseClicked(e -> e.consume());
                row.getChildren().add(toggle);
            } else if (state.getOutputFormat() != null
                    && state.getOutputFormat() != com.bingbaihanji.geo.common.gui.view.algebra.AlgebraOutputOperator.EQUALS) {
                Label label = new Label(symbol);
                label.getStyleClass().add("gfv-alg-format-label");
                row.getChildren().add(label);
            }
            Node latex = LatexRenderer.render(app, state.getLaTeX(), latexFontSize(),
                    GColor.newColor(80, 80, 80), false, false);
            row.getChildren().add(latex);
        }
    }
}
