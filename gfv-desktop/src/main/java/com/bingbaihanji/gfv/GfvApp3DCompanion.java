package com.bingbaihanji.gfv;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.bingbaihanji.geo.common.geogebra3D.euclidianForPlane.EuclidianViewForPlaneCompanion;
import com.bingbaihanji.geo.common.geogebra3D.main.App3DCompanion;
import com.bingbaihanji.geo.common.gui.layout.DockPanel;
import com.bingbaihanji.geo.common.io.XMLStringBuilder;
import com.bingbaihanji.geo.common.kernel.kernelND.ViewCreator;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings;
import com.bingbaihanji.geo.common.main.settings.EuclidianSettings3D;
import com.bingbaihanji.gfv.euclidian.GfvEuclidianViewForPlaneFx;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvPlaneViewDockPanel;

import javafx.application.Platform;

/**
 * GFV 的 3D 应用伴侣对象 (对照 GeoGebra desktop 的 App3DCompanionD 简化).
 * <p>
 * 负责创建 Kernel3D / GeoFactory3D, 管理视图对应平面 (EuclidianViewForPlane)
 * 的创建, 显示, 移除与 XML 输出, 并在 XML 中追加 {@code <euclidianView3D>} 设置.
 */
public class GfvApp3DCompanion extends App3DCompanion {

    private final GfvApp gfvApp;
    private final Map<Integer, EuclidianViewForPlaneCompanion> companions = new ConcurrentHashMap<>();
    private final Map<Integer, GfvPlaneViewDockPanel> panels = new ConcurrentHashMap<>();
    private volatile GfvPlaneViewDockPanel lastPanel;

    /**
     * 构造 3D 应用伴侣.
     *
     * @param app 应用对象
     */
    public GfvApp3DCompanion(App app) {
        super(app);
        this.gfvApp = app instanceof GfvApp ? (GfvApp) app : null;
    }

    @Override
    public EuclidianViewForPlaneCompanion createEuclidianViewForPlane(
            ViewCreator plane, boolean panelSettings) {
        // JavaFX 节点只能在 FX 线程创建, 从后台线程调用时同步切到 FX 线程
        EuclidianViewForPlaneCompanion companion;
        if (Platform.isFxApplicationThread()) {
            companion = createPlaneViewOnFx(plane, panelSettings);
        } else {
            companion = callOnFx(() -> createPlaneViewOnFx(plane, panelSettings));
        }
        if (companion != null && panelSettings) {
            int viewId = companion.getId();
            GfvGuiManager gui = gfvApp == null ? null : gfvApp.getGfvGuiManager();
            if (gui != null) {
                if (Platform.isFxApplicationThread()) {
                    gui.showPlaneView(viewId);
                } else {
                    callOnFx(() -> {
                        gui.showPlaneView(viewId);
                        return null;
                    });
                }
            }
        }
        return companion;
    }

    private EuclidianViewForPlaneCompanion createPlaneViewOnFx(
            ViewCreator plane, boolean panelSettings) {
        return super.createEuclidianViewForPlane(plane, panelSettings);
    }

    @Override
    protected EuclidianViewForPlaneCompanion createEuclidianViewForPlane(
            ViewCreator plane, EuclidianSettings evSettings, boolean panelSettings) {
        if (gfvApp == null) {
            throw new IllegalStateException("GfvApp3DCompanion 仅支持 GfvApp");
        }
        int viewId = incViewID();
        GfvEuclidianViewForPlaneFx view = new GfvEuclidianViewForPlaneFx(gfvApp, plane, evSettings);
        view.setPanelID(viewId);
        EuclidianViewForPlaneCompanion companion = view.planeCompanion();
        if (companion == null) {
            throw new IllegalStateException("平面视图伴侣对象初始化失败");
        }
        GfvPlaneViewDockPanel panel = new GfvPlaneViewDockPanel(gfvApp, view, viewId);
        companion.setDockPanel(panel);
        companions.put(viewId, companion);
        panels.put(viewId, panel);
        lastPanel = panel;
        return companion;
    }

    @Override
    public void removeEuclidianViewForPlaneFromList(EuclidianViewForPlaneCompanion vfpc) {
        if (vfpc == null) {
            return;
        }
        if (euclidianViewForPlaneCompanionList != null) {
            super.removeEuclidianViewForPlaneFromList(vfpc);
        }
        unregisterPlaneView(vfpc);
    }

    @Override
    public void removeAllEuclidianViewForPlane() {
        List<EuclidianViewForPlaneCompanion> existing = new ArrayList<>();
        if (euclidianViewForPlaneCompanionList != null) {
            existing.addAll(euclidianViewForPlaneCompanionList);
        }
        super.removeAllEuclidianViewForPlane();
        for (EuclidianViewForPlaneCompanion companion : existing) {
            unregisterPlaneView(companion);
        }
    }

    private void unregisterPlaneView(EuclidianViewForPlaneCompanion companion) {
        if (companion == null) {
            return;
        }
        int viewId = companion.getId();
        companions.remove(viewId);
        GfvPlaneViewDockPanel panel = panels.remove(viewId);
        if (panel != null) {
            panel.setVisible(false);
            if (lastPanel == panel) {
                lastPanel = null;
            }
        }
        if (lastPanel == null && !panels.isEmpty()) {
            lastPanel = panels.values().iterator().next();
        }
        GfvApp appRef = gfvApp;
        if (appRef != null && viewId > 0) {
            appRef.invokeLater(() -> {
                GfvGuiManager gui = appRef.getGfvGuiManager();
                if (gui != null) {
                    gui.onPlaneViewPanelClosed(viewId);
                }
            });
        }
    }

    @Override
    public DockPanel getPanelForPlane() {
        GfvPlaneViewDockPanel panel = lastPanel;
        if (panel != null) {
            return panel;
        }
        return panels.isEmpty() ? null : panels.values().iterator().next();
    }

    /**
     * @param viewId 视图编号
     * @return 平面视图伴侣对象, 不存在时返回 null
     */
    public EuclidianViewForPlaneCompanion getPlaneView(int viewId) {
        return companions.get(viewId);
    }

    /**
     * @param viewId 视图编号
     * @return 平面视图停靠面板, 不存在时返回 null
     */
    public GfvPlaneViewDockPanel getPanel(int viewId) {
        return panels.get(viewId);
    }

    /**
     * @param viewId 视图编号
     * @return 是否已注册对应平面视图
     */
    public boolean isPlaneViewId(int viewId) {
        return companions.containsKey(viewId);
    }

    /**
     * @return 当前所有平面视图编号副本
     */
    public List<Integer> getPlaneViewIds() {
        return new ArrayList<>(companions.keySet());
    }

    private static <T> T callOnFx(Callable<T> task) {
        if (Platform.isFxApplicationThread()) {
            return callUnchecked(task);
        }
        FutureTask<T> future = new FutureTask<>(task);
        try {
            Platform.runLater(future);
        } catch (IllegalStateException e) {
            throw new IllegalStateException("JavaFX 工具包未启动, 无法创建平面视图", e);
        }
        try {
            return future.get(15, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("创建平面视图被中断", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("创建平面视图失败", e);
        }
    }

    private static <T> T callUnchecked(Callable<T> task) {
        try {
            return task.call();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("创建平面视图失败", e);
        }
    }

    // 写出 2D 视图 XML 并追加 3D 视图设置
    @Override
    public void getEuclidianViewXML(XMLStringBuilder sb, boolean asPreference) {
        // 先写出 2D 视图与平面视图设置
        super.getEuclidianViewXML(sb, asPreference);
        // GFV 3D 视图未继承公共 EuclidianView3D, 直接由 3D 设置写出视图状态
        EuclidianSettings settings = app.getSettings().getEuclidian(-1);
        if (settings instanceof EuclidianSettings3D settings3D) {
            settings3D.getXML(sb, asPreference);
        }
    }
}
