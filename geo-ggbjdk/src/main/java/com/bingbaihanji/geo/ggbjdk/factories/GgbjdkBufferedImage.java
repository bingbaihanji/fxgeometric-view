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

import com.bingbaihanji.geo.common.awt.GBufferedImage;
import com.bingbaihanji.geo.common.awt.GGraphics2D;

/**
 * 无头内存图像实现: 以 ARGB 像素数组保存内容, 不依赖 AWT 或 JavaFX 图像类.
 */
public class GgbjdkBufferedImage implements GBufferedImage {

    private final int width;
    private final int height;
    private final int[] pixels;
    private GgbjdkGraphics2D graphics;

    /**
     * @param width 图像宽度
     * @param height 图像高度
     */
    public GgbjdkBufferedImage(int width, int height) {
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
        this.pixels = new int[this.width * this.height];
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public GGraphics2D createGraphics() {
        if (graphics == null) {
            graphics = new GgbjdkGraphics2D(this);
        }
        return graphics;
    }

    @Override
    public GBufferedImage getSubimage(int x, int y, int w, int h) {
        GgbjdkBufferedImage sub = new GgbjdkBufferedImage(w, h);
        int copyWidth = Math.max(0, w);
        int copyHeight = Math.max(0, h);
        for (int row = 0; row < copyHeight; row++) {
            int sourceY = y + row;
            if (sourceY < 0 || sourceY >= height) {
                continue;
            }
            for (int column = 0; column < copyWidth; column++) {
                int sourceX = x + column;
                if (sourceX < 0 || sourceX >= width) {
                    continue;
                }
                sub.setPixel(column, row, pixels[sourceY * width + sourceX]);
            }
        }
        return sub;
    }

    @Override
    public void flush() {
        graphics = null;
    }

    /**
     * 纯 Java 最小实现不提供 PNG 编码.
     *
     * @return 固定返回 null
     */
    @Override
    public String getBase64() {
        return null;
    }

    /**
     * 读取指定像素的 ARGB 值.
     *
     * @param x 横坐标
     * @param y 纵坐标
     * @return ARGB 值, 越界返回 0
     */
    public int getPixel(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return 0;
        }
        return pixels[y * width + x];
    }

    /**
     * 写入指定像素的 ARGB 值.
     *
     * @param x 横坐标
     * @param y 纵坐标
     * @param argb ARGB 值
     */
    public void setPixel(int x, int y, int argb) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return;
        }
        pixels[y * width + x] = argb;
    }

    /**
     * 用纯色填充矩形区域.
     *
     * @param x 左边界
     * @param y 上边界
     * @param w 宽度
     * @param h 高度
     * @param argb ARGB 值
     */
    void fillRect(int x, int y, int w, int h, int argb) {
        int startX = Math.max(0, x);
        int startY = Math.max(0, y);
        int endX = Math.min(width, x + w);
        int endY = Math.min(height, y + h);
        for (int row = startY; row < endY; row++) {
            for (int column = startX; column < endX; column++) {
                pixels[row * width + column] = argb;
            }
        }
    }

    /**
     * 拷贝另一张内存图像的像素到本图像.
     *
     * @param source 源图像
     * @param offsetX 目标横偏移
     * @param offsetY 目标纵偏移
     */
    void copyFrom(GgbjdkBufferedImage source, int offsetX, int offsetY) {
        for (int row = 0; row < source.height; row++) {
            for (int column = 0; column < source.width; column++) {
                setPixel(offsetX + column, offsetY + row, source.pixels[row * source.width + column]);
            }
        }
    }
}
