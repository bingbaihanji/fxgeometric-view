package com.bingbaihanji.gfv.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.kernel.kernelND.GeoElementND;
import com.bingbaihanji.geo.common.util.LaTeXCache;
import com.bingbaihanji.geo.common.util.debug.Log;
import com.bingbaihanji.geo.common.factories.LaTeXFactory;
import com.bingbaihanji.geo.javafx.awt.GFontFx;
import com.bingbaihanji.gfv.GfvApp;
import com.bingbaihanji.gfv.euclidian.DrawEquationFx;
import com.bingbaihanji.gfv.gui.algebra.LatexRenderer;
import com.himamis.retex.renderer.javafx.FactoryProviderJavaFx;
import com.himamis.retex.renderer.javafx.IconHelperFx;
import com.himamis.retex.renderer.javafx.graphics.ImageFx;
import com.himamis.retex.renderer.share.TeXConstants;
import com.himamis.retex.renderer.share.TeXFont;
import com.himamis.retex.renderer.share.TeXFormula;
import com.himamis.retex.renderer.share.TeXIcon;
import com.himamis.retex.renderer.share.cache.JLaTeXMathCache;
import com.himamis.retex.renderer.share.platform.FactoryProvider;
import com.himamis.retex.renderer.share.platform.font.FontFactory;
import com.himamis.retex.renderer.share.platform.graphics.GraphicsFactory;
import com.himamis.retex.renderer.share.platform.graphics.Image;
import com.himamis.retex.renderer.share.platform.graphics.Insets;
import com.itextpdf.text.pdf.PdfDictionary;
import com.itextpdf.text.pdf.PdfName;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PRStream;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;

/**
 * JavaFX LaTeX 导出集成回归测试: 验证导出 SVG/PDF/PNG 内嵌公式图像, 缓存键区分, 线程降级与 Label 回退.
 */
class GfvLatexExportIntegrationTest {

    // 同一 JVM 内复用 JavaFX 工具包, 测试结束后不调用 Platform.exit 以免影响后续测试类
    private static GfvApp sharedApp;

    // 保存测试前的日志器, 避免 MinimalGfvApp 构造安装的日志器影响后续测试类
    private static Log previousLogger;

    @BeforeAll
    static void startToolkitAndApp() throws Exception {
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
        previousLogger = Log.getLogger();
        sharedApp = runOnFx(MinimalGfvApp::new);
    }

    @AfterAll
    static void restoreLogger() {
        Log.setLogger(previousLogger);
    }

    @Test
    void drawEquationEmbedsPngImagesIntoVectorExportsOffFxThread() throws Exception {
        DrawEquationFx drawEquation = new DrawEquationFx();
        drawEquation.checkFirstCall();
        assertTrue(FactoryProvider.getInstance() instanceof FactoryProviderJavaFx,
                "FactoryProvider 应为 JavaFX 实现");
        GFont font = new GFontFx("SansSerif", GFont.PLAIN, 14);

        GfvSvgGraphics2D svg = new GfvSvgGraphics2D(240, 90);
        GDimension svgDimension = drawEquation.drawEquation(null, null, svg, 10, 50,
                "x^2+\\frac{1}{2}", font, false, GColor.BLACK, GColor.WHITE, true, false, null);
        assertNotNull(svgDimension);
        assertTrue(svgDimension.getWidth() > 0 && svgDimension.getHeight() > 0,
                "公式渲染尺寸应大于 0");
        String svgText = svg.toSvg();
        assertTrue(svgText.contains("<svg"), "应输出 SVG 文档");
        assertTrue(svgText.contains("<image"), "SVG 应包含公式图像元素");
        String svgPrefix = "data:image/png;base64,";
        int marker = svgText.indexOf(svgPrefix);
        assertTrue(marker >= 0, "SVG 公式图像应为 PNG data URI");
        int start = marker + svgPrefix.length();
        int end = svgText.indexOf('"', start);
        assertTrue(end > start, "SVG 图像 data URI 应完整闭合");
        byte[] svgPng = Base64.getDecoder().decode(svgText.substring(start, end));
        assertPngNonEmpty(svgPng, "SVG 嵌入公式 PNG");
        assertTrue(svgText.contains("viewBox"), "SVG 应包含视口信息");

        ByteArrayOutputStream pdfOut = new ByteArrayOutputStream();
        GfvPdfGraphics2D pdf = new GfvPdfGraphics2D(240, 90, pdfOut);
        GDimension pdfDimension = drawEquation.drawEquation(null, null, pdf, 10, 50,
                "\\sqrt{a^2+b^2}", font, false, GColor.BLACK, GColor.WHITE, true, false, null);
        assertNotNull(pdfDimension);
        assertTrue(pdfDimension.getWidth() > 0 && pdfDimension.getHeight() > 0,
                "PDF 导出公式渲染尺寸应大于 0");
        pdf.finish();
        byte[] pdfBytes = pdfOut.toByteArray();
        String header = new String(pdfBytes, 0, Math.min(8, pdfBytes.length),
                StandardCharsets.ISO_8859_1);
        assertTrue(header.startsWith("%PDF-"), "应输出 PDF 文件头");
        PdfReader reader = new PdfReader(pdfBytes);
        try {
            String content = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
            assertTrue(hasOperator(content, "Do"), "PDF 内容流应包含图像绘制操作");
            PdfDictionary page = reader.getPageN(1);
            PdfDictionary resources = (PdfDictionary) PdfReader.getPdfObject(
                    page.get(PdfName.RESOURCES));
            assertNotNull(resources, "PDF 页面应包含资源字典");
            PdfDictionary xobjects = (PdfDictionary) PdfReader.getPdfObject(
                    resources.get(PdfName.XOBJECT));
            assertNotNull(xobjects, "PDF 页面应包含 XObject 字典");
            boolean hasImage = false;
            for (PdfName key : xobjects.getKeys()) {
                PdfDictionary image = (PdfDictionary) PdfReader.getPdfObject(xobjects.get(key));
                if (image != null && PdfName.IMAGE.equals(image.getAsName(PdfName.SUBTYPE))) {
                    byte[] imageData = PdfReader.getStreamBytes((PRStream) image);
                    if (imageData != null && imageData.length > 0) {
                        hasImage = true;
                    }
                }
            }
            assertTrue(hasImage, "PDF 应包含非空图像 XObject");
        } finally {
            reader.close();
        }

        // PNG 导出通道: 纯 Java PNG 编码器直接编码 JavaFX 渲染结果, 不依赖 AWT/ImageIO
        TeXIcon icon = new TeXFormula("y=x^2").createTeXIcon(TeXConstants.STYLE_DISPLAY, 20);
        icon.setInsets(new Insets(1, 1, 1, 1));
        WritableImage rendered = IconHelperFx.renderIconImage(icon, GColor.BLACK);
        assertNotNull(rendered, "JavaFX 公式渲染图像不应为空");
        byte[] pngBytes = GfvExportService.toPngBytes(rendered);
        assertPngNonEmpty(pngBytes, "PNG 导出公式图像");
    }

    @Test
    void measureEquationMatchesRenderedDimensionAndHandlesNullInputs() {
        DrawEquationFx drawEquation = new DrawEquationFx();
        drawEquation.checkFirstCall();
        GFont font = new GFontFx("SansSerif", GFont.PLAIN, 14);
        GDimension measured = drawEquation.measureEquation(null, "x^2+1", font, false);
        assertNotNull(measured);
        assertTrue(measured.getWidth() > 0 && measured.getHeight() > 0, "测量尺寸应大于 0");

        GfvSvgGraphics2D svg = new GfvSvgGraphics2D(200, 80);
        GDimension drawn = drawEquation.drawEquation(null, null, svg, 0, 0,
                "x^2+1", font, false, GColor.BLACK, GColor.WHITE, true, false, null);
        assertEquals(measured.getWidth(), drawn.getWidth(), "测量宽度应与渲染一致");
        assertEquals(measured.getHeight(), drawn.getHeight(), "测量高度应与渲染一致");

        GDimension nullText = drawEquation.measureEquation(null, null, font, false);
        assertEquals(0, nullText.getWidth(), "空文本应降级为 0 宽度");
        assertEquals(0, nullText.getHeight(), "空文本应降级为 0 高度");
        GDimension nullFont = drawEquation.measureEquation(null, "x^2", null, false);
        assertEquals(0, nullFont.getWidth(), "空字体应降级为 0 宽度");
        GDimension invalidDraw = drawEquation.drawEquation(null, null, null, 0, 0,
                null, font, false, GColor.BLACK, GColor.WHITE, true, false, null);
        assertEquals(0, invalidDraw.getWidth(), "无效绘制参数应降级为 0 宽度");
        assertEquals(0, invalidDraw.getHeight(), "无效绘制参数应降级为 0 高度");
    }

    @Test
    void cachedDimensionsRespectColorSizeStyleGeoCacheAndPixelRatio() {
        DrawEquationFx drawEquation = new DrawEquationFx();
        drawEquation.checkFirstCall();
        GFont font14 = new GFontFx("SansSerif", GFont.PLAIN, 14);
        GFont font22 = new GFontFx("SansSerif", GFont.PLAIN, 22);
        int[] baseRet = new int[2];
        Image black = drawEquation.getCachedDimensions(
                "x^2+1", null, GColor.BLACK, font14, 0, baseRet);
        assertNotNull(black, "缓存公式图像不应为空");
        assertTrue(black instanceof ImageFx, "缓存图像应为 JavaFX retex Image");
        assertTrue(baseRet[0] > 0 && baseRet[1] > 0, "缓存尺寸应大于 0");
        assertEquals(baseRet[0], black.getWidth(), "图像宽度应与缓存尺寸一致");
        assertEquals(baseRet[1], black.getHeight(), "图像高度应与缓存尺寸一致");

        Image blackAgain = drawEquation.getCachedDimensions(
                "x^2+1", null, GColor.BLACK, font14, 0, new int[2]);
        assertSame(black, blackAgain, "相同参数应命中公式缓存");

        int[] redRet = new int[2];
        Image red = drawEquation.getCachedDimensions("x^2+1", null, GColor.RED, font14, 0, redRet);
        assertNotNull(red);
        assertNotSame(black, red, "颜色变化应区分缓存");
        assertTrue(maxRed(red) > maxRed(black), "红色公式图像应包含红色分量");

        int[] largeRet = new int[2];
        Image large = drawEquation.getCachedDimensions(
                "x^2+1", null, GColor.BLACK, font22, 0, largeRet);
        assertNotNull(large);
        assertNotSame(black, large, "字号变化应区分缓存");
        assertTrue(largeRet[0] > baseRet[0] || largeRet[1] > baseRet[1],
                "更大字号应产生更大尺寸");

        int[] boldRet = new int[2];
        Image boldImage = drawEquation.getCachedDimensions(
                "x^2+1", null, GColor.BLACK, font14, TeXFont.BOLD, boldRet);
        assertNotNull(boldImage);
        assertNotSame(black, boldImage, "粗体样式变化应区分缓存");

        assertNotNull(LaTeXFactory.getPrototype(), "应注册 JavaFX LaTeXCache 工厂");
        LaTeXCache cache = LaTeXFactory.getPrototype().newLaTeXCache();
        Object keyBlack = cache.getCachedLaTeXKey("x^2+1", 17, 0, GColor.BLACK);
        Object keyRed = cache.getCachedLaTeXKey("x^2+1", 17, 0, GColor.RED);
        Object keySize = cache.getCachedLaTeXKey("x^2+1", 25, 0, GColor.BLACK);
        Object keyStyle = cache.getCachedLaTeXKey("x^2+1", 17, TeXFont.BOLD, GColor.BLACK);
        assertNotNull(keyBlack);
        assertNotEquals(keyBlack, keyRed, "缓存键应包含颜色");
        assertNotEquals(keyBlack, keySize, "缓存键应包含字号");
        assertNotEquals(keyBlack, keyStyle, "缓存键应包含粗细体样式");

        RecordingLaTeXCache recording = new RecordingLaTeXCache();
        GeoElementND geo = createGeoProxy(recording);
        int[] geoRet = new int[2];
        Image geoImage = drawEquation.getCachedDimensions(
                "y=2x", geo, GColor.BLUE, font14, 0, geoRet);
        assertNotNull(geoImage, "带 GeoElement 缓存键的渲染不应为空");
        assertTrue(geoRet[0] > 0 && geoRet[1] > 0);
        assertEquals(1, recording.calls.size(), "应通过 GeoElement 的 LaTeXCache 获取缓存键");
        assertEquals("y=2x|17.0|0|" + GColor.BLUE.getARGB(), recording.calls.get(0),
                "缓存键参数应涵盖文本, 字号, 样式与颜色");

        DrawEquationFx ratioTwo = new DrawEquationFx() {
            @Override
            public double getPixelRatio() {
                return 2.0;
            }
        };
        ratioTwo.checkFirstCall();
        int[] ratioRet = new int[2];
        Image highResolution = ratioTwo.getCachedDimensions(
                "x^2+1", null, GColor.BLACK, font14, 0, ratioRet);
        assertNotNull(highResolution, "2x 像素比渲染不应为空");
        assertTrue(ratioRet[0] > 0);
        assertEquals(Math.round(ratioRet[0] * 2.0), highResolution.getWidth(),
                "2x 像素比图像宽度应按比例放大");
        JLaTeXMathCache.setPixelRatio(1.0);
        Image restored = drawEquation.getCachedDimensions(
                "x^2+1", null, GColor.BLACK, font14, 0, new int[2]);
        assertNotNull(restored);
        assertEquals(baseRet[0], restored.getWidth(), "恢复 1x 像素比后应重新生成 1x 图像");
    }

    @Test
    void checkFirstCallForcesJavaFxFactoryWhenOtherProviderPresent() {
        FactoryProvider stale = new FactoryProvider() {
            @Override
            protected FontFactory createFontFactory() {
                return null;
            }

            @Override
            protected GraphicsFactory createGraphicsFactory() {
                return null;
            }
        };
        FactoryProvider.setInstance(stale);
        DrawEquationFx drawEquation = new DrawEquationFx();
        drawEquation.checkFirstCall();
        assertTrue(FactoryProvider.getInstance() instanceof FactoryProviderJavaFx,
                "checkFirstCall 应强制替换为非 JavaFX 的工厂");
    }

    @Test
    void latexRendererRendersCachesAndFallsBackToLabel() throws Exception {
        Node node = runOnFx(() -> LatexRenderer.render(
                sharedApp, "x^2+1", 16, GColor.BLACK, false, false));
        assertNotNull(node, "公式节点不应为空");
        assertTrue(node instanceof ImageView, "渲染成功应返回 ImageView");
        javafx.scene.image.Image image = ((ImageView) node).getImage();
        assertNotNull(image, "ImageView 应包含公式图像");
        assertTrue(image.getWidth() > 0 && image.getHeight() > 0, "公式图像尺寸应大于 0");

        javafx.scene.image.Image first = LatexRenderer.renderImage(
                sharedApp, "x^2+1", 16, GColor.BLACK, false, false);
        javafx.scene.image.Image second = LatexRenderer.renderImage(
                sharedApp, "x^2+1", 16, GColor.BLACK, false, false);
        assertNotNull(first);
        assertSame(first, second, "相同参数应命中 LatexRenderer 缓存");

        javafx.scene.image.Image red = LatexRenderer.renderImage(
                sharedApp, "x^2+1", 16, GColor.RED, false, false);
        javafx.scene.image.Image large = LatexRenderer.renderImage(
                sharedApp, "x^2+1", 24, GColor.BLACK, false, false);
        javafx.scene.image.Image bold = LatexRenderer.renderImage(
                sharedApp, "x^2+1", 16, GColor.BLACK, true, false);
        javafx.scene.image.Image italic = LatexRenderer.renderImage(
                sharedApp, "x^2+1", 16, GColor.BLACK, false, true);
        assertNotNull(red);
        assertNotNull(large);
        assertNotNull(bold);
        assertNotNull(italic);
        assertNotSame(first, red, "颜色变化应区分 LatexRenderer 缓存");
        assertNotSame(first, large, "字号变化应区分 LatexRenderer 缓存");
        assertNotSame(first, bold, "粗体变化应区分 LatexRenderer 缓存");
        assertNotSame(first, italic, "斜体变化应区分 LatexRenderer 缓存");

        javafx.scene.image.Image offFxImage = LatexRenderer.renderImage(
                sharedApp, "\\sqrt{2}", 16, GColor.BLUE, false, false);
        assertNotNull(offFxImage, "非 FX 线程调用 LatexRenderer 应同步渲染成功");
        assertTrue(offFxImage.getWidth() > 0 && offFxImage.getHeight() > 0);

        Node fallback = LatexRenderer.render(sharedApp, "x^2+1", 16, null, false, false);
        assertTrue(fallback instanceof Label, "颜色参数无效时应降级为 Label 且不抛异常");
        assertEquals(LatexRenderer.toPlainText("x^2+1"), ((Label) fallback).getText());

        Node empty = runOnFx(() -> LatexRenderer.render(
                sharedApp, "", 16, GColor.BLACK, false, false));
        assertTrue(empty instanceof Label, "空公式应降级为 Label");

        Node nullAppFallback = LatexRenderer.render(null, "\\frac{1}{2}", 14, GColor.BLACK,
                false, false);
        assertTrue(nullAppFallback instanceof Label, "应用为空时也应降级为 Label 且不抛异常");
        assertNull(LatexRenderer.renderImage(null, "x^2", 14, GColor.BLACK, false, false));
        assertFalse(LatexRenderer.toPlainText("\\alpha+\\beta").isEmpty(),
                "纯文本降级内容不应为空");
    }

    private static void assertPngNonEmpty(byte[] data, String message) {
        assertNotNull(data, message + " 字节不应为空");
        assertTrue(data.length > 100, message + " 数据应非空");
        byte[] signature = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        assertTrue(data.length >= signature.length, message + " 长度应包含 PNG 文件头");
        for (int i = 0; i < signature.length; i++) {
            assertEquals(signature[i], data[i], message + " PNG 文件头字节不匹配");
        }
    }

    private static boolean hasOperator(String content, String operator) {
        for (String token : content.split("\\s+")) {
            if (token.equals(operator)) {
                return true;
            }
        }
        return false;
    }

    private static int maxRed(Image image) {
        if (!(image instanceof ImageFx imageFx)) {
            return 0;
        }
        int max = 0;
        for (int pixel : imageFx.getPixels()) {
            max = Math.max(max, (pixel >> 16) & 0xFF);
        }
        return max;
    }

    private static GeoElementND createGeoProxy(LaTeXCache cache) {
        return (GeoElementND) Proxy.newProxyInstance(
                GeoElementND.class.getClassLoader(),
                new Class<?>[] {GeoElementND.class},
                (proxy, method, args) -> {
                    if ("getLaTeXCache".equals(method.getName())) {
                        return cache;
                    }
                    if ("toString".equals(method.getName())) {
                        return "GeoElementProxy";
                    }
                    if ("hashCode".equals(method.getName())) {
                        return System.identityHashCode(proxy);
                    }
                    if ("equals".equals(method.getName())) {
                        return proxy == args[0];
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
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
        if (!latch.await(15, TimeUnit.SECONDS)) {
            throw new IllegalStateException("等待 FX 线程超时");
        }
        Throwable error = failure.get();
        if (error != null) {
            if (error instanceof Exception exception) {
                throw exception;
            }
            throw new IllegalStateException(error);
        }
        return result.get();
    }

    /**
     * 轻量 GfvApp 测试替身: 跳过 GUI 管理器初始化, 保留 DrawEquationFx 真实渲染路径.
     */
    private static final class MinimalGfvApp extends GfvApp {

        @Override
        protected void initGuiManager() {
            // 测试替身不初始化重量级 GUI, 其他流程保持真实实现
        }
    }

    /**
     * 记录调用参数的 LaTeXCache 测试桩.
     */
    private static final class RecordingLaTeXCache implements LaTeXCache {

        private final List<String> calls = new ArrayList<>();

        @Override
        public void remove() {
            calls.clear();
        }

        @Override
        public Object getCachedLaTeXKey(
                String content, double fontSize, int fontStyle, GColor color) {
            calls.add(content + "|" + fontSize + "|" + fontStyle + "|" + color.getARGB());
            return JLaTeXMathCache.getCachedTeXFormula(
                    content, TeXConstants.STYLE_DISPLAY, fontStyle, fontSize, 1, color);
        }
    }
}
