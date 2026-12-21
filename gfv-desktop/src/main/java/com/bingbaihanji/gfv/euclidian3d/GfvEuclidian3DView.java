package com.bingbaihanji.gfv.euclidian3d;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.kernel.View;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.main.settings.SettingListener;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.algebra.LatexRenderer;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;

/**
 * GFV 3D 绘图区视图: 工具条 + ZONEM OpenGL 视口 + 标签覆盖层.
 * <p>
 * 通过公共 {@link View} 接口注册到 Kernel, 接收 3D 对象更新并重建场景快照;
 * 支持 3D 点落点工具、相机复位/正交切换、坐标轴/网格/平面显示开关与 GPU 拾取选中.
 */
public class GfvEuclidian3DView extends BorderPane implements View, SettingListener<EuclidianSettings> {

    private final GfvApp app;
    private final Gfv3DViewport viewport = new Gfv3DViewport();

    private final FlowPane toolBar = new FlowPane();
    private final ToggleGroup toolToggleGroup = new ToggleGroup();
    private final Map<Gfv3DToolController.Tool, ToggleButton> toolButtons =
            new EnumMap<>(Gfv3DToolController.Tool.class);
    private final Map<Gfv3DToolController.Tool, String> toolTextKeys =
            new EnumMap<>(Gfv3DToolController.Tool.class);
    private final Map<Gfv3DToolController.Tool, String> toolTipKeys =
            new EnumMap<>(Gfv3DToolController.Tool.class);
    private final Gfv3DToolController toolController;
    private final Button resetButton = new Button();
    private final ToggleButton projectionButton = new ToggleButton();
    private final CheckBox axesCheck = new CheckBox();
    private final CheckBox gridCheck = new CheckBox();
    private final CheckBox planeCheck = new CheckBox();

    private final AtomicBoolean rebuildScheduled = new AtomicBoolean();
    private volatile Gfv3DSceneSnapshot lastSnapshot;
    private EuclidianSettings listenedSettings;
    private ContextMenu contextMenu;
    private volatile boolean updatingControls;
    private boolean detached;

    /**
     * 构造 3D 绘图区视图.
     *
     * @param app 应用对象
     */
    public GfvEuclidian3DView(GfvApp app) {
        this.app = app;
        this.toolController = new Gfv3DToolController(new Gfv3DToolController.Context() {
            @Override
            public String createPoint(double x, double y) {
                return createPointOnGround(x, y);
            }

            @Override
            public void executeCommand(String command) {
                execute3DCommand(command);
            }
        });
        getStyleClass().add("gfv-3d-view");
        setMinSize(160, 120);

        setupToolBar();
        setTop(toolBar);
        setCenter(viewport);

        viewport.setLatexImageProvider((text, size, r, g, b, bold, italic, serif) ->
                LatexRenderer.renderImage(app, text, size, GColor.newColorRGB((r << 16) | (g << 8)
                        | b), bold, italic));
        viewport.setOnPickResult(this::handlePickResult);
        viewport.setOnContextMenu((screenX, screenY) -> showDrawingPadPopup(screenX, screenY));
        app.getKernel().attach(this);
        // 监听 3D 视图设置变化, 同步 Options 对话框/工具栏/恢复默认设置触发的刷新
        EuclidianSettings evSettings = app.getSettings().getEuclidian(-1);
        if (evSettings != null) {
            listenedSettings = evSettings;
            listenedSettings.addListener(this);
        }
        app.getSelectionManager().addSelectionListener((geo, addToSelection) -> markDirty());
        viewport.widthProperty().addListener((obs, oldV, newV) -> {
            if (newV.doubleValue() > 20.0) {
                markDirty();
            }
        });
        viewport.heightProperty().addListener((obs, oldV, newV) -> {
            if (newV.doubleValue() > 20.0) {
                markDirty();
            }
        });

        setLabels();
        applyViewSettingsFromStore();
        syncControlsFromSettings();
        updateBackgroundColor();
        rebuildNow();
    }

    /**
     * 构建顶部工具条.
     */
    private void setupToolBar() {
        toolBar.setAlignment(Pos.CENTER_LEFT);
        toolBar.setHgap(4);
        toolBar.setVgap(3);
        toolBar.setPadding(new Insets(3, 6, 3, 6));
        toolBar.getStyleClass().add("gfv-3d-toolbar");

        toolToggleGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {
                // 保持至少一个工具被选中
                if (oldToggle instanceof ToggleButton oldButton) {
                    oldButton.setSelected(true);
                }
                return;
            }
            if (newToggle instanceof ToggleButton button) {
                Gfv3DToolController.Tool tool = toolForButton(button);
                if (tool != null) {
                    applyActiveTool(tool);
                }
            }
        });
        createToolButton(Gfv3DToolController.Tool.NONE, "view3d.tool.select",
                "view3d.tool.select.tip");
        createToolButton(Gfv3DToolController.Tool.POINT, "view3d.pointTool",
                "view3d.pointTool.tip");
        createToolButton(Gfv3DToolController.Tool.SEGMENT, "view3d.tool.segment",
                "view3d.tool.segment.tip");
        createToolButton(Gfv3DToolController.Tool.LINE, "view3d.tool.line",
                "view3d.tool.line.tip");
        createToolButton(Gfv3DToolController.Tool.PLANE, "view3d.tool.plane",
                "view3d.tool.plane.tip");
        createToolButton(Gfv3DToolController.Tool.SPHERE, "view3d.tool.sphere",
                "view3d.tool.sphere.tip");
        toolButtons.get(Gfv3DToolController.Tool.NONE).setSelected(true);

        resetButton.setOnAction(e -> viewport.resetCamera());
        projectionButton.setOnAction(e -> {
            boolean orthographic = projectionButton.isSelected();
            viewport.setOrthographic(orthographic);
            EuclidianSettings3D settings = settings3D();
            if (settings != null && !updatingControls) {
                settings.setProjection(orthographic ? 0 : 1);
                app.setUnsaved();
            }
            updateProjectionButtonText();
        });
        axesCheck.setOnAction(e -> applySettingsChange(
                () -> updateAxesVisibility(axesCheck.isSelected())));
        gridCheck.setOnAction(e -> applySettingsChange(
                () -> settings3D().setShowGridSetting(gridCheck.isSelected())));
        planeCheck.setOnAction(e -> applySettingsChange(
                () -> settings3D().setShowPlate(planeCheck.isSelected())));

        toolBar.getChildren().addAll(toolButtons.values());
        toolBar.getChildren().addAll(new Separator(), resetButton, projectionButton,
                new Separator(), axesCheck, gridCheck, planeCheck);
    }

    /**
     * 创建 3D 工具切换按钮.
     *
     * @param tool 工具类型
     * @param textKey 文案键
     * @param tipKey 提示文案键
     */
    private void createToolButton(Gfv3DToolController.Tool tool, String textKey, String tipKey) {
        ToggleButton button = new ToggleButton();
        button.setToggleGroup(toolToggleGroup);
        button.setFocusTraversable(false);
        toolButtons.put(tool, button);
        toolTextKeys.put(tool, textKey);
        toolTipKeys.put(tool, tipKey);
    }

    /**
     * 查找按钮对应的工具类型.
     *
     * @param button 工具按钮
     * @return 工具类型, 未匹配返回 null
     */
    private Gfv3DToolController.Tool toolForButton(ToggleButton button) {
        for (Map.Entry<Gfv3DToolController.Tool, ToggleButton> entry : toolButtons.entrySet()) {
            if (entry.getValue() == button) {
                return entry.getKey();
            }
        }
        return null;
    }

    /**
     * 应用当前激活的 3D 工具.
     *
     * @param tool 工具类型
     */
    private void applyActiveTool(Gfv3DToolController.Tool tool) {
        toolController.setTool(tool);
        viewport.setToolActive(toolController.isActive());
        setLabels();
    }

    /**
     * 执行设置修改并刷新界面与场景.
     *
     * @param change 设置修改动作
     */
    private void applySettingsChange(Runnable change) {
        if (updatingControls) {
            return;
        }
        change.run();
        updateProjectionButtonText();
        rebuildNow();
        app.setUnsaved();
    }

    /**
     * 设置所有坐标轴可见性.
     *
     * @param visible 是否可见
     */
    private void updateAxesVisibility(boolean visible) {
        EuclidianSettings3D settings = settings3D();
        settings.setShowAxis(0, visible);
        settings.setShowAxis(1, visible);
        settings.setShowAxis(2, visible);
    }

    /**
     * 获取 3D 设置对象.
     *
     * @return 3D 设置
     */
    private EuclidianSettings3D settings3D() {
        EuclidianSettings settings = app.getSettings().getEuclidian(-1);
        if (settings instanceof EuclidianSettings3D settings3D) {
            return settings3D;
        }
        return null;
    }

    /**
     * 按当前 3D 设置 (旋转角/比例/投影/背景) 应用视图姿态 (文件加载后调用).
     */
    public void applyViewSettingsFromStore() {
        EuclidianSettings3D settings = settings3D();
        double w = viewport.getWidth();
        double h = viewport.getHeight();
        viewport.applyGeoGebraViewSettings(settings,
                w > 20.0 ? w : 0.0, h > 20.0 ? h : 0.0);
        updateBackgroundColor();
        syncControlsFromSettings();
    }

    /**
     * 计算 3D 装饰 (坐标轴/网格) 场景半边长, 使视野与 GeoGebra 视图比例一致.
     *
     * @return 场景半边长 (世界单位)
     */
    private float computeSceneExtent() {
        EuclidianSettings3D settings = settings3D();
        double scale = settings == null ? 50.0 : Math.max(1.0, settings.getXscale());
        double w = viewport.getWidth();
        double h = viewport.getHeight();
        if (w <= 20.0 || h <= 20.0) {
            w = 640.0;
            h = 480.0;
        }
        double halfDiagonal = Math.max(w, h) / scale / 2.0;
        return (float) Math.max(4.0, Math.min(65.0, halfDiagonal * 1.15 + 0.5));
    }

    /**
     * 从 3D 设置同步工具条控件状态.
     */
    private void syncControlsFromSettings() {
        EuclidianSettings3D settings = settings3D();
        if (settings == null) {
            return;
        }
        updatingControls = true;
        try {
            boolean axes = settings.getShowAxis(0) || settings.getShowAxis(1)
                    || settings.getShowAxis(2);
            axesCheck.setSelected(axes);
            gridCheck.setSelected(settings.getShowGrid());
            planeCheck.setSelected(settings.getShowPlate());
            projectionButton.setSelected(viewport.isOrthographic());
        } finally {
            updatingControls = false;
        }
    }

    /**
     * 应用本地化文案.
     */
    public void setLabels() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::setLabels);
            return;
        }
        for (Map.Entry<Gfv3DToolController.Tool, ToggleButton> entry : toolButtons.entrySet()) {
            ToggleButton button = entry.getValue();
            String textKey = toolTextKeys.get(entry.getKey());
            String tipKey = toolTipKeys.get(entry.getKey());
            if (textKey != null) {
                button.setText(I18nUtil.getString(textKey));
            }
            if (tipKey != null) {
                button.setTooltip(new Tooltip(I18nUtil.getString(tipKey)));
            }
        }
        resetButton.setText(I18nUtil.getString("view3d.reset"));
        resetButton.setTooltip(new Tooltip(I18nUtil.getString("view3d.reset.tip")));
        axesCheck.setText(I18nUtil.getString("view3d.axes"));
        gridCheck.setText(I18nUtil.getString("view3d.grid"));
        planeCheck.setText(I18nUtil.getString("view3d.plane"));
        updateProjectionButtonText();
    }

    /**
     * 更新投影切换按钮文本.
     */
    private void updateProjectionButtonText() {
        String key = projectionButton.isSelected()
                ? "view3d.projection.orthographic" : "view3d.projection.perspective";
        projectionButton.setText(I18nUtil.getString(key));
        projectionButton.setTooltip(new Tooltip(I18nUtil.getString("view3d.projection.tip")));
    }

    /**
     * 显示 3D 绘图区右键菜单 (坐标轴/网格/xOy 平面/投影/复位).
     *
     * @param screenX 屏幕 x
     * @param screenY 屏幕 y
     */
    public void showDrawingPadPopup(double screenX, double screenY) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> showDrawingPadPopup(screenX, screenY));
            return;
        }
        if (contextMenu == null) {
            contextMenu = new ContextMenu();
            contextMenu.getStyleClass().add("gfv-3d-context-menu");
        }
        contextMenu.getItems().clear();
        EuclidianSettings3D settings = settings3D();
        boolean axesShown = settings == null || settings.getShowAxis(0) || settings.getShowAxis(1)
                || settings.getShowAxis(2);
        boolean gridShown = settings == null || settings.getShowGrid();
        boolean planeShown = settings == null || settings.getShowPlate();

        CheckMenuItem axesItem = new CheckMenuItem(I18nUtil.getString("view3d.axes"));
        axesItem.setSelected(axesShown);
        axesItem.setOnAction(e -> {
            applySettingsChange(() -> updateAxesVisibility(axesItem.isSelected()));
            syncControlsFromSettings();
        });
        CheckMenuItem gridItem = new CheckMenuItem(I18nUtil.getString("view3d.grid"));
        gridItem.setSelected(gridShown);
        gridItem.setOnAction(e -> {
            applySettingsChange(() -> settings3D().setShowGridSetting(gridItem.isSelected()));
            syncControlsFromSettings();
        });
        CheckMenuItem planeItem = new CheckMenuItem(I18nUtil.getString("view3d.plane"));
        planeItem.setSelected(planeShown);
        planeItem.setOnAction(e -> {
            applySettingsChange(() -> settings3D().setShowPlate(planeItem.isSelected()));
            syncControlsFromSettings();
        });
        CheckMenuItem projectionItem = new CheckMenuItem(
                I18nUtil.getString("view3d.projection.tip"));
        projectionItem.setSelected(viewport.isOrthographic());
        projectionItem.setOnAction(e -> {
            boolean orthographic = projectionItem.isSelected();
            viewport.setOrthographic(orthographic);
            if (settings != null && !updatingControls) {
                settings.setProjection(orthographic ? 0 : 1);
                app.setUnsaved();
            }
            syncControlsFromSettings();
            updateProjectionButtonText();
        });
        MenuItem resetItem = new MenuItem(I18nUtil.getString("view3d.reset"));
        resetItem.setOnAction(e -> viewport.resetCamera());
        contextMenu.getItems().addAll(axesItem, gridItem, planeItem, new SeparatorMenuItem(),
                projectionItem, resetItem);
        contextMenu.show(viewport, screenX, screenY);
    }

    /**
     * 更新视口背景色.
     */
    private void updateBackgroundColor() {
        EuclidianSettings3D settings = settings3D();
        GColor bg = settings == null ? null : settings.getBackground();
        if (bg != null) {
            viewport.setBackgroundColor(bg.getRed(), bg.getGreen(), bg.getBlue());
        }
    }

    // ------------------------------------------------------------------
    // 场景重建
    // ------------------------------------------------------------------

    /**
     * 标记场景需要重建 (合并多次通知).
     */
    private void markDirty() {
        if (detached) {
            return;
        }
        if (!rebuildScheduled.compareAndSet(false, true)) {
            return;
        }
        Platform.runLater(() -> {
            rebuildScheduled.set(false);
            if (!detached) {
                rebuildNow();
            }
        });
    }

    /**
     * 立即重建场景快照并提交给视口 (FX 线程调用).
     */
    public void rebuildNow() {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::rebuildNow);
            return;
        }
        if (detached) {
            return;
        }
        try {
            updateBackgroundColor();
            syncControlsFromSettings();
            Set<GeoElement> selected = new LinkedHashSet<>(
                    app.getSelectionManager().getSelectedGeos());
            Gfv3DSceneSnapshot snapshot = Gfv3DSceneBuilder.build(app, selected,
                    computeSceneExtent());
            lastSnapshot = snapshot;
            viewport.setSnapshot(snapshot);
        } catch (Throwable t) {
            Log.warn("GFV 3D 场景重建失败: " + t.getClass().getSimpleName() + ": "
                    + t.getMessage());
            Log.debug(t);
        }
    }

    /**
     * 处理 GPU 拾取结果 (FX 线程回调).
     *
     * @param pickId ZONEM pickId, 未命中为 -1
     */
    private void handlePickResult(int pickId) {
        double[] ground = viewport.consumePendingToolClick();
        if (toolController.isActive() && ground != null) {
            Gfv3DSceneSnapshot snapshot = lastSnapshot;
            GeoElement picked = snapshot == null ? null : snapshot.geoForPickId(pickId);
            String pointLabel = picked instanceof GeoPointND ? picked.getLabelSimple() : null;
            boolean hasGround = !Double.isNaN(ground[0]) && !Double.isNaN(ground[1]);
            if (pointLabel != null || hasGround) {
                toolController.handleClick(ground[0], ground[1], pointLabel);
                rebuildNow();
            }
            return;
        }
        Gfv3DSceneSnapshot snapshot = lastSnapshot;
        GeoElement picked = snapshot == null ? null : snapshot.geoForPickId(pickId);
        if (app.getSelectionManager().getSelectedGeos().size() == 1
                && picked != null
                && app.getSelectionManager().getSelectedGeos().contains(picked)) {
            return;
        }
        app.getSelectionManager().clearSelectedGeos(false);
        if (picked != null) {
            // 不用 addSelectedGeoForEV, 避免公共代码通过 getEuclidianView3D() 访问未移植视图
            app.getSelectionManager().addSelectedGeo((GeoElementND) picked, false, true);
        }
        rebuildNow();
    }

    /**
     * 在 xOy 平面创建 3D 点并返回新建对象标签.
     *
     * @param x GeoGebra x
     * @param y GeoGebra y
     * @return 新建点的标签, 失败返回 null
     */
    private String createPointOnGround(double x, double y) {
        String command = "(" + formatCoord(x) + "," + formatCoord(y) + ",0)";
        try {
            GeoElementND[] result = app.getKernel().getAlgebraProcessor()
                    .processAlgebraCommand(command, true);
            if (result != null && result.length > 0 && result[0] != null) {
                app.setUnsaved();
                return result[0].getLabelSimple();
            }
        } catch (RuntimeException e) {
            Log.debug(e);
        }
        return null;
    }

    /**
     * 执行 3D 构造命令.
     *
     * @param command 命令文本
     */
    private void execute3DCommand(String command) {
        try {
            app.getKernel().getAlgebraProcessor().processAlgebraCommand(command, true);
            app.setUnsaved();
        } catch (RuntimeException e) {
            Log.debug(e);
        }
    }

    /**
     * 格式化坐标数值.
     *
     * @param value 数值
     * @return 字符串
     */
    private static String formatCoord(double value) {
        String s = String.format(Locale.ROOT, "%.3f", value);
        if (s.contains(".")) {
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) {
                s = s.substring(0, s.length() - 1);
            }
        }
        return s;
    }

    // ------------------------------------------------------------------
    // 公共接口 (供 GUI/冒烟)
    // ------------------------------------------------------------------

    /**
     * @return 3D 视口
     */
    public Gfv3DViewport getViewport() {
        return viewport;
    }

    /**
     * @return 最近一次构建的场景快照, 未构建返回 null
     */
    public Gfv3DSceneSnapshot getCurrentSnapshot() {
        return lastSnapshot;
    }

    /**
     * @return 最近一次快照对象数
     */
    public int getSnapshotObjectCount() {
        Gfv3DSceneSnapshot snapshot = lastSnapshot;
        return snapshot == null ? 0 : snapshot.getObjects().size();
    }

    /**
     * @return 最近一次快照标签数
     */
    public int getLabelCount() {
        Gfv3DSceneSnapshot snapshot = lastSnapshot;
        return snapshot == null ? 0 : snapshot.getLabelCount();
    }

    /**
     * @return 最近一次快照可拾取对象数
     */
    public int getPickableCount() {
        Gfv3DSceneSnapshot snapshot = lastSnapshot;
        return snapshot == null ? 0 : snapshot.getPickableCount();
    }

    /**
     * 检查最近一次快照中是否存在包含指定子串的标签文本.
     *
     * @param substring 子串
     * @return 是否包含
     */
    public boolean containsLabelText(String substring) {
        Gfv3DSceneSnapshot snapshot = lastSnapshot;
        if (snapshot == null || substring == null) {
            return false;
        }
        for (Gfv3DSceneSnapshot.Label label : snapshot.getLabels()) {
            if (label.getText() != null && label.getText().contains(substring)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 按 pickId 查找对象标签.
     *
     * @param pickId GPU 拾取返回的 id
     * @return 对象标签, 未命中返回 null
     */
    public String getGeoLabelForPickId(int pickId) {
        Gfv3DSceneSnapshot snapshot = lastSnapshot;
        GeoElement geo = snapshot == null ? null : snapshot.geoForPickId(pickId);
        return geo == null ? null : geo.getLabelSimple();
    }

    /**
     * 释放资源: 从 Kernel 分离并销毁 GL 视口.
     */
    public void dispose() {
        detached = true;
        if (listenedSettings != null) {
            try {
                listenedSettings.removeListener(this);
            } catch (RuntimeException e) {
                Log.debug(e);
            }
            listenedSettings = null;
        }
        try {
            app.getKernel().detach(this);
        } catch (RuntimeException e) {
            Log.debug(e);
        }
        viewport.dispose();
    }

    /**
     * 3D 设置变化回调: 同步投影/背景/工具条状态并重建场景, 保持当前相机旋转姿态不被重置.
     *
     * @param settings 设置容器
     */
    @Override
    public void settingsChanged(EuclidianSettings settings) {
        if (!(settings instanceof EuclidianSettings3D settings3D)) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> settingsChanged(settings3D));
            return;
        }
        if (detached || updatingControls) {
            return;
        }
        try {
            boolean orthographic = settings3D.getProjection() != 1;
            if (viewport.isOrthographic() != orthographic) {
                viewport.setOrthographic(orthographic);
            }
            updateBackgroundColor();
            syncControlsFromSettings();
            updateProjectionButtonText();
            rebuildNow();
        } catch (RuntimeException e) {
            Log.debug(e);
        }
    }

    // ------------------------------------------------------------------
    // Kernel View 接口实现
    // ------------------------------------------------------------------

    // 添加对象时标记场景重建
    @Override
    public void add(GeoElement geo) {
        markDirty();
    }

    // 移除对象时标记场景重建
    @Override
    public void remove(GeoElement geo) {
        markDirty();
    }

    // 重命名对象时标记场景重建
    @Override
    public void rename(GeoElement geo) {
        markDirty();
    }

    // 对象值更新时标记场景重建
    @Override
    public void update(GeoElement geo) {
        markDirty();
    }

    // 样式更新时标记场景重建
    @Override
    public void updateVisualStyle(GeoElement geo, GProperty prop) {
        markDirty();
    }

    // 辅助属性更新时标记场景重建
    @Override
    public void updateAuxiliaryObject(GeoElement geo) {
        markDirty();
    }

    // 内核请求重绘时标记场景重建
    @Override
    public void repaintView() {
        markDirty();
    }

    // 3D 视口自行驱动渲染, 不参与内核建议重绘
    @Override
    public boolean suggestRepaint() {
        return false;
    }

    // 重置视图到默认相机并重建场景
    @Override
    public void reset() {
        viewport.resetCamera();
        markDirty();
    }

    // 清空视图时标记场景重建
    @Override
    public void clearView() {
        markDirty();
    }

    // 3D 视图工具为本地工具, 不跟随全局 2D 模式
    @Override
    public void setMode(int mode, ModeSetter m) {
        // 3D 视图工具为视图本地工具, 不跟随全局 2D 模式
    }

    // 返回 3D 视图编号
    @Override
    public int getViewID() {
        return App.VIEW_EUCLIDIAN3D;
    }

    // 返回视口是否持有焦点
    @Override
    public boolean hasFocus() {
        return viewport.isFocused();
    }
}
