package com.himamis.retex.renderer.javafx;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GRectangle2D;

import com.himamis.retex.renderer.javafx.font.FontFactoryJavaFx;
import com.himamis.retex.renderer.javafx.font.FontFx;
import com.himamis.retex.renderer.javafx.font.FontRenderContextFx;
import com.himamis.retex.renderer.javafx.font.TextLayoutFx;
import com.himamis.retex.renderer.javafx.graphics.BasicStrokeFx;
import com.himamis.retex.renderer.javafx.graphics.FxRectangle2D;
import com.himamis.retex.renderer.javafx.graphics.Graphics2DInterfaceFx;
import com.himamis.retex.renderer.javafx.graphics.ImageFx;
import com.himamis.retex.renderer.share.TeXConstants;
import com.himamis.retex.renderer.share.TeXFormula;
import com.himamis.retex.renderer.share.TeXIcon;
import com.himamis.retex.renderer.share.platform.FactoryProvider;
import com.himamis.retex.renderer.share.platform.font.Font;
import com.himamis.retex.renderer.share.platform.font.TextLayout;
import com.himamis.retex.renderer.share.platform.graphics.Graphics2DInterface;
import com.himamis.retex.renderer.share.platform.graphics.Image;
import com.himamis.retex.renderer.share.platform.graphics.Insets;

import javafx.application.Platform;
import javafx.scene.image.WritableImage;

/**
 * JavaFX retex 渲染模块单元测试.
 */
class JavaFxRendererTest {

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
        FactoryProvider.setInstance(new FactoryProviderJavaFx());
    }

    @Test
    void rendersFormulaToImageWithPixels() throws Exception {
        ImageFx image = renderFormulaImage("x^2+1");
        assertTrue(image.getWidth() > 0, "公式图像宽度应大于 0");
        assertTrue(image.getHeight() > 0, "公式图像高度应大于 0");
        WritableImage writable = image.getWritableImage();
        assertNotNull(writable, "WritableImage 不应为空");
        assertTrue(writable.getWidth() > 0 && writable.getHeight() > 0, "快照尺寸应大于 0");
        int[] pixels = image.getPixels();
        int opaque = 0;
        for (int pixel : pixels) {
            if ((pixel >>> 24) != 0) {
                opaque++;
            }
        }
        assertTrue(opaque > 0, "公式图像应包含非透明像素");
    }

    @Test
    void rendersFormulaFromNonFxThreadSynchronously() {
        TeXFormula formula = new TeXFormula("\\frac{a}{b}");
        TeXIcon icon = formula.createTeXIcon(TeXConstants.STYLE_DISPLAY, 24);
        icon.setInsets(new Insets(2, 2, 2, 2));
        ImageFx image = IconHelperFx.renderIcon(icon, GColor.BLACK, icon.getIconWidth(), icon.getIconHeight());
        WritableImage writable = image.getWritableImage();
        assertTrue(writable.getWidth() > 0 && writable.getHeight() > 0, "非 FX 线程应可同步完成渲染");
    }

    @Test
    void graphicsSupportsTransformClipStrokeAndText() throws Exception {
        runOnFx(() -> {
            ImageFx image = new ImageFx(80, 60, Image.TYPE_INT_ARGB);
            Graphics2DInterfaceFx graphics = (Graphics2DInterfaceFx) image.createGraphics2D();
            graphics.setColor(GColor.RED);
            graphics.fillRect(5, 5, 20, 10);
            graphics.translate(30, 0);
            graphics.setColor(GColor.GREEN);
            graphics.fillRect(0, 5, 10, 10);
            graphics.translate(-30, 0);

            graphics.setColor(GColor.BLUE);
            graphics.setStroke(new BasicStrokeFx(2.0, GBasicStroke.CAP_BUTT, GBasicStroke.JOIN_MITER));
            graphics.draw(new FxRectangle2D(5, 30, 20, 10));

            graphics.setColor(GColor.BLACK);
            Font font = new FontFactoryJavaFx().createFont("SansSerif", Font.PLAIN, 18);
            graphics.setFont(font);
            graphics.drawChars(new char[] {'A'}, 0, 1, 45, 25);
            WritableImage rendered = image.getWritableImage();
            assertTrue(rendered != null, "绘制后应能生成快照");
            assertTrue(image.getPixelArgb(6, 6) != 0, "矩形填充应有像素");
            assertTrue(image.getPixelArgb(36, 6) != 0, "平移后的矩形填充应有像素");
            assertTrue(image.getPixelArgb(5, 30) != 0 || image.getPixelArgb(5, 31) != 0,
                    "描边矩形边界应有像素");
            assertTrue(countNonTransparent(image, 40, 5, 40, 35) > 0, "文本绘制应有像素");
            return null;
        });
    }

    @Test
    void graphicsClipRestrictsDrawing() throws Exception {
        runOnFx(() -> {
            ImageFx image = new ImageFx(60, 40, Image.TYPE_INT_ARGB);
            Graphics2DInterfaceFx graphics = (Graphics2DInterfaceFx) image.createGraphics2D();
            graphics.clipRect(0, 0, 30, 40);
            graphics.setColor(GColor.BLUE);
            graphics.fillRect(0, 0, 60, 40);
            image.getWritableImage();
            assertTrue(image.getPixelArgb(10, 10) != 0, "裁剪区域内应绘制");
            assertTrue(image.getPixelArgb(40, 20) == 0, "裁剪区域外不应绘制");
            graphics.clearClip();
            graphics.setColor(GColor.RED);
            graphics.fillRect(35, 10, 10, 10);
            image.getWritableImage();
            assertTrue(image.getPixelArgb(40, 15) != 0, "清除裁剪后应绘制");
            return null;
        });
    }

    @Test
    void nonFxThreadQueuedDrawingFlushesOnSnapshot() {
        ImageFx image = new ImageFx(24, 18, Image.TYPE_INT_ARGB);
        Graphics2DInterface graphics = image.createGraphics2D();
        graphics.setColor(GColor.RED);
        graphics.fillRect(0, 0, 24, 18);
        graphics.dispose();
        WritableImage writable = image.getWritableImage();
        assertTrue(writable.getWidth() >= 24 && writable.getHeight() >= 18, "非 FX 线程快照尺寸应正确");
        assertTrue(image.getPixelArgb(5, 5) != 0, "非 FX 线程排队的绘制应被同步执行");
    }

    @Test
    void fontFactoryMeasuresText() throws Exception {
        FontFactoryJavaFx factory = new FontFactoryJavaFx();
        Font font = factory.createFont("Serif", Font.PLAIN | Font.ITALIC, 20);
        assertNotNull(font, "字体不应为空");
        assertTrue(font instanceof FontFx, "字体应为 FontFx");
        assertTrue(font.getScale() > 0, "字体比例应大于 0");
        TextLayout layout = factory.createTextLayout(
                "Hello", font, new FontRenderContextFx(font));
        assertNotNull(layout, "文本布局不应为空");
        assertTrue(layout instanceof TextLayoutFx, "布局应为 TextLayoutFx");
        GRectangle2D bounds = layout.getBounds();
        assertNotNull(bounds, "文本边界不应为空");
        assertTrue(bounds.getWidth() > 0, "文本宽度应大于 0");
        assertTrue(bounds.getHeight() > 0, "文本高度应大于 0");
        Font loaded = factory.createFontLoader().loadFont("fonts/latin/jlm_cmr10.ttf");
        assertNotNull(loaded, "内置 TTF 字体应可加载");
        assertTrue(loaded instanceof FontFx, "内置字体应为 FontFx");
        assertTrue(!"Serif".equals(((FontFx) loaded).getFamily()), "内置 TTF 应实际加载成功而非系统字体降级");
    }

    private static ImageFx renderFormulaImage(String latex) {
        return runOnFx(() -> {
            TeXFormula formula = new TeXFormula(latex);
            TeXIcon icon = formula.createTeXIcon(TeXConstants.STYLE_DISPLAY, 24);
            icon.setInsets(new Insets(2, 2, 2, 2));
            int width = icon.getIconWidth();
            int height = icon.getIconHeight();
            return IconHelperFx.renderIcon(icon, GColor.BLACK, width, height);
        });
    }

    private static int countNonTransparent(ImageFx image, int x, int y, int width, int height) {
        int count = 0;
        for (int py = y; py < y + height; py++) {
            for (int px = x; px < x + width; px++) {
                if ((image.getPixelArgb(px, py) >>> 24) != 0) {
                    count++;
                }
            }
        }
        return count;
    }

    private static <T> T runOnFx(Callable<T> task) {
        if (Platform.isFxApplicationThread()) {
            try {
                return task.call();
            } catch (Exception error) {
                throw new IllegalStateException(error);
            }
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
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("等待 FX 线程超时");
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(error);
        }
        if (failure.get() != null) {
            throw new IllegalStateException(failure.get());
        }
        return result.get();
    }
}
