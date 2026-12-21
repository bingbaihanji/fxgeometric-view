/*
 * GeoGebra - Dynamic Mathematics for Everyone
 * Copyright (c) GeoGebra GmbH, Altenbergerstr. 69, 4040 Linz, Austria
 * https://www.geogebra.org
 *
 * This file is licensed by GeoGebra GmbH under the EUPL 1.2 licence and
 * may be used under the EUPL 1.2 in compatible projects (see Article 5
 * and the Appendix of EUPL 1.2 for details).
 * You may obtain a copy of the licence at:
 * https://interoperable-europe.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 *
 * Note: The overall GeoGebra software package is free to use for
 * non-commercial purposes only.
 * See https://www.geogebra.org/license for full licensing details
 */

package com.bingbaihanji.geo.ggbjdk.factories;

import com.bingbaihanji.geo.common.awt.GFont;

/**
 * 无头字体实现: 仅保存字体名, 样式与字号, 不依赖 AWT 字体系统.
 */
public class GgbjdkFont implements GFont {

    private final String name;
    private final int style;
    private final double size;

    /**
     * @param name 字体名
     * @param style 样式位掩码
     * @param size 字号
     */
    public GgbjdkFont(String name, int style, double size) {
        this.name = name == null ? "" : name;
        this.style = style;
        this.size = size;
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
        return -1;
    }

    @Override
    public GFont deriveFont(int style, int fontSize) {
        return new GgbjdkFont(name, style, fontSize);
    }

    @Override
    public GFont deriveFont(int style, double fontSize) {
        return new GgbjdkFont(name, style, fontSize);
    }

    @Override
    public GFont deriveFont(int style) {
        return new GgbjdkFont(name, style, size);
    }

    @Override
    public String getFontName() {
        return name;
    }
}
