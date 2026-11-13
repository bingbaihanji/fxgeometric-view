package com.bingbaihanji.controller.handler;

import com.bingbaihanji.config.GeometryConfig;
import com.bingbaihanji.geometry.WorldTransform;
import javafx.scene.canvas.GraphicsContext;

/**
 * 基础图形的绘制预览
 * <p>
 * 只保存线段/直线/圆/椭圆的预览状态并负责绘制, 由 {@link BasicShapeHandler} 驱动.
 * 抽出来是为了让 Handler 专注于事件状态机, 而不是绘制细节.
 *
 * @author bingbaihanji
 * @date 2026-11-13
 */
class BasicShapePreview {

    // ==== 线段/直线/射线 ====

    private boolean lineActive;
    private boolean lineInfinite;
    private double lineStartX;
    private double lineStartY;
    private double lineEndX;
    private double lineEndY;

    // ==== 圆 ====

    private boolean circleActive;
    private double circleCenterX;
    private double circleCenterY;
    private double circleMouseX;
    private double circleMouseY;
    private double circleRadius;

    // ==== 椭圆 ====

    private boolean ellipseActive;
    private boolean ellipseF2Set;
    private double ellipseF1x;
    private double ellipseF1y;
    private double ellipseF2x;
    private double ellipseF2y;
    private double ellipseMouseX;
    private double ellipseMouseY;

    // ==== 线段/直线 ====

    /**
     * 开始线段/直线预览
     *
     * @param x        起点 X
     * @param y        起点 Y
     * @param infinite 是否为无限直线
     */
    void startLine(double x, double y, boolean infinite) {
        lineActive = true;
        lineInfinite = infinite;
        lineStartX = x;
        lineStartY = y;
        lineEndX = x;
        lineEndY = y;
    }

    /**
     * 更新线段/直线终点
     *
     * @param x 终点 X
     * @param y 终点 Y
     */
    void updateLineEnd(double x, double y) {
        lineEndX = x;
        lineEndY = y;
    }

    /**
     * 结束线段/直线预览
     */
    void stopLine() {
        lineActive = false;
    }

    /**
     * 线段/直线预览是否激活
     */
    boolean isLineActive() {
        return lineActive;
    }

    // ==== 圆 ====

    /**
     * 开始圆预览
     *
     * @param x 圆心 X
     * @param y 圆心 Y
     */
    void startCircle(double x, double y) {
        circleActive = true;
        circleCenterX = x;
        circleCenterY = y;
        circleMouseX = x;
        circleMouseY = y;
        circleRadius = 0;
    }

    /**
     * 更新圆预览
     *
     * @param mouseX 鼠标 X
     * @param mouseY 鼠标 Y
     * @param radius 半径
     */
    void updateCircle(double mouseX, double mouseY, double radius) {
        circleMouseX = mouseX;
        circleMouseY = mouseY;
        circleRadius = radius;
    }

    /**
     * 结束圆预览
     */
    void stopCircle() {
        circleActive = false;
        circleRadius = 0;
    }

    /**
     * 圆预览是否激活
     */
    boolean isCircleActive() {
        return circleActive;
    }

    // ==== 椭圆 ====

    /**
     * 开始椭圆预览
     *
     * @param f1x 焦点1 X
     * @param f1y 焦点1 Y
     */
    void startEllipse(double f1x, double f1y) {
        ellipseActive = true;
        ellipseF2Set = false;
        ellipseF1x = f1x;
        ellipseF1y = f1y;
        ellipseMouseX = f1x;
        ellipseMouseY = f1y;
    }

    /**
     * 确定椭圆焦点2
     *
     * @param x 焦点2 X
     * @param y 焦点2 Y
     */
    void setEllipseFocus2(double x, double y) {
        ellipseF2x = x;
        ellipseF2y = y;
        ellipseF2Set = true;
    }

    /**
     * 更新椭圆预览的鼠标位置
     *
     * @param x 鼠标 X
     * @param y 鼠标 Y
     */
    void updateEllipseMouse(double x, double y) {
        ellipseMouseX = x;
        ellipseMouseY = y;
    }

    /**
     * 结束椭圆预览
     */
    void stopEllipse() {
        ellipseActive = false;
        ellipseF2Set = false;
    }

    /**
     * 椭圆预览是否激活
     */
    boolean isEllipseActive() {
        return ellipseActive;
    }

    /**
     * 当前 2a 值 = 鼠标到两焦点距离之和
     *
     * @return 2a, 焦点2未确定时为 0
     */
    double ellipseTwoA() {
        if (!ellipseF2Set) {
            return 0;
        }
        return Math.hypot(ellipseMouseX - ellipseF1x, ellipseMouseY - ellipseF1y)
                + Math.hypot(ellipseMouseX - ellipseF2x, ellipseMouseY - ellipseF2y);
    }

    /**
     * 清除全部预览状态
     */
    void reset() {
        stopLine();
        stopCircle();
        stopEllipse();
    }

    // ==== 绘制 ====

    /**
     * 绘制当前所有激活的预览
     *
     * @param gc        图形上下文
     * @param transform 坐标变换
     */
    void paint(GraphicsContext gc, WorldTransform transform) {
        paintLine(gc, transform);
        paintCircle(gc, transform);
        paintEllipse(gc, transform);
    }

    /**
     * 绘制线段/直线预览
     */
    private void paintLine(GraphicsContext gc, WorldTransform transform) {
        if (!lineActive) {
            return;
        }

        double sx1 = transform.worldToScreenX(lineStartX);
        double sy1 = transform.worldToScreenY(lineStartY);
        double sx2 = transform.worldToScreenX(lineEndX);
        double sy2 = transform.worldToScreenY(lineEndY);

        gc.save();
        gc.setStroke(GeometryConfig.Colors.PREVIEW_TRANSPARENT);
        gc.setLineWidth(1.5);
        gc.setLineDashes(6);

        if (lineInfinite) {
            // 扩展直线到画布边缘
            double dx = sx2 - sx1;
            double dy = sy2 - sy1;
            double length = Math.sqrt(dx * dx + dy * dy);
            if (length > 1e-6) {
                double t = 10000 / length;
                sx1 = sx1 - t * dx;
                sy1 = sy1 - t * dy;
                sx2 = sx1 + 2 * t * dx;
                sy2 = sy1 + 2 * t * dy;
            }
        }

        gc.strokeLine(sx1, sy1, sx2, sy2);
        gc.restore();
    }

    /**
     * 绘制圆预览(圆环 + 半径线)
     */
    private void paintCircle(GraphicsContext gc, WorldTransform transform) {
        if (!circleActive || circleRadius < 1e-6) {
            return;
        }

        double screenCx = transform.worldToScreenX(circleCenterX);
        double screenCy = transform.worldToScreenY(circleCenterY);
        double screenRadius = circleRadius * transform.getScale();

        gc.save();
        gc.setStroke(GeometryConfig.Colors.PREVIEW_TRANSPARENT);
        gc.setLineWidth(1.5);
        gc.setLineDashes(6);
        gc.strokeOval(screenCx - screenRadius, screenCy - screenRadius,
                screenRadius * 2, screenRadius * 2);

        // 半径线: 从圆心指向鼠标位置
        gc.setLineDashes(2);
        gc.strokeLine(screenCx, screenCy,
                transform.worldToScreenX(circleMouseX),
                transform.worldToScreenY(circleMouseY));

        gc.restore();
    }

    /**
     * 绘制椭圆预览(焦点、连线、椭圆轮廓、跟随点)
     */
    private void paintEllipse(GraphicsContext gc, WorldTransform transform) {
        if (!ellipseActive) {
            return;
        }

        gc.save();
        gc.setStroke(GeometryConfig.Colors.PREVIEW_TRANSPARENT);
        gc.setLineWidth(1.5);

        // 焦点 1
        drawFocusDot(gc, transform, ellipseF1x, ellipseF1y);

        if (ellipseF2Set) {
            // 焦点 2 与焦点连线
            drawFocusDot(gc, transform, ellipseF2x, ellipseF2y);
            gc.setLineDashes(2);
            gc.strokeLine(
                    transform.worldToScreenX(ellipseF1x), transform.worldToScreenY(ellipseF1y),
                    transform.worldToScreenX(ellipseF2x), transform.worldToScreenY(ellipseF2y));

            double a = ellipseTwoA() / 2.0;
            double c = Math.hypot(ellipseF2x - ellipseF1x, ellipseF2y - ellipseF1y) / 2.0;
            if (a > c && a > 1e-9) {
                double b = Math.sqrt(a * a - c * c);
                double cx = (ellipseF1x + ellipseF2x) / 2.0;
                double cy = (ellipseF1y + ellipseF2y) / 2.0;
                double angle = Math.atan2(ellipseF2y - ellipseF1y, ellipseF2x - ellipseF1x);
                double cos = Math.cos(angle);
                double sin = Math.sin(angle);

                gc.setLineDashes(6);
                int n = 128;
                double[] sx = new double[n];
                double[] sy = new double[n];
                for (int i = 0; i < n; i++) {
                    double t = 2 * Math.PI * i / n;
                    double xt = a * Math.cos(t);
                    double yt = b * Math.sin(t);
                    sx[i] = transform.worldToScreenX(cx + xt * cos - yt * sin);
                    sy[i] = transform.worldToScreenY(cy + xt * sin + yt * cos);
                }
                gc.strokePolygon(sx, sy, n);
            }
        }

        // 跟随鼠标的半透明点
        PreviewPaint.drawMouseIndicator(gc, transform, ellipseMouseX, ellipseMouseY, 4,
                GeometryConfig.Colors.PREVIEW.deriveColor(0, 1, 1, 0.5));

        gc.restore();
    }

    /**
     * 绘制椭圆预览的焦点圆点
     */
    private void drawFocusDot(GraphicsContext gc, WorldTransform transform, double wx, double wy) {
        double sx = transform.worldToScreenX(wx);
        double sy = transform.worldToScreenY(wy);
        gc.setFill(GeometryConfig.Colors.PREVIEW);
        gc.fillOval(sx - 4, sy - 4, 8, 8);
    }
}
