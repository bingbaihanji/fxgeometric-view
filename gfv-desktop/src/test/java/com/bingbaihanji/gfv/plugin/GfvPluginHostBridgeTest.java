package com.bingbaihanji.gfv.plugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;
import com.bingbaihanji.gfv.gui.GfvLayout;
import com.bingbaihanji.gfv.plugin.api.GfvViewPresentation;

import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.stage.Stage;

/**
 * 测试 GFV 插件宿主的页签视图与独立窗口视图承载.
 */
class GfvPluginHostBridgeTest {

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
    void hostsExtraTabAndWindowPluginViews() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvFrame frame = new GfvFrame(app, new Stage());
            GfvPluginHostBridge bridge = new GfvPluginHostBridge();
            bridge.attachFrame(frame);
            try {
                assertSame(frame.getStage(), bridge.getOwnerWindow());

                bridge.showView("test.tab.view", "Test Tab", new Label("Tab Content"),
                        GfvViewPresentation.EXTRA_TAB);
                GfvLayout layout = frame.getGui().getGfvLayout();
                assertTrue(layout.isPluginViewShowing("test.tab.view"));
                assertEquals(1, layout.getPluginViewCount());
                assertTrue(bridge.isViewShowing("test.tab.view"));
                bridge.hideView("test.tab.view");
                assertFalse(bridge.isViewShowing("test.tab.view"));
                assertEquals(0, layout.getPluginViewCount());

                bridge.showView("test.window.view", "Test Window", new Label("Window Content"),
                        GfvViewPresentation.WINDOW);
                assertTrue(bridge.isViewShowing("test.window.view"));
                bridge.hideView("test.window.view");
                assertFalse(bridge.isViewShowing("test.window.view"));

                bridge.showView("test.window.view", "Test Window", new Label("Window Content 2"),
                        GfvViewPresentation.WINDOW);
                assertTrue(bridge.isViewShowing("test.window.view"));
                bridge.closeAllViews();
                assertFalse(bridge.isViewShowing("test.window.view"));
            } finally {
                bridge.closeAllViews();
                frame.getStage().close();
            }
            return null;
        });
    }

    /**
     * 在 JavaFX 线程执行任务并等待结果.
     *
     * @param task 任务
     * @param <T> 返回值类型
     * @return 任务结果
     * @throws Exception 执行或等待失败
     */
    private static <T> T onFx(Callable<T> task) throws Exception {
        FutureTask<T> future = new FutureTask<>(task);
        Platform.runLater(future);
        return future.get(10, TimeUnit.SECONDS);
    }
}
