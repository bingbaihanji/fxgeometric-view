package com.himamis.retex.renderer.javafx.graphics;

import com.bingbaihanji.geo.common.awt.GColor;

import javafx.scene.paint.Color;

/**
 * GColor 与 JavaFX Color 之间的转换工具.
 */
public final class FxColorUtil {

    private FxColorUtil() {
    }

    /**
     * 把跨平台颜色转换为 JavaFX 颜色.
     *
     * @param color 跨平台颜色
     * @return JavaFX 颜色, 颜色为空时返回透明色
     */
    public static Color toFxColor(GColor color) {
        if (color == null) {
            return Color.TRANSPARENT;
        }
        return Color.rgb(
                clampChannel(color.getRed()),
                clampChannel(color.getGreen()),
                clampChannel(color.getBlue()),
                clampChannel(color.getAlpha()) / 255.0);
    }

    /**
     * 把 JavaFX 颜色转换为跨平台颜色.
     *
     * @param color JavaFX 颜色
     * @return 跨平台颜色, 颜色为空时返回 null
     */
    public static GColor toGColor(Color color) {
        if (color == null) {
            return null;
        }
        return GColor.newColor(
                (int) Math.round(color.getRed() * 255),
                (int) Math.round(color.getGreen() * 255),
                (int) Math.round(color.getBlue() * 255),
                (int) Math.round(color.getOpacity() * 255));
    }

    private static int clampChannel(int value) {
        if (value < 0) {
            return 0;
        }
        if (value > 255) {
            return 255;
        }
        return value;
    }
}
