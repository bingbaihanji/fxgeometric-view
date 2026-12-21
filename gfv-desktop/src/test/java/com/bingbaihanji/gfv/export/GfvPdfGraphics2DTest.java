package com.bingbaihanji.gfv.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.javafx.awt.GBasicStrokeFx;
import com.bingbaihanji.geo.javafx.awt.GFontFx;
import com.bingbaihanji.geo.javafx.awt.GGeneralPathFx;

import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.PdfDictionary;
import com.itextpdf.text.pdf.PdfName;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;

/**
 * 矢量 PDF 图形上下文单元测试.
 */
class GfvPdfGraphics2DTest {

    // 1x1 透明 PNG 的 Base64 数据
    private static final String TINY_PNG_BASE64 =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==";

    @Test
    void writesVectorPathsTextAndPageSize() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        GfvPdfGraphics2D g = new GfvPdfGraphics2D(200, 120, out);
        g.translate(10, 10);
        g.setColor(GColor.newColor(255, 0, 0));
        g.setStroke(new GBasicStrokeFx(4, GBasicStroke.CAP_ROUND, GBasicStroke.JOIN_BEVEL, 4.0,
                new double[] {3, 1}));
        GGeneralPathFx path = new GGeneralPathFx();
        path.moveTo(0, 0);
        path.lineTo(50, 0);
        path.lineTo(50, 30);
        path.closePath();
        g.draw(path);
        g.setColor(GColor.newColor(0, 128, 0));
        g.fill(path);
        GGeneralPathFx evenOdd = new GGeneralPathFx(GPathIterator.WIND_EVEN_ODD);
        evenOdd.moveTo(0, 0);
        evenOdd.lineTo(20, 0);
        evenOdd.lineTo(20, 20);
        evenOdd.lineTo(0, 20);
        evenOdd.closePath();
        g.fill(evenOdd);
        g.setFont(new GFontFx("Serif", GFont.BOLD, 12));
        g.setColor(GColor.BLACK);
        g.drawString("Hello A", 20, 40);
        g.finish();
        byte[] bytes = out.toByteArray();
        String header = new String(bytes, 0, Math.min(8, bytes.length), StandardCharsets.ISO_8859_1);
        assertTrue(header.startsWith("%PDF-"), "header=" + header);
        PdfReader reader = new PdfReader(bytes);
        try {
            Rectangle size = reader.getPageSize(1);
            assertEquals(200, size.getWidth(), 0.01);
            assertEquals(120, size.getHeight(), 0.01);
            String content = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
            assertTrue(hasOperator(content, "m"), "content=" + content);
            assertTrue(hasOperator(content, "l"));
            assertTrue(hasOperator(content, "S"));
            assertTrue(hasOperator(content, "f*"));
            assertTrue(hasOperator(content, "BT"));
            String text = PdfTextExtractor.getTextFromPage(reader, 1);
            assertTrue(text.contains("Hello A"), "text=" + text);
        } finally {
            reader.close();
        }
    }

    @Test
    void appliesClipOpacityAndTransformedText() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        GfvPdfGraphics2D g = new GfvPdfGraphics2D(150, 100, out);
        g.setClip(0, 0, 100, 50);
        g.scale(1.5, 1.5);
        g.setFont(new GFontFx("SansSerif", GFont.PLAIN, 10));
        g.setColor(GColor.BLACK);
        g.drawString("Scaled", 10, 20);
        g.resetClip();
        g.setColor(GColor.newColor(0, 0, 255, 128));
        g.fillRect(0, 0, 10, 10);
        g.finish();
        byte[] bytes = out.toByteArray();
        PdfReader reader = new PdfReader(bytes);
        try {
            String content = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
            assertTrue(hasOperator(content, "q"), "content=" + content);
            assertTrue(hasOperator(content, "W"));
            assertTrue(hasOperator(content, "n"));
            assertTrue(hasOperator(content, "Q"));
            assertTrue(hasOperator(content, "gs"));
            String text = PdfTextExtractor.getTextFromPage(reader, 1);
            assertTrue(text.contains("Scaled"), "text=" + text);
        } finally {
            reader.close();
        }
    }

    @Test
    void nonWinAnsiTextIsFilteredOffFxThread() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        GfvPdfGraphics2D g = new GfvPdfGraphics2D(100, 60, out);
        g.setFont(new GFontFx("SansSerif", GFont.PLAIN, 10));
        g.drawString("πA", 5, 20);
        g.finish();
        PdfReader reader = new PdfReader(out.toByteArray());
        try {
            String text = PdfTextExtractor.getTextFromPage(reader, 1);
            assertTrue(text.contains("A"), "text=" + text);
            assertFalse(text.contains("π"), "text=" + text);
        } finally {
            reader.close();
        }
    }

    @Test
    void embedsBufferedImagePng() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        GfvPdfGraphics2D g = new GfvPdfGraphics2D(80, 60, out);
        g.drawImage(new StubBufferedImage(1, 1, TINY_PNG_BASE64), 10, 15);
        g.finish();
        PdfReader reader = new PdfReader(out.toByteArray());
        try {
            String content = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
            assertTrue(hasOperator(content, "Do"), "content=" + content);
            PdfDictionary page = reader.getPageN(1);
            PdfDictionary resources = (PdfDictionary) PdfReader.getPdfObject(page.get(PdfName.RESOURCES));
            PdfDictionary xobjects = (PdfDictionary) PdfReader.getPdfObject(resources.get(PdfName.XOBJECT));
            assertTrue(xobjects != null, "resources=" + resources);
            boolean hasImage = false;
            for (PdfName key : xobjects.getKeys()) {
                PdfDictionary image = (PdfDictionary) PdfReader.getPdfObject(xobjects.get(key));
                if (image != null && PdfName.IMAGE.equals(image.getAsName(PdfName.SUBTYPE))) {
                    hasImage = true;
                }
            }
            assertTrue(hasImage, "xobjects=" + xobjects.getKeys());
        } finally {
            reader.close();
        }
    }

    // 判断内容流中是否存在指定操作符
    private static boolean hasOperator(String content, String operator) {
        for (String token : content.split("\\s+")) {
            if (token.equals(operator)) {
                return true;
            }
        }
        return false;
    }

    // 离屏缓冲图像测试桩
    private static final class StubBufferedImage implements GBufferedImage {

        private final int width;
        private final int height;
        private final String base64;

        // 构造测试桩
        private StubBufferedImage(int width, int height, String base64) {
            this.width = width;
            this.height = height;
            this.base64 = base64;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public GGraphics2D createGraphics() {
            return null;
        }

        @Override
        public GBufferedImage getSubimage(int x, int y, int w, int h) {
            return null;
        }

        @Override
        public void flush() {
            // 测试桩无需处理
        }

        @Override
        public String getBase64() {
            return base64;
        }
    }
}
