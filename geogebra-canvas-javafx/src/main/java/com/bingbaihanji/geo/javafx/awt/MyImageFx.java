package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GGraphics2D;
import com.bingbaihanji.geo.common.awt.MyImage;

import javafx.scene.image.Image;

/**
 * 图片实现：包装 JavaFX {@link Image}；SVG 暂存原文（渲染待后续支持）。
 */
public class MyImageFx implements MyImage {

    private final Image image;
    private final String svg;

    public MyImageFx(Image image) {
        this.image = image;
        this.svg = null;
    }

    public MyImageFx(String svg) {
        this.image = null;
        this.svg = svg;
    }

    public Image getImage() {
        return image;
    }

    @Override
    public int getWidth() {
        return image == null ? 0 : (int) Math.round(image.getWidth());
    }

    @Override
    public int getHeight() {
        return image == null ? 0 : (int) Math.round(image.getHeight());
    }

    @Override
    public boolean isSVG() {
        return svg != null;
    }

    @Override
    public GGraphics2D createGraphics() {
        return new GBufferedImageFx(Math.max(1, getWidth()), Math.max(1, getHeight())).createGraphics();
    }

    @Override
    public String toLaTeXStringBase64() {
        return null;
    }

    @Override
    public String getSVG() {
        return svg;
    }

    @Override
    public boolean hasNonNullImplementation() {
        return image != null || svg != null;
    }
}
