package com.bingbaihanji.geo.javafx.awt;

import java.util.Locale;

import com.bingbaihanji.geo.common.awt.GFont;

import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;

/**
 * 字体实现：同时映射到 JavaFX {@link Font}（绘制）与 {@link java.awt.Font}（度量兜底，登记 FB-02）。
 */
public class GFontFx implements GFont {

    private final String name;
    private final int style;
    private final double size;

    public GFontFx(String name, int style, double size) {
        this.name = name;
        this.style = style;
        this.size = size;
    }

    public String getName() {
        return name;
    }

    /**
     * 把逻辑字体名规范化为 JavaFX/AWT 均可识别的逻辑族名。
     */
    static String toFamily(String name) {
        if (name == null || name.isEmpty()) {
            return "SansSerif";
        }
        switch (name.trim().toLowerCase(Locale.ROOT)) {
            case "serif":
                return "Serif";
            case "sans":
            case "sansserif":
            case "sans-serif":
            case "dialog":
                return "SansSerif";
            case "mono":
            case "monospaced":
            case "dialoginput":
                return "Monospaced";
            default:
                return name.trim();
        }
    }

    /**
     * @param font 跨平台字体
     * @return JavaFX 字体
     */
    public static Font toFxFont(GFont font) {
        if (font == null) {
            return Font.font("SansSerif", 12);
        }
        String family = font instanceof GFontFx ? ((GFontFx) font).name : font.getFontName();
        double fontSize = font.getSize() > 0 ? font.getSize() : 12;
        FontWeight weight = font.isBold() ? FontWeight.BOLD : FontWeight.NORMAL;
        FontPosture posture = font.isItalic() ? FontPosture.ITALIC : FontPosture.REGULAR;
        return Font.font(toFamily(family), weight, posture, fontSize);
    }

    /**
     * @param font 跨平台字体
     * @return AWT 字体（仅用于文字度量，登记 FB-02）
     */
    public static java.awt.Font toAwtFont(GFont font) {
        if (font == null) {
            return new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12);
        }
        String family = font instanceof GFontFx ? ((GFontFx) font).name : font.getFontName();
        double fontSize = font.getSize() > 0 ? font.getSize() : 12;
        int awtStyle = 0;
        if (font.isBold()) {
            awtStyle |= java.awt.Font.BOLD;
        }
        if (font.isItalic()) {
            awtStyle |= java.awt.Font.ITALIC;
        }
        return new java.awt.Font(toFamily(family), awtStyle, 1).deriveFont((float) fontSize);
    }

    @Override
    public int getStyle() {
        return style;
    }

    @Override
    public double getSize() {
        return size;
    }

    @Override
    public boolean isItalic() {
        return (style & ITALIC) != 0;
    }

    @Override
    public boolean isBold() {
        return (style & BOLD) != 0;
    }

    @Override
    public int canDisplayUpTo(String str) {
        return toAwtFont(this).canDisplayUpTo(str);
    }

    @Override
    public GFont deriveFont(int style, int fontSize) {
        return new GFontFx(name, style, fontSize);
    }

    @Override
    public GFont deriveFont(int style, double fontSize) {
        return new GFontFx(name, style, fontSize);
    }

    @Override
    public GFont deriveFont(int style) {
        return new GFontFx(name, style, size);
    }

    @Override
    public String getFontName() {
        return name;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof GFontFx)) {
            return false;
        }
        GFontFx other = (GFontFx) o;
        return style == other.style
                && Double.compare(size, other.size) == 0
                && (name == null ? other.name == null : name.equals(other.name));
    }

    @Override
    public int hashCode() {
        int result = name == null ? 0 : name.hashCode();
        result = 31 * result + style;
        long bits = Double.doubleToLongBits(size);
        result = 31 * result + (int) (bits ^ (bits >>> 32));
        return result;
    }
}
