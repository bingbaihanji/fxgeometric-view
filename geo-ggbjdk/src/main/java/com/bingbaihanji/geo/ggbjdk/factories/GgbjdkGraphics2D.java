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

import java.util.ArrayDeque;
import java.util.Deque;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GBasicStroke;
import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GComposite;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.awt.GFontRenderContext;
import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.GPaint;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.common.awt.MyImage;
import com.bingbaihanji.geo.ggbjdk.java.awt.DefaultBasicStroke;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.AffineTransform;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Rectangle2D;

/**
 * 无头图形上下文实现: 维护绘制状态, 矩形填充与清空直接写入内存像素, 其余几何绘制不产生副作用.
 */
public class GgbjdkGraphics2D implements GGraphics2D {

    private final GgbjdkBufferedImage target;
    private final Deque<AffineTransform> transformStack = new ArrayDeque<>();
    private AffineTransform transform = new AffineTransform();
    private GColor color = GColor.BLACK;
    private GColor background = GColor.WHITE;
    private GFont font = new GgbjdkFont("SansSerif", GFont.PLAIN, 12);
    private GBasicStroke stroke = new DefaultBasicStroke(1.0);
    private GComposite composite = new GgbjdkAlphaComposite(1.0);
    private boolean interpolation;
    private GShape clip;

    /**
     * @param target 目标内存图像, 可为 null (仅保存状态)
     */
    public GgbjdkGraphics2D(GgbjdkBufferedImage target) {
        this.target = target;
    }

    @Override
    public void draw(GShape s) {
        // 最小实现不栅格化几何轮廓
    }

    @Override
    public void drawImage(GBufferedImage img, int x, int y) {
        if (img instanceof GgbjdkBufferedImage && target != null) {
            target.copyFrom((GgbjdkBufferedImage) img, x, y);
        }
    }

    @Override
    public void drawImage(MyImage img, int x, int y) {
        // 无头实现不绘制外部图像
    }

    @Override
    public void drawString(String str, int x, int y) {
        // 无头实现不绘制文本
    }

    @Override
    public void drawString(String str, double x, double y) {
        // 无头实现不绘制文本
    }

    @Override
    public void fill(GShape s) {
        // 最小实现不栅格化几何区域
    }

    @Override
    public void setComposite(GComposite comp) {
        if (comp != null) {
            composite = comp;
        }
    }

    @Override
    public void setPaint(GPaint paint) {
        if (paint instanceof GColor) {
            color = (GColor) paint;
        }
    }

    @Override
    public void setStroke(GBasicStroke s) {
        if (s != null) {
            stroke = s;
        }
    }

    @Override
    public void setRenderingHint(int hintKey, int hintValue) {
        // 无头实现忽略渲染提示
    }

    @Override
    public void translate(double tx, double ty) {
        transform.translate(tx, ty);
    }

    @Override
    public void scale(double sx, double sy) {
        transform.scale(sx, sy);
    }

    @Override
    public void transform(GAffineTransform tx) {
        if (tx != null) {
            double[] matrix = new double[6];
            tx.getMatrix(matrix);
            transform.concatenate(new AffineTransform(matrix));
        }
    }

    @Override
    public GComposite getComposite() {
        return composite;
    }

    @Override
    public GColor getBackground() {
        return background;
    }

    @Override
    public GFontRenderContext getFontRenderContext() {
        return GgbjdkFontRenderContext.INSTANCE;
    }

    @Override
    public GColor getColor() {
        return color;
    }

    @Override
    public GFont getFont() {
        return font;
    }

    @Override
    public void setFont(GFont font) {
        if (font != null) {
            this.font = font;
        }
    }

    @Override
    public void setColor(GColor color) {
        if (color != null) {
            this.color = color;
        }
    }

    @Override
    public void fillRect(int x, int y, int w, int h) {
        if (target != null) {
            target.fillRect(x, y, w, h, color.getARGB());
        }
    }

    @Override
    public void clearRect(int x, int y, int w, int h) {
        if (target != null) {
            target.fillRect(x, y, w, h, 0);
        }
    }

    @Override
    public void drawLine(int x1, int y1, int x2, int y2) {
        // 最小实现不绘制线条
    }

    @Override
    public void setClip(GShape shape) {
        clip = shape;
    }

    @Override
    public void resetClip() {
        clip = null;
    }

    @Override
    public void drawRect(int x, int y, int width, int height) {
        // 最小实现不绘制空心矩形
    }

    @Override
    public void setClip(double x, double y, double width, double height) {
        clip = new Rectangle2D.Double(x, y, width, height);
    }

    @Override
    public void setClip(double x, double y, double width, double height, boolean saveContext) {
        setClip(x, y, width, height);
    }

    @Override
    public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        // 最小实现不绘制圆角矩形轮廓
    }

    @Override
    public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
        // 最小实现不填充圆角矩形
    }

    @Override
    public void setAntialiasing() {
        interpolation = true;
    }

    @Override
    public void setTransparent() {
        // 无头实现无背景缓冲
    }

    @Override
    public Object setInterpolationHint(boolean needsInterpolationRenderingHint) {
        Object old = interpolation;
        interpolation = needsInterpolationRenderingHint;
        return old;
    }

    @Override
    public void resetInterpolationHint(Object oldInterpolationHint) {
        interpolation = oldInterpolationHint instanceof Boolean && (Boolean) oldInterpolationHint;
    }

    @Override
    public void updateCanvasColor() {
        // 无头实现无画布背景
    }

    @Override
    public void drawStraightLine(double x1, double y1, double x2, double y2) {
        // 最小实现不绘制线条
    }

    @Override
    public void saveTransform() {
        transformStack.push(new AffineTransform(transform));
    }

    @Override
    public void restoreTransform() {
        if (!transformStack.isEmpty()) {
            transform = transformStack.pop();
        }
    }

    @Override
    public void startGeneralPath() {
        // 与桌面实现一致: 无需累积路径
    }

    @Override
    public void addStraightLineToGeneralPath(double x1, double y1, double x2, double y2) {
        drawStraightLine(x1, y1, x2, y2);
    }

    @Override
    public void endAndDrawGeneralPath() {
        // 与桌面实现一致: 线段已在添加时绘制
    }

    @Override
    public void drawImage(MyImage img, int sx, int sy, int sw, int sh, int dx, int dy, int dw, int dh) {
        // 无头实现不绘制外部图像
    }

    @Override
    public void drawImage(MyImage img, int dx, int dy, int dw, int dh) {
        // 无头实现不绘制外部图像
    }

    @Override
    public void setShadowProperties(
            String color, double shadowOffsetX, double shadowOffsetY, double shadowBlur) {
        // 仅 Web 使用
    }

    @Override
    public void clearShadow() {
        // 仅 Web 使用
    }
}
