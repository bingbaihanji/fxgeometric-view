package com.bingbaihanji.gfv.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.GfvFrame;

import javafx.application.Platform;

/**
 * 测试多窗口关闭确认流程与退出应用动作的协作逻辑.
 */
class GfvExitActionsTest {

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
     * 校验全部关闭流程在用户取消时停止, 全部确认后才执行退出动作.
     */
    @Test
    void closeAllWindowsStopsAtCancelledWindowAndExitsWhenAllClosed() {
        List<String> invoked = new ArrayList<>();
        AtomicBoolean exited = new AtomicBoolean(false);
        List<BooleanSupplier> cancelled = List.<BooleanSupplier>of(
                () -> {
                    invoked.add("first");
                    return true;
                },
                () -> {
                    invoked.add("second");
                    return false;
                },
                () -> {
                    invoked.add("third");
                    return true;
                });
        assertFalse(GfvFileWorkflow.closeAllWindows(cancelled, () -> exited.set(true)));
        assertEquals(List.of("first", "second"), invoked, "用户取消后不应继续关闭后续窗口");
        assertFalse(exited.get(), "存在取消关闭的窗口时不应退出应用");

        invoked.clear();
        List<BooleanSupplier> confirmed = List.<BooleanSupplier>of(
                () -> {
                    invoked.add("first");
                    return true;
                },
                () -> {
                    invoked.add("second");
                    return true;
                });
        assertTrue(GfvFileWorkflow.closeAllWindows(confirmed, () -> exited.set(true)));
        assertEquals(List.of("first", "second"), invoked);
        assertTrue(exited.get(), "全部窗口关闭后应退出应用");

        AtomicInteger emptyExit = new AtomicInteger();
        assertTrue(GfvFileWorkflow.closeAllWindows(List.<BooleanSupplier>of(), () -> {
            emptyExit.incrementAndGet();
        }));
        assertEquals(1, emptyExit.get(), "无窗口时也应安全退出");
    }

    /**
     * 校验无窗口时全部关闭流程通过注入的退出动作安全退出.
     *
     * @throws Exception 执行超时或失败
     */
    @Test
    void exitAllWithNoOpenWindowsUsesInjectedExitAction() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            AtomicInteger exitCalls = new AtomicInteger();
            GfvFileWorkflow workflow = new GfvFileWorkflow(app, gui,
                    new GfvViewCoordinator(app, gui), () -> {
                        exitCalls.incrementAndGet();
                    });
            assertTrue(GfvFrame.getOpenFrames().isEmpty(), "测试环境不应存在已打开窗口");
            workflow.exitAllApplication();
            assertEquals(1, exitCalls.get());
            return null;
        });
    }

    /**
     * 校验关闭当前窗口本身不退出应用, 最后一个窗口关闭后才执行退出动作.
     *
     * @throws Exception 执行超时或失败
     */
    @Test
    void closeCurrentWindowDoesNotExitButExitApplicationDoes() throws Exception {
        onFx(() -> {
            GfvApp app = new GfvApp();
            GfvGuiManager gui = app.getGfvGuiManager();
            AtomicInteger exitCalls = new AtomicInteger();
            GfvFileWorkflow workflow = new GfvFileWorkflow(app, gui,
                    new GfvViewCoordinator(app, gui), () -> {
                        exitCalls.incrementAndGet();
                    });
            assertTrue(app.isSaved());
            assertTrue(workflow.closeCurrentWindow());
            assertEquals(0, exitCalls.get(), "关闭当前窗口本身不应退出应用");
            workflow.exitApplication();
            assertEquals(1, exitCalls.get(), "最后一个窗口关闭后应执行退出动作");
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
        return future.get(30, TimeUnit.SECONDS);
    }
}
