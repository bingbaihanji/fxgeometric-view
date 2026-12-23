package com.bingbaihanji.gfv.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.editor.share.util.KeyCodes;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.gui.GfvGuiManager;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;

/**
 * 测试窗口关闭快捷键分发, 确保只关闭当前窗口且不触发公共层全部退出.
 */
class GfvKeyDispatcherTest {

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

    /**
     * 校验 Ctrl+W 与 Meta+W 关闭当前窗口.
     *
     * @throws Exception 执行超时或失败
     */
    @Test
    void ctrlAndMetaWCloseCurrentWindow() throws Exception {
        onFx(() -> {
            KeyFixture fixture = new KeyFixture();
            KeyEvent ctrlW = keyPressed(KeyCode.W, false, true, false, false);
            Event.fireEvent(fixture.scene.getRoot(), ctrlW);
            assertEquals(1, fixture.closeCalls.get(), "Ctrl+W 应关闭当前窗口");

            KeyEvent metaW = keyPressed(KeyCode.W, false, false, false, true);
            Event.fireEvent(fixture.scene.getRoot(), metaW);
            assertEquals(2, fixture.closeCalls.get(), "Meta+W 应关闭当前窗口");
            return null;
        });
    }

    /**
     * 校验 Alt+F4 关闭当前窗口, 纯 F4 不关闭窗口.
     *
     * @throws Exception 执行超时或失败
     */
    @Test
    void altF4ClosesCurrentWindowAndPlainF4IsIgnored() throws Exception {
        onFx(() -> {
            KeyFixture fixture = new KeyFixture();
            KeyEvent altF4 = keyPressed(KeyCode.F4, false, false, true, false);
            Event.fireEvent(fixture.scene.getRoot(), altF4);
            assertEquals(1, fixture.closeCalls.get(), "Alt+F4 应关闭当前窗口");

            KeyEvent plainF4 = keyPressed(KeyCode.F4, false, false, false, false);
            Event.fireEvent(fixture.scene.getRoot(), plainF4);
            assertEquals(1, fixture.closeCalls.get(), "纯 F4 不应关闭窗口");

            KeyEvent ctrlF4 = keyPressed(KeyCode.F4, false, true, false, false);
            Event.fireEvent(fixture.scene.getRoot(), ctrlF4);
            assertEquals(2, fixture.closeCalls.get(), "Ctrl+F4 只关闭当前窗口, 不触发全部关闭");
            return null;
        });
    }

    /**
     * 校验已移除的网页导出快捷键与 Ctrl+Shift 组合不会被当作关闭当前窗口.
     *
     * @throws Exception 执行超时或失败
     */
    @Test
    void removedHtmlShortcutsAndShiftCombinationsAreNotTreatedAsClose() throws Exception {
        onFx(() -> {
            KeyFixture fixture = new KeyFixture();
            KeyEvent ctrlShiftW = keyPressed(KeyCode.W, true, true, false, false);
            Event.fireEvent(fixture.scene.getRoot(), ctrlShiftW);
            assertEquals(0, fixture.closeCalls.get(), "Ctrl+Shift+W 不应关闭窗口");

            KeyEvent ctrlShiftM = keyPressed(KeyCode.M, true, true, false, false);
            Event.fireEvent(fixture.scene.getRoot(), ctrlShiftM);
            assertEquals(0, fixture.closeCalls.get(), "Ctrl+Shift+M 不应关闭窗口");

            assertTrue(GfvKeyDispatcher.isWindowCloseShortcut(KeyCodes.W, false, true, false));
            assertTrue(GfvKeyDispatcher.isWindowCloseShortcut(KeyCodes.F4, false, false, true));
            assertFalse(GfvKeyDispatcher.isWindowCloseShortcut(KeyCodes.W, true, true, false));
            assertFalse(GfvKeyDispatcher.isWindowCloseShortcut(KeyCodes.M, false, true, false));
            assertFalse(GfvKeyDispatcher.isWindowCloseShortcut(KeyCodes.F4, false, false, false));
            return null;
        });
    }

    /**
     * 构造指定修饰键状态的按键事件.
     *
     * @param code 按键码
     * @param shift 是否按下 Shift
     * @param ctrl 是否按下 Ctrl
     * @param alt 是否按下 Alt
     * @param meta 是否按下 Meta
     * @return 按键按下事件
     */
    private static KeyEvent keyPressed(
            KeyCode code, boolean shift, boolean ctrl, boolean alt, boolean meta) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, ctrl, alt, meta);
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
        return future.get(30, TimeUnit.SECONDS);
    }

    /**
     * 快捷键测试夹具: 使用注入的关闭动作替代真实应用退出.
     */
    private static final class KeyFixture {
        private final Scene scene;
        private final AtomicInteger closeCalls = new AtomicInteger();

        private KeyFixture() {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            GfvKeyDispatcher dispatcher = new GfvKeyDispatcher(app, gui, () -> {
                closeCalls.incrementAndGet();
            });
            scene = new Scene(new BorderPane(), 200, 150);
            dispatcher.install(scene);
        }
    }
}
