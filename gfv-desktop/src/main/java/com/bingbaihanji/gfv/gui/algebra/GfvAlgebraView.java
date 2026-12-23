package com.bingbaihanji.gfv.gui.algebra;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.bingbaihanji.geo.common.euclidian.EuclidianConstants;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraItem;
import com.bingbaihanji.geo.common.gui.view.algebra.AlgebraOutputOperator;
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
import com.bingbaihanji.geo.common.kernel.kernelND.ViewCreator;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.main.settings.AlgebraSettings;
import com.bingbaihanji.geo.common.main.settings.AlgebraStyle;
import com.bingbaihanji.geo.common.main.settings.SettingListener;
import com.bingbaihanji.geo.common.scientific.LabelController;
import com.bingbaihanji.geo.common.util.AsyncOperation;
import com.bingbaihanji.geo.common.util.IndexHTMLBuilder;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.javafx.awt.FxColorUtil;
import com.bingbaihanji.geo.editor.share.event.MathFieldListener;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvIcon;
import com.bingbaihanji.gfv.gui.GfvTooltips;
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

    // 同一轮内核通知只提交一次界面更新, 编辑和隐藏期间保留待刷新标记.
    private final Map<Integer, AlgebraViewItem> pendingItems = new HashMap<>();
    private final Set<String> collapsedSections = new HashSet<>();
    private boolean rebuildScheduled;
    private boolean structureDirty;
    private boolean refreshAll;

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
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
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

    /** 隐藏时保持模型同步, 重新打开时再渲染积压的变动. */
    public void setShowingVisible(boolean visible) {
        showingVisible = visible;
        if (visible) {
            runOnFx(this::flushChanges);
        } else {
            pendingItems.clear();
            structureDirty = true;
            refreshAll = true;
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
            refreshAll = true;
            structureDirty = true;
            flushChanges();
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
        if (Platform.isFxApplicationThread()) {
            flushChanges();
        }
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

    /** 增删只需调整行顺序, 全局显示格式改变时才重绘全部内容. */
    @Override
    public void itemsChanged(boolean forceReload) {
        runOnFx(() -> {
            structureDirty = true;
            refreshAll |= forceReload;
            queueUpdate();
        });
    }

    /** 按对象编号合并连续拖动和动画产生的重复通知. */
    @Override
    public void itemChanged(AlgebraViewItem item) {
        if (item == null || item.getId() == null) {
            scheduleRebuild();
            return;
        }
        runOnFx(() -> {
            if (!showingVisible) {
                return;
            }
            RowNode row = rowsById.get(item.getId());
            if (row == null ? !collapsedSections.isEmpty() : row.hasMoved()) {
                structureDirty = true;
            }
            pendingItems.put(item.getId(), item);
            queueUpdate();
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
        // 预览由输入栏处理, 已提交的对象由适配器通知更新.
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
            scheduleRebuild();
            helperBar.updateLabels();
        });
    }

    // ------------------------------------------------------------------
    // 行构建
    // ------------------------------------------------------------------

    // 显式刷新用于字号, 语言或全局样式变化.
    private void scheduleRebuild() {
        itemsChanged(true);
    }

    // 不在内核回调中同步重建, 避免批量加载时反复排序和编辑期间递归调用.
    private void queueUpdate() {
        if (rebuildScheduled || editActive || !showingVisible) {
            return;
        }
        rebuildScheduled = true;
        Platform.runLater(() -> {
            rebuildScheduled = false;
            flushChanges();
        });
    }

    // 结构不变时仅更新发生变化的行, 不重建滚动区和其他公式节点.
    private void flushChanges() {
        if (!showingVisible || editActive) {
            return;
        }
        if (structureDirty) {
            rebuildRowsNow();
        } else {
            for (AlgebraViewItem item : pendingItems.values()) {
                RowNode row = rowsById.get(item.getId());
                if (row != null && !row.isBlockingUpdates()) {
                    row.refreshContent(item);
                }
            }
        }
        pendingItems.clear();
        structureDirty = false;
        refreshAll = false;
    }

    // 复用已有行和公式, 按最终分组顺序一次性提交节点列表.
    private void rebuildRowsNow() {
        List<Node> children = new ArrayList<>();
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
                addRow(children, item);
            }
        } else {
            Map<String, List<AlgebraViewItem>> groups = new LinkedHashMap<>();
            if (mode == SortMode.DEPENDENCY) {
                groups.put(loc.getMenu("FreeObjects"), new ArrayList<>());
                groups.put(loc.getMenu("DependentObjects"), new ArrayList<>());
                groups.put(loc.getMenu("AuxiliaryObjects"), new ArrayList<>());
            }
            for (AlgebraViewItem item : all) {
                groups.computeIfAbsent(groupTitle(item.geo), key -> new ArrayList<>()).add(item);
            }
            List<String> titles = new ArrayList<>(groups.keySet());
            if (mode == SortMode.TYPE) {
                titles.sort(String::compareTo);
            } else if (mode == SortMode.LAYER) {
                titles.sort((a, b) -> Integer.compare(parseLayer(a), parseLayer(b)));
            }
            for (String title : titles) {
                List<AlgebraViewItem> group = groups.get(title);
                if (group.isEmpty()) {
                    continue;
                }
                addSection(children, title);
                if (!collapsedSections.contains(title)) {
                    group.sort((a, b) -> compareLabels(a.geo, b.geo));
                    for (AlgebraViewItem item : group) {
                        addRow(children, item);
                    }
                }
            }
        }
        rowsById.clear();
        for (Node child : children) {
            if (child instanceof RowNode row) {
                rowsById.put(row.item.getId(), row);
            }
        }
        rowsBox.getChildren().setAll(children);
        syncSelectionHighlight();
    }

    // 使用与分组显示一致的键判断对象改名或换层后是否需要重新排序.
    private String groupTitle(GeoElement geo) {
        return switch (app.getSettings().getAlgebra().getTreeMode()) {
            case TYPE -> {
                String type = geo.translatedTypeStringForAlgebraView();
                yield type == null || type.isEmpty() ? geo.getTypeStringForAlgebraView() : type;
            }
            case DEPENDENCY -> loc.getMenu(geo.isAuxiliaryObject() ? "AuxiliaryObjects"
                    : geo.isIndependent() ? "FreeObjects" : "DependentObjects");
            case LAYER -> loc.getMenu("Layer") + " " + geo.getLayer();
            default -> "";
        };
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

    // 点击分组标题切换展开状态, 不修改对象本身的显隐状态.
    private void addSection(List<Node> children, String title) {
        boolean collapsed = collapsedSections.contains(title);
        Button header = new Button((collapsed ? "▸  " : "▾  ") + title);
        header.getStyleClass().add("gfv-alg-section-header");
        header.setMaxWidth(Double.MAX_VALUE);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setOnAction(event -> {
            if (collapsed) {
                collapsedSections.remove(title);
            } else {
                collapsedSections.add(title);
            }
            itemsChanged(false);
        });
        children.add(header);
    }

    // 仅新对象创建控件, 已有对象按需更新内容.
    private void addRow(List<Node> children, AlgebraViewItem item) {
        RowNode row = rowsById.get(item.getId());
        if (row == null) {
            row = new RowNode(item);
        } else if (refreshAll || pendingItems.containsKey(item.getId())) {
            row.refreshContent(item);
        }
        visibleOrder.add(item.geo);
        children.add(row);
    }

    // ------------------------------------------------------------------
    // 选择同步
    // ------------------------------------------------------------------

    // 隐藏时不遍历所有行, 再次显示时统一同步选择状态.
    private void syncSelectionHighlight() {
        if (!showingVisible) {
            return;
        }
        for (RowNode row : rowsById.values()) {
            row.updateSelectionStyle();
        }
    }

    // 绘图模式将代数对象交给当前工具, 移动模式保留单选和范围选择.
    private void selectRow(RowNode row, boolean ctrl, boolean shift) {
        GeoElement geo = row.item.geo;
        if (!EuclidianConstants.isMoveOrSelectionMode(app.getMode())) {
            app.getActiveEuclidianView().clickedGeo(geo, ctrl);
            gui.updateStyleBar();
            return;
        }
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
        }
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
        cancelEditing();
        RowNode row = findRow(geo);
        if (row == null) {
            // 外部请求编辑时展开对应分组.
            collapsedSections.remove(groupTitle(geo));
            rebuildRowsNow();
            row = findRow(geo);
        }
        if (row == null) {
            return;
        }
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
        if (structureDirty || !pendingItems.isEmpty()) {
            queueUpdate();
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
        if (geo instanceof ViewCreator creator) {
            MenuItem planeViewItem = new MenuItem(
                    loc.getPlain("ShowAAs2DView", geo.getLabelSimple()));
            planeViewItem.setOnAction(e -> creator.setView2DVisible(true));
            menu.getItems().add(planeViewItem);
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

    // 沿用桌面版的单行描述规则, 仅值模式下的可绘制公式需要生成图像.
    private Node renderDescription(GeoElement geo) {
        AlgebraStyle style = app.getAlgebraStyle();
        if (style == AlgebraStyle.VALUE && geo.isDefined() && geo.isLaTeXDrawableGeo()) {
            String latex = geo.getLaTeXAlgebraDescription(true, StringTemplate.latexTemplate);
            if (latex != null && !latex.isBlank()) {
                Image image = LatexRenderer.renderImage(app, latex, Math.max(10, app.getFontSize() - 1),
                        geo.getAlgebraColor(), true, false);
                if (image != null) {
                    return new ImageView(image);
                }
            }
        }
        IndexHTMLBuilder builder = new IndexHTMLBuilder(true);
        String description;
        if ((!geo.isIndependent() || geo.getDefinition() != null)
                && (style == AlgebraStyle.DESCRIPTION || style == AlgebraStyle.DEFINITION)) {
            String definition = style == AlgebraStyle.DESCRIPTION
                    ? geo.getDefinitionDescription(StringTemplate.defaultTemplate)
                    : geo.getDefinition(StringTemplate.defaultTemplate);
            geo.addLabelTextOrHTML(definition, builder);
            description = builder.toString();
        } else {
            description = geo.getAlgebraDescriptionTextOrHTMLDefault(builder);
        }
        String text = description != null && description.startsWith("<html>")
                ? GfvIcon.toPlainText(description) : description;
        Label label = new Label(text);
        label.setTextFill(FxColorUtil.toFxColor(geo.getAlgebraColor()));
        label.setStyle("-fx-font-weight: bold; -fx-font-size: " + app.getFontSize() + "px;");
        return label;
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

    /** 可复用的对象行, 保留选择和编辑状态. */
    private final class RowNode extends HBox {
        private final AlgebraViewItem item;
        private final Button marbleButton;
        private final VBox contentBox = new VBox();
        private final Circle marble = new Circle(5.5);
        private String lastLabel;
        private String lastGroup;
        private Slider slider;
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
            marbleButton.setTooltip(GfvTooltips.create(loc.getMenu("ShowObject")));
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
            marble.setStrokeWidth(1.2);
            marbleButton.setGraphic(marble);

            contentBox.setSpacing(0);
            HBox.setHgrow(contentBox, Priority.ALWAYS);
            contentBox.setFillWidth(true);
            getChildren().addAll(marbleButton, contentBox);
            refreshContent(item);

            setOnMouseClicked(e -> {
                if (editing) {
                    return;
                }
                if (e.getButton() == MouseButton.PRIMARY) {
                    if (e.getClickCount() == 2 && EuclidianConstants.isMoveOrSelectionMode(app.getMode())) {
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
        }

        // 判断当前行所属的分组或组内顺序是否已变化.
        boolean hasMoved() {
            return !Objects.equals(lastLabel, item.geo.getLabelSimple())
                    || !Objects.equals(lastGroup, groupTitle(item.geo));
        }

        // 拖动滑块时保留鼠标捕获, 释放后再重绘公式.
        boolean isBlockingUpdates() {
            return updatingSlider || editing || slider != null && slider.isValueChanging();
        }

        // 复用显隐圆点, 禁用不支持显示在绘图区的对象.
        void updateMarbleGraphic() {
            AlgebraViewItem.HeaderState header = item.getHeader();
            AlgebraViewItem.MarbleState state = header.getMarbleState();
            int fillArgb = header.getMarbleFillColorARGB();
            int outlineArgb = header.getMarbleOutlineColorARGB();
            marbleButton.setDisable(state == AlgebraViewItem.MarbleState.DISABLED);
            Color outline = argbToColor(outlineArgb, 1.0);
            Color fill = argbToColor(fillArgb, 1.0);
            if (state == AlgebraViewItem.MarbleState.ACTIVE) {
                marble.setFill(fill);
                marble.setStroke(outline);
            } else if (state == AlgebraViewItem.MarbleState.ENABLED) {
                marble.setFill(Color.TRANSPARENT);
                marble.setStroke(outline);
            } else {
                marble.setFill(Color.TRANSPARENT);
                marble.setStroke(Color.rgb(190, 190, 190));
            }
        }

        private Color argbToColor(int argb, double alphaMul) {
            int a = (argb >>> 24) & 0xff;
            int r = (argb >>> 16) & 0xff;
            int g = (argb >>> 8) & 0xff;
            int b = argb & 0xff;
            double alpha = (a == 0 ? 1.0 : a / 255.0) * alphaMul;
            return Color.rgb(r, g, b, alpha);
        }

        // 根据当前模型刷新公式和交互控件.
        void refreshContent(AlgebraViewItem freshItem) {
            updateMarbleGraphic();
            contentBox.getChildren().clear();
            lastLabel = item.geo.getLabelSimple();
            lastGroup = groupTitle(item.geo);
            slider = null;

            Node description = renderDescription(freshItem.geo);
            AlgebraViewItem.OutputRowState output = freshItem.getOutputRow();
            if (output.isVisible() && output.getNextOutputFormat() != null) {
                String symbol = output.getOutputFormat() == AlgebraOutputOperator.APPROXIMATELY_EQUALS ? "≈" : "=";
                Button toggle = new Button(symbol);
                toggle.getStyleClass().add("gfv-alg-format-toggle");
                toggle.setFocusTraversable(false);
                toggle.setOnAction(e -> items.outputFormatToggleButtonPressed(freshItem));
                toggle.setOnMouseClicked(e -> e.consume());
                HBox row = new HBox(4, description, toggle);
                row.setAlignment(Pos.CENTER_LEFT);
                contentBox.getChildren().add(row);
            } else {
                contentBox.getChildren().add(description);
            }

            AlgebraViewItem.SliderRowState sliderState = freshItem.getSliderRow();
            if (sliderState.isVisible()) {
                HBox row = new HBox(4);
                row.setAlignment(Pos.CENTER_LEFT);
                row.getStyleClass().add("gfv-alg-slider-row");
                slider = new Slider(sliderState.getMin(), sliderState.getMax(), sliderState.getValue());
                slider.valueChangingProperty().addListener((obs, wasChanging, changing) -> {
                    if (!changing) {
                        app.storeUndoInfo();
                        itemChanged(item);
                    }
                });
                slider.setOnMouseClicked(event -> event.consume());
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
                        if (!slider.isValueChanging()) {
                            app.storeUndoInfo();
                        }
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
                contentBox.getChildren().add(row);
            }
        }

        // 用行内编辑器临时替代描述.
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
}
