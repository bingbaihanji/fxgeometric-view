package com.bingbaihanji.gfv.euclidian3d;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.euclidian3D.EuclidianView3DInterface;
import com.bingbaihanji.geo.common.kernel.View;
import com.bingbaihanji.geo.common.kernel.ModeSetter;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GProperty;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoPointND;
import com.bingbaihanji.geo.common.kernel.kernelND.ViewCreator;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.geo.common.main.settings.SettingListener;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvTooltips;
import com.bingbaihanji.gfv.gui.algebra.LatexRenderer;
import com.bingbaihanji.gfv.gui.stylebar.GfvEuclidian3DStyleBar;
import com.bingbaihanji.gfv.gui.stylebar.GfvEuclidian3DStyleBar.ViewDirection;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * GFV 3D 绘图区视图: 工具条 + ZONEM OpenGL 视口 + 标签覆盖层.
 * <p>
 * 通过公共 {@link View} 接口注册到 Kernel, 接收 3D 对象更新并重建场景快照;
 * 支持 3D 点落点工具、相机复位/正交切换、坐标轴/网格/平面显示开关与 GPU 拾取选中.
 */
public class GfvEuclidian3DView extends BorderPane implements View, SettingListener<EuclidianSettings> {

    // 旋转动画每帧旋转步长 (度) 与帧间隔 (毫秒)
    private static final double ROTATION_STEP_DEGREES = 0.5;
    private static final double ROTATION_FRAME_MILLIS = 16.0;

    private final GfvApp app;
    private final Gfv3DViewport viewport = new Gfv3DViewport();

    private final VBox topBar = new VBox();
    private final FlowPane toolBar = new FlowPane();
    private final GfvEuclidian3DStyleBar styleBar;
    private final ToggleGroup toolToggleGroup = new ToggleGroup();
    private final Map<Gfv3DToolController.Tool, ToggleButton> toolButtons =
            new EnumMap<>(Gfv3DToolController.Tool.class);
    private final Map<Gfv3DToolController.Tool, String> toolTextKeys =
            new EnumMap<>(Gfv3DToolController.Tool.class);
    private final Map<Gfv3DToolController.Tool, String> toolTipKeys =
            new EnumMap<>(Gfv3DToolController.Tool.class);
    private final Gfv3DToolController toolController;
    private final Button resetButton = new Button();

    private final AtomicBoolean rebuildScheduled = new AtomicBoolean();
    private volatile Gfv3DSceneSnapshot lastSnapshot;
    private EuclidianSettings listenedSettings;
    private ContextMenu contextMenu;
    private volatile boolean updatingControls;
    private boolean detached;
    // 旋转动画状态与已同步的设置角度, 用于区分外部角度修改与动画帧更新
    private Timeline rotationTimeline;
    private boolean rotationAnimating;
    private double lastSettingsAngleA = EuclidianView3DInterface.ANGLE_ROT_OZ;
    private double lastSettingsAngleB = EuclidianView3DInterface.ANGLE_ROT_XOY;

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
        this.styleBar = createStyleBar();

        setupToolBar();
        topBar.getStyleClass().add("gfv-3d-top-bar");
        topBar.getChildren().addAll(toolBar, styleBar);
        setTop(topBar);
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

        resetButton.setOnAction(e -> {
            stopRotationAnimation(true);
            viewport.resetCamera();
        });

        toolBar.getChildren().addAll(toolButtons.values());
        toolBar.getChildren().addAll(new Separator(), resetButton);
    }

    /**
     * 构建 3D 风格栏, 将控件动作转发到视图设置与视角操作.
     *
     * @return 风格栏
     */
    private GfvEuclidian3DStyleBar createStyleBar() {
        return new GfvEuclidian3DStyleBar(new GfvEuclidian3DStyleBar.Actions() {
            @Override
            public void setPlaneVisible(boolean visible) {
                applySettingsChange(() -> {
                    EuclidianSettings3D settings = settings3D();
                    if (settings != null) {
                        settings.setShowPlate(visible);
                    }
                });
            }

            @Override
            public void setClippingCubeVisible(boolean visible) {
                applySettingsChange(() -> GfvEuclidian3DView.this
                        .setClippingCubeVisible(visible));
            }

            @Override
            public void applyViewDirection(ViewDirection direction) {
                applyViewDirectionPreset(direction);
            }

            @Override
            public void setRotationAnimating(boolean animating) {
                if (animating) {
                    startRotationAnimation();
                } else {
                    stopRotationAnimation(true);
                }
            }

            @Override
            public void setOrthographic(boolean orthographic) {
                applyProjection(orthographic);
            }

            @Override
            public void setAxesVisible(boolean visible) {
                applySettingsChange(() -> updateAxesVisibility(visible));
            }

            @Override
            public void setGridVisible(boolean visible) {
                applySettingsChange(() -> {
                    EuclidianSettings3D settings = settings3D();
                    if (settings != null) {
                        settings.setShowGridSetting(visible);
                    }
                });
            }
        });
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
        syncControlsFromSettings();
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
        if (settings == null) {
            return;
        }
        settings.setShowAxis(0, visible);
        settings.setShowAxis(1, visible);
        settings.setShowAxis(2, visible);
    }

    /**
     * 设置裁剪盒显示与启用开关.
     *
     * @param visible 是否显示并启用裁剪盒
     */
    private void setClippingCubeVisible(boolean visible) {
        EuclidianSettings3D settings = settings3D();
        if (settings == null) {
            return;
        }
        settings.setShowClippingCube(visible);
        settings.setUseClippingCube(visible);
    }

    /**
     * 应用正交/透视投影并同步按钮与设置.
     *
     * @param orthographic 是否正交
     */
    private void applyProjection(boolean orthographic) {
        if (updatingControls) {
            return;
        }
        viewport.setOrthographic(orthographic);
        EuclidianSettings3D settings = settings3D();
        if (settings != null) {
            settings.setProjection(orthographic ? 0 : 1);
            app.setUnsaved();
        }
        syncControlsFromSettings();
    }

    /**
     * 应用视角方向预设: 停止旋转动画, 更新相机姿态并回写设置角度.
     *
     * @param direction 视角预设
     */
    private void applyViewDirectionPreset(ViewDirection direction) {
        if (direction == null) {
            return;
        }
        if (rotationAnimating) {
            stopRotationAnimation(false);
        }
        double angleA = direction.getAngleADeg();
        double angleB = direction.getAngleBDeg();
        viewport.setViewRotationAngles(angleA, angleB);
        lastSettingsAngleA = angleA;
        lastSettingsAngleB = angleB;
        EuclidianSettings3D settings = settings3D();
        if (settings != null) {
            settings.setRotXYinDegrees(angleA, angleB);
        }
        app.setUnsaved();
        syncControlsFromSettings();
    }

    /**
     * 启动视角连续旋转动画: 每帧仅更新相机姿态角, 不重建场景.
     */
    private void startRotationAnimation() {
        if (detached || rotationAnimating) {
            syncControlsFromSettings();
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(this::startRotationAnimation);
            return;
        }
        if (rotationTimeline == null) {
            rotationTimeline = new Timeline();
            rotationTimeline.setCycleCount(Animation.INDEFINITE);
            rotationTimeline.getKeyFrames().add(
                    new KeyFrame(Duration.millis(ROTATION_FRAME_MILLIS),
                            e -> onRotationTick()));
        }
        // 记录启动时的设置角度, 动画期间设置角度保持旧值直到停止时回写
        EuclidianSettings3D settings = settings3D();
        if (settings != null) {
            lastSettingsAngleA = settings.getAngleA();
            lastSettingsAngleB = settings.getAngleB();
        }
        rotationAnimating = true;
        rotationTimeline.playFromStart();
        syncControlsFromSettings();
    }

    /**
     * 旋转动画帧回调: 仅推进绕 Oz 角度并更新轻量相机姿态.
     */
    private void onRotationTick() {
        if (detached || !rotationAnimating) {
            stopRotationAnimation(false);
            return;
        }
        double angleB = viewport.getPoseAngleB();
        double angleA = Gfv3DViewport.normalizeAngleDegrees(
                viewport.getPoseAngleA() + ROTATION_STEP_DEGREES);
        viewport.setViewRotationAngles(angleA, angleB);
        styleBar.updateViewAngles(angleA, angleB);
    }

    /**
     * 停止视角旋转动画.
     *
     * @param writeBackToSettings 是否把当前姿态角回写 3D 设置并标记未保存
     */
    private void stopRotationAnimation(boolean writeBackToSettings) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> stopRotationAnimation(writeBackToSettings));
            return;
        }
        if (rotationTimeline != null) {
            rotationTimeline.stop();
        }
        boolean wasAnimating = rotationAnimating;
        rotationAnimating = false;
        if (writeBackToSettings && wasAnimating) {
            EuclidianSettings3D settings = settings3D();
            if (settings != null) {
                double angleA = viewport.getPoseAngleA();
                double angleB = viewport.getPoseAngleB();
                lastSettingsAngleA = angleA;
                lastSettingsAngleB = angleB;
                settings.setRotXYinDegrees(angleA, angleB);
            }
            app.setUnsaved();
        }
        if (wasAnimating) {
            syncControlsFromSettings();
        }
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
        stopRotationAnimation(false);
        EuclidianSettings3D settings = settings3D();
        double w = viewport.getWidth();
        double h = viewport.getHeight();
        viewport.applyGeoGebraViewSettings(settings,
                w > 20.0 ? w : 0.0, h > 20.0 ? h : 0.0);
        if (settings != null) {
            lastSettingsAngleA = settings.getAngleA();
            lastSettingsAngleB = settings.getAngleB();
        } else {
            lastSettingsAngleA = EuclidianView3DInterface.ANGLE_ROT_OZ;
            lastSettingsAngleB = EuclidianView3DInterface.ANGLE_ROT_XOY;
        }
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
        if (styleBar == null) {
            return;
        }
        EuclidianSettings3D settings = settings3D();
        updatingControls = true;
        try {
            styleBar.syncState(settings, viewport.isOrthographic(), viewport.getPoseAngleA(),
                    viewport.getPoseAngleB(), rotationAnimating);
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
                button.setTooltip(GfvTooltips.create(I18nUtil.getString(tipKey)));
            }
        }
        resetButton.setText(I18nUtil.getString("view3d.reset"));
        resetButton.setTooltip(GfvTooltips.create(I18nUtil.getString("view3d.reset.tip")));
        styleBar.setLabels();
    }

    /**
     * 显示 3D 绘图区右键菜单 (坐标轴/网格/xOy 平面/裁剪盒/视角方向/投影/复位).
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
        boolean clippingShown = settings != null && settings.showClippingCube();

        CheckMenuItem axesItem = new CheckMenuItem(I18nUtil.getString("view3d.axes"));
        axesItem.setSelected(axesShown);
        axesItem.setOnAction(e -> {
            applySettingsChange(() -> updateAxesVisibility(axesItem.isSelected()));
            syncControlsFromSettings();
        });
        CheckMenuItem gridItem = new CheckMenuItem(I18nUtil.getString("view3d.grid"));
        gridItem.setSelected(gridShown);
        gridItem.setOnAction(e -> {
            boolean visible = gridItem.isSelected();
            applySettingsChange(() -> {
                EuclidianSettings3D current = settings3D();
                if (current != null) {
                    current.setShowGridSetting(visible);
                }
            });
            syncControlsFromSettings();
        });
        CheckMenuItem planeItem = new CheckMenuItem(I18nUtil.getString("view3d.plane"));
        planeItem.setSelected(planeShown);
        planeItem.setOnAction(e -> {
            boolean visible = planeItem.isSelected();
            applySettingsChange(() -> {
                EuclidianSettings3D current = settings3D();
                if (current != null) {
                    current.setShowPlate(visible);
                }
            });
            syncControlsFromSettings();
        });
        CheckMenuItem clippingItem = new CheckMenuItem(
                I18nUtil.getString("view3d.clippingCube"));
        clippingItem.setSelected(clippingShown);
        clippingItem.setOnAction(e -> {
            boolean visible = clippingItem.isSelected();
            applySettingsChange(() -> setClippingCubeVisible(visible));
            syncControlsFromSettings();
        });
        Menu viewDirectionMenu = new Menu(I18nUtil.getString("view3d.viewDirection"));
        ToggleGroup directionGroup = new ToggleGroup();
        ViewDirection currentDirection = ViewDirection.matching(viewport.getPoseAngleA(),
                viewport.getPoseAngleB());
        for (ViewDirection direction : ViewDirection.values()) {
            RadioMenuItem directionItem = new RadioMenuItem(
                    I18nUtil.getString(direction.getTextKey()));
            directionItem.setToggleGroup(directionGroup);
            directionItem.setSelected(direction == currentDirection);
            directionItem.setOnAction(e -> applyViewDirectionPreset(direction));
            viewDirectionMenu.getItems().add(directionItem);
        }
        CheckMenuItem projectionItem = new CheckMenuItem(
                I18nUtil.getString("view3d.projection.tip"));
        projectionItem.setSelected(viewport.isOrthographic());
        projectionItem.setOnAction(e -> {
            applyProjection(projectionItem.isSelected());
            syncControlsFromSettings();
        });
        MenuItem resetItem = new MenuItem(I18nUtil.getString("view3d.reset"));
        resetItem.setOnAction(e -> {
            stopRotationAnimation(true);
            viewport.resetCamera();
        });
        contextMenu.getItems().addAll(axesItem, gridItem, planeItem, clippingItem,
                new SeparatorMenuItem(), viewDirectionMenu, projectionItem);
        List<GeoElement> selectedGeos = new ArrayList<>(app.getSelectionManager().getSelectedGeos());
        for (GeoElement geo : selectedGeos) {
            if (geo instanceof ViewCreator creator) {
                MenuItem view2DItem = new MenuItem(
                        app.getLocalization().getPlain("ShowAAs2DView", geo.getLabelSimple()));
                view2DItem.setOnAction(e -> creator.setView2DVisible(true));
                contextMenu.getItems().add(view2DItem);
            }
        }
        contextMenu.getItems().addAll(new SeparatorMenuItem(), resetItem);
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
        stopRotationAnimation(false);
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
     * 3D 设置变化回调: 同步投影/背景/风格栏状态并重建场景.
     * <p>
     * 外部修改旋转角时停止旋转动画并应用新视角; 动画运行期间对其它设置的修改
     * 不重置当前相机姿态, 保持持续旋转.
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
            double newAngleA = settings3D.getAngleA();
            double newAngleB = settings3D.getAngleB();
            boolean anglesChanged = !approxEqual(newAngleA, lastSettingsAngleA)
                    || !approxEqual(newAngleB, lastSettingsAngleB);
            lastSettingsAngleA = newAngleA;
            lastSettingsAngleB = newAngleB;
            if (anglesChanged) {
                if (rotationAnimating) {
                    stopRotationAnimation(false);
                }
                viewport.setViewRotationAngles(newAngleA, newAngleB);
            }
            boolean orthographic = settings3D.getProjection() != 1;
            if (viewport.isOrthographic() != orthographic) {
                viewport.setOrthographic(orthographic);
            }
            updateBackgroundColor();
            syncControlsFromSettings();
            rebuildNow();
        } catch (RuntimeException e) {
            Log.debug(e);
        }
    }

    /**
     * 比较两个角度值是否一致.
     *
     * @param first 第一个值
     * @param second 第二个值
     * @return 是否在误差范围内相等
     */
    private static boolean approxEqual(double first, double second) {
        return Math.abs(first - second) <= 1.0e-9;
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
