package com.himamis.retex.renderer.javafx.font;

import com.himamis.retex.renderer.share.platform.font.Font;
import com.himamis.retex.renderer.share.platform.font.FontRenderContext;

/**
 * JavaFX 字体渲染上下文: 保存当前字体引用.
 */
public class FontRenderContextFx implements FontRenderContext {

    private final Font font;

    /**
     * 创建空上下文.
     */
    public FontRenderContextFx() {
        this(null);
    }

    /**
     * 创建渲染上下文.
     *
     * @param font 当前字体
     */
    public FontRenderContextFx(Font font) {
        this.font = font;
    }

    @Override
    public Font getFont() {
        return font;
    }
}
