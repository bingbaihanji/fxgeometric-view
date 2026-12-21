package com.bingbaihanji.geo.javafx.awt;

import java.awt.Shape;
import java.awt.geom.Rectangle2D;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;

/**
 * 双精度矩形实现（基于 {@link Rectangle2D.Double}，纯几何运算登记 FB-07）。
 */
public class GRectangle2DFx implements GRectangle2D, AwtShapeProvider {

    private final Rectangle2D.Double impl;

    public GRectangle2DFx() {
        this.impl = new Rectangle2D.Double();
    }

    public GRectangle2DFx(Rectangle2D impl) {
        this.impl = impl instanceof Rectangle2D.Double
                ? (Rectangle2D.Double) impl
                : new Rectangle2D.Double(impl.getX(), impl.getY(), impl.getWidth(), impl.getHeight());
    }

    public GRectangle2DFx(double x, double y, double w, double h) {
        this.impl = new Rectangle2D.Double(x, y, w, h);
    }

    @Override
    public Shape getAwtShape() {
        return impl;
    }

    public Rectangle2D getImpl() {
        return impl;
    }

    @Override
    public double getY() {
        return impl.getY();
    }

    @Override
    public double getX() {
        return impl.getX();
    }

    @Override
    public double getWidth() {
        return impl.getWidth();
    }

    @Override
    public double getHeight() {
        return impl.getHeight();
    }

    @Override
    public void setRect(double x, double y, double width, double height) {
        impl.setRect(x, y, width, height);
    }

    @Override
    public void setFrame(double x, double y, double width, double height) {
        impl.setFrame(x, y, width, height);
    }

    @Override
    public boolean intersects(double minX, double minY, double lengthX, double lengthY) {
        return impl.intersects(minX, minY, lengthX, lengthY);
    }

    @Override
    public boolean intersects(GRectangle2D viewRect) {
        return impl.intersects(GShapeFx.toAwtRect(viewRect));
    }

    @Override
    public GRectangle2D createIntersection(GRectangle2D r) {
        return new GRectangle2DFx(impl.createIntersection(GShapeFx.toAwtRect(r)));
    }

    @Override
    public double getMinX() {
        return impl.getMinX();
    }

    @Override
    public double getMaxX() {
        return impl.getMaxX();
    }

    @Override
    public double getMinY() {
        return impl.getMinY();
    }

    @Override
    public double getMaxY() {
        return impl.getMaxY();
    }

    @Override
    public boolean intersectsLine(double xc, double yc, double xe, double ye) {
        return impl.intersectsLine(xc, yc, xe, ye);
    }

    @Override
    public void add(double x, double y) {
        impl.add(x, y);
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
        return impl.contains(GShapeFx.toAwtRect(rectangle));
    }

    @Override
    public boolean contains(double x, double y) {
        return impl.contains(x, y);
    }

    @Override
    public GPathIterator getPathIterator(GAffineTransform affineTransform) {
        return new GPathIteratorFx(impl.getPathIterator(GAffineTransformFx.getImpl(affineTransform)));
    }
}
