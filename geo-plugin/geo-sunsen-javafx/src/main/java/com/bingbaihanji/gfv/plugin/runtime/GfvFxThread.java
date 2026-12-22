package com.bingbaihanji.gfv.plugin.runtime;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import javafx.application.Platform;

/**
 * 将插件运行时操作调度到 JavaFX 线程并等待结果的工具类.
 */
final class GfvFxThread {

    // 等待 JavaFX 线程执行任务的超时时间, 单位秒
    private static final long TIMEOUT_SECONDS = 15L;

    // 工具类禁止实例化
    private GfvFxThread() {
        throw new AssertionError("No instances");
    }

    /**
     * 在 JavaFX 线程执行无返回值任务并等待完成.
     *
     * @param action 任务
     */
    static void run(Runnable action) {
        Objects.requireNonNull(action, "action");
        call(() -> {
            action.run();
            return null;
        });
    }

    /**
     * 在 JavaFX 线程执行有返回值任务并等待结果.
     *
     * @param action 任务
     * @param <T> 返回值类型
     * @return 任务返回值
     */
    static <T> T call(Callable<T> action) {
        Objects.requireNonNull(action, "action");
        // 当前已在 JavaFX 线程时直接执行, 避免阻塞线程
        if (Platform.isFxApplicationThread()) {
            try {
                return action.call();
            } catch (Exception e) {
                throw wrapException(e);
            }
        }
        FutureTask<T> task = new FutureTask<>(action);
        try {
            Platform.runLater(task);
            return task.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for JavaFX thread", e);
        } catch (TimeoutException e) {
            throw new IllegalStateException("Timed out waiting for JavaFX thread", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("JavaFX action failed", cause);
        } catch (IllegalStateException e) {
            throw new IllegalStateException("JavaFX toolkit is not running", e);
        }
    }

    /**
     * 将受检异常包装为非受检异常.
     *
     * @param e 原始异常
     * @return 非受检异常
     */
    private static RuntimeException wrapException(Exception e) {
        if (e instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        return new IllegalStateException("JavaFX action failed", e);
    }
}
