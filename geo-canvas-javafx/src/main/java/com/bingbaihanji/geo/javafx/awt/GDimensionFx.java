package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GDimension;

/**
 * 尺寸实现。
 */
public class GDimensionFx extends GDimension {

    private final int width;
    private final int height;

    public GDimensionFx(int width, int height) {
        this.width = width;
        this.height = height;
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }
}
