package com.bingbaihanji.gfv.euclidian;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.euclidianForPlane.EuclidianViewForPlaneInterface;
import com.bingbaihanji.geo.common.geogebra3D.euclidianForPlane.EuclidianViewForPlaneCompanion;
import com.bingbaihanji.geo.common.geogebra3D.kernel3D.geos.GeoPlane3D;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.kernel.kernelND.ViewCreator;
import com.bingbaihanji.geo.common.kernel.matrix.Coords;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.javafx.awt.GGraphics2DFx;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvApp3DCompanion;
import com.bingbaihanji.gfv.gui.contextmenu.GfvContextMenuGeoElement;
import com.bingbaihanji.gfv.gui.GfvGuiManager;
import com.bingbaihanji.gfv.gui.GfvLayout;
import com.bingbaihanji.gfv.gui.GfvPlaneViewDockPanel;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

/**
 * 3D 平面视图 (EuclidianViewForPlane) 的创建, 显示/隐藏, 关闭页签, 坐标投影与删除清理测试.
 */
class GfvPlaneViewTest {

    /**
     * 启动 JavaFX 工具包并保持存活, 供同 JVM 后续测试复用.
     *
     * @throws InterruptedException 等待工具包启动时中断
     */
    @BeforeAll
    static void startJavaFxToolkit() throws InterruptedException {
        try {
            CountDownLatch latch = new CountDownLatch(1);
            Platform.startup(latch::countDown);
            latch.await(10, TimeUnit.SECONDS);
        } catch (IllegalStateException alreadyStarted) {
            // 工具包已初始化, 无需重复启动
        }
        Platform.setImplicitExit(false);
    }

    @Test
    void planeViewLifecycleContextMenuAndCleanup() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            GfvLayout layout = gui.getGfvLayout();
            assertNotNull(gui);
            assertNotNull(layout);
            assertFalse(app.hasEuclidianViewForPlane());
            assertFalse(app.hasEuclidianViewForPlaneVisible());

            GeoElementND[] planeResult = app.getKernel().getAlgebraProcessor()
                    .processAlgebraCommand("p: z = 0", true);
            assertNotNull(planeResult);
            assertEquals(1, planeResult.length);
            assertTrue(planeResult[0] instanceof GeoPlane3D);
            GeoElement plane = planeResult[0].toGeoElement();
            ViewCreator creator = (ViewCreator) plane;

            GeoElementND[] pointResult = app.getKernel().getAlgebraProcessor()
                    .processAlgebraCommand("A = (1, 2, 0)", true);
            assertNotNull(pointResult);
            assertEquals(1, pointResult.length);
            GeoElement point = pointResult[0].toGeoElement();

            // 右键菜单包含平面视图项, 触发后创建并显示视图
            String menuText = app.getLocalization()
                    .getPlain("ShowAAs2DView", plane.getLabelSimple());
            GfvContextMenuGeoElement contextMenu = new GfvContextMenuGeoElement(
                    app, gui, new ArrayList<>(List.of(plane)));
            MenuItem planeViewItem = findMenuItem(contextMenu.getPopup().getItems(), menuText);
            assertNotNull(planeViewItem, () -> "缺少创建平面视图菜单项: " + menuText);
            planeViewItem.fire();

            assertTrue(app.hasEuclidianViewForPlane());
            assertTrue(app.hasEuclidianViewForPlaneVisible());
            assertTrue(creator.hasView2DVisible());
            int viewId = creator.getViewID();
            assertTrue(viewId >= App.VIEW_EUCLIDIAN_FOR_PLANE_START
                    && viewId <= App.VIEW_EUCLIDIAN_FOR_PLANE_END);
            assertTrue(gui.showView(viewId));
            assertTrue(layout.isExtraViewShowing(viewId));

            assertTrue(app.getCompanion() instanceof GfvApp3DCompanion);
            GfvApp3DCompanion companion3D = (GfvApp3DCompanion) app.getCompanion();
            EuclidianViewForPlaneCompanion planeCompanion = companion3D.getPlaneView(viewId);
            assertNotNull(planeCompanion);
            assertSame(plane, planeCompanion.getPlane());
            GfvPlaneViewDockPanel dockPanel = companion3D.getPanel(viewId);
            assertNotNull(dockPanel);
            assertSame(dockPanel, companion3D.getPanelForPlane());
            assertEquals(viewId, dockPanel.getViewId());
            assertTrue(dockPanel.isVisible());
            assertTrue(dockPanel.getTitle().contains(plane.getLabelSimple()));

            EuclidianView view = planeCompanion.getView();
            assertTrue(view instanceof GfvEuclidianViewForPlaneFx);
            GfvEuclidianViewForPlaneFx planeView = (GfvEuclidianViewForPlaneFx) view;
            assertTrue(view instanceof EuclidianViewForPlaneInterface);
            assertEquals(viewId, view.getViewID());
            assertEquals(EuclidianView.EVNO_GENERAL, view.getEuclidianViewNo());
            assertTrue(view.isShowing());
            assertSame(view, app.getViewForPlaneVisible());
            assertSame(planeView, dockPanel.getView());

            // 活动视图与按编号查询
            app.setActiveView(viewId);
            assertTrue(app.isActiveView(viewId));
            assertSame(view, app.getActiveEuclidianView());
            assertSame(view, gui.getActiveEuclidianView());
            assertSame(view, app.getEuclidianViewById(viewId));

            // 平面局部坐标, 居中与绘制路径
            Coords local = view.getCoordsForView(new Coords(1, 2, 0, 1));
            assertEquals(0.0, local.getZ(), 1e-9);
            assertEquals(1.0, local.getX(), 1e-9);
            assertEquals(2.0, local.getY(), 1e-9);
            assertEquals(view.getWidth() / 2.0, view.getXZero(), 1e-6);
            assertEquals(view.getHeight() / 2.0, view.getYZero(), 1e-6);
            assertTrue(view.isVisibleInThisView(point));
            assertNotNull(view.getDrawableFor(point));
            assertDoesNotThrow(() -> planeCompanion.paint(new GGraphics2DFx(
                    new Canvas(view.getWidth(), view.getHeight()).getGraphicsContext2D())));
            assertDoesNotThrow(planeView::paintNow);

            // 隐藏页签保留视图实例, 再次显示复用同一视图与编号
            creator.setView2DVisible(false);
            assertFalse(creator.hasView2DVisible());
            assertFalse(gui.showView(viewId));
            assertFalse(layout.isExtraViewShowing(viewId));
            assertFalse(dockPanel.isVisible());
            assertFalse(view.isShowing());
            assertFalse(app.hasEuclidianViewForPlaneVisible());
            assertNull(app.getViewForPlaneVisible());
            assertEquals(0, layout.getExtraViewCount());
            assertFalse(app.isActiveView(viewId));
            assertSame(app.getEuclidianView1(), app.getActiveEuclidianView());
            assertNotNull(companion3D.getPlaneView(viewId));
            assertSame(view, companion3D.getPlaneView(viewId).getView());

            creator.setView2DVisible(true);
            assertTrue(creator.hasView2DVisible());
            assertTrue(gui.showView(viewId));
            assertTrue(layout.isExtraViewShowing(viewId));
            assertTrue(dockPanel.isVisible());
            assertSame(view, companion3D.getPlaneView(viewId).getView());
            assertSame(view, app.getViewForPlaneVisible());
            assertEquals(viewId, creator.getViewID());

            // 关闭页签事件消费后只隐藏, 不销毁视图
            Tab planeTab = findTab(layout, viewId);
            assertNotNull(planeTab);
            assertTrue(planeTab.isClosable());
            EventHandler<Event> closeHandler = planeTab.getOnCloseRequest();
            assertNotNull(closeHandler);
            Event closeEvent = new Event(Event.ANY);
            closeHandler.handle(closeEvent);
            assertTrue(closeEvent.isConsumed());
            assertFalse(gui.showView(viewId));
            assertFalse(layout.isExtraViewShowing(viewId));
            assertFalse(dockPanel.isVisible());
            assertNull(app.getViewForPlaneVisible());
            assertEquals(0, layout.getExtraViewCount());
            assertNotNull(companion3D.getPlaneView(viewId));
            assertSame(view, companion3D.getPlaneView(viewId).getView());

            // 删除创建对象时清理页签, 视图与注册表
            creator.setView2DVisible(true);
            app.setActiveView(viewId);
            assertTrue(creator.hasView2DVisible());
            plane.remove();
            assertFalse(app.hasEuclidianViewForPlane());
            assertFalse(app.hasEuclidianViewForPlaneVisible());
            assertFalse(creator.hasView2DVisible());
            assertFalse(gui.showView(viewId));
            assertFalse(layout.isExtraViewShowing(viewId));
            assertNull(companion3D.getPlaneView(viewId));
            assertNull(companion3D.getPanel(viewId));
            assertNull(app.getViewForPlaneVisible());
            assertEquals(0, layout.getExtraViewCount());
            assertNull(app.getEuclidianViewById(viewId));
            assertFalse(app.isActiveView(viewId));
            assertSame(app.getEuclidianView1(), app.getActiveEuclidianView());
            assertFalse(view.isShowing());
            return null;
        });
    }

    private static MenuItem findMenuItem(List<MenuItem> items, String text) {
        for (MenuItem item : items) {
            if (text.equals(item.getText())) {
                return item;
            }
        }
        return null;
    }

    private static Tab findTab(GfvLayout layout, int viewId) {
        if (!(layout.getRoot().getCenter() instanceof SplitPane split)) {
            return null;
        }
        for (Node item : split.getItems()) {
            if (item instanceof TabPane tabPane) {
                for (Tab tab : tabPane.getTabs()) {
                    if (Integer.valueOf(viewId).equals(tab.getUserData())) {
                        return tab;
                    }
                }
            }
        }
        return null;
    }

    private static <T> T onFx(Callable<T> task) throws Exception {
        FutureTask<T> future = new FutureTask<>(task);
        Platform.runLater(future);
        return future.get(30, TimeUnit.SECONDS);
    }
}
