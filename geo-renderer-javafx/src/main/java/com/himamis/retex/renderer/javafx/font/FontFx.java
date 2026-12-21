package com.himamis.retex.renderer.javafx.font;

import java.util.Map;
import java.util.Objects;

import com.himamis.retex.renderer.share.platform.font.Font;
import com.himamis.retex.renderer.share.platform.font.FontLoader;
import com.himamis.retex.renderer.share.platform.font.TextAttribute;

import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;

/**
 * JavaFX 字体封装: 包装 javafx.scene.text.Font 并映射 retex 字体样式常量.
 */
public class FontFx implements Font {

    private final javafx.scene.text.Font fxFont;

    /**
     * 创建字体包装.
     *
     * @param fxFont JavaFX 字体, 为空时降级为默认 Serif 字体
     */
    public FontFx(javafx.scene.text.Font fxFont) {
        if (fxFont == null) {
            this.fxFont = javafx.scene.text.Font.font(
                    "Serif", FontWeight.NORMAL, FontPosture.REGULAR, FontLoader.FONT_SCALE_FACTOR);
        } else {
            this.fxFont = fxFont;
        }
    }

    /**
     * @return 底层 JavaFX 字体
     */
    public javafx.scene.text.Font getFxFont() {
        return fxFont;
    }

    /**
     * @return 字体族名
     */
    public String getFamily() {
        return fxFont.getFamily();
    }

    /**
     * @return 字体名称
     */
    public String getName() {
        return fxFont.getName();
    }

    /**
     * @return 字号
     */
    public double getSize() {
        return fxFont.getSize();
    }

    @Override
    public Font deriveFont(Map<TextAttribute, Object> map) {
        // JavaFX 字体默认启用字距调整与连字, 不需要额外字距属性
        return new FontFx(fxFont);
    }

    @Override
    public Font deriveFont(int type) {
        FontWeight weight = (type & Font.BOLD) != 0 ? FontWeight.BOLD : FontWeight.NORMAL;
        FontPosture posture = (type & Font.ITALIC) != 0 ? FontPosture.ITALIC : FontPosture.REGULAR;
        javafx.scene.text.Font derived = javafx.scene.text.Font.font(
                fxFont.getFamily(), weight, posture, fxFont.getSize());
        return new FontFx(derived);
    }

    @Override
    public boolean isEqual(Font other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof FontFx)) {
            return false;
        }
        javafx.scene.text.Font otherFont = ((FontFx) other).fxFont;
        if (fxFont.equals(otherFont)) {
            return true;
        }
        return Objects.equals(fxFont.getName(), otherFont.getName())
                && Objects.equals(fxFont.getStyle(), otherFont.getStyle())
                && Math.abs(fxFont.getSize() - otherFont.getSize()) < 1e-6;
    }

    @Override
    public int getScale() {
        return FontLoader.FONT_SCALE_FACTOR;
    }

    @Override
    public String toString() {
        return "FontFx[" + fxFont.getName() + ", " + fxFont.getStyle() + ", " + fxFont.getSize() + "]";
    }
}
