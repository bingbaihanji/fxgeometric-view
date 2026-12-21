package com.bingbaihanji.geo.javafx.awt;

import java.util.Locale;

import com.bingbaihanji.geo.common.awt.GFont;

import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;

/**
 * 字体实现: 映射到 JavaFX {@link Font} 用于度量与绘制.
 */
public class GFontFx implements GFont {

    private final String name;
    private final int style;
    private final double size;

    /**
     * 构造字体.
     *
     * @param name 逻辑字体族名
     * @param style 字体样式位
     * @param size 字号
     */
    public GFontFx(String name, int style, double size) {
        this.name = name;
        this.style = style;
        this.size = size;
    }

    public String getName() {
        return name;
    }

    /**
     * 把逻辑字体名规范化为 JavaFX 可识别的逻辑族名.
     *
     * @param name 字体名
     * @return 逻辑族名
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
     * 转换为 JavaFX 字体.
     *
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

    // JavaFX 渲染器自动进行字形回退, 无需替换字体
    @Override
    public int canDisplayUpTo(String str) {
        return -1;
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
