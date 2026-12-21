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

import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.font.GTextLayout;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Rectangle2D;

/**
 * 无头文本布局实现: 按字号估算前进宽度与上下高度, 不依赖 AWT 字体度量.
 */
public class GgbjdkTextLayout implements GTextLayout {

    private static final double ADVANCE_RATIO = 0.6;
    private static final double ASCENT_RATIO = 0.8;
    private static final double DESCENT_RATIO = 0.2;

    private final String text;
    private final GFont font;

    /**
     * @param text 文本
     * @param font 字体
     */
    public GgbjdkTextLayout(String text, GFont font) {
        this.text = text == null ? "" : text;
        this.font = font == null ? new GgbjdkFont("SansSerif", GFont.PLAIN, 12) : font;
    }

    @Override
    public double getAdvance() {
        return text.length() * font.getSize() * ADVANCE_RATIO;
    }

    @Override
    public GRectangle2D getBounds() {
        double ascent = getAscent();
        return new Rectangle2D.Double(0, -ascent, getAdvance(), ascent + getDescent());
    }

    @Override
    public double getAscent() {
        return font.getSize() * ASCENT_RATIO;
    }

    @Override
    public void draw(GGraphics2D g2, int x, int y) {
        GFont oldFont = g2.getFont();
        g2.setFont(font);
        g2.drawString(text, x, y);
        g2.setFont(oldFont);
    }

    @Override
    public double getDescent() {
        return font.getSize() * DESCENT_RATIO;
    }
}
