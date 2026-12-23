package com.bingbaihanji.gfv.gui;

import com.bingbaihanji.geo.common.geogebra3D.euclidianForPlane.EuclidianViewForPlaneCompanion;
import com.bingbaihanji.geo.common.gui.layout.DockPanel;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.GfvEuclidianViewForPlaneFx;

import javafx.application.Platform;
import javafx.scene.Node;

/**
 * 平面视图停靠面板: 在扩展视图区承载平面 2D 绘图区.
 * <p>
 * 关闭页签只隐藏面板并保留视图实例, 由创建对象移除或用户再次显示时复用.
 */
public class GfvPlaneViewDockPanel implements DockPanel {

    private final GfvApp app;
    private final GfvEuclidianViewForPlaneFx view;
    private final int viewId;
    private volatile boolean visible;
    private volatile boolean closed;

    /**
     * @param app 应用对象
     * @param view 平面视图
     * @param viewId 视图编号
     */
    public GfvPlaneViewDockPanel(GfvApp app, GfvEuclidianViewForPlaneFx view, int viewId) {
        this.app = app;
        this.view = view;
        this.viewId = viewId;
    }

    /**
     * @return 平面视图
     */
    public GfvEuclidianViewForPlaneFx getView() {
        return view;
    }

    /**
     * @return 放入扩展视图页签的内容节点
     */
    public Node getContentNode() {
        return view.getContainer();
    }

    /**
     * @return 页签标题, 形如 "平面 p 视图"
     */
    public String getTitle() {
        String planeName = "";
        if (view != null
                && view.getCompanion() instanceof EuclidianViewForPlaneCompanion companion) {
            planeName = companion.getTranslatedFromPlaneString();
        }
        if (planeName == null || planeName.isEmpty()) {
            return app.getLocalization().getMenu("GraphicsView3D");
        }
        return app.getLocalization().getPlain("GraphicsViewForPlaneA", planeName);
    }

    @Override
    public String getToolbarString() {
        return "";
    }

    @Override
    public String getDefaultToolbarString() {
        return "";
    }

    @Override
    public int getViewId() {
        return viewId;
    }

    @Override
    public void closePanel() {
        if (closed) {
            return;
        }
        closed = true;
        visible = false;
        if (app != null && app.getGfvGuiManager() != null) {
            app.getGfvGuiManager().hidePlaneView(viewId);
        }
    }

    @Override
    public void setVisible(boolean visible) {
        if (closed && visible) {
            return;
        }
        this.visible = visible;
    }

    @Override
    public boolean isVisible() {
        return visible && !closed;
    }

    @Override
    public void deferredOnResize() {
        if (view == null || closed) {
            return;
        }
        if (Platform.isFxApplicationThread()) {
            view.updateSize();
        } else {
            Platform.runLater(view::updateSize);
        }
    }

    @Override
    public void updateNavigationBar() {
        // 平面视图无作图步骤导航条
    }
}
