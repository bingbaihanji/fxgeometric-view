package com.bingbaihanji.gfv.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.javafx.awt.GFontFx;
import com.bingbaihanji.geo.javafx.awt.GGeneralPathFx;
import com.bingbaihanji.gfv.euclidian.DrawEquationFx;
import com.himamis.retex.renderer.javafx.FactoryProviderJavaFx;
import com.himamis.retex.renderer.javafx.font.FontFx;
import com.himamis.retex.renderer.share.platform.FactoryProvider;
import com.itextpdf.text.pdf.PdfDictionary;
import com.itextpdf.text.pdf.PdfName;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.PRStream;

import javafx.application.Platform;

/**
 * LaTeX 公式矢量导出测试: 覆盖常见公式 SVG/PDF 矢量路径, 颜色透明度, 不支持字体回退图像与 TrueType 轮廓解析.
 */
class GfvLatexVectorExportTest {

    // 同一 JVM 内复用 JavaFX 工具包, 测试结束后不调用 Platform.exit 以免影响后续测试类
    @BeforeAll
    static void startToolkit() throws Exception {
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
    void commonFormulasExportAsVectorPaths() throws Exception {
        DrawEquationFx drawEquation = new DrawEquationFx();
        drawEquation.checkFirstCall();
        GFont font = new GFontFx("SansSerif", GFont.PLAIN, 14);
        String[] formulas = {
            "x^2+\\frac{1}{2}",
            "\\sqrt{a^2+b^2}",
            "\\alpha+\\beta",
            "\\frac{a_1+b_2^3}{\\sqrt{x^2+y^2}}+x_i^n"
        };
        for (String formula : formulas) {
            GfvSvgGraphics2D svg = new GfvSvgGraphics2D(480, 140);
            GDimension svgDimension = drawEquation.drawEquation(null, null, svg, 12, 80,
                    formula, font, false, GColor.BLACK, GColor.WHITE, true, false, null);
            assertNotNull(svgDimension, formula + " SVG 尺寸不应为空");
            assertTrue(svgDimension.getWidth() > 0 && svgDimension.getHeight() > 0,
                    formula + " SVG 尺寸应大于 0");
            String svgText = svg.toSvg();
            assertTrue(svgText.contains("<path"), formula + " SVG 应包含矢量路径");
            assertFalse(svgText.contains("<image"), formula + " SVG 不应包含图像元素");
            assertFalse(svgText.contains("data:image/"), formula + " SVG 不应包含图像数据 URI");
            List<String> pathData = extractSvgPathData(svgText);
            assertFalse(pathData.isEmpty(), formula + " SVG 应包含至少一条路径");
            boolean hasMove = false;
            boolean hasLineOrCurve = false;
            int commandCount = 0;
            for (String data : pathData) {
                for (int i = 0; i < data.length(); i++) {
                    char command = data.charAt(i);
                    switch (command) {
                        case 'M':
                            hasMove = true;
                            commandCount++;
                            break;
                        case 'L':
                        case 'Q':
                        case 'C':
                            hasLineOrCurve = true;
                            commandCount++;
                            break;
                        case 'Z':
                            commandCount++;
                            break;
                        default:
                            break;
                    }
                }
            }
            assertTrue(hasMove, formula + " 路径应包含 M 命令");
            assertTrue(hasLineOrCurve, formula + " 路径应包含直线或曲线命令");
            assertTrue(commandCount >= 8, formula + " 路径命令数量应合理, 实际=" + commandCount);

            ByteArrayOutputStream pdfOut = new ByteArrayOutputStream();
            GfvPdfGraphics2D pdf = new GfvPdfGraphics2D(480, 140, pdfOut);
            GDimension pdfDimension = drawEquation.drawEquation(null, null, pdf, 12, 80,
                    formula, font, false, GColor.BLACK, GColor.WHITE, true, false, null);
            assertNotNull(pdfDimension, formula + " PDF 尺寸不应为空");
            assertTrue(pdfDimension.getWidth() > 0 && pdfDimension.getHeight() > 0,
                    formula + " PDF 尺寸应大于 0");
            pdf.finish();
            byte[] pdfBytes = pdfOut.toByteArray();
            String header = new String(pdfBytes, 0, Math.min(8, pdfBytes.length),
                    StandardCharsets.ISO_8859_1);
            assertTrue(header.startsWith("%PDF-"), formula + " 应输出 PDF 文件头");
            PdfReader reader = new PdfReader(pdfBytes);
            try {
                String content = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
                assertTrue(hasOperator(content, "m"), formula + " PDF 应包含路径移动操作");
                assertTrue(hasOperator(content, "f"), formula + " PDF 应包含路径填充操作");
                assertFalse(hasOperator(content, "Do"), formula + " PDF 不应包含图像绘制操作");
                assertNoImageXObject(reader, formula + " PDF 不应包含图像 XObject");
            } finally {
                reader.close();
            }
        }
    }

    @Test
    void alphaColorIsPreservedInVectorExports() throws Exception {
        DrawEquationFx drawEquation = new DrawEquationFx();
        drawEquation.checkFirstCall();
        GFont font = new GFontFx("SansSerif", GFont.PLAIN, 16);
        GColor translucentRed = GColor.newColor(255, 0, 0, 128);

        GfvSvgGraphics2D svg = new GfvSvgGraphics2D(320, 100);
        GDimension svgDimension = drawEquation.drawEquation(null, null, svg, 10, 60,
                "x^2+1", font, false, translucentRed, GColor.WHITE, true, false, null);
        assertTrue(svgDimension.getWidth() > 0 && svgDimension.getHeight() > 0);
        String svgText = svg.toSvg();
        assertTrue(svgText.contains("<path"), "SVG 应包含公式矢量路径");
        assertTrue(svgText.contains("fill=\"#ff0000\""), "SVG 公式填充色应为红色");
        assertTrue(svgText.contains("fill-opacity=\"0.502\""), "SVG 公式应保留颜色透明度");
        assertFalse(svgText.contains("<image"), "SVG 公式不应包含图像元素");

        ByteArrayOutputStream pdfOut = new ByteArrayOutputStream();
        GfvPdfGraphics2D pdf = new GfvPdfGraphics2D(320, 100, pdfOut);
        GDimension pdfDimension = drawEquation.drawEquation(null, null, pdf, 10, 60,
                "x^2+1", font, false, translucentRed, GColor.WHITE, true, false, null);
        assertTrue(pdfDimension.getWidth() > 0 && pdfDimension.getHeight() > 0);
        pdf.finish();
        PdfReader reader = new PdfReader(pdfOut.toByteArray());
        try {
            String content = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
            assertTrue(hasOperator(content, "rg"), "PDF 应设置 RGB 填充颜色");
            assertTrue(hasOperator(content, "gs"), "PDF 应设置透明度图形状态");
            assertTrue(hasOperator(content, "f"), "PDF 应包含路径填充操作");
            assertFalse(hasOperator(content, "Do"), "PDF 公式不应包含图像绘制操作");
            assertNoImageXObject(reader, "PDF 公式不应包含图像 XObject");
        } finally {
            reader.close();
        }
    }

    @Test
    void formulaWithFallbackFontFallsBackToRasterImageSafely() throws Exception {
        FontFx fallbackFont = runOnFx(
                () -> new FontFx(javafx.scene.text.Font.font("Serif", 100)));
        assertNull(fallbackFont.getResourceName(), "系统回退字体不应有内置资源名");
        GfvVectorFormulaGraphics recorder = new GfvVectorFormulaGraphics();
        recorder.setFont(fallbackFont);
        recorder.setColor(GColor.BLACK);
        assertThrows(IllegalStateException.class,
                () -> recorder.drawChars(new char[] {'a'}, 0, 1, 0, 0),
                "回退字体缺少 resourceName 时记录器应拒绝矢量渲染");
        assertTrue(recorder.getOperations().isEmpty(), "记录失败不应产生部分操作");

        DrawEquationFx drawEquation = new DrawEquationFx();
        drawEquation.checkFirstCall();
        GFont font = new GFontFx("SansSerif", GFont.PLAIN, 14);
        String formula = "x+\\jlmText{abc}";

        GfvSvgGraphics2D svg = new GfvSvgGraphics2D(240, 80);
        GDimension svgDimension = drawEquation.drawEquation(null, null, svg, 10, 50,
                formula, font, false, GColor.BLACK, GColor.WHITE, true, false, null);
        assertNotNull(svgDimension);
        assertTrue(svgDimension.getWidth() > 0 && svgDimension.getHeight() > 0,
                "回退公式尺寸应大于 0");
        String svgText = svg.toSvg();
        assertTrue(svgText.contains("<image"), "不支持矢量化的公式应安全回退为内嵌图像");
        assertTrue(svgText.contains("data:image/png;base64,"), "回退图像应为 PNG data URI");
        assertFalse(svgText.contains("<path"), "回退时不应输出半截公式路径");

        ByteArrayOutputStream pdfOut = new ByteArrayOutputStream();
        GfvPdfGraphics2D pdf = new GfvPdfGraphics2D(240, 80, pdfOut);
        GDimension pdfDimension = drawEquation.drawEquation(null, null, pdf, 10, 50,
                formula, font, false, GColor.BLACK, GColor.WHITE, true, false, null);
        assertNotNull(pdfDimension);
        assertTrue(pdfDimension.getWidth() > 0 && pdfDimension.getHeight() > 0,
                "PDF 回退公式尺寸应大于 0");
        pdf.finish();
        PdfReader reader = new PdfReader(pdfOut.toByteArray());
        try {
            String content = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
            assertTrue(hasOperator(content, "Do"), "PDF 回退应绘制公式图像");
            assertTrue(hasNonEmptyImageXObject(reader, 1), "PDF 回退应包含非空图像 XObject");
        } finally {
            reader.close();
        }
    }

    @Test
    void trueTypeParserExtractsGlyphOutlinesAndCompositeGlyphs() throws Exception {
        GfvTrueTypeFont font = GfvTrueTypeFont.forResource("fonts/base/jlm_cmmi10.ttf");
        assertEquals(1000, font.getUnitsPerEm());
        assertTrue(font.getNumGlyphs() > 0, "字形数量应大于 0");
        int glyphId = font.glyphIndex('x');
        assertTrue(glyphId > 0, "cmmi10 应包含 x 字形");
        assertEquals(0, font.glyphIndex(0x1F600), "不存在的码点应映射为 0");
        GfvTrueTypeFont.Glyph glyph = font.getGlyph(glyphId);
        assertTrue(glyph.hasOutline(), "x 字形应包含轮廓");
        assertTrue(glyph.getAdvanceWidth() > 0, "x 字形前进宽度应大于 0");
        int[] counts = countSegments(glyph.getPath());
        assertTrue(counts[GPathIterator.SEG_MOVETO] > 0, "x 字形路径应包含 MOVETO");
        assertTrue(counts[GPathIterator.SEG_LINETO] + counts[GPathIterator.SEG_QUADTO]
                + counts[GPathIterator.SEG_CUBICTO] > 0, "x 字形路径应包含线段或曲线");
        assertTrue(counts[GPathIterator.SEG_QUADTO] > 0, "x 字形路径应包含二次贝塞尔曲线");

        assertThrows(IllegalStateException.class,
                () -> GfvTrueTypeFont.forResource("fonts/missing/not-exist.ttf"));
        assertThrows(IllegalStateException.class, () -> GfvTrueTypeFont.parse(new byte[8]));

        GfvTrueTypeFont synthetic = GfvTrueTypeFont.parse(buildCompositeTestFont());
        assertEquals(1000, synthetic.getUnitsPerEm());
        assertEquals(1, synthetic.glyphIndex('A'));
        assertEquals(2, synthetic.glyphIndex('B'));
        assertEquals(0, synthetic.glyphIndex('C'), "未映射字符应返回 0");
        GfvTrueTypeFont.Glyph simpleGlyph = synthetic.getGlyph(1);
        assertTrue(simpleGlyph.hasOutline(), "简单字形应包含轮廓");
        assertEquals(500.0, simpleGlyph.getAdvanceWidth(), 1e-9);
        GfvTrueTypeFont.Glyph compositeGlyph = synthetic.getGlyph(2);
        assertTrue(compositeGlyph.hasOutline(), "复合字形应包含轮廓");
        assertEquals(600.0, compositeGlyph.getAdvanceWidth(), 1e-9);
        List<double[]> points = collectPoints(compositeGlyph.getPath());
        assertTrue(containsPoint(points, 100.0, 200.0), "复合字形应平移组件");
        assertTrue(containsPoint(points, 350.0, 200.0), "复合字形应缩放并平移组件");
        assertTrue(containsPoint(points, 350.0, 550.0), "复合字形应缩放组件全部顶点");
    }

    // 在 JavaFX 线程同步执行任务并返回结果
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

    // 提取 SVG 中所有路径 d 属性值
    private static List<String> extractSvgPathData(String svg) {
        List<String> result = new ArrayList<>();
        int index = 0;
        while (true) {
            int start = svg.indexOf("d=\"", index);
            if (start < 0) {
                break;
            }
            int valueStart = start + 3;
            int end = svg.indexOf('"', valueStart);
            if (end < 0) {
                break;
            }
            result.add(svg.substring(valueStart, end));
            index = end + 1;
        }
        return result;
    }

    // 判断 PDF 内容流是否包含独立操作符
    private static boolean hasOperator(String content, String operator) {
        for (String token : content.split("\\s+")) {
            if (token.equals(operator)) {
                return true;
            }
        }
        return false;
    }

    // 断言 PDF 页面不存在图像 XObject
    private static void assertNoImageXObject(PdfReader reader, String message) {
        PdfDictionary page = reader.getPageN(1);
        PdfDictionary resources = (PdfDictionary) PdfReader.getPdfObject(page.get(PdfName.RESOURCES));
        assertNotNull(resources, message + " (缺少资源字典)");
        PdfDictionary xobjects = (PdfDictionary) PdfReader.getPdfObject(resources.get(PdfName.XOBJECT));
        if (xobjects == null) {
            return;
        }
        for (PdfName key : xobjects.getKeys()) {
            PdfDictionary object = (PdfDictionary) PdfReader.getPdfObject(xobjects.get(key));
            if (object != null) {
                assertFalse(PdfName.IMAGE.equals(object.getAsName(PdfName.SUBTYPE)),
                        message + " key=" + key);
            }
        }
    }

    // 判断 PDF 页面是否存在非空图像 XObject
    private static boolean hasNonEmptyImageXObject(PdfReader reader, int pageNumber) throws IOException {
        PdfDictionary page = reader.getPageN(pageNumber);
        PdfDictionary resources = (PdfDictionary) PdfReader.getPdfObject(page.get(PdfName.RESOURCES));
        if (resources == null) {
            return false;
        }
        PdfDictionary xobjects = (PdfDictionary) PdfReader.getPdfObject(resources.get(PdfName.XOBJECT));
        if (xobjects == null) {
            return false;
        }
        for (PdfName key : xobjects.getKeys()) {
            PdfDictionary object = (PdfDictionary) PdfReader.getPdfObject(xobjects.get(key));
            if (object != null && PdfName.IMAGE.equals(object.getAsName(PdfName.SUBTYPE))) {
                byte[] imageData = PdfReader.getStreamBytes((PRStream) object);
                if (imageData != null && imageData.length > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    // 统计路径段类型出现次数, 索引与 GPathIterator.SEG_* 常量一致
    private static int[] countSegments(GGeneralPathFx path) {
        int[] counts = new int[5];
        GPathIterator iterator = path.getPathIterator(null);
        double[] coords = new double[6];
        while (!iterator.isDone()) {
            int type = iterator.currentSegment(coords);
            if (type >= 0 && type < counts.length) {
                counts[type]++;
            }
            iterator.next();
        }
        return counts;
    }

    // 收集路径中的 MOVETO/LINETO 坐标
    private static List<double[]> collectPoints(GGeneralPathFx path) {
        List<double[]> points = new ArrayList<>();
        GPathIterator iterator = path.getPathIterator(null);
        double[] coords = new double[6];
        while (!iterator.isDone()) {
            int type = iterator.currentSegment(coords);
            if (type == GPathIterator.SEG_MOVETO || type == GPathIterator.SEG_LINETO) {
                points.add(new double[] {coords[0], coords[1]});
            }
            iterator.next();
        }
        return points;
    }

    // 判断坐标集合是否包含指定点
    private static boolean containsPoint(List<double[]> points, double x, double y) {
        for (double[] point : points) {
            if (Math.abs(point[0] - x) < 1e-6 && Math.abs(point[1] - y) < 1e-6) {
                return true;
            }
        }
        return false;
    }

    // 构建包含简单三角形字形与缩放平移复合字形的合成 TTF 字节
    private static byte[] buildCompositeTestFont() {
        byte[] head = new byte[54];
        putU16(head, 18, 1000);
        putS16(head, 50, 0);
        byte[] maxp = new byte[32];
        putU32(maxp, 0, 0x00010000L);
        putU16(maxp, 4, 3);
        byte[] hhea = new byte[36];
        putU16(hhea, 34, 3);
        byte[] hmtx = new byte[12];
        putU16(hmtx, 0, 500);
        putS16(hmtx, 2, 0);
        putU16(hmtx, 4, 500);
        putS16(hmtx, 6, 0);
        putU16(hmtx, 8, 600);
        putS16(hmtx, 10, 0);
        byte[] cmap = buildTestCmap();
        byte[] glyphA = buildTestTriangleGlyph();
        byte[] glyphB = buildTestCompositeGlyph(1, 100, 200, 0.5);
        byte[] glyf = new byte[glyphA.length + glyphB.length];
        System.arraycopy(glyphA, 0, glyf, 0, glyphA.length);
        System.arraycopy(glyphB, 0, glyf, glyphA.length, glyphB.length);
        byte[] loca = new byte[8];
        putU16(loca, 0, 0);
        putU16(loca, 2, 0);
        putU16(loca, 4, glyphA.length / 2);
        putU16(loca, 6, glyf.length / 2);
        String[] tags = {"head", "maxp", "hhea", "hmtx", "cmap", "loca", "glyf"};
        byte[][] tables = {head, maxp, hhea, hmtx, cmap, loca, glyf};
        return assembleSyntheticFont(tags, tables);
    }

    // 构建仅映射 'A'->1, 'B'->2 的 cmap format 4 表
    private static byte[] buildTestCmap() {
        byte[] cmap = new byte[44];
        putU16(cmap, 0, 0);
        putU16(cmap, 2, 1);
        putU16(cmap, 4, 3);
        putU16(cmap, 6, 1);
        putU32(cmap, 8, 12);
        putU16(cmap, 12, 4);
        putU16(cmap, 14, 32);
        putU16(cmap, 16, 0);
        putU16(cmap, 18, 4);
        putU16(cmap, 20, 4);
        putU16(cmap, 22, 1);
        putU16(cmap, 24, 0);
        putU16(cmap, 26, 0x0042);
        putU16(cmap, 28, 0xFFFF);
        putU16(cmap, 30, 0);
        putU16(cmap, 32, 0x0041);
        putU16(cmap, 34, 0xFFFF);
        putS16(cmap, 36, -64);
        putS16(cmap, 38, 1);
        putU16(cmap, 40, 0);
        putU16(cmap, 42, 0);
        return cmap;
    }

    // 构建含 3 个轮廓点的简单字形 (0,0) (500,0) (500,700), 末尾补齐偶数长度
    private static byte[] buildTestTriangleGlyph() {
        byte[] glyph = new byte[30];
        putS16(glyph, 0, 1);
        putU16(glyph, 10, 2);
        putU16(glyph, 12, 0);
        glyph[14] = 0x01;
        glyph[15] = 0x01;
        glyph[16] = 0x01;
        putS16(glyph, 17, 0);
        putS16(glyph, 19, 500);
        putS16(glyph, 21, 0);
        putS16(glyph, 23, 0);
        putS16(glyph, 25, 0);
        putS16(glyph, 27, 700);
        return glyph;
    }

    // 构建引用指定组件字形并应用平移与等比缩放的复合字形
    private static byte[] buildTestCompositeGlyph(
            int componentGlyphId, int dx, int dy, double scale) {
        byte[] glyph = new byte[20];
        putS16(glyph, 0, -1);
        putU16(glyph, 10, 0x000B);
        putU16(glyph, 12, componentGlyphId);
        putS16(glyph, 14, dx);
        putS16(glyph, 16, dy);
        putS16(glyph, 18, (int) Math.round(scale * 16384.0));
        return glyph;
    }

    // 组装 sfnt 头, 表目录与按 4 字节对齐的表数据
    private static byte[] assembleSyntheticFont(String[] tags, byte[][] tables) {
        int headerSize = 12 + tags.length * 16;
        int[] offsets = new int[tags.length];
        int total = headerSize;
        for (int i = 0; i < tags.length; i++) {
            offsets[i] = total;
            total = (total + tables[i].length + 3) & ~3;
        }
        byte[] font = new byte[total];
        putU32(font, 0, 0x00010000L);
        putU16(font, 4, tags.length);
        putU16(font, 6, 64);
        putU16(font, 8, 2);
        putU16(font, 10, 48);
        for (int i = 0; i < tags.length; i++) {
            int record = 12 + i * 16;
            for (int j = 0; j < 4; j++) {
                font[record + j] = (byte) tags[i].charAt(j);
            }
            putU32(font, record + 4, 0);
            putU32(font, record + 8, offsets[i]);
            putU32(font, record + 12, tables[i].length);
            System.arraycopy(tables[i], 0, font, offsets[i], tables[i].length);
        }
        return font;
    }

    // 写入大端无符号双字节
    private static void putU16(byte[] target, int offset, int value) {
        target[offset] = (byte) ((value >>> 8) & 0xFF);
        target[offset + 1] = (byte) (value & 0xFF);
    }

    // 写入大端有符号双字节
    private static void putS16(byte[] target, int offset, int value) {
        putU16(target, offset, value & 0xFFFF);
    }

    // 写入大端四字节
    private static void putU32(byte[] target, int offset, long value) {
        target[offset] = (byte) ((value >>> 24) & 0xFF);
        target[offset + 1] = (byte) ((value >>> 16) & 0xFF);
        target[offset + 2] = (byte) ((value >>> 8) & 0xFF);
        target[offset + 3] = (byte) (value & 0xFF);
    }
}
