package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Rectangle;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Shape;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GPoint2D;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;

/**
 * 整数矩形实现（基于 {@link Rectangle}，纯几何运算登记 FB-07）。
 */
public class GRectangleFx implements GRectangle, GgbShapeProvider {

    private final Rectangle impl;

    public GRectangleFx() {
        this.impl = new Rectangle();
    }

    public GRectangleFx(int x, int y, int w, int h) {
        this.impl = new Rectangle(x, y, w, h);
    }

    public GRectangleFx(int w, int h) {
        this.impl = new Rectangle(w, h);
    }

    public GRectangleFx(Rectangle impl) {
        this.impl = impl;
    }

    public GRectangleFx(GRectangle r) {
        this.impl = new Rectangle(
                (int) r.getX(), (int) r.getY(), (int) r.getWidth(), (int) r.getHeight());
    }

    @Override
    public Shape getGgbShape() {
        return impl;
    }

    public Rectangle getImpl() {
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
    public void setBounds(int x, int y, int width, int height) {
        impl.setBounds(x, y, width, height);
    }

    @Override
    public void setLocation(int x, int y) {
        impl.setLocation(x, y);
    }

    @Override
    public void setBounds(GRectangle r) {
        impl.setBounds((int) r.getX(), (int) r.getY(), (int) r.getWidth(), (int) r.getHeight());
    }

    @Override
    public void add(GRectangle r) {
        impl.add(GShapeFx.toGgbRect(r));
    }

    @Override
    public void add(double x, double y) {
        impl.add(x, y);
    }

    @Override
    public boolean contains(GPoint2D p1) {
        return impl.contains(p1.getX(), p1.getY());
    }

    @Override
    public GRectangle union(GRectangle r) {
        Rectangle other = new Rectangle(
                (int) r.getX(), (int) r.getY(), (int) r.getWidth(), (int) r.getHeight());
        return new GRectangleFx(impl.union(other));
    }

    @Override
    public void setSize(int width, int height) {
        impl.setSize(width, height);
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
        return impl.intersects(GShapeFx.toGgbRect(viewRect));
    }

    @Override
    public GRectangle2D createIntersection(GRectangle2D r) {
        return new GRectangle2DFx(impl.createIntersection(GShapeFx.toGgbRect(r)));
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
}
