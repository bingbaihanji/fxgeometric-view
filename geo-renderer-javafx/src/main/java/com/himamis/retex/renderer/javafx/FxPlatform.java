package com.himamis.retex.renderer.javafx;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.application.Platform;

/**
 * JavaFX 线程调度辅助类: 统一处理 FX 线程直接执行与非 FX 线程同步派发.
 */
public final class FxPlatform {

    private static final Logger LOGGER = Logger.getLogger(FxPlatform.class.getName());

    private static final long DEFAULT_TIMEOUT_MILLIS = 5000L;

    private FxPlatform() {
    }

    /**
     * 判断当前线程是否为 JavaFX 应用线程.
     *
     * @return 是则返回 true
     */
    public static boolean isFxThread() {
        try {
            return Platform.isFxApplicationThread();
        } catch (Throwable error) {
            LOGGER.log(Level.FINE, "检查 JavaFX 线程状态失败", error);
            return false;
        }
    }

    /**
     * 判断 JavaFX 工具包是否已经启动(通过尝试调度空任务探测).
     *
     * @return 已启动且调度成功返回 true
     */
    public static boolean isToolkitAvailable() {
        if (isFxThread()) {
            return true;
        }
        try {
            Platform.runLater(() -> {
                // 探测任务无需执行任何操作
            });
            return true;
        } catch (Throwable error) {
            LOGGER.log(Level.FINE, "JavaFX 工具包尚未启动", error);
            return false;
        }
    }

    /**
     * 在 JavaFX 应用线程执行任务并同步等待结果.
     *
     * @param task 任务
     * @param fallback 任务失败, 超时或工具包未启动时的降级返回值
     * @param <T> 返回值类型
     * @return 任务结果或降级值
     */
    public static <T> T callOnFx(Supplier<T> task, T fallback) {
        return callOnFx(task, fallback, DEFAULT_TIMEOUT_MILLIS);
    }

    /**
     * 在 JavaFX 应用线程执行任务并同步等待结果, 允许指定超时时间.
     *
     * @param task 任务
     * @param fallback 任务失败, 超时或工具包未启动时的降级返回值
     * @param timeoutMillis 超时毫秒数
     * @param <T> 返回值类型
     * @return 任务结果或降级值
     */
    public static <T> T callOnFx(Supplier<T> task, T fallback, long timeoutMillis) {
        if (task == null) {
            return fallback;
        }
        if (isFxThread()) {
            try {
                return task.get();
            } catch (Throwable error) {
                LOGGER.log(Level.FINE, "JavaFX 线程任务执行失败", error);
                return fallback;
            }
        }
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean cancelled = new AtomicBoolean(false);
        AtomicReference<T> result = new AtomicReference<>(fallback);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        try {
            Platform.runLater(() -> {
                // 调用方已超时或中断时不再执行排队任务, 避免产生延迟副作用
                if (cancelled.get()) {
                    latch.countDown();
                    return;
                }
                try {
                    result.set(task.get());
                } catch (Throwable error) {
                    failure.set(error);
                } finally {
                    latch.countDown();
                }
            });
        } catch (Throwable error) {
            cancelled.set(true);
            LOGGER.log(Level.FINE, "JavaFX 工具包未启动, 跳过 FX 线程调度", error);
            return fallback;
        }
        try {
            if (!latch.await(timeoutMillis, TimeUnit.MILLISECONDS)) {
                cancelled.set(true);
                LOGGER.warning("等待 JavaFX 线程任务超时: " + timeoutMillis + " ms");
                return fallback;
            }
        } catch (InterruptedException error) {
            cancelled.set(true);
            Thread.currentThread().interrupt();
            LOGGER.log(Level.FINE, "等待 JavaFX 线程任务时被中断", error);
            return fallback;
        }
        Throwable error = failure.get();
        if (error != null) {
            LOGGER.log(Level.FINE, "JavaFX 线程任务抛出异常", error);
            return fallback;
        }
        return result.get();
    }

    /**
     * 在 JavaFX 应用线程执行无返回值任务.
     *
     * @param task 任务
     */
    public static void runOnFx(Runnable task) {
        if (task == null) {
            return;
        }
        callOnFx(() -> {
            task.run();
            return Boolean.TRUE;
        }, Boolean.FALSE);
    }
}
