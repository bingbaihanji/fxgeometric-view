package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Shape;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Arc2D;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GArc2D;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;

/**
 * 圆弧实现（基于 {@link Arc2D.Double}，纯几何运算登记 FB-07）。
 */
public class GArc2DFx implements GArc2D, GgbShapeProvider {

    private final Arc2D.Double impl;

    public GArc2DFx() {
        this.impl = new Arc2D.Double();
    }

    @Override
    public Shape getGgbShape() {
        return impl;
    }

    @Override
    public void setArc(
            double x,
            double y,
            double width,
            double height,
            double angleStart,
            double angleEnd,
            int type) {
        impl.setArc(x, y, width, height, angleStart, angleEnd, type);
    }

    @Override
    public GPoint2D getStartPoint() {
        return new GPoint2D(impl.getStartPoint().getX(), impl.getStartPoint().getY());
    }

    @Override
    public GPoint2D getEndPoint() {
        return new GPoint2D(impl.getEndPoint().getX(), impl.getEndPoint().getY());
    }

    @Override
    public void setArcByCenter(
            double centerX, double centerY, double radius, double angleStart, double angleExt, int type) {
        impl.setArcByCenter(centerX, centerY, radius, angleStart, angleExt, type);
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
