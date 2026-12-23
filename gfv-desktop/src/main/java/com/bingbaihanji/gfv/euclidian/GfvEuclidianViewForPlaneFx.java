package com.bingbaihanji.gfv.euclidian;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidian.EuclidianViewCompanion;
import com.bingbaihanji.geo.common.euclidian.MoveMode;
import com.bingbaihanji.geo.common.euclidianForPlane.EuclidianViewForPlaneInterface;
import com.bingbaihanji.geo.common.geogebra3D.euclidianForPlane.EuclidianViewForPlaneCompanion;
import com.bingbaihanji.geo.common.kernel.kernelND.ViewCreator;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.gfv.GfvApp;

/**
 * 基于平面局部坐标系的 JavaFX 2D 绘图区 (对照 EuclidianViewForPlaneD).
 * <p>
 * 使用 {@link EuclidianControllerForPlaneFx} 将鼠标交互映射到平面, 绑定
 * {@link EuclidianViewForPlaneCompanion} 完成矩阵变换与绘制; 视图编号由面板分配.
 */
public class GfvEuclidianViewForPlaneFx extends EuclidianViewFx
        implements EuclidianViewForPlaneInterface {

    private int panelID = App.VIEW_NONE;
    private boolean userAdjusted;

    /**
     * @param app 应用对象
     * @param plane 定义平面
     * @param settings 平面视图设置
     */
    public GfvEuclidianViewForPlaneFx(
            GfvApp app, ViewCreator plane, EuclidianSettings settings) {
        super(
                new EuclidianControllerForPlaneFx(app, app.getKernel()),
                new boolean[] {false, false},
                false,
                EuclidianView.EVNO_GENERAL,
                settings);
        EuclidianViewForPlaneCompanion companion = planeCompanion();
        if (companion != null) {
            companion.initView(plane);
        }
    }

    @Override
    protected EuclidianViewCompanion newEuclidianViewCompanion() {
        return new EuclidianViewForPlaneCompanion(this);
    }

    /**
     * @return 平面视图伴侣对象
     */
    public EuclidianViewForPlaneCompanion planeCompanion() {
        if (getCompanion() instanceof EuclidianViewForPlaneCompanion companion) {
            return companion;
        }
        return null;
    }

    /**
     * @param panelID 停靠面板分配的视图编号
     */
    public void setPanelID(int panelID) {
        this.panelID = panelID;
    }

    @Override
    public int getViewID() {
        return panelID;
    }

    @Override
    public boolean isShowing() {
        EuclidianViewForPlaneCompanion companion = planeCompanion();
        if (companion != null) {
            return companion.isPanelVisible();
        }
        return super.isShowing();
    }

    @Override
    protected void updateSizeKeepDrawables() {
        int width = getWidth();
        int height = getHeight();
        if (width > 0 && height > 0 && !userAdjusted) {
            // 3D 视图缺失时平面视图以自身中心为原点, 尺寸变化后保持居中
            double centerX = width / 2.0;
            double centerY = height / 2.0;
            if (Math.abs(getXZero() - centerX) > 0.5
                    || Math.abs(getYZero() - centerY) > 0.5) {
                setCoordSystem(centerX, centerY, getXscale(), getYscale());
            }
        }
        super.updateSizeKeepDrawables();
    }

    @Override
    public void setCoordSystemFromMouseMove(int dx, int dy, MoveMode mode) {
        userAdjusted = true;
        super.setCoordSystemFromMouseMove(dx, dy, mode);
    }

    @Override
    public void translateCoordSystemInPixels(int dx, int dy, int dz) {
        userAdjusted = true;
        super.translateCoordSystemInPixels(dx, dy, dz);
    }

    @Override
    public void zoom(double px, double py, double zoomFactor, int steps, boolean storeUndo) {
        userAdjusted = true;
        super.zoom(px, py, zoomFactor, steps, storeUndo);
    }
}
