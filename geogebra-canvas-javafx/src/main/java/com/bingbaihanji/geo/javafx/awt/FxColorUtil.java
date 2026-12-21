package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GColor;

import javafx.scene.paint.Color;

/**
 * {@link GColor} 与 JavaFX {@link Color} 的转换工具。
 */
public final class FxColorUtil {

    private FxColorUtil() {
    }

    /**
     * @param c 跨平台颜色
     * @return JavaFX 颜色
     */
    public static Color toFxColor(GColor c) {
        if (c == null) {
            return Color.TRANSPARENT;
        }
        return Color.rgb(c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha() / 255.0);
    }

    /**
     * @param c JavaFX 颜色
     * @return 跨平台颜色
     */
    public static GColor toGColor(Color c) {
        if (c == null) {
            return null;
        }
        return GColor.newColor(
                (int) Math.round(c.getRed() * 255),
                (int) Math.round(c.getGreen() * 255),
                (int) Math.round(c.getBlue() * 255),
                (int) Math.round(c.getOpacity() * 255));
    }
}
