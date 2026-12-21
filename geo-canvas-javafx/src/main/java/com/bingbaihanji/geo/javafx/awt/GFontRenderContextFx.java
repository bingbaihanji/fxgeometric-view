package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GFontRenderContext;

/**
 * 字体渲染上下文 (JavaFX 文本度量无需额外渲染上下文信息).
 */
public class GFontRenderContextFx implements GFontRenderContext {

    // 单例渲染上下文
    public static final GFontRenderContextFx INSTANCE = new GFontRenderContextFx();

    // 返回描述性名称
    @Override
    public String toString() {
        return "GFontRenderContextFx";
    }
}
