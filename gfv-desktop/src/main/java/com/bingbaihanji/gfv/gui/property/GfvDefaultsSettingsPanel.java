package com.bingbaihanji.gfv.gui.property;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.bingbaihanji.geo.common.kernel.ConstructionDefaults;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.Localization;
import com.bingbaihanji.geo.common.properties.ObjectSettingsSession;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.geo.common.properties.PropertyViewFactory;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * 预设设置面板, 对照 GeoGebra desktop 的 OptionsDefaultsD.
 * <p>
 * 左侧按对象类型列出可设置默认样式的类别, 右侧复用对象属性面板编辑对应默认对象,
 * 底部"应用于所选对象"按钮把当前默认样式套用到已选对象.
 */
public final class GfvDefaultsSettingsPanel {

    private final GfvApp app;
    private final GfvGuiManager gui;
    private final Localization loc;
    private final Node root;

    private final TreeView<String> tree;
    private final StackPane propertyHost;
    private final Button applyButton;
    private final TreeItem<String> rootItem = new TreeItem<>("");
    private final TreeItem<String> pointsItem;
    private final TreeItem<String> pointsFreeItem;
    private final Map<TreeItem<String>, Integer> defaultTypes = new IdentityHashMap<>();
    private final ChangeListener<TreeItem<String>> treeListener;

    private PropertyView.TabbedPageSelector currentSelector;

    // 面板释放后忽略残留事件.
    private boolean disposed;

    /**
     * 构造预设设置面板.
     *
     * @param app 应用
     * @param gui GUI 管理器
     */
    public GfvDefaultsSettingsPanel(GfvApp app, GfvGuiManager gui) {
        this.app = app;
        this.gui = gui;
        this.loc = app.getLocalization();

        this.tree = new TreeView<>();
        this.pointsItem = new TreeItem<>(loc.getMenu("Point"));
        this.pointsFreeItem = leaf(ConstructionDefaults.DEFAULT_POINT_FREE, "PointFree");
        buildTree();
        tree.setRoot(rootItem);
        tree.setShowRoot(false);
        tree.setPrefWidth(190);
        tree.setMinWidth(120);
        tree.getStyleClass().add("gfv-defaults-tree");

        this.propertyHost = new StackPane();
        propertyHost.getStyleClass().add("gfv-defaults-props");
        propertyHost.setMinWidth(240);
        propertyHost.setAlignment(Pos.TOP_LEFT);

        VBox treeBox = new VBox(tree);
        treeBox.setPadding(new Insets(6));
        VBox.setVgrow(tree, Priority.ALWAYS);
        treeBox.setMinWidth(120);
        SplitPane split = new SplitPane(treeBox, propertyHost);
        split.setOrientation(Orientation.HORIZONTAL);
        split.setDividerPositions(0.34);
        SplitPane.setResizableWithParent(treeBox, Boolean.FALSE);

        this.applyButton = new Button(loc.getMenu("ApplyToSelectedObjects"));
        applyButton.getStyleClass().add("gfv-prop-button-outlined");
        applyButton.setOnAction(event -> applyDefaults());
        HBox bottom = new HBox(applyButton);
        bottom.setAlignment(Pos.CENTER_LEFT);
        bottom.setPadding(new Insets(6, 10, 8, 10));

        BorderPane pane = new BorderPane();
        pane.getStyleClass().addAll("gfv-prop-page", "gfv-defaults-page");
        pane.setCenter(split);
        pane.setBottom(bottom);
        this.root = pane;

        this.treeListener = (obs, oldItem, newItem) -> {
            if (!disposed) {
                onTreeSelection(newItem);
            }
        };
        tree.getSelectionModel().selectedItemProperty().addListener(treeListener);
        tree.getSelectionModel().select(pointsFreeItem);
    }

    /**
     * 获取面板根节点.
     *
     * @return 面板节点
     */
    public Node getNode() {
        return root;
    }

    /**
     * 释放面板事件监听与当前属性选择器.
     */
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        tree.getSelectionModel().selectedItemProperty().removeListener(treeListener);
        disposeSelector();
        applyButton.setOnAction(null);
    }

    /**
     * 重新加载当前树节点对应的默认对象属性.
     */
    public void refreshFromModel() {
        if (disposed) {
            return;
        }
        TreeItem<String> selected = tree.getSelectionModel().getSelectedItem();
        onTreeSelection(selected == null ? pointsFreeItem : selected);
    }

    // ------------------------------------------------------------------
    // 对象类型树
    // ------------------------------------------------------------------

    private void buildTree() {
        rootItem.setExpanded(true);
        pointsItem.setExpanded(true);
        pointsItem.getChildren().addAll(
                pointsFreeItem,
                leaf(ConstructionDefaults.DEFAULT_POINT_DEPENDENT, "PointDep"),
                leaf(ConstructionDefaults.DEFAULT_POINT_ON_PATH, "PointOnPath"),
                leaf(ConstructionDefaults.DEFAULT_POINT_IN_REGION, "PointInside"),
                leaf(ConstructionDefaults.DEFAULT_POINT_COMPLEX, "ComplexNumber"));
        rootItem.getChildren().addAll(
                pointsItem,
                leaf(ConstructionDefaults.DEFAULT_LINE, "Line"),
                leaf(ConstructionDefaults.DEFAULT_SEGMENT, "Segment"),
                leaf(ConstructionDefaults.DEFAULT_RAY, "Ray"),
                leaf(ConstructionDefaults.DEFAULT_POLYLINE, "PolyLine"),
                leaf(ConstructionDefaults.DEFAULT_VECTOR, "Vector"),
                leaf(ConstructionDefaults.DEFAULT_CONIC, "Conic"),
                leaf(ConstructionDefaults.DEFAULT_CONIC_SECTOR, "Sector"),
                leaf(ConstructionDefaults.DEFAULT_FUNCTION, "Function"),
                leaf(ConstructionDefaults.DEFAULT_FUNCTION_NVAR, "MultivariableFunction"),
                leaf(ConstructionDefaults.DEFAULT_POLYHEDRON, "Solids"),
                leaf(ConstructionDefaults.DEFAULT_POLYGON, "Polygon"),
                leaf(ConstructionDefaults.DEFAULT_LOCUS, "Locus"),
                leaf(ConstructionDefaults.DEFAULT_TEXT, "Text"),
                leaf(ConstructionDefaults.DEFAULT_IMAGE, "Image"),
                leaf(ConstructionDefaults.DEFAULT_NUMBER, "Slider"),
                leaf(ConstructionDefaults.DEFAULT_ANGLE, "Angle"),
                leaf(ConstructionDefaults.DEFAULT_BOOLEAN, "Boolean"),
                leaf(ConstructionDefaults.DEFAULT_LIST, "List"),
                leaf(ConstructionDefaults.DEFAULT_INEQUALITY, "Inequality"));
    }

    private TreeItem<String> leaf(int defaultType, String labelKey) {
        TreeItem<String> item = new TreeItem<>(loc.getMenu(labelKey));
        defaultTypes.put(item, defaultType);
        return item;
    }

    private void onTreeSelection(TreeItem<String> item) {
        if (disposed) {
            return;
        }
        if (item == null || item == rootItem) {
            setDefaultGeos(List.of());
            return;
        }
        List<GeoElement> geos = new ArrayList<>();
        if (item == pointsItem) {
            for (TreeItem<String> child : pointsItem.getChildren()) {
                addDefaultGeo(geos, defaultTypes.get(child));
            }
        } else {
            addDefaultGeo(geos, defaultTypes.get(item));
        }
        setDefaultGeos(geos);
    }

    private void addDefaultGeo(List<GeoElement> geos, Integer type) {
        if (type == null) {
            return;
        }
        ConstructionDefaults defaults = constructionDefaults();
        if (defaults == null) {
            return;
        }
        GeoElement geo = defaults.getDefaultGeo(type);
        if (geo != null) {
            geos.add(geo);
        }
    }

    // ------------------------------------------------------------------
    // 默认对象属性面板
    // ------------------------------------------------------------------

    private void setDefaultGeos(List<GeoElement> geos) {
        disposeSelector();
        if (geos == null || geos.isEmpty()) {
            propertyHost.getChildren().clear();
            return;
        }
        PropertyView.TabbedPageSelector selector = PropertyViewFactory.propertyViewOfObjectSettings(
                app, geos, new ObjectSettingsSession.Context());
        if (selector == null) {
            propertyHost.getChildren().clear();
            return;
        }
        currentSelector = selector;
        GfvPropertyPanel renderer = new GfvPropertyPanel(app, hostStage());
        Node content = renderer.renderSettings(selector);
        if (content == null) {
            disposeSelector();
            propertyHost.getChildren().clear();
            return;
        }
        propertyHost.getChildren().setAll(content);
    }

    private void disposeSelector() {
        if (currentSelector != null) {
            currentSelector.detach();
            currentSelector = null;
        }
    }

    /**
     * 将当前默认样式应用到已选对象.
     */
    public void applyDefaults() {
        if (disposed || app == null) {
            return;
        }
        ConstructionDefaults defaults = constructionDefaults();
        if (defaults == null || app.getSelectionManager() == null) {
            return;
        }
        List<GeoElement> selected = app.getSelectionManager().getSelectedGeos();
        if (selected == null || selected.isEmpty()) {
            return;
        }
        boolean changed = false;
        for (GeoElement geo : new ArrayList<>(selected)) {
            if (geo == null) {
                continue;
            }
            defaults.setDefaultVisualStyles(geo, true);
            geo.updateRepaint();
            changed = true;
        }
        if (!changed) {
            return;
        }
        app.setUnsaved();
        if (app.getKernel() != null) {
            app.getKernel().notifyRepaint();
        }
        if (gui != null) {
            gui.updateStyleBar();
            if (gui.getAlgebraView() != null) {
                gui.getAlgebraView().refreshRows();
            }
        }
    }

    private ConstructionDefaults constructionDefaults() {
        if (app == null || app.getKernel() == null || app.getKernel().getConstruction() == null) {
            return null;
        }
        return app.getKernel().getConstruction().getConstructionDefaults();
    }

    private Stage hostStage() {
        return gui == null ? null : gui.getStage();
    }

    // ------------------------------------------------------------------
    // 供同包测试检查控件状态
    // ------------------------------------------------------------------

    TreeView<String> getTree() {
        return tree;
    }

    Button getApplyButton() {
        return applyButton;
    }

    PropertyView.TabbedPageSelector getCurrentSelector() {
        return currentSelector;
    }
}
