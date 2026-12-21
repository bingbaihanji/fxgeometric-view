package com.bingbaihanji.geo.javafx.awt;

import java.awt.font.FontRenderContext;

import com.bingbaihanji.geo.common.awt.GFontRenderContext;

/**
 * 字体渲染上下文（度量兜底使用 AWT {@link FontRenderContext}，登记 FB-02）。
 */
public class GFontRenderContextFx implements GFontRenderContext {

    public static final GFontRenderContextFx INSTANCE = new GFontRenderContextFx();

    static final FontRenderContext AWT_FRC = new FontRenderContext(null, true, true);

    @Override
    public String toString() {
        return "GFontRenderContextFx";
    }
}
