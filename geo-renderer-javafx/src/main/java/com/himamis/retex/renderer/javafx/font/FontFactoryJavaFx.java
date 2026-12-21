package com.himamis.retex.renderer.javafx.font;

import java.util.Locale;

import com.himamis.retex.renderer.share.platform.font.Font;
import com.himamis.retex.renderer.share.platform.font.FontFactory;
import com.himamis.retex.renderer.share.platform.font.FontLoader;
import com.himamis.retex.renderer.share.platform.font.FontRenderContext;
import com.himamis.retex.renderer.share.platform.font.TextAttributeProvider;
import com.himamis.retex.renderer.share.platform.font.TextLayout;

import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;

/**
 * JavaFX 字体工厂: 创建 JavaFX 字体封装, 文本布局与字体加载器.
 */
public class FontFactoryJavaFx extends FontFactory {

    private final FontLoaderFx fontLoader = new FontLoaderFx();

    @Override
    public Font createFont(String name, int style, int size) {
        String family = mapFamily(name);
        FontWeight weight = (style & Font.BOLD) != 0 ? FontWeight.BOLD : FontWeight.NORMAL;
        FontPosture posture = (style & Font.ITALIC) != 0 ? FontPosture.ITALIC : FontPosture.REGULAR;
        double fontSize = size > 0 ? size : 12.0;
        javafx.scene.text.Font fxFont =
                javafx.scene.text.Font.font(family, weight, posture, fontSize);
        return new FontFx(fxFont);
    }

    @Override
    public TextLayout createTextLayout(
            String string, Font font, FontRenderContext fontRenderContext) {
        FontFx fxFont;
        if (font instanceof FontFx) {
            fxFont = (FontFx) font;
        } else {
            fxFont = createDefaultFont();
        }
        return new TextLayoutFx(string, fxFont, fontRenderContext);
    }

    @Override
    public TextAttributeProvider createTextAttributeProvider() {
        return new TextAttributeProviderFx();
    }

    @Override
    public FontLoader createFontLoader() {
        return fontLoader;
    }

    @Override
    public int getFontScaleFactor() {
        return FontLoader.FONT_SCALE_FACTOR;
    }

    /**
     * 创建默认界面字体.
     *
     * @return 默认字体封装
     */
    public static FontFx createDefaultFont() {
        javafx.scene.text.Font defaultFont = javafx.scene.text.Font.font(
                "SansSerif", FontWeight.NORMAL, FontPosture.REGULAR, 12.0);
        return new FontFx(defaultFont);
    }

    private static String mapFamily(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "SansSerif";
        }
        String trimmed = name.trim();
        switch (trimmed.toLowerCase(Locale.ROOT)) {
            case "serif":
            case "times":
            case "times new roman":
                return "Serif";
            case "sans":
            case "sansserif":
            case "sans-serif":
            case "dialog":
            case "system":
                return "SansSerif";
            case "mono":
            case "monospaced":
            case "dialoginput":
            case "courier":
            case "courier new":
                return "Monospaced";
            default:
                return trimmed;
        }
    }
}
