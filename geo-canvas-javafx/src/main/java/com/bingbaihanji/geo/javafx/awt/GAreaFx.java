package com.bingbaihanji.geo.javafx.awt;

import com.bingbaihanji.geo.common.awt.GAffineTransform;
import com.bingbaihanji.geo.common.awt.GArea;
import com.bingbaihanji.geo.common.awt.GPathIterator;
import com.bingbaihanji.geo.common.awt.GRectangle;
import com.bingbaihanji.geo.common.awt.GRectangle2D;
import com.bingbaihanji.geo.common.awt.GShape;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Area;
import com.bingbaihanji.geo.ggbjdk.java.awt.geom.Shape;

/**
 * 区域实现 (基于 ggbjdk 纯 Java {@link Area}, 布尔运算已去除 AWT 依赖).
 */
public class GAreaFx implements GArea, GgbShapeProvider {

    private final Area impl;

    public GAreaFx() {
        this.impl = new Area();
    }

    public GAreaFx(GShape shape) {
        this.impl = shape == null ? new Area() : new Area(GShapeFx.toGgbShape(shape));
    }

    public GAreaFx(Shape shape) {
        this.impl = shape == null ? new Area() : new Area(shape);
    }

    @Override
    public Shape getGgbShape() {
        return impl;
    }

    private static Area toArea(GArea g) {
        if (g instanceof GAreaFx) {
            return ((GAreaFx) g).impl;
        }
        return new Area(GShapeFx.toGgbShape(g));
    }

    @Override
    public void subtract(GArea shape) {
        impl.subtract(toArea(shape));
    }

    @Override
    public void intersect(GArea shape) {
        impl.intersect(toArea(shape));
    }

    @Override
    public void exclusiveOr(GArea shape) {
        impl.exclusiveOr(toArea(shape));
    }

    @Override
    public void add(GArea shape) {
        impl.add(toArea(shape));
    }

    @Override
    public boolean isEmpty() {
        return impl.isEmpty();
    }

    @Override
    public GPathIterator getPathIterator(GAffineTransform t) {
        return new GPathIteratorFx(impl.getPathIterator(GAffineTransformFx.getImpl(t)));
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
    public boolean intersects(double x, double y, double w, double h) {
        return impl.intersects(x, y, w, h);
    }

    @Override
    public boolean intersects(GRectangle2D r) {
        return impl.intersects(GShapeFx.toGgbRect(r));
    }
}
