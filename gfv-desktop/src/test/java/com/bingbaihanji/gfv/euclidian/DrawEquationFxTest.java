package com.bingbaihanji.gfv.euclidian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GDimension;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.javafx.awt.GFontFx;
import com.himamis.retex.renderer.share.TeXFont;
import com.himamis.retex.renderer.share.platform.graphics.Image;

import javafx.application.Platform;

/**
 * DrawEquationFx 轻量单元测试: 验证公式尺寸测量, 缓存渲染与样式映射.
 */
class DrawEquationFxTest {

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
    }

    @Test
    void measureEquationAndStyleMapping() {
        DrawEquationFx drawEquation = new DrawEquationFx();
        drawEquation.checkFirstCall();
        GFont font = new GFontFx("SansSerif", GFont.PLAIN, 14);
        GDimension dimension = drawEquation.measureEquation(null, "x^2+1", font, false);
        assertNotNull(dimension, "测量结果不应为空");
        assertTrue(dimension.getWidth() > 0, "公式宽度应大于 0");
        assertTrue(dimension.getHeight() > 0, "公式高度应大于 0");
        assertEquals(1.0, drawEquation.getPixelRatio(), 0.0);

        GFont boldItalic = new GFontFx("SansSerif", GFont.BOLD | GFont.ITALIC, 14);
        int style = drawEquation.getLaTeXStyle(boldItalic, false);
        assertTrue((style & TeXFont.BOLD) != 0, "应包含加粗样式");
        assertTrue((style & TeXFont.ITALIC) != 0, "应包含斜体样式");
        assertTrue((style & TeXFont.SANSSERIF) != 0, "应包含无衬线样式");
    }

    @Test
    void cachedDimensionsRendersFormula() {
        DrawEquationFx drawEquation = new DrawEquationFx();
        drawEquation.checkFirstCall();
        GFont font = new GFontFx("SansSerif", GFont.PLAIN, 14);
        int[] ret = new int[2];
        Image image = drawEquation.getCachedDimensions("x^2+1", null, GColor.BLACK, font, 0, ret);
        assertNotNull(image, "缓存公式图像不应为空");
        assertTrue(ret[0] > 0 && ret[1] > 0, "缓存公式尺寸应大于 0");
        assertTrue(image.getWidth() > 0 && image.getHeight() > 0, "图像尺寸应大于 0");
    }
}
