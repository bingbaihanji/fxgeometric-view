package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.font.GTextLayout;

import javafx.geometry.Bounds;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;

/**
 * 文本布局实现: 度量与边界基于 JavaFX {@link Text} (LOGICAL/VISUAL 两种边界类型), 绘制委托 {@link GGraphics2D#drawString}.
 * <p>
 * 前方对齐 (advance) 与基线来自 LOGICAL 布局, 可见外接矩形来自 VISUAL 布局, 与 AWT TextLayout 语义一致.
 */
public class GTextLayoutFx implements GTextLayout {

    private final String text;
    private final GFont font;
    private final Text logicalText;
    private final Text visualText;

    /**
     * 创建文本布局.
     *
     * @param text 文本
     * @param font 跨平台字体
     */
    public GTextLayoutFx(String text, GFont font) {
        this.text = text == null ? "" : text;
        this.font = font;
        if (this.text.isEmpty()) {
            this.logicalText = null;
            this.visualText = null;
        } else {
            Font fxFont = GFontFx.toFxFont(font);
            // LOGICAL 布局提供 advance/ascent/descent, VISUAL 布局提供可见字形边界
            this.logicalText = new Text(this.text);
            this.logicalText.setFont(fxFont);
            this.logicalText.setBoundsType(TextBoundsType.LOGICAL);
            this.visualText = new Text(this.text);
            this.visualText.setFont(fxFont);
            this.visualText.setBoundsType(TextBoundsType.VISUAL);
        }
    }

    // 返回文本前进宽度
    @Override
    public double getAdvance() {
        return logicalText == null ? 0 : logicalText.getLayoutBounds().getWidth();
    }

    // 返回可见字形外接矩形
    @Override
    public GRectangle2D getBounds() {
        if (visualText == null) {
            return new GRectangle2DFx(0, 0, 0, 0);
        }
        Bounds bounds = visualText.getLayoutBounds();
        return new GRectangle2DFx(bounds.getMinX(), bounds.getMinY(), bounds.getWidth(),
                bounds.getHeight());
    }

    // 返回基线以上的上升高度
    @Override
    public double getAscent() {
        return logicalText == null ? 0 : logicalText.getBaselineOffset();
    }

    // 在指定位置绘制文本
    @Override
    public void draw(GGraphics2D g2, int x, int y) {
        GFont oldFont = g2.getFont();
        g2.setFont(font);
        g2.drawString(text, x, y);
        g2.setFont(oldFont);
    }

    // 返回基线以下的下降高度
    @Override
    public double getDescent() {
        if (logicalText == null) {
            return 0;
        }
        Bounds bounds = logicalText.getLayoutBounds();
        return Math.max(0, bounds.getHeight() - logicalText.getBaselineOffset());
    }
}
