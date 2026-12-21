package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Shape;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.RoundRectangle2D;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GRoundRectangle2D;

/**
 * 圆角矩形实现（基于 {@link RoundRectangle2D.Double}，纯几何运算登记 FB-07）。
 */
public class GRoundRectangle2DFx implements GRoundRectangle2D, GgbShapeProvider {

    private final RoundRectangle2D.Double impl;

    public GRoundRectangle2DFx() {
        this.impl = new RoundRectangle2D.Double();
    }

    @Override
    public Shape getGgbShape() {
        return impl;
    }

    @Override
    public void setRoundRect(double x, double y, double w, double h, double arcWidth, double arcHeight) {
        impl.setRoundRect(x, y, w, h, arcWidth, arcHeight);
    }

    @Override
    public boolean intersects(int x, int y, int w, int h) {
        return impl.intersects(x, y, w, h);
    }

    @Override
    public boolean contains(int x, int y) {
        return impl.contains(x, y);
    }

    @Override
    public GRectangle getBounds() {
        return new GRectangleFx(impl.getBounds());
    }

    @Override
    public GRectangle2D getBounds2D() {
        return new GRectangle2DFx(impl.getBounds2D());
    }

    @Override
    public boolean contains(GRectangle2D rectangle) {
        return impl.contains(GShapeFx.toGgbRect(rectangle));
    }

    @Override
    public boolean contains(double x, double y) {
        return impl.contains(x, y);
    }

    @Override
    public GPathIterator getPathIterator(GAffineTransform affineTransform) {
        return new GPathIteratorFx(impl.getPathIterator(GAffineTransformFx.getImpl(affineTransform)));
    }

    @Override
    public boolean intersects(double x, double y, double w, double h) {
        return impl.intersects(x, y, w, h);
    }

    @Override
    public boolean intersects(GRectangle2D r) {
        return impl.intersects(GShapeFx.toGgbRect(r));
    }
}
