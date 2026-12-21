package com.bingbaihanji.gfv.util;

import com.bingbaihanji.geo.common.awt.AwtFactory;
import com.bingbaihanji.geo.common.awt.GFont;
import com.bingbaihanji.geo.common.main.FontManager;

/**
 * GFV 字体管理器: 按 serif 标志返回 JavaFX 逻辑字体, 与 GeoGebra 桌面版字体回退语义一致.
 */
public final class GfvFontManager extends FontManager {

    // 根据文本/衬线/样式/字号返回可显示字体
    @Override
    public GFont getFontCanDisplay(String testString, boolean serif, int fontStyle,
            double fontSize) {
        String family = serif ? "Serif" : "SansSerif";
        return AwtFactory.getPrototype().newFont(family, fontStyle, fontSize);
    }
}
