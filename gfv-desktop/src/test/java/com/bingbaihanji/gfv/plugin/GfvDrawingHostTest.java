package com.bingbaihanji.gfv.plugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.euclidian.EuclidianView;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.plugin.api.GfvCommandResult;
import com.bingbaihanji.gfv.plugin.api.GfvObjectInfo;

import javafx.application.Platform;

/**
 * 测试 GFV 绘图宿主 API 的命令执行, 构造查询, 删除与清空能力.
 */
class GfvDrawingHostTest {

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
    void executesCommandsAndManagesConstruction() throws Exception {
        GfvApp app = onFx(GfvApp::new);
        GfvDrawingHost drawing = new GfvDrawingHost(() -> app);

        GfvCommandResult result = drawing.evalCommand("A=(1,2)\nB=(4,6)\nseg=Segment(A,B)\nCircle(A, 3)");
        assertTrue(result.success(), () -> "命令应执行成功: " + result.error());
        assertTrue(result.labels().contains("A"));
        assertTrue(result.labels().contains("B"));
        assertTrue(result.labels().contains("seg"));
        onFx(() -> {
            assertNotNull(app.getKernel().lookupLabel("A"));
            assertNotNull(app.getKernel().lookupLabel("B"));
            assertNotNull(app.getKernel().lookupLabel("seg"));
            return null;
        });

        List<GfvObjectInfo> objects = drawing.listObjects();
        GfvObjectInfo pointA = objects.stream()
                .filter(info -> "A".equals(info.label()))
                .findFirst()
                .orElseThrow();
        assertEquals("point", pointA.type());
        assertFalse(pointA.definition().isBlank());
        assertFalse(pointA.value().isBlank());

        assertTrue(drawing.deleteObject("A"));
        assertFalse(drawing.deleteObject("A"));
        assertTrue(drawing.listObjects().stream().noneMatch(info -> "A".equals(info.label())));

        GfvCommandResult invalid = drawing.evalCommand("Segment(from, to, (");
        assertFalse(invalid.success());
        assertFalse(invalid.error().isBlank());

        drawing.setCoordSystem(-10, 10, -8, 8);
        drawing.setAxesVisible(true, false);
        drawing.setGridVisible(true);
        onFx(() -> {
            EuclidianView view = app.getEuclidianView1();
            assertEquals(-10.0, view.getXmin(), 1.0);
            assertEquals(10.0, view.getXmax(), 1.0);
            return null;
        });

        String pngBase64 = drawing.exportPngBase64(1.0);
        assertFalse(pngBase64.isBlank());
        assertTrue(pngBase64.startsWith("iVBOR"));

        drawing.clearConstruction();
        assertTrue(drawing.listObjects().isEmpty());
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
