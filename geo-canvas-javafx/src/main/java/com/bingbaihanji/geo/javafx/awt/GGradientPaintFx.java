package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GColor;
import com.bingbaihanji.geo.common.awt.GGradientPaint;

import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;

/**
 * 线性渐变填充实现。
 */
public class GGradientPaintFx implements GGradientPaint {

    private final double x1;
    private final double y1;
    private final GColor color1;
    private final double x2;
    private final double y2;
    private final GColor color2;

    public GGradientPaintFx(
            double x1, double y1, GColor color1, double x2, double y2, GColor color2) {
        this.x1 = x1;
        this.y1 = y1;
        this.color1 = color1;
        this.x2 = x2;
        this.y2 = y2;
        this.color2 = color2;
    }

    /**
     * @return JavaFX 线性渐变（用户空间坐标，随 GraphicsContext 变换）
     */
    public Paint toFxPaint() {
        if (x1 == x2 && y1 == y2) {
            return FxColorUtil.toFxColor(color1);
        }
        return new LinearGradient(
                x1, y1, x2, y2, false, CycleMethod.NO_CYCLE,
                new Stop(0, FxColorUtil.toFxColor(color1)),
                new Stop(1, FxColorUtil.toFxColor(color2)));
    }
}
