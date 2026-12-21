package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Shape;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Line2D;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GLine2D;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;

/**
 * 线段实现（基于 {@link Line2D.Double}，纯几何运算登记 FB-07）。
 */
public class GLine2DFx implements GLine2D, GgbShapeProvider {

    private final Line2D.Double impl;

    public GLine2DFx() {
        this.impl = new Line2D.Double();
    }

    public GLine2DFx(Line2D impl) {
        this.impl = new Line2D.Double(impl.getX1(), impl.getY1(), impl.getX2(), impl.getY2());
    }

    @Override
    public Shape getGgbShape() {
        return impl;
    }

    @Override
    public void setLine(double x1, double y1, double x2, double y2) {
        impl.setLine(x1, y1, x2, y2);
    }

    @Override
    public GPoint2D getP1() {
        return new GPoint2D(impl.getX1(), impl.getY1());
    }

    @Override
    public GPoint2D getP2() {
        return new GPoint2D(impl.getX2(), impl.getY2());
    }

    @Override
    public double getX1() {
        return impl.getX1();
    }

    @Override
    public double getY1() {
        return impl.getY1();
    }

    @Override
    public double getX2() {
        return impl.getX2();
    }

    @Override
    public double getY2() {
        return impl.getY2();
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
