package com.bingbaihanji.gfv.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.geo.common.io.layout.DockPanelData;
import com.bingbaihanji.geo.common.io.layout.DockSplitPaneData;
import com.bingbaihanji.geo.common.io.layout.Perspective;
import com.bingbaihanji.geo.common.main.App;
import com.bingbaihanji.geo.common.main.App.InputPosition;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.EuclidianViewFx;
import com.bingbaihanji.gfv.gui.property.GfvPropertiesDialog;
import com.bingbaihanji.gfv.gui.stylebar.GfvEuclidianStyleBar;

import javafx.application.Platform;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCombination;

/**
 * 第二 2D 绘图区 (EV2) 生命周期, 菜单, 活动视图, 设置页签与视角兼容性测试.
 */
class GfvSecondEuclidianViewTest {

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
    void secondViewLifecycleMenuAndActiveView() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            GfvLayout layout = gui.getGfvLayout();
            assertNotNull(gui);
            assertNotNull(layout);

            String drawingPad2 = app.getLocalization().getMenu("DrawingPad2");
            assertFalse(gui.showView(App.VIEW_EUCLIDIAN2));
            assertFalse(layout.isGraphicsView2Visible());
            assertFalse(app.hasEuclidianView2EitherShowingOrNot(1));
            assertNull(gui.getStyleBar2());
            CheckMenuItem initialItem = viewItem(gui, drawingPad2);
            assertNotNull(initialItem);
            assertFalse(initialItem.isSelected());
            assertEquals(KeyCombination.keyCombination("Shortcut+Shift+2"),
                    initialItem.getAccelerator());

            gui.setShowView(true, App.VIEW_EUCLIDIAN2);
            assertTrue(gui.showView(App.VIEW_EUCLIDIAN2));
            assertTrue(layout.isGraphicsView2Visible());
            EuclidianView ev1 = app.getEuclidianView1();
            EuclidianView ev2 = gui.getEuclidianView2(1);
            assertNotNull(ev2);
            assertSame(ev2, app.getEuclidianView2(1));
            assertEquals(App.VIEW_EUCLIDIAN2, ev2.getViewID());
            assertEquals(2, ev2.getEuclidianViewNo());
            assertNotSame(ev1, ev2);
            assertNotSame(ev1.getEuclidianController(), ev2.getEuclidianController());
            assertTrue(app.hasEuclidianView2EitherShowingOrNot(1));
            assertTrue(app.hasEuclidianView2(1));
            assertTrue(app.isShowingEuclidianView2(1));
            assertTrue(gui.hasEuclidianView2(1));
            assertTrue(gui.hasEuclidianView2EitherShowingOrNot(1));
            GfvEuclidianStyleBar styleBar2 = gui.getStyleBar2();
            assertNotNull(styleBar2);
            assertNotSame(gui.getStyleBar(), styleBar2);

            // EV2 容器位于中央分割的独立绘图区面板中
            SplitPane split = (SplitPane) layout.getRoot().getCenter();
            assertTrue(split.getItems().contains(((EuclidianViewFx) ev2).getContainer().getParent()));

            CheckMenuItem checkedItem = viewItem(gui, drawingPad2);
            assertNotNull(checkedItem);
            assertTrue(checkedItem.isSelected());
            assertEquals(KeyCombination.keyCombination("Shortcut+Shift+2"),
                    checkedItem.getAccelerator());
            assertNotNull(checkedItem.getGraphic());
            assertTrue(checkedItem.getGraphic() instanceof ImageView);
            ImageView icon = (ImageView) checkedItem.getGraphic();
            assertNotNull(icon.getImage());
            assertFalse(icon.getImage().isError());

            // 活动视图切换
            app.setActiveView(App.VIEW_EUCLIDIAN2);
            assertSame(ev2, app.getActiveEuclidianView());
            assertSame(ev2, gui.getActiveEuclidianView());
            app.setActiveView(App.VIEW_EUCLIDIAN);
            assertSame(ev1, app.getActiveEuclidianView());
            assertSame(ev1, gui.getActiveEuclidianView());

            // 隐藏后保留实例并回退活动视图到 EV1
            app.setActiveView(App.VIEW_EUCLIDIAN2);
            gui.setShowView(false, App.VIEW_EUCLIDIAN2);
            assertFalse(gui.showView(App.VIEW_EUCLIDIAN2));
            assertFalse(layout.isGraphicsView2Visible());
            assertFalse(gui.hasEuclidianView2(1));
            assertTrue(gui.hasEuclidianView2EitherShowingOrNot(1));
            assertTrue(app.hasEuclidianView2EitherShowingOrNot(1));
            assertFalse(app.isShowingEuclidianView2(1));
            assertSame(ev2, gui.getEuclidianView2(1));
            assertSame(styleBar2, gui.getStyleBar2());
            assertSame(ev1, app.getActiveEuclidianView());
            assertFalse(viewItem(gui, drawingPad2).isSelected());

            // 再次显示复用同一实例
            gui.setShowView(true, App.VIEW_EUCLIDIAN2);
            assertTrue(gui.showView(App.VIEW_EUCLIDIAN2));
            assertTrue(layout.isGraphicsView2Visible());
            assertSame(ev2, gui.getEuclidianView2(1));
            assertSame(styleBar2, gui.getStyleBar2());
            assertTrue(viewItem(gui, drawingPad2).isSelected());
            return null;
        });
    }

    @Test
    void settingsDialogShowsDrawingPad2TabWhenSecondViewVisible() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            assertNotNull(gui);

            GfvPropertiesDialog hiddenDialog = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            assertNotNull(hiddenDialog);
            PropertyView.TabbedPageSelector hiddenSelector = hiddenDialog.getSelector();
            assertNotNull(hiddenSelector);
            String drawingPad2 = app.getLocalization().getMenu("DrawingPad2");
            assertFalse(hiddenSelector.getTabTitles().contains(drawingPad2),
                    "EV2 未显示时不应出现 DrawingPad2 页签");
            hiddenDialog.close();
            assertTrue(hiddenDialog.isClosed());

            gui.setShowView(true, App.VIEW_EUCLIDIAN2);
            GfvPropertiesDialog dialog = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            assertNotNull(dialog);
            PropertyView.TabbedPageSelector selector = dialog.getSelector();
            assertNotNull(selector);
            List<String> titles = selector.getTabTitles();
            assertTrue(titles.contains(drawingPad2), () -> "缺少 DrawingPad2 页签: " + titles);
            dialog.close();
            assertTrue(dialog.isClosed());
            return null;
        });
    }

    @Test
    void perspectiveSavesSecondViewAndKeepsClassicFallback() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            GfvLayout layout = gui.getGfvLayout();
            assertNotNull(layout);

            gui.setShowView(true, App.VIEW_EUCLIDIAN2);
            app.setShowToolBar(true, true);
            app.setToolbarPosition(GfvApp.TOOLBAR_POSITION_WEST, false);
            Perspective created = layout.createPerspective();
            DockPanelData ev2Data = findDock(created, App.VIEW_EUCLIDIAN2);
            assertNotNull(ev2Data, "已创建的 EV2 应写入视角停靠数据");
            assertTrue(ev2Data.isVisible());
            assertTrue(created.getShowToolBarHelp());
            assertEquals(GfvApp.TOOLBAR_POSITION_WEST, created.getToolBarPosition());

            Perspective both = perspective(
                    dock(App.VIEW_EUCLIDIAN, true),
                    dock(App.VIEW_EUCLIDIAN2, true));
            layout.applyPerspective(both);
            assertTrue(layout.isGraphicsViewVisible());
            assertTrue(layout.isGraphicsView2Visible());
            assertTrue(gui.showView(App.VIEW_EUCLIDIAN2));

            // EV1 不可见而 EV2 可见: 兼容 web Classic 3D 导出, 映射到 EV1 且不打开 EV2
            Perspective fallback = perspective(
                    dock(App.VIEW_EUCLIDIAN, false),
                    dock(App.VIEW_EUCLIDIAN2, true));
            layout.applyPerspective(fallback);
            assertTrue(layout.isGraphicsViewVisible());
            assertFalse(layout.isGraphicsView2Visible());
            assertFalse(gui.showView(App.VIEW_EUCLIDIAN2));

            // 只有 EV2 面板的旧文件同样回退到 EV1
            Perspective ev2Only = perspective(dock(App.VIEW_EUCLIDIAN2, true));
            layout.applyPerspective(ev2Only);
            assertTrue(layout.isGraphicsViewVisible());
            assertFalse(layout.isGraphicsView2Visible());

            // 双视图可见的普通视角重新打开 EV2
            layout.applyPerspective(both);
            assertTrue(layout.isGraphicsViewVisible());
            assertTrue(layout.isGraphicsView2Visible());
            assertTrue(app.hasEuclidianView2EitherShowingOrNot(1));

            // EV1 可见 EV2 不可见 -> 隐藏 EV2 但保留实例
            Perspective ev1Only = perspective(
                    dock(App.VIEW_EUCLIDIAN, true),
                    dock(App.VIEW_EUCLIDIAN2, false));
            layout.applyPerspective(ev1Only);
            assertTrue(layout.isGraphicsViewVisible());
            assertFalse(layout.isGraphicsView2Visible());
            assertTrue(gui.hasEuclidianView2EitherShowingOrNot(1));
            return null;
        });
    }

    private static DockPanelData dock(int viewId, boolean visible) {
        GRectangle bounds = AwtFactory.getPrototype().newRectangle(100, 100, 600, 400);
        return new DockPanelData(viewId, null, visible, false, false, bounds, "1,1", 300);
    }

    private static Perspective perspective(DockPanelData... panels) {
        Perspective perspective = new Perspective();
        perspective.setSplitPaneData(new DockSplitPaneData[0]);
        perspective.setDockPanelData(panels);
        perspective.setShowToolBar(true);
        perspective.setShowToolBarHelp(false);
        perspective.setToolBarPosition(GfvApp.TOOLBAR_POSITION_NORTH);
        perspective.setShowInputPanel(true);
        perspective.setShowAxes(true);
        perspective.setShowGrid(false);
        perspective.setInputPosition(InputPosition.bottom);
        return perspective;
    }

    private static DockPanelData findDock(Perspective perspective, int viewId) {
        DockPanelData[] panels = perspective.getDockPanelData();
        if (panels == null) {
            return null;
        }
        for (DockPanelData panel : panels) {
            if (panel != null && panel.getViewId() == viewId) {
                return panel;
            }
        }
        return null;
    }

    private static CheckMenuItem viewItem(GfvGuiManager gui, String text) {
        Menu viewMenu = gui.getGfvMenuBar().getMenus().get(2);
        MenuItem item = findMenuItem(viewMenu, text);
        return item instanceof CheckMenuItem ? (CheckMenuItem) item : null;
    }

    private static MenuItem findMenuItem(Menu menu, String text) {
        for (MenuItem item : menu.getItems()) {
            if (text.equals(item.getText())) {
                return item;
            }
            if (item instanceof Menu submenu) {
                MenuItem found = findMenuItem(submenu, text);
                if (found != null) {
                    return found;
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
