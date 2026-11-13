package com.bingbaihanji.controller.handler;

import com.bingbaihanji.config.GeometryConfig;
import com.bingbaihanji.geometry.WorldTransform;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * 预览绘制的公共片段
 * <p>
 * 各绘制工具的预览里反复出现的"吸附圈 + 鼠标跟随点"统一在这里绘制,
 * 避免同一段几何代码散落在多个 Handler 中.
 */
final class PreviewPaint {

    /**
     * 吸附圈半径(屏幕像素)
     */
    private static final double RING_RADIUS = 6.0;

    private PreviewPaint() {
    }

    /**
     * 绘制鼠标跟随点: 外圈为吸附圈, 内部为半透明实心点
     *
     * @param gc         图形上下文
     * @param transform  坐标变换
     * @param worldX     鼠标世界坐标 X
     * @param worldY     鼠标世界坐标 Y
     * @param dotRadius  内部实心点半径(屏幕像素)
     * @param ringColor  外圈颜色
     */
    static void drawMouseIndicator(GraphicsContext gc, WorldTransform transform,
                                   double worldX, double worldY, double dotRadius, Color ringColor) {
        double sx = transform.worldToScreenX(worldX);
        double sy = transform.worldToScreenY(worldY);

        gc.setStroke(ringColor);
        gc.setLineWidth(1.5);
        gc.strokeOval(sx - RING_RADIUS, sy - RING_RADIUS, RING_RADIUS * 2, RING_RADIUS * 2);

        gc.setFill(GeometryConfig.Colors.PREVIEW.deriveColor(0, 1, 1, 0.6));
        gc.fillOval(sx - dotRadius, sy - dotRadius, dotRadius * 2, dotRadius * 2);
    }
}
