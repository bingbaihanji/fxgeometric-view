package com.bingbaihanji.geo.javafx.awt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GGraphics2D;

import javafx.application.Platform;

/**
 * JavaFX 离屏缓冲图像 PNG data URI 编码单元测试.
 */
class GBufferedImageFxTest {

    // PNG data URI 前缀
    private static final String PNG_DATA_URI_PREFIX = "data:image/png;base64,";
    // JavaFX 工具包是否已启动
    private static boolean fxStarted;

    @BeforeAll
    static void startToolkit() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
            fxStarted = true;
        } catch (IllegalStateException alreadyStarted) {
            // 同一 JVM 中工具包已由其他测试启动
            fxStarted = true;
            latch.countDown();
        }
        if (!latch.await(15, TimeUnit.SECONDS)) {
            throw new IllegalStateException("JavaFX toolkit startup timed out");
        }
        Platform.setImplicitExit(false);
    }

    @AfterAll
    static void stopToolkit() {
        if (fxStarted) {
            Platform.exit();
        }
    }

    @Test
    void getBase64ReturnsPngDataUri() throws Exception {
        String base64 = runOnFxThread(() -> {
            GBufferedImageFx image = new GBufferedImageFx(4, 3);
            GGraphics2D graphics = image.createGraphics();
            graphics.setColor(GColor.RED);
            graphics.fillRect(0, 0, 4, 3);
            return image.getBase64();
        });
        assertNotNull(base64);
        assertTrue(base64.startsWith(PNG_DATA_URI_PREFIX), "应包含 PNG data URI 前缀");
        byte[] png = Base64.getDecoder().decode(base64.substring(PNG_DATA_URI_PREFIX.length()));
        assertTrue(png.length > 8, "PNG 字节不应为空");
        assertEquals((byte) 0x89, png[0]);
        assertEquals((byte) 0x50, png[1]);
        assertEquals((byte) 0x4E, png[2]);
        assertEquals((byte) 0x47, png[3]);
    }

    private static String runOnFxThread(Callable<String> task) throws Exception {
        AtomicReference<String> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable t) {
                error.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(10, TimeUnit.SECONDS), "等待 JavaFX 线程超时");
        Throwable failure = error.get();
        if (failure != null) {
            if (failure instanceof Exception exception) {
                throw exception;
            }
            throw new IllegalStateException(failure);
        }
        return result.get();
    }
}
