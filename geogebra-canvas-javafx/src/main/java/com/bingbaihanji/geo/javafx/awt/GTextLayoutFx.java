package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.font.GTextLayout;

/**
 * 文本布局实现：度量与边界基于 AWT {@link java.awt.font.TextLayout}（登记 FB-02），绘制委托 {@link GGraphics2D#drawString}。
 */
public class GTextLayoutFx implements GTextLayout {

    private final String text;
    private final GFont font;
    private final java.awt.font.TextLayout layout;

    public GTextLayoutFx(String text, GFont font) {
        this.text = text == null ? "" : text;
        this.font = font;
        this.layout = this.text.isEmpty()
                ? null
                : new java.awt.font.TextLayout(
                        this.text, GFontFx.toAwtFont(font), GFontRenderContextFx.AWT_FRC);
    }

    @Override
    public double getAdvance() {
        return layout == null ? 0 : layout.getAdvance();
    }

    @Override
    public GRectangle2D getBounds() {
        if (layout == null) {
            return new GRectangle2DFx(0, 0, 0, 0);
        }
        return new GRectangle2DFx(layout.getBounds());
    }

    @Override
    public double getAscent() {
        return layout == null ? 0 : layout.getAscent();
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
        return layout == null ? 0 : layout.getDescent();
    }
}
