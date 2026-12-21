/*
 * GeoGebra - Dynamic Mathematics for Everyone
 * Copyright (c) GeoGebra GmbH, Altenbergerstr. 69, 4040 Linz, Austria
 * https://www.geogebra.org
 *
 * This file is licensed by GeoGebra GmbH under the EUPL 1.2 licence and
 * may be used under the EUPL 1.2 in compatible projects (see Article 5
 * and the Appendix of EUPL 1.2 for details).
 * You may obtain a copy of the licence at:
 * https://interoperable-europe.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 *
 * Note: The overall GeoGebra software package is free to use for
 * non-commercial purposes only.
 * See https://www.geogebra.org/license for full licensing details
 */

package com.bingbaihanji.geo.ggbjdk.factories;

import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GFontRenderContext;
import com.bingbaihanji.geo.common.awt.GGradientPaint;
import com.bingbaihanji.geo.common.awt.GPaint;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.common.awt.GAlphaComposite;
import com.bingbaihanji.geo.common.awt.font.GTextLayout;

/**
 * 具体的纯 Java 无头 {@code AwtFactory} 实现: 几何对象全部来自 ggbjdk, 图像与文本使用最小内存实现, 不依赖 AWT.
 */
public class GgbjdkAwtFactory extends AwtFactoryHeadless {

    @Override
    public GBufferedImage newBufferedImage(int pixelWidth, int pixelHeight, double pixelRatio) {
        return new GgbjdkBufferedImage(pixelWidth, pixelHeight);
    }

    @Override
    public GBufferedImage createBufferedImage(int width, int height, boolean transparency) {
        return new GgbjdkBufferedImage(width, height);
    }

    @Override
    public GTextLayout newTextLayout(String string, GFont fontLine, GFontRenderContext frc) {
        return new GgbjdkTextLayout(string, fontLine);
    }

    @Override
    public GAlphaComposite newAlphaComposite(double alpha) {
        return new GgbjdkAlphaComposite(alpha);
    }

    @Override
    public GGradientPaint newGradientPaint(
            double x1, double y1, GColor color1, double x2, double y2, GColor color2) {
        return new GgbjdkGradientPaint(x1, y1, color1, x2, y2, color2);
    }

    @Override
    public GPaint newTexturePaint(GBufferedImage subimage, GRectangle rect) {
        return new GgbjdkTexturePaint(subimage, rect);
    }

    @Override
    public GPaint newTexturePaint(MyImage subimage, GRectangle rect) {
        return new GgbjdkTexturePaint(subimage, rect);
    }

    @Override
    public GFont newFont(String name, int style, double size) {
        return new GgbjdkFont(name, style, size);
    }
}
