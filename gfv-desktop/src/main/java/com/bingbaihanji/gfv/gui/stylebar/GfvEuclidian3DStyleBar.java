package com.bingbaihanji.gfv.gui.stylebar;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import com.bingbaihanji.geo.common.euclidian3D.EuclidianView3DInterface;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.gfv.gui.GfvTooltips;
import com.bingbaihanji.gfv.i18n.I18nUtil;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.MenuButton;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

/**
 * GFV 3D 绘图区风格栏 (对照 GeoGebra desktop 的 EuclidianStyleBar3D).
 * <p>
 * 提供 xOy 平面/裁剪盒显隐, 视角方向预设, 旋转动画开关, 正交/透视投影切换与
 * 坐标轴/网格开关; 控件仅发出动作请求, 实际状态由 3D 视图和设置对象回写同步.
 */
public final class GfvEuclidian3DStyleBar extends HBox {

    /** 视角预设匹配容差 (度). */
    public static final double MATCH_TOLERANCE_DEGREES = 0.05;

    /** 3D 视角方向预设. */
    public enum ViewDirection {
        /** 默认 GeoGebra 3D 视角. */
        DEFAULT("view3d.view.default", EuclidianView3DInterface.ANGLE_ROT_OZ,
                EuclidianView3DInterface.ANGLE_ROT_XOY),
        /** 俯视 xOy 平面. */
        XY("view3d.view.xy", -90.0, 90.0),
        /** 正视 xOz 平面. */
        XZ("view3d.view.xz", -90.0, 0.0),
        /** 侧视 yOz 平面. */
        YZ("view3d.view.yz", 0.0, 0.0),
        /** 等轴测视角. */
        ISOMETRIC("view3d.view.isometric", -45.0, 35.264389682754654);

        private final String textKey;
        private final double angleADeg;
        private final double angleBDeg;

        /**
         * 构造视角方向预设.
         *
         * @param textKey 文案键
         * @param angleADeg 绕 Oz 旋转角 (度)
         * @param angleBDeg 绕 xOy 倾斜角 (度)
         */
        ViewDirection(String textKey, double angleADeg, double angleBDeg) {
            this.textKey = textKey;
            this.angleADeg = angleADeg;
            this.angleBDeg = angleBDeg;
        }

        /**
         * @return 文案键
         */
        public String getTextKey() {
            return textKey;
        }

        /**
         * @return 绕 Oz 旋转角 (度)
         */
        public double getAngleADeg() {
            return angleADeg;
        }

        /**
         * @return 绕 xOy 倾斜角 (度)
         */
        public double getAngleBDeg() {
            return angleBDeg;
        }

        /**
         * 按旋转角查找匹配的视角预设.
         *
         * @param angleADeg 绕 Oz 旋转角 (度)
         * @param angleBDeg 绕 xOy 倾斜角 (度)
         * @return 匹配的预设, 无匹配返回 null
         */
        public static ViewDirection matching(double angleADeg, double angleBDeg) {
            for (ViewDirection direction : values()) {
                if (Math.abs(direction.angleADeg - angleADeg) <= MATCH_TOLERANCE_DEGREES
                        && Math.abs(direction.angleBDeg - angleBDeg) <= MATCH_TOLERANCE_DEGREES) {
                    return direction;
                }
            }
            return null;
        }
    }

    /**
     * 风格栏动作回调, 由 3D 视图实现.
     */
    public interface Actions {
        /**
         * 设置 xOy 平面显隐.
         *
         * @param visible 是否显示
         */
        void setPlaneVisible(boolean visible);

        /**
         * 设置裁剪盒显隐.
         *
         * @param visible 是否显示
         */
        void setClippingCubeVisible(boolean visible);

        /**
         * 应用视角方向预设.
         *
         * @param direction 视角预设
         */
        void applyViewDirection(ViewDirection direction);

        /**
         * 启停视角旋转动画.
         *
         * @param animating 是否运行
         */
        void setRotationAnimating(boolean animating);

        /**
         * 设置正交/透视投影.
         *
         * @param orthographic 是否正交
         */
        void setOrthographic(boolean orthographic);

        /**
         * 设置坐标轴显隐.
         *
         * @param visible 是否显示
         */
        void setAxesVisible(boolean visible);

        /**
         * 设置网格显隐.
         *
         * @param visible 是否显示
         */
        void setGridVisible(boolean visible);
    }

    private final Actions actions;
    private final ToggleButton planeButton = new ToggleButton();
    private final ToggleButton clippingButton = new ToggleButton();
    private final ToggleButton axesButton = new ToggleButton();
    private final ToggleButton gridButton = new ToggleButton();
    private final MenuButton viewDirectionButton = new MenuButton();
    private final ToggleGroup viewDirectionGroup = new ToggleGroup();
    private final Map<ViewDirection, RadioMenuItem> viewDirectionItems =
            new EnumMap<>(ViewDirection.class);
    private final ToggleButton rotateButton = new ToggleButton();
    private final ToggleButton projectionButton = new ToggleButton();
    private ViewDirection currentDirection;
    private boolean updating;

    /**
     * 构造 3D 风格栏.
     *
     * @param actions 动作回调
     */
    public GfvEuclidian3DStyleBar(Actions actions) {
        this.actions = Objects.requireNonNull(actions, "actions");
        getStyleClass().add("gfv-3d-stylebar");
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(4);
        setPadding(new Insets(2, 6, 2, 6));

        planeButton.setOnAction(e -> actions.setPlaneVisible(planeButton.isSelected()));
        clippingButton.setOnAction(
                e -> actions.setClippingCubeVisible(clippingButton.isSelected()));
        axesButton.setOnAction(e -> actions.setAxesVisible(axesButton.isSelected()));
        gridButton.setOnAction(e -> actions.setGridVisible(gridButton.isSelected()));
        rotateButton.setOnAction(e -> actions.setRotationAnimating(rotateButton.isSelected()));
        projectionButton.setOnAction(e -> actions.setOrthographic(projectionButton.isSelected()));

        planeButton.setFocusTraversable(false);
        clippingButton.setFocusTraversable(false);
        axesButton.setFocusTraversable(false);
        gridButton.setFocusTraversable(false);
        rotateButton.setFocusTraversable(false);
        projectionButton.setFocusTraversable(false);
        viewDirectionButton.setFocusTraversable(false);
        buildViewDirectionMenu();

        getChildren().addAll(planeButton, clippingButton, new Separator(), axesButton, gridButton,
                new Separator(), viewDirectionButton, rotateButton, new Separator(),
                projectionButton);
        setLabels();
    }

    /**
     * 构建视角方向下拉菜单.
     */
    private void buildViewDirectionMenu() {
        for (ViewDirection direction : ViewDirection.values()) {
            RadioMenuItem item = new RadioMenuItem();
            item.setToggleGroup(viewDirectionGroup);
            item.setOnAction(e -> {
                if (!updating && item.isSelected()) {
                    actions.applyViewDirection(direction);
                }
            });
            viewDirectionItems.put(direction, item);
            viewDirectionButton.getItems().add(item);
        }
    }

    /**
     * 应用本地化文案.
     */
    public void setLabels() {
        planeButton.setText(I18nUtil.getString("view3d.plane"));
        planeButton.setTooltip(GfvTooltips.create(I18nUtil.getString("view3d.plane.tip")));
        clippingButton.setText(I18nUtil.getString("view3d.clippingCube"));
        clippingButton.setTooltip(GfvTooltips.create(I18nUtil.getString("view3d.clippingCube.tip")));
        axesButton.setText(I18nUtil.getString("view3d.axes"));
        axesButton.setTooltip(GfvTooltips.create(I18nUtil.getString("view3d.axes.tip")));
        gridButton.setText(I18nUtil.getString("view3d.grid"));
        gridButton.setTooltip(GfvTooltips.create(I18nUtil.getString("view3d.grid.tip")));
        for (Map.Entry<ViewDirection, RadioMenuItem> entry : viewDirectionItems.entrySet()) {
            entry.getValue().setText(I18nUtil.getString(entry.getKey().getTextKey()));
        }
        viewDirectionButton.setTooltip(GfvTooltips.create(I18nUtil.getString("view3d.viewDirection.tip")));
        rotateButton.setText(I18nUtil.getString("view3d.rotate"));
        rotateButton.setTooltip(GfvTooltips.create(I18nUtil.getString("view3d.rotate.tip")));
        projectionButton.setTooltip(GfvTooltips.create(I18nUtil.getString("view3d.projection.tip")));
        updateProjectionButtonText();
        updateViewDirectionButtonText();
    }

    /**
     * 按设置与视口状态同步全部控件.
     *
     * @param settings 3D 设置, 可为 null
     * @param orthographic 当前是否正交投影
     * @param angleADeg 当前绕 Oz 旋转角 (度)
     * @param angleBDeg 当前绕 xOy 倾斜角 (度)
     * @param rotating 当前是否正在旋转动画
     */
    public void syncState(EuclidianSettings3D settings, boolean orthographic, double angleADeg,
            double angleBDeg, boolean rotating) {
        updating = true;
        try {
            boolean axes = settings != null && (settings.getShowAxis(0) || settings.getShowAxis(1)
                    || settings.getShowAxis(2));
            planeButton.setSelected(settings != null && settings.getShowPlate());
            clippingButton.setSelected(settings != null && settings.showClippingCube());
            axesButton.setSelected(axes);
            gridButton.setSelected(settings != null && settings.getShowGrid());
            rotateButton.setSelected(rotating);
            projectionButton.setSelected(orthographic);
            updateProjectionButtonText();
            applyDirectionSelection(angleADeg, angleBDeg);
        } finally {
            updating = false;
        }
    }

    /**
     * 仅同步当前视角角度对应的方向预设显示, 供旋转动画每帧轻量调用.
     *
     * @param angleADeg 绕 Oz 旋转角 (度)
     * @param angleBDeg 绕 xOy 倾斜角 (度)
     */
    public void updateViewAngles(double angleADeg, double angleBDeg) {
        ViewDirection direction = ViewDirection.matching(angleADeg, angleBDeg);
        if (direction == currentDirection) {
            return;
        }
        updating = true;
        try {
            applyDirectionSelection(angleADeg, angleBDeg);
        } finally {
            updating = false;
        }
    }

    /**
     * 更新方向预设单选与按钮文案.
     *
     * @param angleADeg 绕 Oz 旋转角 (度)
     * @param angleBDeg 绕 xOy 倾斜角 (度)
     */
    private void applyDirectionSelection(double angleADeg, double angleBDeg) {
        ViewDirection direction = ViewDirection.matching(angleADeg, angleBDeg);
        currentDirection = direction;
        for (Map.Entry<ViewDirection, RadioMenuItem> entry : viewDirectionItems.entrySet()) {
            entry.getValue().setSelected(entry.getKey() == direction);
        }
        updateViewDirectionButtonText();
    }

    /**
     * 更新方向按钮当前文案.
     */
    private void updateViewDirectionButtonText() {
        String key = currentDirection == null
                ? "view3d.viewDirection" : currentDirection.getTextKey();
        viewDirectionButton.setText(I18nUtil.getString(key));
    }

    /**
     * 更新投影按钮文案.
     */
    private void updateProjectionButtonText() {
        String key = projectionButton.isSelected()
                ? "view3d.projection.orthographic" : "view3d.projection.perspective";
        projectionButton.setText(I18nUtil.getString(key));
    }
}
