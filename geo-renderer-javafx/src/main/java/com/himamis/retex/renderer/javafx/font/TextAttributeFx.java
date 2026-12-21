package com.himamis.retex.renderer.javafx.font;

import com.himamis.retex.renderer.share.platform.font.TextAttribute;

/**
 * JavaFX 文本属性标识.
 */
public class TextAttributeFx implements TextAttribute {

    private final String name;

    /**
     * 创建文本属性.
     *
     * @param name 属性名称
     */
    public TextAttributeFx(String name) {
        this.name = name;
    }

    /**
     * @return 属性名称
     */
    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return "TextAttributeFx[" + name + "]";
    }
}
