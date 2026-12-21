package com.bingbaihanji.gfv.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.javafx.awt.GBasicStrokeFx;
import com.bingbaihanji.geo.javafx.awt.GFontFx;
import com.bingbaihanji.geo.javafx.awt.GGeneralPathFx;

/**
 * 矢量 SVG 图形上下文单元测试.
 */
class GfvSvgGraphics2DTest {

    @Test
    void drawsPathWithTransformStrokeOpacityAndDash() {
        GfvSvgGraphics2D g = new GfvSvgGraphics2D(200, 100);
        GGeneralPathFx path = new GGeneralPathFx();
        path.moveTo(0, 0);
        path.lineTo(1, 0);
        path.lineTo(0, 1);
        path.closePath();
        g.translate(10, 20);
        g.scale(2, 2);
        g.setColor(GColor.newColor(255, 0, 0, 128));
        g.setStroke(new GBasicStrokeFx(3, GBasicStroke.CAP_ROUND, GBasicStroke.JOIN_BEVEL, 4.0,
                new double[] {4, 2}));
        g.draw(path);
        String svg = g.toSvg();
        assertTrue(svg.contains("<svg xmlns=\"http://www.w3.org/2000/svg\""));
        assertTrue(svg.contains("width=\"200\" height=\"100\" viewBox=\"0 0 200 100\""));
        assertTrue(svg.contains("d=\"M 10 20 L 12 20 L 10 22 Z\""));
        assertTrue(svg.contains("fill=\"none\""));
        assertTrue(svg.contains("stroke=\"#ff0000\""));
        assertTrue(svg.contains("stroke-width=\"6\""));
        assertTrue(svg.contains("stroke-linecap=\"round\""));
        assertTrue(svg.contains("stroke-linejoin=\"bevel\""));
        assertTrue(svg.contains("stroke-dasharray=\"8 4\""));
        assertTrue(svg.contains("stroke-opacity=\"0.502\""));
    }

    @Test
    void fillsEvenOddPathInsideClipAndResetRemovesClip() {
        GfvSvgGraphics2D g = new GfvSvgGraphics2D(100, 100);
        GGeneralPathFx path = new GGeneralPathFx(GPathIterator.WIND_EVEN_ODD);
        path.moveTo(0, 0);
        path.lineTo(10, 0);
        path.lineTo(10, 10);
        path.lineTo(0, 10);
        path.closePath();
        g.setColor(GColor.newColor(0, 255, 0));
        g.setClip(0, 0, 50, 50);
        g.fill(path);
        String clipped = g.toSvg();
        assertTrue(clipped.contains("<clipPath id=\"clip1\"><path d=\"M 0 0 L 50 0 L 50 50 L 0 50 Z\"/></clipPath>"));
        assertTrue(clipped.contains("<g clip-path=\"url(#clip1)\"><path d=\""
                + "M 0 0 L 10 0 L 10 10 L 0 10 Z\" fill=\"#00ff00\" fill-rule=\"evenodd\"/></g>"));
        g.resetClip();
        g.fill(path);
        String reset = g.toSvg();
        assertEquals(1, countOccurrences(reset, "<g clip-path="));
        assertTrue(reset.contains("<path d=\"M 0 0 L 10 0 L 10 10 L 0 10 Z\" fill=\"#00ff00\" fill-rule=\"evenodd\"/>"));
    }

    @Test
    void drawsEscapedTextWithFontAttributes() {
        GfvSvgGraphics2D g = new GfvSvgGraphics2D(100, 100);
        g.scale(2, 2);
        g.setFont(new GFontFx("Serif", GFont.BOLD | GFont.ITALIC, 14));
        g.setColor(GColor.newColor(0, 0, 255));
        g.drawString("A & <B>", 5, 7);
        String svg = g.toSvg();
        assertTrue(svg.contains("<text x=\"5\" y=\"7\" transform=\"matrix(2 0 0 2 0 0)\" "
                + "font-family=\"serif\" font-size=\"14\" font-weight=\"bold\" font-style=\"italic\" "
                + "fill=\"#0000ff\">A &amp; &lt;B&gt;</text>"));
    }

    @Test
    void embedsImageDataUri() {
        GfvSvgGraphics2D g = new GfvSvgGraphics2D(100, 100);
        String svgSource = "<svg xmlns=\"http://www.w3.org/2000/svg\"/>";
        MyImage image = new StubSvgImage(20, 10, svgSource);
        g.translate(1, 2);
        g.drawImage(image, 4, 6);
        String expected = "data:image/svg+xml;base64,"
                + Base64.getEncoder().encodeToString(svgSource.getBytes(StandardCharsets.UTF_8));
        String svg = g.toSvg();
        assertTrue(svg.contains("<image x=\"4\" y=\"6\" width=\"20\" height=\"10\" "
                + "preserveAspectRatio=\"none\" transform=\"matrix(1 0 0 1 1 2)\" "
                + "xlink:href=\"" + expected + "\"/>"));
    }

    @Test
    void emitsGeneralPathRoundRectAndLines() {
        GfvSvgGraphics2D g = new GfvSvgGraphics2D(100, 100);
        g.setColor(GColor.BLACK);
        g.startGeneralPath();
        g.addStraightLineToGeneralPath(0, 0, 10, 0);
        g.addStraightLineToGeneralPath(10, 0, 10, 10);
        g.endAndDrawGeneralPath();
        g.fillRoundRect(5, 5, 20, 10, 4, 4);
        g.drawLine(0, 0, 5, 5);
        g.drawRect(2, 2, 8, 8);
        String svg = g.toSvg();
        assertTrue(svg.contains("<path d=\"M 0 0 L 10 0 L 10 10\" fill=\"none\" stroke=\"#000000\""));
        assertTrue(svg.contains(" C "));
        assertTrue(svg.contains("<path d=\"M 0 0 L 5 5\""));
        assertTrue(svg.contains("<path d=\"M 2 2 L 10 2 L 10 10 L 2 10 Z\""));
        assertFalse(svg.contains("<image"));
    }

    // 统计子串出现次数
    private static int countOccurrences(String text, String sub) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(sub, index)) >= 0) {
            count++;
            index += sub.length();
        }
        return count;
    }

    // SVG 图像测试桩
    private static final class StubSvgImage implements MyImage {

        private final int width;
        private final int height;
        private final String svg;

        // 构造 SVG 测试桩
        private StubSvgImage(int width, int height, String svg) {
            this.width = width;
            this.height = height;
            this.svg = svg;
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
        public boolean isSVG() {
            return true;
        }

        @Override
        public GGraphics2D createGraphics() {
            return null;
        }

        @Override
        public String toLaTeXStringBase64() {
            return null;
        }

        @Override
        public String getSVG() {
            return svg;
        }

        @Override
        public boolean hasNonNullImplementation() {
            return true;
        }
    }
}
