package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Shape;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Ellipse2D;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GEllipse2DDouble;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;

/**
 * 椭圆实现（基于 {@link Ellipse2D.Double}，纯几何运算登记 FB-07）。
 */
public class GEllipse2DFx implements GEllipse2DDouble, GgbShapeProvider {

    private final Ellipse2D.Double impl;

    public GEllipse2DFx() {
        this.impl = new Ellipse2D.Double();
    }

    public GEllipse2DFx(double x, double y, double w, double h) {
        this.impl = new Ellipse2D.Double(x, y, w, h);
    }

    @Override
    public Shape getGgbShape() {
        return impl;
    }

    @Override
    public void setFrame(double xUL, double yUL, double width, double height) {
        impl.setFrame(xUL, yUL, width, height);
    }

    @Override
    public void setFrameFromCenter(double centerX, double centerY, double cornerX, double cornerY) {
        impl.setFrameFromCenter(centerX, centerY, cornerX, cornerY);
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
