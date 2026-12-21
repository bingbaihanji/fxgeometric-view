package com.himamis.retex.renderer.javafx.font;

import com.bingbaihanji.geo.common.awt.GRectangle2D;

import com.himamis.retex.renderer.javafx.FxPlatform;
import com.himamis.retex.renderer.javafx.graphics.FxRectangle2D;
import com.himamis.retex.renderer.share.platform.font.Font;
import com.himamis.retex.renderer.share.platform.font.FontRenderContext;
import com.himamis.retex.renderer.share.platform.font.TextLayout;
import com.himamis.retex.renderer.share.platform.graphics.Graphics2DInterface;

import javafx.geometry.Bounds;
import javafx.geometry.VPos;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

/**
 * JavaFX 文本布局: 使用 javafx.scene.text.Text 测量文本边界并基于当前字体绘制.
 */
public class TextLayoutFx implements TextLayout {

    private final String text;
    private final FontFx font;
    private boolean measured;
    private double boundsX;
    private double boundsY;
    private double boundsWidth;
    private double boundsHeight;

    /**
     * 创建文本布局.
     *
     * @param text 文本
     * @param font 字体
     * @param fontRenderContext 字体渲染上下文(可忽略, 使用 font 参数)
     */
    public TextLayoutFx(String text, FontFx font, FontRenderContext fontRenderContext) {
        this.text = text == null ? "" : text;
        this.font = font;
    }

    @Override
    public GRectangle2D getBounds() {
        ensureMeasured();
        return new FxRectangle2D(boundsX, boundsY, boundsWidth, boundsHeight);
    }

    @Override
    public void draw(Graphics2DInterface graphics, int x, int y) {
        if (graphics == null || text.isEmpty()) {
            return;
        }
        Font previous = graphics.getFont();
        boolean changed = previous == null || !previous.isEqual(font);
        if (changed) {
            graphics.setFont(font);
        }
        char[] chars = text.toCharArray();
        graphics.drawChars(chars, 0, chars.length, x, y);
        if (changed && previous != null) {
            graphics.setFont(previous);
        }
    }

    private void ensureMeasured() {
        if (measured) {
            return;
        }
        double[] result = FxPlatform.callOnFx(this::measureOnFx, (double[]) null);
        if (result == null) {
            result = fallbackBounds();
        }
        boundsX = result[0];
        boundsY = result[1];
        boundsWidth = Math.max(0, result[2]);
        boundsHeight = Math.max(0, result[3]);
        measured = true;
    }

    private double[] measureOnFx() {
        Text node = new Text(text);
        node.setFont(font.getFxFont());
        node.setTextOrigin(VPos.BASELINE);
        node.setTextAlignment(TextAlignment.LEFT);
        Bounds bounds = node.getLayoutBounds();
        double minY = bounds.getMinY();
        double baseline = node.getBaselineOffset();
        double top = minY < 0 ? minY : -baseline;
        return new double[] {bounds.getMinX(), top, bounds.getWidth(), bounds.getHeight()};
    }

    private double[] fallbackBounds() {
        if (text.isEmpty()) {
            return new double[] {0, 0, 0, 0};
        }
        double fontSize = font.getSize();
        if (fontSize <= 0) {
            fontSize = 12.0;
        }
        double width = text.length() * fontSize * 0.55;
        double height = fontSize * 0.8;
        return new double[] {0, -height, width, height};
    }
}
