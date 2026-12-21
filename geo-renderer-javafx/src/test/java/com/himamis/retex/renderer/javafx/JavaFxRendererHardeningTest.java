package com.himamis.retex.renderer.javafx;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GColor;
import com.himamis.retex.renderer.javafx.font.FontFactoryJavaFx;
import com.himamis.retex.renderer.javafx.font.FontFx;
import com.himamis.retex.renderer.javafx.font.FontLoaderFx;
import com.himamis.retex.renderer.javafx.graphics.FxAffineTransform;
import com.himamis.retex.renderer.javafx.graphics.Graphics2DInterfaceFx;
import com.himamis.retex.renderer.javafx.graphics.ImageFx;
import com.himamis.retex.renderer.share.TeXConstants;
import com.himamis.retex.renderer.share.TeXFormula;
import com.himamis.retex.renderer.share.TeXIcon;
import com.himamis.retex.renderer.share.platform.FactoryProvider;
import com.himamis.retex.renderer.share.platform.font.Font;
import com.himamis.retex.renderer.share.platform.graphics.Graphics2DInterface;
import com.himamis.retex.renderer.share.platform.graphics.Image;
import com.himamis.retex.renderer.share.platform.graphics.Insets;

import javafx.application.Platform;
import javafx.scene.image.WritableImage;

/**
 * JavaFX retex 渲染加固回归测试: 覆盖线程调度降级, 图像缓存失效, 绘制边界, 字体缓存与并发渲染.
 */
class JavaFxRendererHardeningTest {

    @BeforeAll
    static void startToolkit() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyStarted) {
            latch.countDown();
        }
        if (!latch.await(15, TimeUnit.SECONDS)) {
            throw new IllegalStateException("JavaFX toolkit startup timed out");
        }
        Platform.setImplicitExit(false);
        if (!(FactoryProvider.getInstance() instanceof FactoryProviderJavaFx)) {
            FactoryProvider.setInstance(new FactoryProviderJavaFx());
        }
    }

    @Test
    void fxPlatformDispatchesAndExecutesOnFxThread() throws Exception {
        assertTrue(FxPlatform.callOnFx(Platform::isFxApplicationThread, false),
                "非 FX 线程调用应同步派发到 FX 线程");
        assertEquals("value", FxPlatform.callOnFx(() -> "value", "fallback"));
        runOnFx(() -> {
            assertTrue(FxPlatform.isFxThread(), "FX 线程应识别为 FX 线程");
            assertEquals("direct", FxPlatform.callOnFx(() -> "direct", "fallback"));
            return null;
        });
        AtomicBoolean ran = new AtomicBoolean(false);
        AtomicBoolean onFx = new AtomicBoolean(false);
        FxPlatform.runOnFx(() -> {
            ran.set(true);
            onFx.set(Platform.isFxApplicationThread());
        });
        assertTrue(ran.get(), "runOnFx 应同步等待任务完成");
        assertTrue(onFx.get(), "runOnFx 任务应在 FX 线程执行");
    }

    @Test
    void callOnFxDegradesOnExceptionTimeoutAndInterrupt() throws Exception {
        assertEquals("fallback", FxPlatform.callOnFx(() -> {
            throw new IllegalStateException("渲染异常");
        }, "fallback"), "任务异常时应返回降级值");

        CountDownLatch blockerEntered = new CountDownLatch(1);
        CountDownLatch releaseBlocker = new CountDownLatch(1);
        Platform.runLater(() -> {
            blockerEntered.countDown();
            try {
                releaseBlocker.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
        });
        try {
            assertTrue(blockerEntered.await(5, TimeUnit.SECONDS), "阻塞 FX 线程任务应启动");
            AtomicBoolean timedOutTaskRan = new AtomicBoolean(false);
            long start = System.nanoTime();
            String result = FxPlatform.callOnFx(() -> {
                timedOutTaskRan.set(true);
                return "late";
            }, "fallback", 100L);
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            assertEquals("fallback", result, "FX 线程繁忙超时应返回降级值");
            assertTrue(elapsedMillis < 2000L, "超时降级不应长时间阻塞, elapsed=" + elapsedMillis);
            releaseBlocker.countDown();
            assertEquals("ready", FxPlatform.callOnFx(() -> "ready", "timeout", 3000L),
                    "阻塞解除后 FX 线程应恢复可用");
            assertFalse(timedOutTaskRan.get(), "调用方超时后排队任务不应延迟执行");
        } finally {
            releaseBlocker.countDown();
        }

        Thread.currentThread().interrupt();
        try {
            assertEquals("fallback", FxPlatform.callOnFx(() -> "interrupted-value", "fallback", 1000L),
                    "等待被中断时应返回降级值");
        } finally {
            Thread.interrupted();
        }
        assertEquals("ok", FxPlatform.callOnFx(() -> "ok", "bad", 3000L));
    }

    @Test
    void iconRenderingHandlesNullIconAndOffFxThreadRendering() {
        ImageFx empty = IconHelperFx.renderIcon(null, GColor.BLACK);
        assertEquals(1, empty.getWidth(), "空图标应返回 1x1 降级图像");
        assertEquals(1, empty.getHeight());
        assertArrayEquals(new int[] {0}, empty.getPixels(), "空图标图像应完全透明");
        assertNotNull(IconHelperFx.renderIconImage(null, GColor.BLACK));

        TeXIcon icon = new TeXFormula("a^2+b^2=c^2")
                .createTeXIcon(TeXConstants.STYLE_DISPLAY, 20);
        icon.setInsets(new Insets(1, 1, 1, 1));
        ImageFx rendered = IconHelperFx.renderIcon(icon, GColor.BLUE,
                icon.getIconWidth(), icon.getIconHeight());
        assertTrue(rendered.getWidth() > 0 && rendered.getHeight() > 0, "非 FX 线程应可渲染公式");
        assertTrue(countNonTransparent(rendered) > 0, "渲染结果应包含可见像素");
        IconHelperFx.paintIcon(null, GColor.BLACK, null, 0, 0);
    }

    @Test
    void imageFxClampsDimensionsAndRefreshesSnapshotAfterDrawing() throws Exception {
        ImageFx clamped = new ImageFx(0, -4, Image.TYPE_INT_ARGB);
        assertEquals(1, clamped.getWidth(), "非法尺寸应钳制为 1");
        assertEquals(1, clamped.getHeight());
        assertEquals(0, clamped.getPixelArgb(-1, -1), "越界像素应返回 0");
        assertEquals(0, clamped.getPixelArgb(5, 5), "越界像素应返回 0");

        runOnFx(() -> {
            ImageFx image = new ImageFx(30, 20, Image.TYPE_INT_ARGB);
            Graphics2DInterfaceFx graphics = (Graphics2DInterfaceFx) image.createGraphics2D();
            graphics.setColor(GColor.RED);
            graphics.fillRect(0, 0, 10, 10);
            WritableImage first = image.getWritableImage();
            assertNotNull(first);
            int before = image.getPixelArgb(5, 5);
            assertTrue(before != 0, "首次绘制应有像素");

            graphics.setColor(GColor.BLUE);
            graphics.fillRect(15, 5, 10, 10);
            WritableImage second = image.getWritableImage();
            assertNotNull(second);
            assertNotSame(first, second, "新增绘制后应生成新快照");
            assertEquals(before, image.getPixelArgb(5, 5), "既有像素应保留");
            assertTrue(image.getPixelArgb(18, 8) != 0, "新增绘制应有像素");
            assertEquals(30 * 20, image.getPixels().length, "像素数组长度应与图像尺寸一致");

            int beforeDispose = image.getPixelArgb(18, 8);
            graphics.dispose();
            graphics.setColor(GColor.GREEN);
            graphics.fillRect(0, 0, 30, 20);
            image.getWritableImage();
            assertEquals(beforeDispose, image.getPixelArgb(18, 8), "dispose 后绘制应被忽略");
            return null;
        });
    }

    @Test
    void imageFxInitialImageIsAppliedOnNextSnapshot() throws Exception {
        runOnFx(() -> {
            ImageFx source = new ImageFx(8, 8, Image.TYPE_INT_ARGB);
            Graphics2DInterface sg = source.createGraphics2D();
            sg.setColor(GColor.RED);
            sg.fillRect(0, 0, 8, 8);
            sg.dispose();
            WritableImage sourceImage = source.getWritableImage();
            assertNotNull(sourceImage);

            ImageFx target = new ImageFx(16, 16, Image.TYPE_INT_ARGB);
            target.setInitialImage(sourceImage);
            WritableImage snapshot = target.getWritableImage();
            assertNotNull(snapshot);
            assertTrue(target.getPixelArgb(4, 4) != 0, "初始图像应被绘制到目标画布");
            assertTrue(target.getPixelArgb(12, 12) == 0, "初始图像未覆盖区域应保持透明");
            return null;
        });
    }

    @Test
    void graphicsTransformStackClipAlphaAndImageDrawing() throws Exception {
        runOnFx(() -> {
            ImageFx image = new ImageFx(80, 60, Image.TYPE_INT_ARGB);
            Graphics2DInterfaceFx graphics = (Graphics2DInterfaceFx) image.createGraphics2D();
            graphics.setColor(null);
            assertEquals(GColor.BLACK, graphics.getColor(), "空颜色应降级为黑色");
            assertNotNull(graphics.getFont(), "默认字体不应为空");
            assertNotNull(graphics.getStroke(), "默认描边不应为空");
            assertEquals(1.0, graphics.getAlpha(), 1e-9);

            graphics.setAlpha(2.0);
            assertEquals(1.0, graphics.getAlpha(), 1e-9, "透明度上限应钳制为 1");
            graphics.setAlpha(-1.0);
            assertEquals(0.0, graphics.getAlpha(), 1e-9, "透明度下限应钳制为 0");
            graphics.setAlpha(1.0);

            graphics.translate(10, 10);
            GAffineTransform saved = graphics.getTransform();
            graphics.saveTransform();
            graphics.translate(20, 0);
            graphics.setColor(GColor.RED);
            graphics.fillRect(0, 0, 10, 10);
            graphics.restoreTransform();
            assertFalse(saved.isIdentity(), "平移后的变换副本不应为单位矩阵");
            assertEquals(10.0, graphics.getTransform().getTranslateX(), 1e-9);
            assertEquals(10.0, graphics.getTransform().getTranslateY(), 1e-9);
            graphics.fillRect(0, 0, 5, 5);

            graphics.saveTransform();
            graphics.translate(-10, -10);
            graphics.clipRect(0, 0, 20, 60);
            graphics.restoreTransform();
            graphics.setColor(GColor.BLUE);
            graphics.fillRect(0, 10, 80, 10);
            graphics.clearClip();
            graphics.fillRect(60, 10, 10, 10);
            image.getWritableImage();

            assertTrue(image.getPixelArgb(35, 15) != 0, "平移后的矩形应有像素");
            assertTrue(image.getPixelArgb(12, 12) != 0, "恢复变换后的矩形应有像素");
            assertTrue(image.getPixelArgb(15, 22) != 0, "裁剪区域内应绘制");
            assertTrue(image.getPixelArgb(35, 22) == 0, "裁剪区域外不应绘制");
            assertTrue(image.getPixelArgb(75, 25) != 0, "清除裁剪后应恢复绘制");

            ImageFx source = new ImageFx(10, 10, Image.TYPE_INT_ARGB);
            Graphics2DInterface sourceGraphics = source.createGraphics2D();
            sourceGraphics.setColor(GColor.GREEN);
            sourceGraphics.fillRect(0, 0, 10, 10);
            sourceGraphics.dispose();
            ImageFx target = new ImageFx(60, 40, Image.TYPE_INT_ARGB);
            Graphics2DInterfaceFx targetGraphics = (Graphics2DInterfaceFx) target.createGraphics2D();
            targetGraphics.drawImage(null, 0, 0);
            targetGraphics.drawImage(source, 5, 5);
            targetGraphics.drawImage(source, (GAffineTransform) null);
            FxAffineTransform translate = new FxAffineTransform();
            translate.translate(25, 5);
            targetGraphics.drawImage(source, translate);
            target.getWritableImage();
            assertTrue(target.getPixelArgb(6, 6) != 0, "drawImage 应绘制源图像");
            assertTrue(target.getPixelArgb(26, 6) != 0, "带仿射变换的 drawImage 应绘制源图像");
            assertTrue(target.getPixelArgb(50, 30) == 0, "未绘制区域应保持透明");

            Graphics2DInterface extra = image.createGraphics2D();
            extra.drawChars(null, 0, 1, 0, 0);
            extra.drawChars(new char[] {'A'}, -1, 1, 0, 0);
            extra.drawChars(new char[] {'A'}, 0, 2, 0, 0);
            extra.drawChars(new char[] {'A'}, 0, 0, 0, 0);
            extra.drawArc(0, 0, 10, 10, 0, 90);
            extra.fillArc(2, 2, 8, 8, 0, 180);
            extra.dispose();
            image.getWritableImage();
            return null;
        });
    }

    @Test
    void graphicsTextColorAndSizeProduceDistinctOutput() throws Exception {
        ImageFx small = renderTextImage("x", 12, GColor.BLACK);
        ImageFx large = renderTextImage("x", 30, GColor.BLACK);
        ImageFx red = renderTextImage("x", 20, GColor.RED);
        ImageFx blue = renderTextImage("x", 20, GColor.BLUE);
        assertTrue(countNonTransparent(large) > countNonTransparent(small),
                "更大字号应绘制更多像素");
        assertTrue(maxRed(red) > maxGreen(red), "红色文本图片应偏红");
        assertTrue(maxBlue(blue) > maxRed(blue), "蓝色文本图片应偏蓝");
    }

    @Test
    void fontLoaderCachesFontsAndDistinguishesStyleSize() throws Exception {
        FontFactoryJavaFx factory = new FontFactoryJavaFx();
        assertSame(factory.createFontLoader(), factory.createFontLoader(),
                "字体工厂应复用同一加载器实例");
        FontLoaderFx loader = new FontLoaderFx();
        Font first = loader.loadFont("fonts/latin/jlm_cmr10.ttf");
        Font second = loader.loadFont("fonts/latin/jlm_cmr10.ttf");
        assertSame(first, second, "重复加载同一字体应命中缓存");
        assertTrue(first instanceof FontFx, "内置字体应返回 FontFx");
        Font fallbackFirst = loader.loadFont("font/not-exists.ttf");
        Font fallbackSecond = loader.loadFont("font/not-exists.ttf");
        assertSame(fallbackFirst, fallbackSecond, "缺失字体降级实例也应缓存");

        FontFx serif = (FontFx) factory.createFont("Serif", Font.PLAIN, 16);
        FontFx serifSame = (FontFx) factory.createFont("Serif", Font.PLAIN, 16);
        FontFx sansBold = (FontFx) factory.createFont("SansSerif", Font.BOLD, 16);
        FontFx serifLarge = (FontFx) factory.createFont("Serif", Font.PLAIN, 24);
        FontFx serifItalic = (FontFx) factory.createFont("Serif", Font.ITALIC, 16);
        assertTrue(serif.isEqual(serifSame), "相同字体参数应相等");
        assertFalse(serif.isEqual(sansBold), "字族与粗体变化不应视为相等");
        assertFalse(serif.isEqual(serifLarge), "字号变化不应视为相等");
        assertFalse(serif.isEqual(serifItalic), "斜体变化不应视为相等");
        FontFx derived = (FontFx) serif.deriveFont(Font.BOLD | Font.ITALIC);
        assertFalse(derived.isEqual(serif), "派生粗斜体应不同于原字体");
        assertEquals(serif.getFamily(), derived.getFamily(), "派生字体应保留字族");
        assertEquals(serif.getSize(), derived.getSize(), 1e-6, "派生字体应保留字号");
        FontFx derivedAgain = (FontFx) serif.deriveFont(Font.BOLD | Font.ITALIC);
        assertTrue(derived.isEqual(derivedAgain), "相同派生字体应相等");
    }

    @Test
    void fontLoaderConcurrentLoadsShareCachedInstance() throws Exception {
        FontLoaderFx loader = new FontLoaderFx();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Font>> futures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return loader.loadFont("fonts/latin/jlm_cmr10.ttf");
                }));
            }
            start.countDown();
            Font expected = futures.get(0).get(15, TimeUnit.SECONDS);
            assertNotNull(expected);
            for (Future<Font> future : futures) {
                assertSame(expected, future.get(15, TimeUnit.SECONDS),
                        "并发加载同一字体应返回同一缓存实例");
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void concurrentIconRenderingIsSerializedOnFxThread() throws Exception {
        TeXFormula formula = new TeXFormula("\\sum_{i=1}^{n} i^2");
        TeXIcon icon = formula.createTeXIcon(TeXConstants.STYLE_DISPLAY, 18);
        icon.setInsets(new Insets(1, 1, 1, 1));
        int width = icon.getIconWidth();
        int height = icon.getIconHeight();
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<ImageFx>> futures = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    ImageFx image = IconHelperFx.renderIcon(icon, GColor.BLACK, width, height);
                    assertNotNull(image.getWritableImage());
                    return image;
                }));
            }
            start.countDown();
            for (Future<ImageFx> future : futures) {
                ImageFx image = future.get(20, TimeUnit.SECONDS);
                assertNotNull(image);
                assertEquals(width, image.getWidth());
                assertEquals(height, image.getHeight());
                assertTrue(countNonTransparent(image) > 0, "并发渲染结果应包含可见像素");
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static ImageFx renderTextImage(String text, int fontSize, GColor color) throws Exception {
        return runOnFx(() -> {
            ImageFx image = new ImageFx(64, 48, Image.TYPE_INT_ARGB);
            Graphics2DInterfaceFx graphics = (Graphics2DInterfaceFx) image.createGraphics2D();
            graphics.setColor(color);
            graphics.setFont(new FontFactoryJavaFx().createFont("SansSerif", Font.PLAIN, fontSize));
            graphics.drawString(text, 4, 36);
            graphics.dispose();
            image.getWritableImage();
            return image;
        });
    }

    private static int countNonTransparent(ImageFx image) {
        int count = 0;
        for (int pixel : image.getPixels()) {
            if ((pixel >>> 24) != 0) {
                count++;
            }
        }
        return count;
    }

    private static int maxRed(ImageFx image) {
        int max = 0;
        for (int pixel : image.getPixels()) {
            max = Math.max(max, (pixel >> 16) & 0xFF);
        }
        return max;
    }

    private static int maxGreen(ImageFx image) {
        int max = 0;
        for (int pixel : image.getPixels()) {
            max = Math.max(max, (pixel >> 8) & 0xFF);
        }
        return max;
    }

    private static int maxBlue(ImageFx image) {
        int max = 0;
        for (int pixel : image.getPixels()) {
            max = Math.max(max, pixel & 0xFF);
        }
        return max;
    }

    private static <T> T runOnFx(Callable<T> task) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return task.call();
        }
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("等待 FX 线程超时");
        }
        if (failure.get() != null) {
            Throwable error = failure.get();
            if (error instanceof Exception exception) {
                throw exception;
            }
            throw new IllegalStateException(error);
        }
        return result.get();
    }
}
