package com.bingbaihanji.geo.javafx.awt;

import java.awt.Shape;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GGeneralPath;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GShape;

/**
 * 通用路径实现（基于 {@link Path2D.Double}，纯几何运算登记 FB-07）。
 */
public class GGeneralPathFx implements GGeneralPath, AwtShapeProvider {

    private final Path2D.Double impl;

    public GGeneralPathFx() {
        this.impl = new Path2D.Double();
    }

    public GGeneralPathFx(int rule) {
        this.impl = new Path2D.Double(rule);
    }

    private GGeneralPathFx(Path2D.Double impl) {
        this.impl = impl;
    }

    @Override
    public Shape getAwtShape() {
        return impl;
    }

    public Path2D.Double getImpl() {
        return impl;
    }

    @Override
    public void moveTo(double x, double y) {
        impl.moveTo(x, y);
    }

    @Override
    public void reset() {
        impl.reset();
    }

    @Override
    public void lineTo(double x, double y) {
        impl.lineTo(x, y);
    }

    @Override
    public void append(GShape s, boolean connect) {
        impl.append(GShapeFx.toAwtShape(s), connect);
    }

    @Override
    public void closePath() {
        impl.closePath();
    }

    @Override
    public GShape createTransformedShape(GAffineTransform affineTransform) {
        java.awt.geom.AffineTransform tx = GAffineTransformFx.getImpl(affineTransform);
        Shape transformed = tx == null ? new Path2D.Double(impl) : tx.createTransformedShape(impl);
        if (transformed instanceof Path2D.Double) {
            return new GGeneralPathFx((Path2D.Double) transformed);
        }
        if (transformed instanceof Path2D) {
            Path2D.Double copy = new Path2D.Double(transformed);
            return new GGeneralPathFx(copy);
        }
        return new GShapeFx(transformed);
    }

    @Override
    public GPoint2D getCurrentPoint() {
        Point2D p = impl.getCurrentPoint();
        return p == null ? null : new GPoint2D(p.getX(), p.getY());
    }

    @Override
    public boolean contains(GRectangle2D p) {
        return impl.contains(GShapeFx.toAwtRect(p));
    }

    @Override
    public boolean contains(double x, double y, double w, double h) {
        return impl.contains(x, y, w, h);
    }

    @Override
    public boolean intersects(GRectangle2D arg0) {
        return impl.intersects(GShapeFx.toAwtRect(arg0));
    }

    @Override
    public boolean contains(GPoint2D p) {
        return impl.contains(p.getX(), p.getY());
    }

    @Override
    public void curveTo(double x1, double y1, double x2, double y2, double x3, double y3) {
        impl.curveTo(x1, y1, x2, y2, x3, y3);
    }

    @Override
    public void quadTo(double x1, double y1, double x2, double y2) {
        impl.quadTo(x1, y1, x2, y2);
    }

    @Override
    public int getWindingRule() {
        return impl.getWindingRule();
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

}
