package com.bingbaihanji.gfv.gui.property;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.main.OptionType;
import com.bingbaihanji.geo.common.properties.PropertyView;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

/**
 * 属性面板停靠与浮动窗口切换测试: 保留选择器与选区监听, 关闭路径与重新打开均保持状态干净.
 */
class GfvFloatingPropertiesTest {

    // 启动 JavaFX 工具包并保持线程存活, 供同 JVM 后续测试类复用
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
    void floatingToggleKeepsSelectorAndClosesCleanly() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            Stage mainStage = new Stage();
            GfvFrame frame = new GfvFrame(app, mainStage);
            frame.show();
            GfvGuiManager gui = app.getGfvGuiManager();
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
            app.getKernel().getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
            GeoElement geoA = app.getKernel().lookupLabel("A");
            GeoElement geoB = app.getKernel().lookupLabel("B");
            assertNotNull(geoA);
            assertNotNull(geoB);
            String pointTitle = app.getLocalization().getMenu("Point");

            GfvPropertiesDialog dialog = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            assertNotNull(dialog);
            GfvPropertiesView view = gui.getPropertiesView();
            assertNotNull(view);
            assertTrue(view.isDockShowing());
            assertFalse(view.isFloatingShowing());
            assertTrue(view.isShowingAnywhere());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            PropertyView.TabbedPageSelector selector1 = view.getSelector();
            assertNotNull(selector1);
            assertSame(selector1, dialog.getSelector());
            assertEquals(1, gui.getGfvLayout().getExtraViewCount());
            assertSame(mainStage, dialog.getStage());

            // 停靠 -> 浮动: 隐藏停靠页签但保留选择器与会话
            view.toggleFloating();
            assertTrue(view.isFloatingShowing());
            assertFalse(view.isDockShowing());
            assertTrue(view.isShowingAnywhere());
            assertFalse(gui.getGfvLayout().isExtraViewShowing(GfvApp.VIEW_PROPERTIES));
            assertEquals(0, gui.getGfvLayout().getExtraViewCount());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertSame(selector1, view.getSelector());
            assertSame(selector1, dialog.getSelector());
            assertFalse(dialog.isClosed());
            assertEquals(1, gui.getOpenPropertyDialogCount());
            Stage floating = dialog.getStage();
            assertNotNull(floating);
            assertNotSame(mainStage, floating);
            assertSame(mainStage, floating.getOwner());
            assertTrue(floating.isShowing());
            String settingsTitle = app.getLocalization().getMenu("Settings") + " - "
                    + app.getLocalization().getMenu("DrawingPad");
            assertEquals(settingsTitle, floating.getTitle());
            assertEquals(settingsTitle, view.getDockTitle());

            // 浮动窗口内切换对象属性
            app.getSelectionManager().setSelectedGeos(List.of(geoA));
            view.updatePropertiesView();
            assertTrue(view.isObjectMode());
            assertFalse(view.isAdvancedMode());
            PropertyView.TabbedPageSelector selector2 = view.getSelector();
            assertNotNull(selector2);
            assertNotSame(selector1, selector2);
            assertSame(selector2, dialog.getSelector());
            assertTrue(view.isFloatingShowing());
            assertFalse(view.isDockShowing());
            assertTrue(floating.isShowing());
            assertSame(floating, dialog.getStage());
            assertEquals(0, gui.getGfvLayout().getExtraViewCount());
            assertEquals(pointTitle, selector2.getTitle());
            String objectTitle = app.getLocalization().getPlain("PropertiesOfA",
                    geoA.getNameDescriptionHTML(false, false));
            assertEquals(objectTitle, floating.getTitle());
            assertEquals(objectTitle, view.getDockTitle());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));

            // 浮动窗口内切换设置页签
            dialog.showSettings(OptionType.ALGEBRA);
            assertFalse(view.isObjectMode());
            assertFalse(view.isAdvancedMode());
            PropertyView.TabbedPageSelector selector3 = view.getSelector();
            assertNotNull(selector3);
            assertSame(selector3, dialog.getSelector());
            assertTrue(view.isFloatingShowing());
            assertTrue(floating.isShowing());
            String algebraTitle = app.getLocalization().getMenu("Settings") + " - "
                    + app.getLocalization().getMenu("Algebra");
            assertEquals(algebraTitle, floating.getTitle());
            assertEquals(algebraTitle, view.getDockTitle());

            // 浮动 -> 停靠: 关闭浮动窗口并在主窗口恢复同一选择器页签
            view.toggleFloating();
            assertTrue(view.isDockShowing());
            assertFalse(view.isFloatingShowing());
            assertTrue(view.isShowingAnywhere());
            assertFalse(floating.isShowing());
            assertSame(selector3, view.getSelector());
            assertSame(selector3, dialog.getSelector());
            assertSame(mainStage, dialog.getStage());
            assertEquals(1, gui.getGfvLayout().getExtraViewCount());
            assertTrue(gui.getGfvLayout().isExtraViewShowing(GfvApp.VIEW_PROPERTIES));
            assertEquals(algebraTitle,
                    gui.getGfvLayout().getExtraViewTitle(GfvApp.VIEW_PROPERTIES));
            assertEquals(algebraTitle, view.getDockTitle());

            // 重复切换稳定, 重新创建浮动 Stage 并保持同一选择器
            view.toggleFloating();
            assertTrue(view.isFloatingShowing());
            assertFalse(view.isDockShowing());
            Stage floating2 = dialog.getStage();
            assertNotNull(floating2);
            assertNotSame(mainStage, floating2);
            assertNotSame(floating, floating2);
            assertSame(mainStage, floating2.getOwner());
            assertTrue(floating2.isShowing());
            assertSame(selector3, view.getSelector());
            assertEquals(algebraTitle, floating2.getTitle());
            assertEquals(0, gui.getGfvLayout().getExtraViewCount());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));

            // 浮动窗口关闭请求应走统一关闭路径并清理会话与计数
            floating2.fireEvent(new WindowEvent(floating2, WindowEvent.WINDOW_CLOSE_REQUEST));
            assertFalse(view.isShowingAnywhere());
            assertFalse(view.isFloatingShowing());
            assertFalse(view.isDockShowing());
            assertFalse(floating2.isShowing());
            assertTrue(dialog.isClosed());
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertNull(gui.getLastPropertyDialog());
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertEquals(0, gui.getGfvLayout().getExtraViewCount());

            // 再次打开应恢复正常停靠状态
            GfvPropertiesDialog reopened = gui.showSettingsDialog(OptionType.EUCLIDIAN);
            assertNotNull(reopened);
            assertNotSame(dialog, reopened);
            GfvPropertiesView reopenedView = gui.getPropertiesView();
            assertTrue(reopenedView.isDockShowing());
            assertFalse(reopenedView.isFloatingShowing());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            assertNotNull(reopened.getSelector());
            assertEquals(1, gui.getOpenPropertyDialogCount());
            assertEquals(1, gui.getGfvLayout().getExtraViewCount());

            // 浮动状态下的高级设置切换与 closeAllPropertyDialogs 关闭路径
            reopenedView.toggleFloating();
            assertTrue(reopenedView.isFloatingShowing());
            Stage reopenedFloat = reopened.getStage();
            assertNotNull(reopenedFloat);
            assertTrue(reopenedFloat.isShowing());
            assertSame(mainStage, reopenedFloat.getOwner());
            reopened.showSettings(OptionType.GLOBAL);
            assertTrue(reopenedView.isAdvancedMode());
            assertNull(reopened.getSelector());
            assertNull(reopenedView.getSelector());
            assertTrue(reopenedFloat.isShowing());
            assertFalse(reopenedView.isDockShowing());
            String advancedTitle = app.getLocalization().getMenu("Settings") + " - "
                    + app.getLocalization().getMenu("Advanced");
            assertEquals(advancedTitle, reopenedFloat.getTitle());
            assertEquals(advancedTitle, reopenedView.getDockTitle());
            assertEquals(0, gui.getGfvLayout().getExtraViewCount());
            assertTrue(gui.showView(GfvApp.VIEW_PROPERTIES));
            gui.closeAllPropertyDialogs();
            assertFalse(reopenedView.isAdvancedMode());
            assertFalse(reopenedView.isShowingAnywhere());
            assertFalse(reopenedFloat.isShowing());
            assertTrue(reopened.isClosed());
            assertEquals(0, gui.getOpenPropertyDialogCount());
            assertFalse(gui.showView(GfvApp.VIEW_PROPERTIES));

            frame.markClosing();
            mainStage.close();
            return null;
        });
    }

    // 在 JavaFX 线程执行任务并将异常传回测试线程
    private static <T> T onFx(Supplier<T> supplier) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return supplier.get();
        }
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(supplier.get());
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS), "等待 JavaFX 线程执行超时");
        Throwable error = failure.get();
        if (error != null) {
            throw new AssertionError("JavaFX 线程执行失败", error);
        }
        return result.get();
    }
}
